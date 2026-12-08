package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures

/** Callbacks the drawer sheet forwards to its tab list, history view, and dialogs. */
internal data class DrawerSheetCallbacks(
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
    val onToggleIncognitoMode: () -> Unit,
    val onOpenHistoryUrl: (String, String) -> Unit,
    val onDeleteHistoryItem: (Long) -> Unit,
    val onClearAllHistory: () -> Unit,
    val onCloseDrawer: () -> Unit,
)

/** Remembered dialog targets for the drawer sheet. */
internal class DrawerDialogState {
    /** Tab whose long-press menu is open, if any. */
    var tabActionTarget: BrowserTab? by mutableStateOf(null)

    /** Tab being moved to a group, if any. */
    var moveTargetTab: BrowserTab? by mutableStateOf(null)

    /** Tab a new group is created for, if any. */
    var newGroupTargetTabId: Long? by mutableStateOf(null)

    /** Whether the create-group dialog is open. */
    var showNewGroupDialog: Boolean by mutableStateOf(false)

    /** Group being edited, if any. */
    var editingGroup: TabGroup? by mutableStateOf(null)
}

/** Creates and wires the drag state for the drawer sheet. */
@Composable
private fun rememberDrawerDragState(
    lists: DrawerTabLists,
    dialogs: DrawerDialogState,
    isIncognitoMode: Boolean,
): DrawerDragState {
    val density = LocalDensity.current
    val actions = LocalExtendedFeatures.current.actions
    val dragState = remember(density) { DrawerDragState(with(density) { 8.dp.toPx() }) }
    dragState.isIncognitoMode = isIncognitoMode
    dragState.onTabLongPress = { dialogs.tabActionTarget = it }
    dragState.onDropTabOnTab = actions.onDropTabOnTab
    dragState.onReorderTabInList = actions.onReorderTabInList
    dragState.orderedTabIndexMap = lists.orderedTabIndexMap
    dragState.rowGroupIds = lists.rowGroupIds
    return dragState
}

/** Remembered and derived state for the drawer sheet, shared by its sections. */
internal data class DrawerSheetState(
    val searchQuery: MutableState<String>,
    val lists: DrawerTabLists,
    val dragState: DrawerDragState,
    val dialogs: DrawerDialogState,
    val callbacks: DrawerSheetCallbacks,
)

/** Creates the shared state for the drawer sheet. */
@Composable
internal fun rememberDrawerSheetState(
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup>,
    isIncognitoMode: Boolean,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onToggleIncognitoMode: () -> Unit,
    onOpenHistoryUrl: (String, String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onCloseDrawer: () -> Unit,
): DrawerSheetState {
    val searchQueryState = remember { mutableStateOf("") }
    val dialogs = remember { DrawerDialogState() }
    val lists =
        remember(tabs, tabGroups, isIncognitoMode, searchQueryState.value) {
            computeDrawerTabLists(tabs, tabGroups, isIncognitoMode, searchQueryState.value)
        }
    val callbacks =
        DrawerSheetCallbacks(
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onToggleIncognitoMode = onToggleIncognitoMode,
            onOpenHistoryUrl = onOpenHistoryUrl,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onCloseDrawer = onCloseDrawer,
        )
    return DrawerSheetState(
        searchQuery = searchQueryState,
        lists = lists,
        dragState = rememberDrawerDragState(lists, dialogs, isIncognitoMode),
        dialogs = dialogs,
        callbacks = callbacks,
    )
}
