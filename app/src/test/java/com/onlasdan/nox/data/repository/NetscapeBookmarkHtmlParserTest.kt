package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CHROME_SAMPLE =
    """
    <!DOCTYPE NETSCAPE-Bookmark-file-1>
    <!-- This is an automatically generated file. -->
    <META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
    <TITLE>Bookmarks</TITLE>
    <H1>Bookmarks</H1>
    <DL><p>
        <DT><H3 ADD_DATE="1700000000" LAST_MODIFIED="1700000001" PERSONAL_TOOLBAR_FOLDER="true">Bookmarks bar</H3>
        <DL><p>
            <DT><A HREF="https://example.com/a?x=1&amp;y=2" ADD_DATE="1700000000" ICON="data:image/png;base64,AAAA">Example &amp; Co &lt;3</A>
            <DT><A HREF="https://example.com/quote" ADD_DATE="not-a-date">Quote &#39;test&#39; &#x1F600;</A>
        </DL><p>
    </DL><p>
    """.trimIndent()

private const val FIREFOX_SAFARI_SAMPLE =
    """
    <!DOCTYPE NETSCAPE-Bookmark-file-1>
    <DL><p>
        <DT><A HREF='https://mozilla.org/?a=1&amp;b=2' ADD_DATE='1600000000' LAST_CHARSET='UTF-8' ICON='data:image/png;base64,BBBB'>Mozilla &gt; others</A>
        <DT><A HREF = "https://safari.example/path" add_date = "1500000000">Safari</A>
        <DT><a href=https://unquoted.example/x>Unquoted</a>
    </DL><p>
    """.trimIndent()

/** Tests the dependency-free Netscape bookmark HTML parser. */
public class NetscapeBookmarkHtmlParserTest {
    /** Verifies a Chrome export with nested folders and ignored icon attributes. */
    @Test
    public fun `chrome export keeps anchors inside nested folders and decodes entities`() {
        val result = NetscapeBookmarkHtmlParser.parse(CHROME_SAMPLE)
        assertNotNull(result)
        assertEquals(2, result?.bookmarks?.size)
        val first = result?.bookmarks?.first()
        assertEquals("Example & Co <3", first?.title)
        assertEquals("https://example.com/a?x=1&y=2", first?.url)
        assertEquals(1_700_000_000_000L, first?.createdAt)
        assertEquals("Quote 'test' \uD83D\uDE00", result?.bookmarks?.get(1)?.title)
        assertEquals(0L, result?.bookmarks?.get(1)?.createdAt)
        assertFalse(result?.truncated == true)
    }

    /** Verifies single-quoted, spaced, unquoted and mixed-case attributes from Firefox and Safari. */
    @Test
    public fun `firefox and safari variants parse quotes spacing and case`() {
        val result = NetscapeBookmarkHtmlParser.parse(FIREFOX_SAFARI_SAMPLE)
        assertNotNull(result)
        assertEquals(3, result?.bookmarks?.size)
        val bookmarks = result?.bookmarks.orEmpty()
        assertEquals("Mozilla > others", bookmarks[0].title)
        assertEquals("https://mozilla.org/?a=1&b=2", bookmarks[0].url)
        assertEquals(1_600_000_000_000L, bookmarks[0].createdAt)
        assertEquals("Safari", bookmarks[1].title)
        assertEquals("https://safari.example/path", bookmarks[1].url)
        assertEquals(1_500_000_000_000L, bookmarks[1].createdAt)
        assertEquals("Unquoted", bookmarks[2].title)
        assertEquals("https://unquoted.example/x", bookmarks[2].url)
        assertEquals(0L, bookmarks[2].createdAt)
    }

    /** Verifies tags without an href are skipped while their presence does not break the import. */
    @Test
    public fun `anchor without href is skipped`() {
        val document =
            """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <DL><p>
                <DT><A NAME="top">Top</A>
                <DT><A HREF="https://example.com/kept">Kept</A>
            </DL><p>
            """.trimIndent()
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertEquals(1, result?.bookmarks?.size)
        assertEquals("https://example.com/kept", result?.bookmarks?.first()?.url)
    }

    /** Verifies a quoted attribute may contain `>` without ending the tag early. */
    @Test
    public fun `greater than inside a quoted attribute does not end the tag`() {
        val document =
            """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <DL><p>
                <DT><A TITLE="a > b" HREF="https://example.com/safe">Safe</A>
            </DL><p>
            """.trimIndent()
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertEquals(1, result?.bookmarks?.size)
        assertEquals("https://example.com/safe", result?.bookmarks?.first()?.url)
        assertEquals("Safe", result?.bookmarks?.first()?.title)
    }

    /** Verifies plain text and malformed non-bookmark markup are not treated as HTML imports. */
    @Test
    public fun `non bookmark text is not recognised`() {
        assertNull(NetscapeBookmarkHtmlParser.parse("plain text"))
        assertNull(NetscapeBookmarkHtmlParser.parse("{\"bookmarks\": []}"))
        assertNull(NetscapeBookmarkHtmlParser.parse("<not-a-bookmark-file></not-a-bookmark-file>"))
    }

    /** Verifies the explicit size limit rejects oversized input without scanning it. */
    @Test
    public fun `oversized html is rejected with the too large flag`() {
        val document = "x".repeat(MAX_BOOKMARK_HTML_CHARS + 1)
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertTrue(result?.tooLarge == true)
        assertTrue(result?.bookmarks?.isEmpty() == true)
        assertFalse(result?.truncated == true)
    }

    /** Verifies the entry limit deterministically truncates the list. */
    @Test
    public fun `entry limit truncates after the configured maximum`() {
        val document =
            buildString {
                append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<DL><p>\n")
                repeat(MAX_IMPORTED_BOOKMARKS + 1) { index ->
                    append("<DT><A HREF=\"https://example.com/")
                    append(index)
                    append("\">Title ")
                    append(index)
                    append("</A>\n")
                }
                append("</DL><p>")
            }
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertEquals(MAX_IMPORTED_BOOKMARKS, result?.bookmarks?.size)
        assertTrue(result?.truncated == true)
        assertEquals("https://example.com/0", result?.bookmarks?.first()?.url)
        assertEquals("https://example.com/9999", result?.bookmarks?.last()?.url)
    }

    /** Verifies malformed markup cannot hang or escape the parser. */
    @Test
    public fun `malformed oversized tag is bounded safely`() {
        val longAttributes = "a".repeat(5_000)
        val document = "<!DOCTYPE NETSCAPE-Bookmark-file-1><A $longAttributes"
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertTrue(result?.bookmarks?.isEmpty() == true)
    }
}
