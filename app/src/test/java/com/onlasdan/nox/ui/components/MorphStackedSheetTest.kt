package com.onlasdan.nox.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the pure parts of the stacked sub-sheet: how much of the below sheet stays visible above
 * the card and which backdrop styles let the card paint its own opaque body.
 */
class MorphStackedSheetTest {
    /**
     * A Solid backdrop needs the card body; Blur and Transparan keep the shared surface backdrop
     * visible through the card.
     */
    @Test
    fun `only the solid backdrop paints the stacked card body`() {
        assertTrue(stackedCardPaintsBody("Solid"))
        assertFalse(stackedCardPaintsBody("Blur"))
        assertFalse(stackedCardPaintsBody("Transparan"))
    }

    /**
     * The below sheet is scaled down behind the card, so its reveal strip has to be divided by
     * that scale to cover the full reveal in screen pixels.
     */
    @Test
    fun `below reveal is divided by the scale of the below sheet`() {
        assertEquals(16.0 / 0.94, stackedBelowVisibleHeightPx(16f, 1f, 0.94f).toDouble(), 0.0001)
    }

    /**
     * The reveal strip follows the stack fraction, so it grows and shrinks with the card during a
     * push or a pop instead of snapping.
     */
    @Test
    fun `below reveal shrinks with the stack fraction`() {
        assertEquals(8.0 / 0.97, stackedBelowVisibleHeightPx(16f, 0.5f, 0.97f).toDouble(), 0.0001)
    }

    /**
     * A closed stack (or a degenerate scale) draws no below sheet at all.
     */
    @Test
    fun `below reveal is empty for a closed stack`() {
        assertEquals(0.0, stackedBelowVisibleHeightPx(16f, 0f, 1f).toDouble(), 0.0)
        assertEquals(0.0, stackedBelowVisibleHeightPx(16f, -0.2f, 1f).toDouble(), 0.0)
        assertEquals(0.0, stackedBelowVisibleHeightPx(16f, 1f, 0f).toDouble(), 0.0)
    }
}
