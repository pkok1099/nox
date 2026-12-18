package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests the per-site blocking override of [AdBlockerEngine]: a site override
 * can flip the effective blocking decision away from what the master switch
 * alone would produce.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineSiteOverrideTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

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

    /**
     * Verifies a site override that disables blocking wins over a master
     * switch that is on, so the ad request is allowed on that site.
     */
    @Test
    public fun `site override disables blocking when the master switch is on`() {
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

    /**
     * Verifies a site override that enables blocking wins over a master
     * switch that is off, so the ad request is blocked on that site.
     */
    @Test
    public fun `site override enables blocking when the master switch is off`() {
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
}
