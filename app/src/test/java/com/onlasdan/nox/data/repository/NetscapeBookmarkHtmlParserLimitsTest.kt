package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stray-`<` title padding that keeps the stress document under the 4 MiB import limit. */
private const val UNCLOSED_ANCHOR_FILLER_CHARS = 350

/** Tests bookmark HTML parser bounds, attribute recovery and strict HTML recognition. */
public class NetscapeBookmarkHtmlParserLimitsTest {
    /** Verifies long ignored ICON payloads do not hide their anchor or the following one. */
    @Test
    public fun `long ignored icon attributes keep anchors parseable`() {
        listOf(4_097, 16_384).forEach { iconLength ->
            val icon = "A".repeat(iconLength)
            val document =
                """
                <!DOCTYPE NETSCAPE-Bookmark-file-1>
                <DL><p>
                    <DT><A HREF="https://icon.example/$iconLength" ICON="data:image/png;base64,$icon">Icon</A>
                    <DT><A HREF="https://after-icon.example/">After</A>
                </DL><p>
                """.trimIndent()
            val result = NetscapeBookmarkHtmlParser.parse(document)
            assertEquals(
                listOf("https://icon.example/$iconLength", "https://after-icon.example/"),
                result?.bookmarks?.map { it.url },
            )
            assertFalse(result?.truncated == true)
        }
    }

    /** Verifies HREF values at the 8192 policy limit parse and longer ones are rejected. */
    @Test
    public fun `href at and beyond the url policy limit`() {
        val prefix = "https://example.com/"
        val validUrl = prefix + "a".repeat(MAX_IMPORTED_URL_CHARS - prefix.length)
        val tooLongUrl = validUrl + "a"
        val valid = NetscapeBookmarkHtmlParser.parse("<DL><DT><A HREF=\"$validUrl\">Valid</A></DL>")
        assertEquals(validUrl, valid?.bookmarks?.single()?.url)
        assertEquals(validUrl, sanitizeImportedBookmarkUrl(validUrl))

        val invalid = NetscapeBookmarkHtmlParser.parse("<DL><DT><A HREF=\"$tooLongUrl\">Long</A></DL>")
        assertEquals(tooLongUrl, invalid?.bookmarks?.single()?.url)
        assertNull(sanitizeImportedBookmarkUrl(tooLongUrl))
    }

    /** Verifies malformed and oversized opening tags are skipped without stopping later anchors. */
    @Test
    public fun `malformed and oversized anchor tags do not stop later anchors`() {
        val malformed =
            "<DL><DT>" +
                "<A HREF=\"https://broken.example/\" TITLE=\"unterminated\n" +
                "<A HREF=\"https://after-malformed.example/\">After malformed</A>"
        val malformedResult = NetscapeBookmarkHtmlParser.parse(malformed)
        assertEquals(
            listOf("https://after-malformed.example/"),
            malformedResult?.bookmarks?.map { it.url },
        )
        assertFalse(malformedResult?.truncated == true)

        val oversizedIcon = "A".repeat(MAX_TAG_CHARS)
        val oversized =
            "<DL><DT>" +
                "<A HREF=\"https://oversized.example/\" ICON=\"$oversizedIcon\">Oversized</A>" +
                "<A HREF=\"https://after-oversized.example/\">After oversized</A>"
        val oversizedResult = NetscapeBookmarkHtmlParser.parse(oversized)
        assertEquals(
            listOf("https://after-oversized.example/"),
            oversizedResult?.bookmarks?.map { it.url },
        )
        assertFalse(oversizedResult?.truncated == true)
    }

    /** Verifies a malformed opening counts but is skipped without truncating the scan. */
    @Test
    public fun `malformed anchor counts without truncating the scan`() {
        val document =
            "<A HREF=\"https://broken.example/\" TITLE=\"unterminated\n" +
                "<A HREF=\"https://after.example/\">After</A>"
        val scanned = scanBookmarkAnchors(document)
        assertEquals(2, scanned.anchorsSeen)
        assertTrue(scanned.hasHrefAnchor)
        assertFalse(scanned.truncated)
        assertEquals(listOf("https://after.example/"), scanned.bookmarks.map { it.url })
    }

    /** Verifies a near-limit document of unclosed anchors is scanned once per anchor. */
    @Test(timeout = 10_000)
    public fun `many unclosed anchors are scanned linearly`() {
        val document =
            buildString {
                append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<DL><p>\n")
                repeat(MAX_IMPORTED_BOOKMARKS) { index ->
                    append("<DT><A HREF=\"https://unclosed.example/")
                    append(index)
                    append("\">")
                    // Dense stray `<` markup makes any per-anchor close-tag scan to the document
                    // end quadratic, while one bounded forward scan still reads each char once.
                    append("<".repeat(UNCLOSED_ANCHOR_FILLER_CHARS))
                    append("\n")
                }
                append("</DL><p>")
            }
        val result = NetscapeBookmarkHtmlParser.parse(document)
        assertNotNull(result)
        val bookmarks = result?.bookmarks.orEmpty()
        assertEquals(MAX_IMPORTED_BOOKMARKS, bookmarks.size)
        assertEquals("https://unclosed.example/0", bookmarks.first().url)
        assertEquals("https://unclosed.example/${MAX_IMPORTED_BOOKMARKS - 1}", bookmarks.last().url)
        assertEquals(MAX_IMPORTED_BOOKMARKS, bookmarks.map { it.url }.toSet().size)
        assertFalse(result?.truncated == true)
    }

    /** Verifies a DL wrapper without doctype or HREF anchor is not recognized as bookmark HTML. */
    @Test
    public fun `dl without doctype or href anchor is rejected`() {
        assertNull(NetscapeBookmarkHtmlParser.parse("<DL><p><DT><H3>Folder</H3></DL><p>"))
        assertNull(NetscapeBookmarkHtmlParser.parse("<DL><p><DT><A NAME=\"top\">Top</A></DL><p>"))
    }
}
