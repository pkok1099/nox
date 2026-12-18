package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests the built-in AdBlockerEngine rules: known ad domains are blocked on
 * subresources, while the same domains are never blocked as a main-frame
 * navigation so the user can still open them directly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

    /**
     * Verifies a known ad domain script is blocked as a subresource, while
     * navigating to that same domain as the main frame is allowed.
     */
    @Test
    public fun `builtin rules block known ad domains on subresources but never main frame`() {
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
}
