package com.onlasdan.nox.ui.reader

import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val MALICIOUS_ARTICLE: ReaderContent =
    ReaderContent(
        title = "<script>alert(\"x\") & 'y'</script>",
        byline = "Tim <b>Nox</b>",
        paragraphs = emptyList(),
        blocks =
            listOf(
                ReaderBlock(
                    type = ReaderBlockType.PARAGRAPH,
                    text = "<img src=x onerror=\"bad\"> & <iframe src=\"https://evil.example\"></iframe>",
                ),
            ),
        siteName = "nox.dev",
        isArticleExtracted = true,
    )

/** Tests the pure Markdown/HTML share formatter, escaping, fallbacks and limits. */
public class ReaderShareFormatterTest {
    private companion object {
        private const val SURROGATE_PREFIX = "aaaaaaaaa"
        private const val MILLIS_PER_SECOND = 1_000L
        private const val HUGE_EXTRA_CHARS = 5_000
        private const val SMALL_MAX_CHARS = 20
        private const val SURROGATE_CUT_LIMIT = 10
    }

    /** Builds a normal extracted article with one block of every type. */
    private fun article(): ReaderContent =
        ReaderContent(
            title = "Judul Artikel",
            byline = "Tim Nox",
            paragraphs = emptyList(),
            blocks =
                listOf(
                    ReaderBlock(type = ReaderBlockType.HEADING, text = "Bagian Pertama"),
                    ReaderBlock(type = ReaderBlockType.SUBHEADING, text = "Subbagian"),
                    ReaderBlock(type = ReaderBlockType.PARAGRAPH, text = "Paragraf dengan isi."),
                    ReaderBlock(type = ReaderBlockType.QUOTE, text = "Kutipan penting."),
                    ReaderBlock(type = ReaderBlockType.LIST_ITEM, text = "Butir daftar"),
                    ReaderBlock(type = ReaderBlockType.CODE, text = "val x = 1"),
                ),
            siteName = "nox.dev",
            isArticleExtracted = true,
        )

    /** Verifies the Markdown share includes title, byline and every block type. */
    @Test
    public fun `markdown contains title byline and every block type`() {
        val markdown = formatReaderMarkdown(content = article())

        assertTrue(markdown.contains("# Judul Artikel"))
        assertTrue(markdown.contains("Tim Nox"))
        assertTrue(markdown.contains("nox.dev"))
        assertTrue(markdown.contains("## Bagian Pertama"))
        assertTrue(markdown.contains("### Subbagian"))
        assertTrue(markdown.contains("Paragraf dengan isi."))
        assertTrue(markdown.contains("> Kutipan penting."))
        assertTrue(markdown.contains("- Butir daftar"))
        assertTrue(markdown.contains("```\nval x = 1\n```"))
    }

    /** Verifies the HTML document escapes markup and never emits dangerous tags. */
    @Test
    public fun `html escapes title byline and blocks without dangerous tags`() {
        val html = formatReaderHtml(content = MALICIOUS_ARTICLE)

        assertTrue(html.startsWith("<!doctype html>"))
        assertTrue(html.contains("<meta charset=\"utf-8\">"))
        assertTrue(html.contains("<title>&lt;script&gt;alert(&quot;x&quot;) &amp; &#39;y&#39;&lt;/script&gt;</title>"))
        assertTrue(html.contains("Tim &lt;b&gt;Nox&lt;/b&gt;"))
        assertTrue(
            html.contains(
                "&lt;img src=x onerror=&quot;bad&quot;&gt; &amp; " +
                    "&lt;iframe src=&quot;https://evil.example&quot;&gt;&lt;/iframe&gt;",
            ),
        )
        assertFalse(html.contains("<script", ignoreCase = true))
        assertFalse(html.contains("<iframe", ignoreCase = true))
        assertFalse(html.contains("<img", ignoreCase = true))
        assertFalse(html.contains("<link", ignoreCase = true))
        assertFalse(html.contains("url(", ignoreCase = true))
        assertFalse(html.contains("@import", ignoreCase = true))
    }

    /** Verifies a standalone HTML export has no external resource references. */
    @Test
    public fun `html document is standalone and has no external resources`() {
        val html = formatReaderHtml(content = article())

        assertTrue(html.startsWith("<!doctype html>"))
        assertTrue(html.contains("<meta charset=\"utf-8\">"))
        assertTrue(html.contains("<article>"))
        assertTrue(html.contains("<h1>Judul Artikel</h1>"))
        assertTrue(html.contains("<p class=\"meta\">Tim Nox · nox.dev</p>"))
        assertTrue(html.contains("<h2>Bagian Pertama</h2>"))
        assertTrue(html.contains("<h3>Subbagian</h3>"))
        assertTrue(html.contains("<p>Paragraf dengan isi.</p>"))
        assertTrue(html.contains("<blockquote><p>Kutipan penting.</p></blockquote>"))
        assertTrue(html.contains("<ul><li>Butir daftar</li></ul>"))
        assertTrue(html.contains("<pre><code>val x = 1</code></pre>"))
        assertFalse(html.contains("http://", ignoreCase = true))
        assertFalse(html.contains("https://", ignoreCase = true))
        assertFalse(html.contains("<script", ignoreCase = true))
        assertFalse(html.contains("<iframe", ignoreCase = true))
        assertFalse(html.contains("src=", ignoreCase = true))
        assertFalse(html.contains("href=", ignoreCase = true))
    }

