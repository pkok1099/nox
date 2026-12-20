package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests the URL allow-list applied to every bookmark import path. */
public class BookmarkUrlPolicyTest {
    /** Verifies valid http and https URLs are trimmed and preserved. */
    @Test
    public fun `valid http and https urls are accepted and trimmed`() {
        assertEquals(
            "https://example.com/path?q=1#top",
            sanitizeImportedBookmarkUrl("  https://example.com/path?q=1#top  "),
        )
        assertEquals("http://example.com", sanitizeImportedBookmarkUrl("http://example.com"))
        assertEquals("HTTPS://Example.COM/Path", sanitizeImportedBookmarkUrl("HTTPS://Example.COM/Path"))
        assertEquals("https://example.com:8443/x", sanitizeImportedBookmarkUrl("https://example.com:8443/x"))
        assertEquals("http://[::1]:8080/x", sanitizeImportedBookmarkUrl("http://[::1]:8080/x"))
    }

    /** Verifies dangerous and unsupported schemes are rejected without being repaired. */
    @Test
    public fun `dangerous and unsupported schemes are rejected`() {
        val rejected =
            listOf(
                "javascript:alert(1)",
                "  javascript:alert(1)",
                "JavaScript:alert(1)",
                "java\nscript:alert(1)",
                "data:text/html;base64,PHNjcmlwdD4=",
                "vbscript:msgbox(1)",
                "file:///etc/passwd",
                "content://com.example/file",
                "chrome://settings",
                "ftp://example.com/file",
                "about:blank",
                "mailto:user@example.com",
                "//example.com/no-scheme",
                "http:example.com/no-slashes",
                "javascript:https://example.com",
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
    }

    /** Verifies URLs without a usable host are rejected. */
    @Test
    public fun `urls without a host are rejected`() {
        val rejected =
            listOf(
                "",
                "   ",
                "http://",
                "https://",
                "https:///path",
                "https://?query",
                "https://#fragment",
                "https://:8080",
                "http://user@/path",
                "http://[]/path",
                "http://[::1/path",
                "https://exa mple.com",
                "https://example.com/has space",
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
    }
}
