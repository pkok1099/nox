package com.onlasdan.nox.webview

import org.junit.Assert.assertEquals
import org.junit.Test

/** Table tests for the pure HTTPS-only main-frame, allowlist and subresource policy. */
public class HttpsOnlyPolicyTest {
    /** Disabled policy documents that it does not touch any URL. */
    @Test
    public fun `disabled policy passes every scheme through`() {
        val cfg = httpsOnlyTestSettings(httpsOnly = false)
        assertEquals(HttpsOnlyDecision.PassThrough, httpsOnlyEvaluate("http://example.com", cfg))
        assertEquals(HttpsOnlyDecision.PassThrough, httpsOnlyEvaluate("javascript:alert(1)", cfg))
    }

    /** HTTPS is allowed normally while userinfo and malformed URLs are rejected, never repaired. */
    @Test
    public fun `https is allowed but userinfo and malformed urls are blocked`() {
        val cfg = httpsOnlyTestSettings()
        assertEquals("https://example.com/a", httpsOnlyAllowUrl("https://example.com/a", cfg))
        httpsOnlyAssertBlocked("https://user:pass@example.com/", cfg, HttpsOnlyBlockReason.USERINFO)
        httpsOnlyAssertBlocked("http://user:pass@example.com/", cfg, HttpsOnlyBlockReason.USERINFO)
        httpsOnlyAssertBlocked("http://", cfg, HttpsOnlyBlockReason.MALFORMED)
        httpsOnlyAssertBlocked("http://exa mple.com/", cfg, HttpsOnlyBlockReason.MALFORMED)
        httpsOnlyAssertBlocked("http://example..com/", cfg, HttpsOnlyBlockReason.MALFORMED)
    }

    /** Only public default-port HTTP navigations are upgraded, preserving path, query and fragment. */
    @Test
    public fun `http upgrade table covers defaults ports fragments and local hosts`() {
        val cfg = httpsOnlyTestSettings()
        assertEquals("https://example.com/path?q=1#f", httpsOnlyAllowUrl("http://example.com/path?q=1#f", cfg))
        assertEquals("https://example.com/path", httpsOnlyAllowUrl("http://example.com:80/path", cfg))
        assertEquals("https://example.com/", httpsOnlyAllowUrl("http://EXAMPLE.COM./", cfg))
        assertEquals("https://xn--bcher-kva.example/x", httpsOnlyAllowUrl("http://bücher.example/x", cfg))
        listOf(
            "http://localhost/",
            "http://127.0.0.1/",
            "http://[::1]/",
            "http://intranet/",
            "http://printer.local/",
            "http://example.com:8080/",
            "http://example.com:443/",
        ).forEach { httpsOnlyAssertBlocked(it, cfg, HttpsOnlyBlockReason.HTTP_BLOCKED) }
    }

    /** Allowlist matching is exact host and effective HTTP port, never a wildcard or subdomain. */
    @Test
    public fun `allowlist is exact host and port without wildcard or subdomain matches`() {
        val cfg = httpsOnlyTestSettings(allowlist = listOf("intranet.example:80", "www.example.com:80", "[::1]:8080"))
        httpsOnlyAssertAllowlisted("http://intranet.example/", cfg, "intranet.example:80")
        httpsOnlyAssertAllowlisted("http://INTRANET.EXAMPLE./", cfg, "intranet.example:80")
        httpsOnlyAssertUpgraded("http://sub.intranet.example/", cfg)
        httpsOnlyAssertAllowlisted("http://www.example.com/", cfg, "www.example.com:80")
        httpsOnlyAssertBlocked("http://intranet.example:8080/", cfg, HttpsOnlyBlockReason.HTTP_BLOCKED)
        httpsOnlyAssertUpgraded("http://www.intranet.example/", cfg)
        val apex = httpsOnlyTestSettings(allowlist = listOf("example.com:80"))
        httpsOnlyAssertAllowlisted("http://example.com/", apex, "example.com:80")
        httpsOnlyAssertUpgraded("http://www.example.com/", apex)
    }

    /** IDN punycode and bracketed IPv6 are canonicalized for upgrade and allowlist matching. */
    @Test
    public fun `idn and ipv6 canonical forms match the allowlist`() {
        val cfg = httpsOnlyTestSettings(allowlist = listOf("xn--bcher-kva.example:80", "[::1]:8080"))
        httpsOnlyAssertAllowlisted("http://bücher.example/", cfg, "xn--bcher-kva.example:80")
        httpsOnlyAssertAllowlisted("http://[::1]:8080/x", cfg, "[::1]:8080")
        httpsOnlyAssertBlocked("http://[::1]/", cfg, HttpsOnlyBlockReason.HTTP_BLOCKED)
    }