    /** Verifies a huge title, meta line and body are capped while staying escaped and well formed. */
    @Test
    public fun `html caps huge title meta and body safely`() {
        val hugeTitle = "<script>" + "T".repeat(MAX_READER_EXPORT_CHARS + HUGE_EXTRA_CHARS) + "</script>"
        val hugeMeta = "<b>" + "M".repeat(MAX_READER_EXPORT_CHARS + HUGE_EXTRA_CHARS)
        val hugeBody = "<img src=x onerror=\"bad\"> & " + "a".repeat(MAX_READER_EXPORT_CHARS + HUGE_EXTRA_CHARS)
        val content =
            article().copy(
                title = hugeTitle,
                byline = hugeMeta,
                siteName = hugeMeta,
                blocks = listOf(ReaderBlock(type = ReaderBlockType.PARAGRAPH, text = hugeBody)),
            )

        val html = formatReaderHtml(content = content)

        assertTrue(html.length <= MAX_READER_EXPORT_CHARS + MAX_READER_HTML_OVERHEAD_CHARS)
        assertTrue(html.startsWith("<!doctype html>"))
        assertTrue(html.endsWith("</article>\n</body>\n</html>"))
        assertTrue(html.contains("<title>&lt;script&gt;"))
        assertTrue(html.contains("<h1>&lt;script&gt;"))
        assertTrue(html.contains("<p class=\"meta\">&lt;b&gt;"))
        assertTrue(html.contains("&lt;img src=x onerror=&quot;bad&quot;&gt; &amp;"))
        assertFalse(html.contains("<script", ignoreCase = true))
        assertFalse(html.contains("<img", ignoreCase = true))
        assertFalse(html.contains("<b>", ignoreCase = true))
        assertFalse(html.last().isHighSurrogate())
    }

    /** Verifies a tiny character budget still returns a closed, bounded document. */
    @Test
    public fun `html tiny budget stays bounded and closed`() {
        val html = formatReaderHtml(content = article(), maxChars = SMALL_MAX_CHARS)

        assertTrue(html.length <= SMALL_MAX_CHARS + MAX_READER_HTML_OVERHEAD_CHARS)
        assertTrue(html.endsWith("</article>\n</body>\n</html>"))
        assertFalse(html.contains("<script", ignoreCase = true))
        assertEquals("", formatReaderHtml(content = article(), maxChars = 0))
    }

    /** Verifies fallback content is never formatted as a real article. */
    @Test
    public fun `fallback content returns empty markdown and html`() {
        val fallback =
            ReaderContent(
                title = "Judul Halaman",
                byline = "contoh.id",
                paragraphs = listOf("Konten artikel tidak ditemukan pada halaman ini."),
                blocks =
                    listOf(
                        ReaderBlock(
                            type = ReaderBlockType.PARAGRAPH,
                            text = "Konten artikel tidak ditemukan pada halaman ini.",
                        ),
                    ),
                siteName = "contoh.id",
                isArticleExtracted = false,
            )

        assertEquals("", formatReaderMarkdown(content = fallback))
        assertEquals("", formatReaderHtml(content = fallback))
    }

    /** Verifies empty or blank-block content does not produce a fake article. */
    @Test
    public fun `empty and blank block content returns empty output`() {
        val empty =
            ReaderContent(
                title = "",
                byline = "",
                paragraphs = emptyList(),
                blocks = emptyList(),
                isArticleExtracted = true,
            )
        val blankBlocks =
            ReaderBlockType.entries.map { type -> ReaderBlock(type = type, text = "   ") }
        val blank =
            ReaderContent(
                title = "",
                byline = "",
                paragraphs = emptyList(),
                blocks = blankBlocks,
                isArticleExtracted = true,
            )

        assertEquals("", formatReaderMarkdown(content = empty))
        assertEquals("", formatReaderHtml(content = empty))
        assertEquals("", formatReaderMarkdown(content = blank))
        assertEquals("", formatReaderHtml(content = blank))
    }

    /** Verifies a very large article is capped and never ends with a lone surrogate. */
    @Test
    public fun `markdown caps large content safely`() {
        val huge = "a".repeat(MAX_READER_EXPORT_CHARS + HUGE_EXTRA_CHARS)
        val content = article().copy(blocks = listOf(ReaderBlock(type = ReaderBlockType.PARAGRAPH, text = huge)))

        val markdown = formatReaderMarkdown(content = content)

        assertTrue(markdown.length <= MAX_READER_EXPORT_CHARS)
        assertFalse(markdown.last().isHighSurrogate())
        assertTrue(formatReaderMarkdown(content = content, maxChars = SMALL_MAX_CHARS).length <= SMALL_MAX_CHARS)
    }

    /** Verifies safe truncation removes a high surrogate that would be split. */
    @Test
    public fun `safe truncation drops a dangling high surrogate`() {
        val text = SURROGATE_PREFIX + "\uD83D\uDE00z"
        val capped = capReaderText(text = text, maxChars = SURROGATE_CUT_LIMIT)

        assertEquals(SURROGATE_PREFIX, capped)
        assertFalse(capped.last().isHighSurrogate())
        assertEquals(text, capReaderText(text = text, maxChars = text.length))
        assertEquals("", capReaderText(text = text, maxChars = 0))
    }

    /** Verifies the export file name is a safe timestamped HTML name in UTC. */
    @Test
    public fun `export file name is timestamped and safe`() {
        assertEquals("nox-reader-19700101-000000.html", readerExportFileName(timeMillis = 0L))
        assertEquals(
            "nox-reader-19700101-000001.html",
            readerExportFileName(timeMillis = MILLIS_PER_SECOND),
        )
    }

    /** Verifies a code block containing fence characters uses a longer fence. */
    @Test
    public fun `markdown code block escapes embedded fences`() {
        val content =
            article().copy(
                blocks = listOf(ReaderBlock(type = ReaderBlockType.CODE, text = "```\ninside\n```")),
            )

        val markdown = formatReaderMarkdown(content = content)

        assertTrue(markdown.contains("````\n```\ninside\n```\n````"))
    }
}
