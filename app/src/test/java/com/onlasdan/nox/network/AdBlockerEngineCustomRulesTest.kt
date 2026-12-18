package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests custom Adblock Plus, exception, third-party and hosts rules of
 * [AdBlockerEngine]: each rule flavour is rebuilt from the same custom
 * filter set and checked against matching and non-matching requests.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineCustomRulesTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

    private companion object {
        private const val PAGE_DOMAIN_NEWS = "news.id"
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

    /**
     * Verifies a custom Adblock Plus domain rule blocks a matching ad
     * subdomain request.
     */
    @Test
    public fun `custom Adblock Plus rules block matching ad domains`() {
        rebuildWithCustomFilters()
        assertBlocked("https://sub.ads.example.net/banner.js", PAGE_DOMAIN_NEWS)
    }

    /**
     * Verifies an exception rule lets a safelisted ad subdomain through
     * even though the broader domain rule would block it.
     */
    @Test
    public fun `exception rules allow safelisted domains`() {
        rebuildWithCustomFilters()
        assertNotBlocked("https://safe.ads.example.net/widget.js", PAGE_DOMAIN_NEWS)
    }

    /**
     * Verifies a third-party rule only blocks the tracker when the page
     * domain differs from the tracker domain, not on its own site.
     */
    @Test
    public fun `third-party rules apply only to third-party requests`() {
        rebuildWithCustomFilters()
        assertBlocked("https://tracker.thirdparty.io/pixel.gif", PAGE_DOMAIN_NEWS)
        assertNotBlocked("https://tracker.thirdparty.io/pixel.gif", "thirdparty.io")
    }

    /**
     * Verifies a hosts-file style entry blocks requests to the listed bad
     * host.
     */
    @Test
    public fun `hosts rules block listed bad hosts`() {
        rebuildWithCustomFilters()
        assertBlocked("https://metrics.badhost.org/collect", PAGE_DOMAIN_NEWS)
    }
}
