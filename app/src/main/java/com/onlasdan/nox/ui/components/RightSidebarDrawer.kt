package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Sheet body: history view or the tab list. */
@Composable
private fun DrawerSheetBody(
    showHistory: Boolean,
    history: List<HistoryEntity>,
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    isIncognitoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        if (showHistory) {
            DrawerHistoryContent(
                history = history,
                callbacks = state.callbacks,
            )
        } else {
            DrawerTabsColumn(
                state = state,
                tabDisplayForm = tabDisplayForm,
                activeTabId = activeTabId,
                isIncognitoMode = isIncognitoMode,
            )
        }
    }
}

/** History view shown in place of the tab list. */
@Composable
private fun DrawerHistoryContent(history: List<HistoryEntity>, callbacks: DrawerSheetCallbacks) {
    HistoryScreen(
        history = history,
        onBack = callbacks.onCloseDrawer,
        onOpenHistory = { title, url ->
            callbacks.onOpenHistoryUrl(title, url)
            callbacks.onCloseDrawer()
        },
        onDeleteHistoryItem = callbacks.onDeleteHistoryItem,
        onClearAllHistory = callbacks.onClearAllHistory,
        inSheet = true,
        onCloseSheet = callbacks.onCloseDrawer,
    )
}

/** All four drawer dialogs, shown when their target state is set. */
@Composable
private fun DrawerSheetDialogs(
    dialogs: DrawerDialogState,
    lists: DrawerTabLists,
    tabGroups: List<TabGroup>,
) {
    DrawerTabActionDialogSection(
        dialogs = dialogs,
        groupedTabIds = lists.groupedTabIds,
        hasGroups = tabGroups.isNotEmpty(),
    )
    DrawerMoveToGroupDialogSection(
        dialogs = dialogs,
        tabGroups = tabGroups,
    )
    DrawerNewGroupDialogSection(
        dialogs = dialogs,
        tabGroups = tabGroups,
    )
    DrawerEditGroupDialogSection(dialogs = dialogs)
}

/** Long-press tab menu dialog. */
@Composable
private fun DrawerTabActionDialogSection(
    dialogs: DrawerDialogState,
    groupedTabIds: Set<Long>,
    hasGroups: Boolean,
) {
    val actions = LocalExtendedFeatures.current.actions
    val actionTab = dialogs.tabActionTarget ?: return
    TabActionDialog(
        tab = actionTab,
        inGroup = actionTab.id in groupedTabIds,
        hasGroups = hasGroups,
        onDismiss = { dialogs.tabActionTarget = null },
        onNewGroup = {
            dialogs.tabActionTarget = null
            dialogs.newGroupTargetTabId = actionTab.id
            dialogs.showNewGroupDialog = true
        },
        onMoveToGroup = {
            dialogs.tabActionTarget = null
            dialogs.moveTargetTab = actionTab
        },
        onRemoveFromGroup = {
            dialogs.tabActionTarget = null
            actions.onRemoveTabFromGroup(actionTab.id)
        },
    )
}

/** Move-to-group picker dialog. */
@Composable
private fun DrawerMoveToGroupDialogSection(dialogs: DrawerDialogState, tabGroups: List<TabGroup>) {
    val actions = LocalExtendedFeatures.current.actions
    val moveTab = dialogs.moveTargetTab ?: return
    MoveToGroupDialog(
        tabGroups = tabGroups,
        colors = LocalNoxColors.current,
        onDismiss = { dialogs.moveTargetTab = null },
        onMoveToGroup = { groupId ->
            actions.onMoveTabToGroup(moveTab.id, groupId)
            dialogs.moveTargetTab = null
        },
    )
}

/** Create-group dialog. */
@Composable
private fun DrawerNewGroupDialogSection(dialogs: DrawerDialogState, tabGroups: List<TabGroup>) {
    val actions = LocalExtendedFeatures.current.actions
    if (!dialogs.showNewGroupDialog) {
        return
    }
    TabGroupNameColorDialog(
        title = stringResource(R.string.sidebar_new_group),
        initialName = stringResource(R.string.sidebar_new_group_default, tabGroups.size + 1),
        initialColorHex = TAB_GROUP_PALETTE.first(),
        confirmLabel = stringResource(R.string.sidebar_create_group),
        onConfirm = { name, colorHex ->
            actions.onCreateTabGroup(dialogs.newGroupTargetTabId, name, colorHex)
            dialogs.showNewGroupDialog = false
            dialogs.newGroupTargetTabId = null
        },
        onDismiss = {
            dialogs.showNewGroupDialog = false
            dialogs.newGroupTargetTabId = null
        },
    )
}

/** Edit-group dialog. */
@Composable
private fun DrawerEditGroupDialogSection(dialogs: DrawerDialogState) {
    val actions = LocalExtendedFeatures.current.actions
    val group = dialogs.editingGroup ?: return
    TabGroupNameColorDialog(
        title = stringResource(R.string.sidebar_edit_group),
        initialName = group.name,
        initialColorHex = group.colorHex,
        confirmLabel = stringResource(R.string.sidebar_save_group),
        onConfirm = { name, colorHex ->
            actions.onUpdateTabGroup(group.id, name, colorHex)
            dialogs.editingGroup = null
        },
        onDismiss = { dialogs.editingGroup = null },
        onCloseGroup = {
            actions.onCloseTabGroup(group.id)
            dialogs.editingGroup = null
        },
    )
}

/**
 * Displays the nox right sidebar drawer sheet.
 */
@Composable
public fun NoxRightSidebarDrawerSheet(
    showHistory: Boolean,
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup> = emptyList(),
    tabDisplayForm: String = "List",
    activeTabId: Long?,
    isIncognitoMode: Boolean,
    history: List<HistoryEntity>,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onToggleIncognitoMode: () -> Unit,
    onOpenHistoryUrl: (String, String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        rememberDrawerSheetState(
            tabs = tabs,
            tabGroups = tabGroups,
            isIncognitoMode = isIncognitoMode,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onToggleIncognitoMode = onToggleIncognitoMode,
            onOpenHistoryUrl = onOpenHistoryUrl,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onCloseDrawer = onCloseDrawer,
        )
    DrawerSheetBody(
        showHistory = showHistory,
        history = history,
        state = state,
        tabDisplayForm = tabDisplayForm,
        activeTabId = activeTabId,
        isIncognitoMode = isIncognitoMode,
        modifier = modifier,
    )
    DrawerSheetDialogs(state.dialogs, state.lists, tabGroups)
}
