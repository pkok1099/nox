package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixture with special characters and timestamps for the export round-trip test. */
private fun roundTripBookmarks(): List<BookmarkEntity> =
    listOf(
        BookmarkEntity(
            id = 1,
            title = "Tom & Jerry <script>\"quoted\" 'single'</script>",
            url = "https://example.com/a?x=1&y=2",
            domain = "example.com",
            createdAt = 1_700_000_000_000L,
        ),
        BookmarkEntity(
            id = 2,
            title = "Line one\nline two",
            url = "https://example.org/",
            domain = "example.org",
            createdAt = 0L,
        ),
    )

/** Tests Netscape bookmark HTML escaping and round-trip import. */
public class NetscapeBookmarkHtmlWriterTest {
    /** Verifies exported HTML is standalone, escaped and importable again. */
    @Test
    public fun `exported html is standalone and round trips through the parser`() {
        val bookmarks = roundTripBookmarks()
        val html = buildNetscapeBookmarkHtml(bookmarks)
        assertTrue(html.startsWith("<!DOCTYPE NETSCAPE-Bookmark-file-1>"))
        assertTrue(html.contains("<DL><p>"))
        assertTrue(html.contains("ADD_DATE=\"1700000000\""))
        assertTrue(html.contains("ADD_DATE=\"0\""))
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("&lt;script&gt;"))
        assertTrue(html.contains("&amp;"))
        assertTrue(html.contains("&#10;"))

        val parsed = NetscapeBookmarkHtmlParser.parse(html)
        assertEquals(2, parsed?.bookmarks?.size)
        val first = parsed?.bookmarks?.first()
        assertEquals(bookmarks[0].title, first?.title)
        assertEquals(bookmarks[0].url, first?.url)
        assertEquals(1_700_000_000_000L, first?.createdAt)
        val second = parsed?.bookmarks?.last()
        assertEquals(bookmarks[1].title, second?.title)
        assertEquals(0L, second?.createdAt)
    }

    /** Verifies a blank title falls back to the URL instead of producing an empty anchor. */
    @Test
    public fun `blank title falls back to the url`() {
        val bookmark =
            BookmarkEntity(
                id = 1,
                title = "  ",
                url = "https://example.com/no-title",
                domain = "example.com",
                createdAt = 1_000L,
            )
        val html = buildNetscapeBookmarkHtml(listOf(bookmark))
        assertTrue(html.contains(">https://example.com/no-title</A>"))
        val parsed = NetscapeBookmarkHtmlParser.parse(html)
        assertEquals("https://example.com/no-title", parsed?.bookmarks?.first()?.title)
        assertEquals(1_000L, parsed?.bookmarks?.first()?.createdAt)
    }

    /** Verifies the single escape helper covers every attribute and text metacharacter. */
    @Test
    public fun `escape helper covers html metacharacters and newlines`() {
        assertEquals(
            "&amp;&lt;&gt;&quot;&#39;&#10;&#13;&#9;",
            escapeNetscapeBookmarkHtml("&<>\"'\n\r\t"),
        )
    }
}
