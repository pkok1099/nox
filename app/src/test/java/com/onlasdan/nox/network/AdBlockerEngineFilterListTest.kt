package com.onlasdan.nox.network

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests filter-list line handling of [AdBlockerEngine]: comments, headers and
 * blank lines must not be counted or consume the per-list rule cap.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class AdBlockerEngineFilterListTest {
    private val engine: AdBlockerEngine by lazy { AdBlockerEngine() }

    /**
     * Verifies the rule count trims lines and ignores ABP headers, `!` comments
     * (including indented ones), `#` comments and blank lines.
     */
    @Test
    public fun `rule count ignores headers comments and blank lines`() {
        val body =
            listOf(
                "[Adblock Plus 2.0]",
                "! comment line",
                "  ! indented comment",
                "",
                "#",
                "||ads.example.com^",
                "||tracker.example.net^",
                "0.0.0.0 metrics.badhost.org",
            ).joinToString("\n")

        assertEquals(3, AdBlockerEngine.countFilterRules(body))
    }

    /**
     * Verifies `rebuild` applies the first 50,000 real rules of a subscription
     * even when the body starts with thousands of header and comment lines, and
     * that the count matches the capped number of rules.
     */
    @Test
    public fun `rebuild applies first 50000 rules after skipping comments`() {
        val body =
            buildString {
                appendLine("[Adblock Plus 2.0]")
                repeat(2_000) { appendLine("! comment $it") }
                appendLine("  ! indented comment")
                appendLine("#")
                repeat(50_001) { appendLine("||ad$it.example.com^") }
            }

        engine.rebuild(
            enabled = true,
            includeBuiltin = false,
            subscriptionRulesTexts = listOf(body),
        )

        assertEquals(50_000, AdBlockerEngine.countFilterRules(body))
        assertTrue(isBlocked("https://ad0.example.com/banner.js"))
        assertTrue(isBlocked("https://ad49999.example.com/banner.js"))
        assertFalse(isBlocked("https://ad50000.example.com/banner.js"))
    }

    /** Returns whether the engine blocks a subresource request to the given URL. */
    private fun isBlocked(url: String): Boolean =
        engine.shouldBlockUri(
            uri = Uri.parse(url),
            isMainFrame = false,
            pageDomain = "news.id",
        )
}
