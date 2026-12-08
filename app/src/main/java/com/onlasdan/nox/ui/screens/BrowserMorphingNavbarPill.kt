package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.components.MorphingNavbarPillOverlay

/**
 * Floating bottom chrome of [BrowserScreen]: the unified stackable morphing
 * navbar pill.
 */
@Composable
internal fun BrowserMorphingNavbarPill(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    isPillExpanded: Boolean,
) {
    MorphingNavbarPillOverlay(
        state = state,
        actions = actions,
        isPillExpanded = isPillExpanded,
    )
}
