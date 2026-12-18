package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests the redirect, removeparam and regex rule flavours of
 * [AdBlockerEngine]: redirect targets resolve, tracking parameters are
 * stripped, and regex rules block matching URLs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineRedirectTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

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

    /**
     * Verifies a redirect rule blocks the analytics script request and
     * resolves its replacement target.
     */
    @Test
    public fun `redirect rules resolve the redirect target`() {
        rebuildWithRedirectFilters()

        val gaUri = Uri.parse("https://analytics.example.com/ga.js")
        assertTrue(engine.shouldBlockUri(gaUri, isMainFrame = false, pageDomain = "news.id"))
        assertEquals("noopjs", engine.resolveRedirectTarget(gaUri))
    }

    /**
     * Verifies a removeparam rule strips tracking parameters from a URL
     * while keeping its other query parameters intact.
     */
    @Test
    public fun `removeparam rules strip tracking parameters`() {
        rebuildWithRedirectFilters()

        val trackedUri = Uri.parse("https://example.com/article?id=42&utm_source=twitter&fbclid=abc")
        val cleaned = engine.stripTrackingParams(trackedUri)
        assertEquals("https://example.com/article?id=42", cleaned?.toString())
    }

    /**
     * Verifies a regex rule blocks a URL whose ad path matches the
     * pattern, including a hyphenated subdomain.
     */
    @Test
    public fun `regex rules block matching URLs`() {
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
