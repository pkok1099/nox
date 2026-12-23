package com.onlasdan.nox.webview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the enforcement helpers outside the main policy table. */
public class HttpsOnlyEnforcementTest {
    /** HTTPS-only never allows a TLS bypass, even when the global SSL switch is on. */
    @Test
    public fun `tls bypass is only allowed when https only is off`() {
        assertTrue(HttpsOnlyEnforcement.allowTlsBypass(httpsOnlyTestSettings(httpsOnly = false, ignoreSsl = true)))
        assertFalse(HttpsOnlyEnforcement.allowTlsBypass(httpsOnlyTestSettings(httpsOnly = true, ignoreSsl = true)))
        assertFalse(HttpsOnlyEnforcement.allowTlsBypass(httpsOnlyTestSettings(httpsOnly = false, ignoreSsl = false)))
    }

    /** Redirect guards bound hops and reject revisited or blank targets. */
    @Test
    public fun `redirect guard bounds hops and rejects loops`() {
        val loop = HttpsOnlyRedirectGuard()
        assertTrue(loop.accept("a"))
        assertFalse(loop.accept("a"))
        val hops = HttpsOnlyRedirectGuard()
        (1..MAX_HOPS).forEach { index -> assertTrue(hops.accept("target-$index")) }
        assertFalse(hops.accept("one-too-many"))
        val invalid = HttpsOnlyRedirectGuard()
        assertFalse(invalid.accept(""))
    }

    /** Redirect keys keep the query and normalize the canonical origin and path. */
    @Test
    public fun `redirect key keeps query and normalizes host`() {
        val first = HttpsOnlyOrigins.redirectKey("https://example.com/path?x=1")
        val second = HttpsOnlyOrigins.redirectKey("https://example.com/path?x=2")
        val normalized = HttpsOnlyOrigins.redirectKey("https://EXAMPLE.com.:443/path?x=1")
        assertNotEquals(first, second)
        assertEquals(first, normalized)
        assertNotEquals(
            HttpsOnlyOrigins.redirectKey("https://example.com/path?x=1#a"),
            HttpsOnlyOrigins.redirectKey("https://example.com/path?x=1#b"),
        )
    }

    /** Redirect keys canonicalize expanded and compressed IPv6 spellings to one loop key. */
    @Test
    public fun `redirect key canonicalizes ipv6 forms`() {
        val expanded = HttpsOnlyOrigins.redirectKey("http://[0:0:0:0:0:0:0:1]:8080/a?x=1#f")
        val compressed = HttpsOnlyOrigins.redirectKey("http://[::1]:8080/a?x=1#f")
        assertNotEquals(
            compressed,
            HttpsOnlyOrigins.redirectKey("http://[::2]:8080/a?x=1#f"),
        )
        assertEquals(compressed, expanded)
    }

    /** A same-path redirect with a different query is allowed while a repeated target is a loop. */
    @Test
    public fun `redirect guard distinguishes query changes from a real loop`() {
        val guard = HttpsOnlyRedirectGuard()
        val first = "https://example.com/path?x=1"
        val second = "https://example.com/path?x=2"
        assertTrue(guard.accept(first))
        assertTrue(guard.accept(second))
        assertFalse(guard.accept(first))
    }

    /** Service-worker requests block upgrade decisions and plaintext hosts not on the allowlist. */
    @Test
    public fun `service worker requests fail closed`() {
        val settings = httpsOnlyTestSettings(allowlist = listOf("intranet.example:80"))
        assertTrue(HttpsOnlyEnforcement.shouldBlockServiceWorkerRequest("http://example.com/", settings))
        assertFalse(HttpsOnlyEnforcement.shouldBlockServiceWorkerRequest("http://intranet.example/", settings))
        assertFalse(HttpsOnlyEnforcement.shouldBlockServiceWorkerRequest("https://example.com/", settings))
    }

    private companion object {
        const val MAX_HOPS = 16
    }
}