    /** Expanded and compressed IPv6 forms match one canonical allowlist entry and no other host. */
    @Test
    public fun `ipv6 allowlist accepts equivalent compressed and expanded forms only`() {
        val cfg = httpsOnlyTestSettings(allowlist = listOf("[0:0:0:0:0:0:0:1]:8080"))
        httpsOnlyAssertAllowlisted("http://[::1]:8080/x", cfg, "[::1]:8080")
        httpsOnlyAssertAllowlisted("http://[0:0:0:0:0:0:0:1]:8080/x", cfg, "[::1]:8080")
        httpsOnlyAssertAllowlisted("http://[0000:0000:0000:0000:0000:0000:0000:0001]:8080/x", cfg, "[::1]:8080")
        httpsOnlyAssertBlocked("http://[::2]:8080/x", cfg, HttpsOnlyBlockReason.HTTP_BLOCKED)
        httpsOnlyAssertBlocked("http://[2001:db8::1]:8080/x", cfg, HttpsOnlyBlockReason.HTTP_BLOCKED)
    }

    /** Dangerous schemes stay blocked while about/file/intent keep their existing path. */
    @Test
    public fun `dangerous schemes are blocked and local schemes pass through`() {
        val cfg = httpsOnlyTestSettings()
        listOf("javascript:alert(1)", "data:text/html,x", "blob:https://a", "content://a", "vbscript:x").forEach {
            httpsOnlyAssertBlocked(it, cfg, HttpsOnlyBlockReason.DANGEROUS_SCHEME)
        }
        listOf("about:blank", "file:///tmp/page.html", "intent://example.com").forEach {
            assertEquals(HttpsOnlyDecision.PassThrough, httpsOnlyEvaluate(it, cfg))
        }
    }

    /** Mixed content and third-party HTTP stay blocked even on an allowlisted HTTP page. */
    @Test
    public fun `subresource matrix blocks mixed content and third party http`() {
        val allowlisted = httpsOnlyTestSettings(allowlist = listOf("site.example:80", "cdn.example:80"))
        httpsOnlyAssertBlocked(
            httpsOnlyEvaluateSubresource("http://cdn.example/x.js", "https://site.example/", allowlisted),
            HttpsOnlyBlockReason.HTTP_BLOCKED,
        )
        httpsOnlyAssertBlocked(
            httpsOnlyEvaluateSubresource("http://cdn.example/x.js", "http://site.example/p", allowlisted),
            HttpsOnlyBlockReason.HTTP_BLOCKED,
        )
        httpsOnlyAssertBlocked(
            httpsOnlyEvaluateSubresource("http://site.example/x.js", null, allowlisted),
            HttpsOnlyBlockReason.HTTP_BLOCKED,
        )
        assertEquals(
            HttpsOnlyDecision.PassThrough,
            httpsOnlyEvaluateSubresource("https://cdn.example/x.js", "http://site.example/", allowlisted),
        )
    }

    /** Same-origin HTTP is allowed only under an allowlisted or once-granted HTTP top level. */
    @Test
    public fun `subresource matrix allows same origin only on allowed pages`() {
        val allowlisted = httpsOnlyTestSettings(allowlist = listOf("site.example:80"))
        assertEquals(
            HttpsOnlyDecision.Allow(url = "http://site.example/x.js", transport = HttpsOnlyTransport.HTTP_ALLOWLISTED),
            httpsOnlyEvaluateSubresource("http://site.example/x.js", "http://site.example/p", allowlisted),
        )
        assertEquals(
            HttpsOnlyDecision.Allow(url = "http://site.example/x.js", transport = HttpsOnlyTransport.HTTP_ONCE),
            httpsOnlyEvaluateSubresource(
                "http://site.example/x.js",
                "http://site.example/p",
                httpsOnlyTestSettings(),
                onceOrigins = setOf("site.example:80"),
            ),
        )
        httpsOnlyAssertBlocked(
            httpsOnlyEvaluateSubresource(
                "http://site.example/x.js",
                "http://site.example/p",
                httpsOnlyTestSettings(),
            ),
            HttpsOnlyBlockReason.HTTP_BLOCKED,
        )
    }
}
