package com.onlasdan.nox.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Group headers and their member rows. */
internal fun LazyListScope.drawerGroupedTabItems(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
    actions: ExtendedFeaturesActions,
) {
    val isGrid = tabDisplayForm == "Grid"
    state.lists.activeGroups.forEach { (group, members) ->
        drawerGroupHeaderItem(group, members.size, state.dialogs, actions)
        if (!group.isCollapsed) {
            if (isGrid) {
                drawerGroupGridItems(
                    state = state,
                    groupMembers = group to members,
                    activeTabId = activeTabId,
                )
            } else {
                drawerGroupListItems(
                    state = state,
                    groupMembers = group to members,
                    activeTabId = activeTabId,
                )
            }
        }
    }
}

/** Header row for one tab group. */
private fun LazyListScope.drawerGroupHeaderItem(
    group: TabGroup,
    tabCount: Int,
    dialogs: DrawerDialogState,
    actions: ExtendedFeaturesActions,
) {
    item(key = "group_header_${group.id}", contentType = "group_header") {
        TabGroupHeaderRow(
            group = group,
            tabCount = tabCount,
            colors = LocalNoxColors.current,
            onToggleCollapse = { actions.onToggleTabGroupCollapsed(group.id) },
            onLongPress = { dialogs.editingGroup = group },
        )
    }
}

/** Grid rows for the members of one group. */
private fun LazyListScope.drawerGroupGridItems(
    state: DrawerSheetState,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
    activeTabId: Long?,
) {
    val (group, members) = groupMembers
    val memberRows = members.chunked(2)
    items(memberRows, key = { row ->
        "grp_${group.id}_grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            state = state,
            rowTabs = rowTabs,
            groupColorHex = group.colorHex,
            activeTabId = activeTabId,
        )
    }
}

/** List rows for the members of one group. */
private fun LazyListScope.drawerGroupListItems(
    state: DrawerSheetState,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
    activeTabId: Long?,
) {
    val (group, members) = groupMembers
    items(
        members,
        key = { "grp_${group.id}_tab_${it.id}" },
        contentType = { "tab_row" },
    ) { tab ->
        drawerSlimTabItem(
            state = state,
            tab = tab,
            groupColorHex = group.colorHex,
            activeTabId = activeTabId,
        )
    }
}

/** Rows for tabs that belong to no group. */
internal fun LazyListScope.drawerUngroupedTabItems(
    state: DrawerSheetState,
    tabDisplayForm: String,
    activeTabId: Long?,
) {
    if (tabDisplayForm == "Grid") {
        drawerUngroupedGridItems(state, activeTabId)
    } else {
        drawerUngroupedListItems(state, activeTabId)
    }
}

/** Grid rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedGridItems(state: DrawerSheetState, activeTabId: Long?) {
    val ungroupedRows = state.lists.ungroupedTabs.chunked(2)
    items(ungroupedRows, key = { row ->
        "grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            state = state,
            rowTabs = rowTabs,
            groupColorHex = null,
            activeTabId = activeTabId,
        )
    }
}

/** List rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedListItems(state: DrawerSheetState, activeTabId: Long?) {
    items(state.lists.ungroupedTabs, key = { it.id }, contentType = { "tab_row" }) { tab ->
        drawerSlimTabItem(
            state = state,
            tab = tab,
            groupColorHex = null,
            activeTabId = activeTabId,
        )
    }
}
