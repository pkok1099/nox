package com.onlasdan.nox.ui.components

/**
 * Height, in the below sheet's own (unscaled) coordinate space, of the reveal strip that stays
 * visible above the card. The below sheet is scaled by [belowScale], so the screen reveal
 * [revealPx] has to be divided by that scale; it also shrinks with [fraction] while the stack
 * forms or unforms.
 */
internal fun stackedBelowVisibleHeightPx(
    revealPx: Float,
    fraction: Float,
    belowScale: Float,
): Float {
    val clampedFraction = fraction.coerceIn(STACK_NONE, STACK_FULL)
    return if (clampedFraction <= STACK_NONE || belowScale <= 0f) {
        0f
    } else {
        revealPx * clampedFraction / belowScale
    }
}

/**
 * Whether the stacked card paints its own opaque body on the given backdrop style. Only a Solid
 * backdrop needs it: Blur and Transparan keep the shared surface backdrop visible through the
 * card, and an opaque body would cover that backdrop (and the blur) inside the sub-sheet.
 */
internal fun stackedCardPaintsBody(backdropStyle: String): Boolean = backdropStyle == "Solid"
