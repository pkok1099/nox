package com.onlasdan.nox.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private const val MENU_HISTORY = "History"
private const val MENU_SETTINGS = "Settings"

/**
 * Tests that active menu labels are sanitized against the known customize menu
 * items and keep a deterministic order.
 */
public class MenuSanitizationTest {
    /**
     * Verifies unknown labels, the removed AI item, and duplicates are dropped.
     */
    @Test
    public fun `sanitize drops unavailable items including AI and duplicates`() {
        val active = listOf(MENU_HISTORY, "AI", "Unknown item", MENU_HISTORY, MENU_SETTINGS)

        assertEquals(listOf(MENU_HISTORY, MENU_SETTINGS), sanitizeActiveMenuItems(active))
    }

    /**
     * Verifies valid labels keep their relative order.
     */
    @Test
    public fun `sanitize preserves the order of valid items`() {
        val active = listOf("Downloads", MENU_HISTORY, MENU_SETTINGS)

        assertEquals(active, sanitizeActiveMenuItems(active))
    }

    /**
     * Verifies an empty sanitized result falls back to the default menu.
     */
    @Test
    public fun `sanitize falls back to default items when nothing is valid`() {
        assertEquals(
            DEFAULT_MVP_MENU_ITEMS,
            sanitizeActiveMenuItems(listOf("AI", "Unknown item")),
        )
    }

    /**
     * Verifies a valid list without AI is returned unchanged and is not mutated.
     */
    @Test
    public fun `sanitize leaves a valid list without AI unchanged`() {
        val active = listOf("Night mode", "Downloads")
        val snapshot = active.toList()

        val sanitized = sanitizeActiveMenuItems(active)

        assertEquals(snapshot, active)
        assertEquals(snapshot, sanitized)
    }

    /**
     * Verifies the AI item is no longer part of the customize menu catalog.
     */
    @Test
    public fun `customize menu catalog no longer contains AI`() {
        assertFalse(NoxDefaults.allCustomizeMenuItems.contains("AI"))
    }
}
