package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the explicit input and canonical matching rules of the HTTP allowlist. */
public class HttpsOnlyAllowlistTest {
    /** Valid host, host:port, URL and IDN inputs canonicalize to exact entries. */
    @Test
    public fun `parse accepts exact hosts ports urls ipv6 and idn`() {
        assertEquals("example.com:80", HttpsOnlyAllowlist.parseInput("Example.COM"))
        assertEquals("example.com:80", HttpsOnlyAllowlist.parseInput("example.com."))
        assertEquals("example.com:8080", HttpsOnlyAllowlist.parseInput("http://example.com:8080/"))
        assertEquals("[::1]:8080", HttpsOnlyAllowlist.parseInput("[::1]:8080"))
        assertEquals("[::1]:8080", HttpsOnlyAllowlist.parseInput("[0:0:0:0:0:0:0:1]:8080"))
        assertEquals(
            "[2001:db8::1]:8080",
            HttpsOnlyAllowlist.parseInput("[2001:0DB8:0000:0000:0000:0000:0000:0001]:8080"),
        )
        assertEquals("xn--bcher-kva.example:80", HttpsOnlyAllowlist.parseInput("bücher.example"))
    }

    /** Wildcards, paths, queries, userinfo, https schemes and bad ports are rejected. */
    @Test
    public fun `parse rejects wildcard paths queries userinfo https and bad ports`() {
        listOf(
            "",
            "https://example.com",
            "http://example.com/path",
            "example.com?x=1",
            "example.com#fragment",
            "user@example.com",
            "*.example.com",
            "example.com:0",
            "example.com:65536",
            "example.com:80:80",
            "//example.com",
            "example..com",
        ).forEach { input -> assertNull("expected rejection for $input", HttpsOnlyAllowlist.parseInput(input)) }
    }

    /** Stored entries are deduplicated, canonicalized and filtered, never auto-widened. */
    @Test
    public fun `canonical entries dedupe and skip invalid stored values`() {
        val settings =
            NoxSettings(
                privacy =
                    PrivacySettings(
                        httpAllowlist =
                            listOf(
                                "Example.COM",
                                "example.com:80",
                                "https://evil.example",
                                "*.evil.example",
                                "[::1]:8080",
                            ),
                    ),
            )

        assertEquals(listOf("example.com:80", "[::1]:8080"), HttpsOnlyAllowlist.canonicalEntries(settings))
    }

    /** Contains matches the exact canonical origin and nothing broader. */
    @Test
    public fun `contains requires the exact host and port`() {
        val settings =
            NoxSettings(
                privacy = PrivacySettings(httpAllowlist = listOf("example.com:80")),
            )

        assertTrue(HttpsOnlyAllowlist.contains("http://example.com/path?q=1", settings))
        assertTrue(HttpsOnlyAllowlist.contains("http://EXAMPLE.COM./", settings))
        assertFalse(HttpsOnlyAllowlist.contains("http://example.com:8080/", settings))
        assertFalse(HttpsOnlyAllowlist.contains("http://www.example.com/", settings))
        assertFalse(HttpsOnlyAllowlist.contains("https://example.com/", settings))
    }

    /** Expanded and compressed spellings of one IPv6 address are the same allowlist origin. */
    @Test
    public fun `ipv6 expanded and compressed forms are equivalent`() {
        val expanded = NoxSettings(privacy = PrivacySettings(httpAllowlist = listOf("[0:0:0:0:0:0:0:1]:8080")))
        val compressed = NoxSettings(privacy = PrivacySettings(httpAllowlist = listOf("[::1]:8080")))

        assertTrue(HttpsOnlyAllowlist.contains("http://[::1]:8080/x", expanded))
        assertTrue(HttpsOnlyAllowlist.contains("http://[0:0:0:0:0:0:0:1]:8080/x", compressed))
        assertTrue(HttpsOnlyAllowlist.contains("http://[0:0:0:0:0:0:0:1]:8080/x", expanded))
        assertEquals(listOf("[::1]:8080"), HttpsOnlyAllowlist.canonicalEntries(expanded))
    }

    /** Different IPv6 addresses or ports remain different origins. */
    @Test
    public fun `ipv6 non equivalent addresses and ports stay distinct`() {
        val settings = NoxSettings(privacy = PrivacySettings(httpAllowlist = listOf("[::1]:8080")))

        assertFalse(HttpsOnlyAllowlist.contains("http://[::2]:8080/", settings))
        assertFalse(HttpsOnlyAllowlist.contains("http://[2001:db8::1]:8080/", settings))
        assertFalse(HttpsOnlyAllowlist.contains("http://[::1]:8081/", settings))
        assertFalse(HttpsOnlyAllowlist.contains("http://[0:0:0:0:0:0:0:2]:8080/", settings))
    }
}
