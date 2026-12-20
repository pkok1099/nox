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

private const val MIN_CODE_FENCE = 3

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
 * stylesheet or network resource. Fallback or empty content returns an empty
 * string. Article text is capped at [maxChars] before escaping.
 */
internal fun formatReaderHtml(content: ReaderContent, maxChars: Int = MAX_READER_EXPORT_CHARS): String {
    if (!content.isArticleExtracted) {
        return ""
    }
    val sourceBlocks =
        content.blocks.ifEmpty { content.paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) } }
    val cappedBlocks = capReaderBlocks(blocks = sourceBlocks, maxChars = maxChars)
    val bodyHtml = cappedBlocks.map { block -> htmlBlock(block) }.joinToString("\n")
    if (bodyHtml.isBlank()) {
        return ""
    }
    val title = content.title.trim().ifBlank { content.siteName.trim() }
    val meta = listOf(content.byline.trim(), content.siteName.trim()).filter { it.isNotBlank() }.distinct()
    val metaHtml =
        if (meta.isEmpty()) {
            ""
        } else {
            "<p class=\"meta\">${escapeHtml(meta.joinToString(" · "))}</p>"
        }
    return htmlDocument(title = title, metaHtml = metaHtml, bodyHtml = bodyHtml)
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
 * Caps the combined article text to [maxChars], skipping blank blocks.
 */
private fun capReaderBlocks(blocks: List<ReaderBlock>, maxChars: Int): List<ReaderBlock> {
    var remaining = maxChars
    val capped = mutableListOf<ReaderBlock>()
    for (block in blocks) {
        val text = block.text.trim()
        val limited =
            if (remaining > 0 && text.isNotEmpty()) {
                capReaderText(text = text, maxChars = remaining)
            } else {
                ""
            }
        if (limited.isNotEmpty()) {
            capped += ReaderBlock(type = block.type, text = limited)
            remaining -= limited.length
        }
    }
    return capped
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
 * Formats one reader block as escaped HTML. Callers skip blank blocks.
 */
private fun htmlBlock(block: ReaderBlock): String {
    val text = block.text.trim()
    val escaped = escapeHtml(text)
    val withBreaks = escaped.replace("\n", "<br>")
    return when (block.type) {
        ReaderBlockType.HEADING -> "<h2>$withBreaks</h2>"
        ReaderBlockType.SUBHEADING -> "<h3>$withBreaks</h3>"
        ReaderBlockType.PARAGRAPH -> "<p>$withBreaks</p>"
        ReaderBlockType.QUOTE -> "<blockquote><p>$withBreaks</p></blockquote>"
        ReaderBlockType.LIST_ITEM -> "<ul><li>$withBreaks</li></ul>"
        ReaderBlockType.CODE -> "<pre><code>$escaped</code></pre>"
    }
}

/**
 * Escapes the HTML-significant characters of [text].
 */
private fun escapeHtml(text: String): String =
    text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

/**
 * Wraps the escaped title, meta line and body in a minimal standalone document.
 */
private fun htmlDocument(
    title: String,
    metaHtml: String,
    bodyHtml: String,
): String {
    val titleTag = title.takeIf { it.isNotBlank() }?.let { "<title>${escapeHtml(it)}</title>" }.orEmpty()
    val heading = title.takeIf { it.isNotBlank() }?.let { "<h1>${escapeHtml(it)}</h1>" }.orEmpty()
    return listOf(
        "<!doctype html>",
        "<html>",
        "<head>",
        "<meta charset=\"utf-8\">",
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">",
        titleTag,
        "</head>",
        "<body>",
        "<article>",
        heading,
        metaHtml,
        bodyHtml,
        "</article>",
        "</body>",
        "</html>",
    ).filter { line -> line.isNotEmpty() }.joinToString("\n")
}
