package com.onlasdan.nox.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the clipboard cap used when copying view-source: strings at or below
 * the limit stay intact, larger strings are truncated, and the limit remains
 * safely under the ~400 KB clipboard budget.
 */
public class ReaderHandlerClipboardTest {
    private companion object {
        private const val MAX_SAFE_CLIPBOARD_CHARS = 400_000
    }

    /** Verifies a source of exactly the limit is kept unchanged. */
    @Test
    public fun `clipboard cap keeps source at the limit unchanged`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CLIPBOARD_CHARS)

        val result = capViewSourceForClipboard(html)

        assertEquals(MAX_VIEW_SOURCE_CLIPBOARD_CHARS, result.length)
        assertEquals(html, result)
    }

    /** Verifies a source one character over the limit is cut to the limit. */
    @Test
    public fun `clipboard cap truncates source one char over the limit`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CLIPBOARD_CHARS + 1)

        val result = capViewSourceForClipboard(html)

        assertEquals(MAX_VIEW_SOURCE_CLIPBOARD_CHARS, result.length)
        assertEquals(html.take(MAX_VIEW_SOURCE_CLIPBOARD_CHARS), result)
    }

    /** Verifies a source at the limit is not reported as truncated. */
    @Test
    public fun `source at clipboard limit is not reported as truncated`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CLIPBOARD_CHARS)

        assertFalse(isViewSourceTruncated(html))
    }

    /** Verifies a source over the limit is reported as truncated. */
    @Test
    public fun `source over clipboard limit is reported as truncated`() {
        val html = "A".repeat(MAX_VIEW_SOURCE_CLIPBOARD_CHARS + 1)

        assertTrue(isViewSourceTruncated(html))
    }

    /** Verifies the clipboard limit stays within the documented safe budget. */
    @Test
    public fun `clipboard limit stays under the safe char budget`() {
        assertTrue(MAX_VIEW_SOURCE_CLIPBOARD_CHARS <= MAX_SAFE_CLIPBOARD_CHARS)
    }
}
