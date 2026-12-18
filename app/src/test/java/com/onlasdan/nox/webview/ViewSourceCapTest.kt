package com.onlasdan.nox.webview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the renderer-side view-source slice and the Kotlin fallback cap.
 * Only at most `MAX + 1` characters should cross from JavaScript, and the
 * Kotlin side must keep the boundary exact while appending the marker.
 */
public class ViewSourceCapTest {
    /** Verifies the JS script fetches outerHTML, contains the limit and slices before transfer. */
    @Test
    public fun `extract script contains limit and renderer-side slice`() {
        val script = buildViewSourceExtractScript()
        val probeLength = MAX_VIEW_SOURCE_CHARS + 1

        assertTrue(script.contains("outerHTML"))
        assertTrue(script.contains("s.length>$MAX_VIEW_SOURCE_CHARS"))
        assertTrue(script.contains("s.slice(0,$probeLength)"))
        assertTrue(script.contains(MAX_VIEW_SOURCE_CHARS.toString()))
    }

    /** Verifies a source of exactly the cap is returned unchanged without a marker. */
    @Test
    public fun `cap keeps source at the limit unchanged`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CHARS)

        val result = capViewSource(html)

        assertEquals(MAX_VIEW_SOURCE_CHARS, result.length)
        assertEquals(html, result)
        assertFalse(result.endsWith(VIEW_SOURCE_TRUNCATED_MARKER))
    }

    /** Verifies a source one character over the cap is cut and marked. */
    @Test
    public fun `cap truncates source one char over the limit`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CHARS + 1)

        val result = capViewSource(html)

        assertEquals(MAX_VIEW_SOURCE_CHARS + VIEW_SOURCE_TRUNCATED_MARKER.length, result.length)
        assertTrue(result.startsWith(html.take(MAX_VIEW_SOURCE_CHARS)))
        assertTrue(result.endsWith(VIEW_SOURCE_TRUNCATED_MARKER))
    }

    /** Verifies a much larger source is still bounded to the cap plus marker. */
    @Test
    public fun `cap bounds a much larger source`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CHARS * 2)

        val result = capViewSource(html)

        assertEquals(MAX_VIEW_SOURCE_CHARS + VIEW_SOURCE_TRUNCATED_MARKER.length, result.length)
    }
}
