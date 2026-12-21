package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Longest DNS label accepted by the host policy, plus one character. */
private const val OVERLONG_LABEL_CHARS = 64

/** Label length used to build an overlong total host. */
private const val OVERLONG_HOST_LABEL_CHARS = 50

/** Number of labels used to build an overlong total host. */
private const val OVERLONG_HOST_LABEL_COUNT = 5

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

    /** Verifies any authority userinfo is rejected without being stripped or repaired. */
    @Test
    public fun `userinfo in the authority is rejected`() {
        val rejected =
            listOf(
                "https://user:pass@example.com/path",
                "https://user@example.com/",
                "http://@example.com/",
                "https://user:pass@example.com:8080/x",
                "https://example.com@evil.example/",
                "https://user%40host@example.com/",
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
        val pathAt = "https://example.com/path@thing?q=a@b"
        assertEquals(pathAt, sanitizeImportedBookmarkUrl(pathAt))
    }

    /** Verifies empty, non-numeric, zero and out-of-range ports are rejected. */
    @Test
    public fun `malformed ports are rejected`() {
        val rejected =
            listOf(
                "https://example.com:/",
                "https://example.com:abc/",
                "https://example.com:99999/",
                "https://example.com:0/",
                "https://example.com:65536/",
                "https://example.com:123456/",
                "https://example.com:-1/",
                "https://example.com:+80/",
                "https://example.com:80:90/",
                "http://[::1]:/",
                "http://[::1]:abc/",
                "http://[::1]:0/",
                "http://[::1]:99999/",
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
    }

    /** Verifies valid ports and bracketed IPv6 hosts are preserved unchanged. */
    @Test
    public fun `valid ipv6 hosts and ports are preserved`() {
        val accepted =
            listOf(
                "https://example.com:8080/",
                "https://example.com:65535/",
                "http://example.com:80",
                "http://127.0.0.1:8080/x",
                "http://[::1]/",
                "http://[::1]:8080/x",
                "http://[2001:db8::1]/",
                "http://[2001:db8::1]:443/x",
                "http://[::ffff:192.0.2.1]/",
            )
        accepted.forEach { raw ->
            assertEquals(raw, sanitizeImportedBookmarkUrl(raw))
        }
    }

    /** Verifies valid IDN, punycode, trailing-dot and single-label hosts are preserved. */
    @Test
    public fun `valid idn and punycode hosts are preserved`() {
        val accepted =
            listOf(
                "https://contoh.id/",
                "https://bücher.example/",
                "https://xn--bcher-kva.example/",
                "https://例え.テスト/",
                "https://example.com./",
                "http://localhost/",
            )
        accepted.forEach { raw ->
            assertEquals(raw, sanitizeImportedBookmarkUrl(raw))
        }
    }

    /** Verifies invalid IDN labels, empty labels and malformed IPv6 hosts are rejected. */
    @Test
    public fun `invalid idn and host labels are rejected`() {
        val rejected =
            listOf(
                "https://-bad.example/",
                "https://bad-.example/",
                "https://exa_mple.com/",
                "https://example..com/",
                "https://.example.com/",
                "https://example.com../",
                "https://xn--/",
                "https://xn--a.example/",
                "http://[not-an-ipv6]/",
                "http://[1:2:3]/",
                "http://[::1]extra/",
                "http://[::1:8080/",
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
    }

    /** Verifies control characters, whitespace and overlong hosts remain rejected. */
    @Test
    public fun `unsafe characters and overlength hosts are rejected`() {
        val overlongLabel = "https://" + "a".repeat(OVERLONG_LABEL_CHARS) + ".example/"
        val overlongHost =
            "https://" +
                List(OVERLONG_HOST_LABEL_COUNT) { "a".repeat(OVERLONG_HOST_LABEL_CHARS) }
                    .joinToString(".") +
                "/"
        val rejected =
            listOf(
                "https://exam\u0000ple.com/",
                "https://exa\tmple.com/",
                overlongLabel,
                overlongHost,
            )
        rejected.forEach { raw ->
            assertNull("$raw must be rejected", sanitizeImportedBookmarkUrl(raw))
        }
        val maxLabel = "https://" + "a".repeat(OVERLONG_LABEL_CHARS - 1) + ".example/"
        assertEquals(maxLabel, sanitizeImportedBookmarkUrl(maxLabel))
    }
}
