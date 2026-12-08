package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdBlockerEngineTest {
    private lateinit var engine: AdBlockerEngine

    @Before
    fun setUp() {
        engine = AdBlockerEngine()
    }

    @Test
    fun `builtin rules block known ad domains on subresources but never main frame`() {
        engine.rebuild(
            enabled = true,
            includeBuiltin = true,
            customFilters = emptyList(),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )

        assertTrue(engine.totalActiveRules() > 0)
        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"),
                isMainFrame = false,
                pageDomain = "example.com",
            ),
        )
        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse("https://pagead2.googlesyndication.com/"),
                isMainFrame = true,
                pageDomain = "example.com",
            ),
        )
    }

    /** Rebuilds the engine with the custom filter set used by the rule tests. */
    private fun rebuildWithCustomFilters() {
        engine.rebuild(
            enabled = true,
            includeBuiltin = false,
            customFilters =
                listOf(
                    "! Comment line should be ignored",
                    "||ads.example.net^",
                    "@@||safe.ads.example.net^",
                    "||tracker.thirdparty.io^\$third-party",
                    "0.0.0.0 metrics.badhost.org",
                ),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )
    }

    /** Asserts the given URI is blocked for a subresource on the given page domain. */
    private fun assertBlocked(uri: String, pageDomain: String) {
        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse(uri),
                isMainFrame = false,
                pageDomain = pageDomain,
            ),
        )
    }

    /** Asserts the given URI is not blocked for a subresource on the given page domain. */
    private fun assertNotBlocked(uri: String, pageDomain: String) {
        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse(uri),
                isMainFrame = false,
                pageDomain = pageDomain,
            ),
        )
    }

    @Test
    fun `custom Adblock Plus rules block matching ad domains`() {
        rebuildWithCustomFilters()
        assertBlocked("https://sub.ads.example.net/banner.js", "news.id")
    }

    @Test
    fun `exception rules allow safelisted domains`() {
        rebuildWithCustomFilters()
        assertNotBlocked("https://safe.ads.example.net/widget.js", "news.id")
    }

    @Test
    fun `third-party rules apply only to third-party requests`() {
        rebuildWithCustomFilters()
        assertBlocked("https://tracker.thirdparty.io/pixel.gif", "news.id")
        assertNotBlocked("https://tracker.thirdparty.io/pixel.gif", "thirdparty.io")
    }

    @Test
    fun `hosts rules block listed bad hosts`() {
        rebuildWithCustomFilters()
        assertBlocked("https://metrics.badhost.org/collect", "news.id")
    }

    /** Rebuilds the engine with the site-override filter and the given master switch. */
    private fun rebuildWithSiteOverrideFilter(enabled: Boolean) {
        engine.rebuild(
            enabled = enabled,
            includeBuiltin = false,
            customFilters = listOf("||ads.sample.com^"),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )
    }

    @Test
    fun `site override disables blocking when the master switch is on`() {
        rebuildWithSiteOverrideFilter(enabled = true)

        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse("https://ads.sample.com/ad.js"),
                isMainFrame = false,
                pageDomain = "sample.org",
                siteOverrideBlocking = false,
            ),
        )
    }

    @Test
    fun `site override enables blocking when the master switch is off`() {
        rebuildWithSiteOverrideFilter(enabled = false)

        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse("https://ads.sample.com/ad.js"),
                isMainFrame = false,
                pageDomain = "sample.org",
                siteOverrideBlocking = true,
            ),
        )
    }

    @Test
    fun `cosmetic selectors merge global, root domain, and custom rules`() {
        engine.rebuild(
            enabled = true,
            includeBuiltin = false,
            customFilters =
                listOf(
                    "##.global-ad-slot",
                    "example.com##.site-banner",
                ),
            customCosmeticByDomain = mapOf("www.example.com" to listOf("#floating-promo")),
            subscriptionRulesTexts = emptyList(),
        )

        val selectors = engine.cosmeticSelectorsForDomain("m.example.com")
        assertTrue(selectors.contains(".global-ad-slot"))
        assertTrue(selectors.contains(".site-banner"))
        assertTrue(selectors.contains("#floating-promo"))
        assertEquals(3, selectors.size)
    }

    /** Rebuilds the engine with the redirect, removeparam and regex filter set. */
    private fun rebuildWithRedirectFilters() {
        engine.rebuild(
            enabled = true,
            includeBuiltin = false,
            customFilters =
                listOf(
                    "||analytics.example.com/ga.js\$script,redirect=noopjs",
                    "*\$removeparam=utm_source|fbclid",
                    "/https?:\\/\\/ads\\.[a-z0-9-]+\\.example\\.org\\/banner.*/",
                ),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )
    }

    @Test
    fun `redirect rules resolve the redirect target`() {
        rebuildWithRedirectFilters()

        val gaUri = Uri.parse("https://analytics.example.com/ga.js")
        assertTrue(engine.shouldBlockUri(gaUri, isMainFrame = false, pageDomain = "news.id"))
        assertEquals("noopjs", engine.resolveRedirectTarget(gaUri))
    }

    @Test
    fun `removeparam rules strip tracking parameters`() {
        rebuildWithRedirectFilters()

        val trackedUri = Uri.parse("https://example.com/article?id=42&utm_source=twitter&fbclid=abc")
        val cleaned = engine.stripTrackingParams(trackedUri)
        assertEquals("https://example.com/article?id=42", cleaned?.toString())
    }

    @Test
    fun `regex rules block matching URLs`() {
        rebuildWithRedirectFilters()

        assertTrue(
            engine.shouldBlockUri(
                Uri.parse("https://ads.promo-1.example.org/banner_top.png"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
    }
}
