package com.onlasdan.nox.ui.reader

import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent

/**
 * Largest number of characters of article content sent through the share
 * intent or written to an exported HTML file. The limit stays well below the
 * Binder transaction budget even after UTF-16 encoding and markup.
 */
internal const val MAX_READER_EXPORT_CHARS: Int = 150_000

/**
 * Extra characters an HTML export may add above its `maxChars` budget for the
 * document skeleton, the escaped title and meta line, block wrappers and HTML
 * escaping. Body text is capped in escaped output characters, so the complete
 * document never exceeds `maxChars + MAX_READER_HTML_OVERHEAD_CHARS`.
 */
internal const val MAX_READER_HTML_OVERHEAD_CHARS: Int = 4_096

/** Maximum escaped characters of the HTML export title and heading. */
internal const val MAX_READER_HTML_TITLE_CHARS: Int = 1_000

/** Maximum escaped characters of the HTML export byline/site meta line. */
internal const val MAX_READER_HTML_META_CHARS: Int = 1_000

private const val MIN_CODE_FENCE = 3

private const val HTML_DOCUMENT_OPEN =
    "<!doctype html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n" +
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"

private const val HTML_ARTICLE_OPEN = "</head>\n<body>\n<article>"

private const val HTML_DOCUMENT_CLOSE = "</article>\n</body>\n</html>"

/**
 * Builds the Markdown text shared from the reader article.
 *
 * Fallback or empty content returns an empty string so it is never shared as
 * a real article. The result is capped at [maxChars] without cutting a UTF-16
 * surrogate pair.
 */
internal fun formatReaderMarkdown(content: ReaderContent, maxChars: Int = MAX_READER_EXPORT_CHARS): String {
    if (!content.isArticleExtracted) {
        return ""
    }
    val sourceBlocks =
        content.blocks.ifEmpty { content.paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) } }
    val body =
        sourceBlocks
            .filter { block -> block.text.isNotBlank() }
            .map { block -> markdownBlock(block) }
            .joinToString("\n\n")
    if (body.isBlank()) {
        return ""
    }
    val title = content.title.trim()
    val meta = listOf(content.byline.trim(), content.siteName.trim()).filter { it.isNotBlank() }.distinct()
    val header =
        listOfNotNull(
            title.takeIf { it.isNotBlank() }?.let { "# $it" },
            meta.takeIf { it.isNotEmpty() }?.joinToString(" · "),
        )
    val markdown = (header + body).joinToString("\n\n")
    return capReaderText(text = markdown, maxChars = maxChars)
}

/**
 * Builds a standalone, fully escaped HTML document for the reader article.
 *
 * All article text is escaped; the document contains no script, iframe, image,
 * stylesheet or network resource. Fallback, blank or non-positive [maxChars]
 * content returns an empty string. The complete document is capped to at most
 * [maxChars] + [MAX_READER_HTML_OVERHEAD_CHARS] characters, including markup
 * and escaping expansion: the escaped title/heading is limited to
 * [MAX_READER_HTML_TITLE_CHARS] characters, the escaped byline/site meta line
 * to [MAX_READER_HTML_META_CHARS] characters, and body blocks consume the
 * remaining budget in order. A block whose wrapper cannot fit is dropped
 * whole, and text is cut only between complete characters and HTML entities so
 * the tags stay balanced and every fragment stays escaped.
 */
internal fun formatReaderHtml(content: ReaderContent, maxChars: Int = MAX_READER_EXPORT_CHARS): String {
    if (!content.isArticleExtracted || maxChars <= 0) {
        return ""
    }
    val sourceBlocks =
        content.blocks.ifEmpty { content.paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) } }
    val blocks = sourceBlocks.filter { block -> block.text.isNotBlank() }
    if (blocks.isEmpty()) {
        return ""
    }
    val title = content.title.trim().ifBlank { content.siteName.trim() }
    val meta =
        listOf(content.byline.trim(), content.siteName.trim())
            .filter { value -> value.isNotBlank() }
            .distinct()
            .joinToString(" · ")
    return ReaderHtml.build(
        frame = ReaderHtml.frame(title = title, meta = meta),
        blocks = blocks,
        limit = maxChars + MAX_READER_HTML_OVERHEAD_CHARS,
    )
}

