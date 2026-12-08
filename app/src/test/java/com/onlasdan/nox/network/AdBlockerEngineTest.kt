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

    @Test
    fun `custom Adblock Plus, hosts, exception, and third-party rules are enforced`() {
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

        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse("https://sub.ads.example.net/banner.js"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse("https://safe.ads.example.net/widget.js"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse("https://tracker.thirdparty.io/pixel.gif"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse("https://tracker.thirdparty.io/pixel.gif"),
                isMainFrame = false,
                pageDomain = "thirdparty.io",
            ),
        )
        assertTrue(
            engine.shouldBlockUri(
                uri = Uri.parse("https://metrics.badhost.org/collect"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
    }

    @Test
    fun `site override toggles blocking regardless of master switch`() {
        engine.rebuild(
            enabled = true,
            includeBuiltin = false,
            customFilters = listOf("||ads.sample.com^"),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )

        assertFalse(
            engine.shouldBlockUri(
                uri = Uri.parse("https://ads.sample.com/ad.js"),
                isMainFrame = false,
                pageDomain = "sample.org",
                siteOverrideBlocking = false,
            ),
        )

        engine.rebuild(
            enabled = false,
            includeBuiltin = false,
            customFilters = listOf("||ads.sample.com^"),
            customCosmeticByDomain = emptyMap(),
            subscriptionRulesTexts = emptyList(),
        )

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

    @Test
    fun `redirect, removeparam, and regex rules work as expected`() {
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

        val gaUri = Uri.parse("https://analytics.example.com/ga.js")
        assertTrue(engine.shouldBlockUri(gaUri, isMainFrame = false, pageDomain = "news.id"))
        assertEquals("noopjs", engine.resolveRedirectTarget(gaUri))

        val trackedUri = Uri.parse("https://example.com/article?id=42&utm_source=twitter&fbclid=abc")
        val cleaned = engine.stripTrackingParams(trackedUri)
        assertEquals("https://example.com/article?id=42", cleaned?.toString())

        assertTrue(
            engine.shouldBlockUri(
                Uri.parse("https://ads.promo-1.example.org/banner_top.png"),
                isMainFrame = false,
                pageDomain = "news.id",
            ),
        )
    }
}
