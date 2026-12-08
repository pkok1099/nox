package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Zero drag offset for rows that are not being dragged. */
internal val zeroOffsetProvider: () -> Float = { 0f }

/** One grid row of two tab cards. */
@Composable
internal fun drawerGridTabRow(
    state: DrawerSheetState,
    rowTabs: List<BrowserTab>,
    groupColorHex: Long?,
    activeTabId: Long?,
) {
    val ext = LocalExtendedFeatures.current
    GridTabPairRow(
        rowTabs = rowTabs,
        tabFavicons = ext.state.tabFavicons,
        tabThumbnails = ext.state.tabThumbnails,
        colors = LocalNoxColors.current,
        activeTabId = activeTabId,
        groupColorHex = groupColorHex,
        onSelectTab = { id ->
            state.callbacks.onSelectTab(id)
            state.callbacks.onCloseDrawer()
        },
        onLongPressTab = { t ->
            if (!t.isIncognito) {
                state.dialogs.tabActionTarget = t
            }
        },
        onCloseTab = state.callbacks.onCloseTab,
    )
}

/** One slim tab row item in the drawer list. */
@Composable
internal fun drawerSlimTabItem(
    state: DrawerSheetState,
    tab: BrowserTab,
    groupColorHex: Long?,
    activeTabId: Long?,
) {
    val dragState = state.dragState
    val isDragging = dragState.draggingTabId == tab.id
    val isDropTarget = dragState.dropTargetTabId == tab.id && dragState.draggingTabId != tab.id
    drawerSlimTabRow(
        state = state,
        tab = tab,
        groupColorHex = groupColorHex,
        activeTabId = activeTabId,
        isDragging = isDragging,
        isDropTarget = isDropTarget,
    )
}

/** Offset provider for a slim row: live offset while dragging, zero otherwise. */
private fun slimTabRowOffsetProvider(dragState: DrawerDragState, isDragging: Boolean): () -> Float =
    if (isDragging) {
        dragState.dragOffsetProvider
    } else {
        zeroOffsetProvider
    }

/** Slim tab row wired to the drawer drag state and callbacks. */
@Composable
private fun drawerSlimTabRow(
    state: DrawerSheetState,
    tab: BrowserTab,
    groupColorHex: Long?,
    activeTabId: Long?,
    isDragging: Boolean,
    isDropTarget: Boolean,
) {
    val dragState = state.dragState
    SlimTabRow(
        tab = tab,
        favicon = LocalExtendedFeatures.current.state.tabFavicons[tab.id],
        colors = LocalNoxColors.current,
        isActive = tab.id == activeTabId,
        groupColorHex = groupColorHex,
        isDragging = isDragging,
        dragOffsetYProvider = slimTabRowOffsetProvider(dragState, isDragging),
        reorderShiftY = dragState.computeShiftYFor(tab.id),
        isDropTargetForGroup = isDropTarget && dragState.dropAsGroup,
        isDropTargetForReorder = isDropTarget && !dragState.dropAsGroup,
        onBoundsChanged = { top, bottom -> dragState.onBoundsChanged(tab, top, bottom) },
        onDragStart = { dragState.onDragStart(tab) },
        onDragDelta = { dy -> dragState.onDragDelta(tab, dy) },
        onDragEnd = { moved -> dragState.onDragEnd(tab, moved) },
        onSelect = {
            state.callbacks.onSelectTab(tab.id)
            state.callbacks.onCloseDrawer()
        },
        onClose = { state.callbacks.onCloseTab(tab.id) },
    )
}
