package com.onlasdan.nox.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests cosmetic filtering of [AdBlockerEngine]: selectors from the global,
 * root-domain and per-host custom rules are merged for a page domain.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineCosmeticTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

    private companion object {
        private const val EXPECTED_MERGED_SELECTOR_COUNT = 3
    }

    /**
     * Verifies the selectors for a subdomain combine the global rule, the
     * root-domain rule and the custom rule registered for its host.
     */
    @Test
    public fun `cosmetic selectors merge global, root domain, and custom rules`() {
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
        assertEquals(EXPECTED_MERGED_SELECTOR_COUNT, selectors.size)
    }
}