/**
 * Caps [text] to at most [maxChars] characters without leaving a dangling
 * high surrogate at the cut boundary.
 */
internal fun capReaderText(text: String, maxChars: Int): String {
    val limit =
        if (maxChars <= 0) {
            0
        } else {
            minOf(maxChars, text.length)
        }
    val insideText = limit > 0 && limit < text.length
    val endsOnHighSurrogate = insideText && text[limit - 1].isHighSurrogate()
    val safeLimit =
        if (endsOnHighSurrogate) {
            limit - 1
        } else {
            limit
        }
    return text.substring(0, safeLimit)
}

/**
 * Formats one reader block as Markdown. Callers skip blank blocks.
 */
private fun markdownBlock(block: ReaderBlock): String {
    val text = block.text.trim()
    return when (block.type) {
        ReaderBlockType.HEADING -> "## $text"
        ReaderBlockType.SUBHEADING -> "### $text"
        ReaderBlockType.PARAGRAPH -> text
        ReaderBlockType.QUOTE -> "> " + text.replace("\n", "\n> ")
        ReaderBlockType.LIST_ITEM -> "- $text"
        ReaderBlockType.CODE -> "${codeFence(text)}\n$text\n${codeFence(text)}"
    }
}

/**
 * Returns a code fence longer than any backtick run inside [text].
 */
private fun codeFence(text: String): String {
    var maxRun = 0
    var run = 0
    for (char in text) {
        run =
            if (char == '`') {
                run + 1
            } else {
                0
            }
        if (run > maxRun) {
            maxRun = run
        }
    }
    return "`".repeat(maxOf(MIN_CODE_FENCE, maxRun + 1))
}

/**
 * Escaped chrome of a standalone HTML reader document.
 */
private data class ReaderHtmlFrame(
    val open: String,
    val heading: String,
    val metaHtml: String,
)

/**
 * Escaped opening and closing markup of one reader block.
 */
private data class HtmlTags(
    val open: String,
    val close: String,
    val breakLines: Boolean,
)

/**
 * Builds the capped, escaped HTML export from already extracted blocks.
 */
private object ReaderHtml {
    /**
     * Builds the escaped document frame: title tag, heading and meta line.
     */
    fun frame(title: String, meta: String): ReaderHtmlFrame {
        val escapedTitle = capHtmlText(text = title, maxChars = MAX_READER_HTML_TITLE_CHARS, breakLines = false)
        val escapedMeta = capHtmlText(text = meta, maxChars = MAX_READER_HTML_META_CHARS, breakLines = false)
        val titleTag = escapedTitle.takeIf { it.isNotEmpty() }?.let { "<title>$it</title>" }.orEmpty()
        val heading = escapedTitle.takeIf { it.isNotEmpty() }?.let { "<h1>$it</h1>" }.orEmpty()
        val metaHtml = escapedMeta.takeIf { it.isNotEmpty() }?.let { "<p class=\"meta\">$it</p>" }.orEmpty()
        val open =
            listOf(HTML_DOCUMENT_OPEN, titleTag, HTML_ARTICLE_OPEN)
                .filter { part -> part.isNotEmpty() }
                .joinToString("\n")
        return ReaderHtmlFrame(open = open, heading = heading, metaHtml = metaHtml)
    }

    /**
     * Fits the blocks into [limit] characters and assembles the final document.
     */
    fun build(
        frame: ReaderHtmlFrame,
        blocks: List<ReaderBlock>,
        limit: Int,
    ): String {
        val fixedLength =
            frame.open.length +
                htmlExtraLength(frame.heading) +
                htmlExtraLength(frame.metaHtml) +
                2 +
                HTML_DOCUMENT_CLOSE.length
        val bodyBudget = limit - fixedLength
        val bodyHtml =
            if (bodyBudget <= 0) {
                ""
            } else {
                htmlBody(blocks = blocks, budget = bodyBudget)
            }
        if (bodyHtml.isEmpty()) {
            return ""
        }
        return htmlDocument(frame = frame, body = bodyHtml)
    }

