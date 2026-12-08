package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Zero drag offset for rows that are not being dragged. */
private val zeroOffsetProvider: () -> Float = { 0f }

/** One grid row of two tab cards. */
@Composable
internal fun DrawerGridTabRow(
    args: DrawerTabListArgs,
    rowTabs: List<BrowserTab>,
    groupColorHex: Long?,
) {
    val ext = LocalExtendedFeatures.current
    GridTabPairRow(
        GridTabPairRowArgs(
            rowTabs = rowTabs,
            tabFavicons = ext.state.tabFavicons,
            tabThumbnails = ext.state.tabThumbnails,
            colors = LocalNoxColors.current,
            activeTabId = args.activeTabId,
            groupColorHex = groupColorHex,
            onSelectTab = { id ->
                args.state.callbacks.onSelectTab(id)
                args.state.callbacks.onCloseDrawer()
            },
            onLongPressTab = { t ->
                if (!t.isIncognito) {
                    args.state.dialogs.tabActionTarget = t
                }
            },
            onCloseTab = args.state.callbacks.onCloseTab,
        ),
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
internal fun DrawerSlimTabRow(
    args: DrawerTabListArgs,
    tab: BrowserTab,
    groupColorHex: Long?,
) {
    SlimTabRow(
        buildSlimTabRowArgs(args, tab, groupColorHex),
        colors = LocalNoxColors.current,
    )
}

/** Slim tab row arguments wired to the drawer drag state and callbacks. */
@Composable
private fun buildSlimTabRowArgs(
    args: DrawerTabListArgs,
    tab: BrowserTab,
    groupColorHex: Long?,
): SlimTabRowArgs {
    val dragState = args.state.dragState
    val isDragging = dragState.draggingTabId == tab.id
    val isDropTarget = dragState.dropTargetTabId == tab.id && dragState.draggingTabId != tab.id
    return SlimTabRowArgs(
        tab = tab,
        favicon = LocalExtendedFeatures.current.state.tabFavicons[tab.id],
        isActive = tab.id == args.activeTabId,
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
        onSelect = { selectTabAndCloseDrawer(args, tab.id) },
        onClose = { args.state.callbacks.onCloseTab(tab.id) },
    )
}

/** Selects [tabId] and closes the drawer. */
private fun selectTabAndCloseDrawer(args: DrawerTabListArgs, tabId: Long) {
    args.state.callbacks.onSelectTab(tabId)
    args.state.callbacks.onCloseDrawer()
}
