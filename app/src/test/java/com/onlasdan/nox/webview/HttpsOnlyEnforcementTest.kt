package com.onlasdan.nox.webview

import org.junit.Assert.assertFalse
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
