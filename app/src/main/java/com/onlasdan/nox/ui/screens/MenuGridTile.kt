@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex

/** Checks whether a menu label is active in the current grid status. */
private fun toggleStatusActive(status: MenuGridStatus, label: String): Boolean =
    mapOf(
        TOGGLE_LABEL_NIGHT_MODE to status.settings.nightMode,
        TOGGLE_LABEL_DESKTOP_SITE to status.isDesktopActive,
        TOGGLE_LABEL_INCOGNITO_MODE to status.isIncognitoNext,
        TOGGLE_LABEL_SHOW_IMAGES to status.settings.showImages,
        TOGGLE_LABEL_AD_BLOCKING to status.settings.adBlockingEnabled,
        TOGGLE_LABEL_GAME_MODE to status.isGameModeActive,
        TOGGLE_LABEL_READ_ALOUD to status.isReadAloudActive,
    )[label] ?: false

/** Input describing one menu grid tile. */
internal data class MenuTileInput(
    val state: MenuPanelState,
    val status: MenuGridStatus,
    val label: String,
    val motion: MenuTileMotion,
)

/** Returns whether a menu tile key or its localized label matches the active search query. */
private fun menuTileMatchesSearch(state: MenuPanelState, label: String): Boolean {
    if (!state.isFiltering) {
        return false
    }
    val query = state.searchQuery.trim()
    val displayLabel = state.menuLabels[label] ?: label
    return label.contains(query, ignoreCase = true) || displayLabel.contains(query, ignoreCase = true)
}

/** Builds the visual state of a menu grid tile. */
@Composable
private fun menuTileState(input: MenuTileInput): MenuTileState {
    val state = input.state
    val status = input.status
    val label = input.label
    val motion = input.motion
    val isStatusActive = toggleStatusActive(status, label)
    val isSearchMatch = menuTileMatchesSearch(state, label)
    val isDragging = label == state.draggedItemKey
    return MenuTileState(
        isToggleItem = isToggleMenuItem(label),
        isStatusActive = isStatusActive,
        isSearchMatch = isSearchMatch,
        isDragging = isDragging,
        animation =
            MenuTileAnimation(
                tileAlphaState = menuTileAlpha(state.isFiltering && !isSearchMatch, motion.fastEffects),
                dragScaleState = menuTileScale(isDragging, motion.fastTileSpatial),
            ),
    )
}

/** Animates the search-dim alpha of a menu tile. */
@Composable
private fun menuTileAlpha(isDimmed: Boolean, spec: AnimationSpec<Float>): State<Float> =
    animateFloatAsState(
        targetValue = DIMMED_ALPHA.takeIf { isDimmed } ?: 1f,
        animationSpec = spec,
        label = "menu_tile_search_alpha",
    )

/** Animates the drag scale of a menu tile. */
@Composable
private fun menuTileScale(isDragging: Boolean, spec: AnimationSpec<Float>): State<Float> =
    animateFloatAsState(
        targetValue = DRAG_SCALE.takeIf { isDragging } ?: 1f,
        animationSpec = spec,
        label = "menu_tile_drag_scale",
    )

/** Renders one menu grid tile. */
@Composable
internal fun LazyGridItemScope.MenuGridTileItem(input: MenuTileInput) {
    val tileState = menuTileState(input)
    MenuGridTile(input.label, tileState, input.state)
}

/** Renders a menu grid tile with drag offset, scale and dim animations. */
@Composable
private fun LazyGridItemScope.MenuGridTile(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .zIndex(1f.takeIf { tileState.isDragging } ?: 0f)
                .then(Modifier.animateItem().takeIf { !tileState.isDragging } ?: Modifier)
                .graphicsLayer {
                    if (tileState.isDragging) {
                        applyTileDragOffset(state, label)
                    }
                    scaleX = tileState.animation.dragScaleState.value
                    scaleY = tileState.animation.dragScaleState.value
                    alpha = tileState.animation.tileAlphaState.value
                },
    ) {
        if (tileState.isToggleItem) {
            MenuToggleTileContent(label, tileState, state)
        } else {
            MenuPlainTileContent(label, tileState, state)
        }
    }
}