    /**
     * Renders blocks in order until [budget] escaped output characters are used.
     */
    private fun htmlBody(blocks: List<ReaderBlock>, budget: Int): String {
        val rendered = mutableListOf<String>()
        var remaining = budget
        for (block in blocks) {
            val separator =
                if (rendered.isEmpty()) {
                    0
                } else {
                    1
                }
            val available = remaining - separator
            val html =
                if (available > 0) {
                    htmlBlock(block = block, maxChars = available)
                } else {
                    null
                }
            if (html != null) {
                rendered += html
                remaining -= separator + html.length
            }
        }
        return rendered.joinToString("\n")
    }

    /**
     * Formats one reader block as escaped HTML within [maxChars], or returns
     * null when the block is blank or even its wrapper does not fit.
     */
    private fun htmlBlock(block: ReaderBlock, maxChars: Int): String? {
        val text = block.text.trim()
        val tags = htmlTags(type = block.type)
        val contentBudget = maxChars - tags.open.length - tags.close.length
        val content =
            if (text.isEmpty() || contentBudget <= 0) {
                ""
            } else {
                capHtmlText(text = text, maxChars = contentBudget, breakLines = tags.breakLines)
            }
        return if (content.isEmpty()) {
            null
        } else {
            tags.open + content + tags.close
        }
    }

    /**
     * Returns the opening tag, closing tag and newline behavior of [type].
     */
    private fun htmlTags(type: ReaderBlockType): HtmlTags =
        when (type) {
            ReaderBlockType.HEADING -> HtmlTags(open = "<h2>", close = "</h2>", breakLines = true)
            ReaderBlockType.SUBHEADING -> HtmlTags(open = "<h3>", close = "</h3>", breakLines = true)
            ReaderBlockType.PARAGRAPH -> HtmlTags(open = "<p>", close = "</p>", breakLines = true)
            ReaderBlockType.QUOTE -> HtmlTags(open = "<blockquote><p>", close = "</p></blockquote>", breakLines = true)
            ReaderBlockType.LIST_ITEM -> HtmlTags(open = "<ul><li>", close = "</li></ul>", breakLines = true)
            ReaderBlockType.CODE -> HtmlTags(open = "<pre><code>", close = "</code></pre>", breakLines = false)
        }

    /**
     * Escapes and caps [text] to [maxChars] output characters. When
     * [breakLines] is true, newlines become `<br>`. The cap never leaves a
     * partial entity or `<br>` tag, and [capReaderText] keeps a surrogate
     * pair from being cut.
     */
    private fun capHtmlText(
        text: String,
        maxChars: Int,
        breakLines: Boolean,
    ): String {
        if (maxChars <= 0) {
            return ""
        }
        val escaped =
            text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
        val expanded =
            if (breakLines) {
                escaped.replace("\n", "<br>")
            } else {
                escaped
            }
        val capped = capReaderText(text = expanded, maxChars = maxChars)
        return trimPartialMarkup(capped = capped)
    }

    /**
     * Drops a trailing HTML entity or `<br>` tag left incomplete at the cap.
     */
    private fun trimPartialMarkup(capped: String): String {
        val markupStart = maxOf(capped.lastIndexOf('&'), capped.lastIndexOf('<'))
        val tail =
            if (markupStart < 0) {
                ""
            } else {
                capped.substring(markupStart)
            }
        val hasClosingMarkup = tail.contains(';') || tail.contains('>')
        val partialMarkup = tail.isNotEmpty() && !hasClosingMarkup
        return if (partialMarkup) {
            capped.substring(0, markupStart)
        } else {
            capped
        }
    }

    /**
     * Returns the length of [line] plus its separating newline, or zero when empty.
     */
    private fun htmlExtraLength(line: String): Int =
        if (line.isEmpty()) {
            0
        } else {
            line.length + 1
        }

    /**
     * Assembles the final escaped document from its frame and body.
     */
    private fun htmlDocument(frame: ReaderHtmlFrame, body: String): String =
        buildString {
            append(frame.open)
            if (frame.heading.isNotEmpty()) {
                append('\n').append(frame.heading)
            }
            if (frame.metaHtml.isNotEmpty()) {
                append('\n').append(frame.metaHtml)
            }
            append('\n').append(body)
            append('\n').append(HTML_DOCUMENT_CLOSE)
        }
}
