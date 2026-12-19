@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Creates the latest-values holder of the menu panel state. */
@Composable
private fun rememberMenuPanelLatest(
    settings: NoxSettings,
    onReorderMenuItems: (List<String>) -> Unit,
    onMenuItemClick: (String) -> Unit,
): MenuPanelLatest =
    MenuPanelLatest(
        activeMenuItems = rememberUpdatedState(settings.activeMenuItems),
        onReorderMenuItems = rememberUpdatedState(onReorderMenuItems),
        onMenuItemClick = rememberUpdatedState(onMenuItemClick),
    )

/** Creates and remembers the menu panel state. */
@Composable
internal fun rememberMenuPanelState(
    settings: NoxSettings,
    onReorderMenuItems: (List<String>) -> Unit,
    onMenuItemClick: (String) -> Unit,
): MenuPanelState {
    val dependencies = rememberMenuPanelDependencies()
    val latest = rememberMenuPanelLatest(settings, onReorderMenuItems, onMenuItemClick)
    val menuLabels = menuDisplayLabels()
    return remember {
        MenuPanelState(
            dependencies = dependencies,
            latest = latest,
            initialItems = settings.activeMenuItems,
            menuLabels = menuLabels,
        )
    }
}

/** Syncs the menu panel order with settings and resets drag state while searching. */
@Composable
internal fun MenuPanelSyncEffect(state: MenuPanelState, settings: NoxSettings) {
    SideEffect {
        if (state.draggedItemKey == null && state.orderedItems != settings.activeMenuItems) {
            state.orderedItems = settings.activeMenuItems
        }
    }
    LaunchedEffect(state.searchQuery) {
        if (state.searchQuery.isNotBlank()) {
            state.draggedItemKey = null
            state.autoScrollVelocity = 0f
            state.dependencies.gridState.scrollToItem(0)
        }
    }
}

/** Auto-scrolls the menu grid while an item is dragged near an edge. */
@Composable
internal fun MenuAutoScrollEffect(state: MenuPanelState) {
    LaunchedEffect(state.draggedItemKey) {
        val activeKey = state.draggedItemKey
        if (activeKey == null) {
            state.autoScrollVelocity = 0f
        } else {
            autoScrollLoop(state, activeKey)
        }
    }
}

/** Scrolls the grid while a drag is active, re-checking the swap target after each scroll. */
private suspend fun CoroutineScope.autoScrollLoop(state: MenuPanelState, activeKey: String) {
    while (isActive) {
        autoScrollStep(state, activeKey)
        delay(FRAME_DELAY_MS)
    }
}

/** Scrolls the grid once for an active drag, re-checking the swap target after the scroll. */
private suspend fun autoScrollStep(state: MenuPanelState, activeKey: String) {
    if (state.autoScrollVelocity == 0f) {
        return
    }
    val scrolled = state.dependencies.gridState.scrollBy(state.autoScrollVelocity)
    if (scrolled != 0f) {
        state.trySwapAtPosition(
            MenuSwapPosition(
                state.fingerPosition,
                activeKey,
                state.fingerOffsetInItem,
                state.draggedItemSize,
            ),
        )
    }
}
