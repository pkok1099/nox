package com.onlasdan.nox.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.screens.RightSidebarDrawerScope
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
    val onExportHistoryJsonUri: ((Uri) -> Unit)? = null,
    val onExportHistoryCsvUri: ((Uri) -> Unit)? = null,
    val onImportHistoryUri: ((Uri) -> Unit)? = null,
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

/** Inputs for creating the shared drawer sheet state. */
internal data class DrawerSheetStateInput(
    val tabs: List<BrowserTab>,
    val tabGroups: List<TabGroup>,
    val isIncognitoMode: Boolean,
)

/** Arguments shared by the drawer tab-list sections. */
internal data class DrawerTabListArgs(
    val state: DrawerSheetState,
    val tabDisplayForm: String,
    val activeTabId: Long?,
    val isIncognitoMode: Boolean,
)

/** Creates the shared state for the drawer sheet. */
@Composable
internal fun rememberDrawerSheetState(
    input: DrawerSheetStateInput,
    callbacks: DrawerSheetCallbacks,
): DrawerSheetState {
    val searchQueryState = remember { mutableStateOf("") }
    val dialogs = remember { DrawerDialogState() }
    val lists =
        remember(input.tabs, input.tabGroups, input.isIncognitoMode, searchQueryState.value) {
            computeDrawerTabLists(
                DrawerTabListsInput(input.tabs, input.tabGroups, input.isIncognitoMode, searchQueryState.value),
            )
        }
    return DrawerSheetState(
        searchQuery = searchQueryState,
        lists = lists,
        dragState = rememberDrawerDragState(lists, dialogs, input.isIncognitoMode),
        dialogs = dialogs,
        callbacks = callbacks,
    )
}

/** The drawer sheet state derived from the scope. */
@Composable
internal fun rememberScopeDrawerSheetState(scope: RightSidebarDrawerScope) =
    rememberDrawerSheetState(
        DrawerSheetStateInput(
            scope.state.tabs,
            scope.state.settings.tabGroups,
            scope.chrome.rightExt.state.isIncognitoMode,
        ),
        DrawerSheetCallbacks(
            onSelectTab = scope.actions.onSelectTab,
            onCloseTab = scope.actions.onCloseTab,
            onNewTab = scope.actions.onNewTab,
            onToggleIncognitoMode = scope.chrome.rightExt.actions.onToggleIncognitoMode,
            onOpenHistoryUrl = scope.actions.onOpenUrl,
            onDeleteHistoryItem = scope.actions.onDeleteHistoryItem,
            onClearAllHistory = scope.actions.onClearAllHistory,
            onCloseDrawer = {
                scope.chrome.rightExt.actions
                    .onCloseRightSidebar()
            },
            onExportHistoryJsonUri = scope.actions.onExportHistoryJsonUri,
            onExportHistoryCsvUri = scope.actions.onExportHistoryCsvUri,
            onImportHistoryUri = scope.actions.onImportHistoryUri,
        ),
    )
