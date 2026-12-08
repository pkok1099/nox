package com.onlasdan.nox.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions

/** Arguments for the header row of one tab group. */
internal data class GroupHeaderItemArgs(
    val group: TabGroup,
    val tabCount: Int,
    val dialogs: DrawerDialogState,
    val actions: ExtendedFeaturesActions,
)

/** Group headers and their member rows. */
internal fun LazyListScope.drawerGroupedTabItems(args: DrawerTabListArgs, actions: ExtendedFeaturesActions) {
    val isGrid = args.tabDisplayForm == "Grid"
    args.state.lists.activeGroups.forEach { (group, members) ->
        drawerGroupHeaderItem(
            GroupHeaderItemArgs(group, members.size, args.state.dialogs, actions),
        )
        if (!group.isCollapsed) {
            drawerGroupMemberItems(args, group to members, isGrid)
        }
    }
}

/** Member rows of one group, in grid or list form. */
private fun LazyListScope.drawerGroupMemberItems(
    args: DrawerTabListArgs,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
    isGrid: Boolean,
) {
    if (isGrid) {
        drawerGroupGridItems(args, groupMembers)
    } else {
        drawerGroupListItems(args, groupMembers)
    }
}

/** Header row for one tab group. */
private fun LazyListScope.drawerGroupHeaderItem(args: GroupHeaderItemArgs) {
    item(key = "group_header_${args.group.id}", contentType = "group_header") {
        TabGroupHeaderRow(
            TabGroupHeaderRowArgs(
                group = args.group,
                tabCount = args.tabCount,
                onToggleCollapse = { args.actions.onToggleTabGroupCollapsed(args.group.id) },
                onLongPress = { args.dialogs.editingGroup = args.group },
            ),
        )
    }
}

/** Grid rows for the members of one group. */
private fun LazyListScope.drawerGroupGridItems(
    args: DrawerTabListArgs,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
) {
    val (group, members) = groupMembers
    val memberRows = members.chunked(2)
    items(memberRows, key = { row ->
        "grp_${group.id}_grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            args = args,
            rowTabs = rowTabs,
            groupColorHex = group.colorHex,
        )
    }
}

/** List rows for the members of one group. */
private fun LazyListScope.drawerGroupListItems(
    args: DrawerTabListArgs,
    groupMembers: Pair<TabGroup, List<BrowserTab>>,
) {
    val (group, members) = groupMembers
    items(
        members,
        key = { "grp_${group.id}_tab_${it.id}" },
        contentType = { "tab_row" },
    ) { tab ->
        drawerSlimTabRow(
            args = args,
            tab = tab,
            groupColorHex = group.colorHex,
        )
    }
}

/** Rows for tabs that belong to no group. */
internal fun LazyListScope.drawerUngroupedTabItems(args: DrawerTabListArgs) {
    if (args.tabDisplayForm == "Grid") {
        drawerUngroupedGridItems(args)
    } else {
        drawerUngroupedListItems(args)
    }
}

/** Grid rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedGridItems(args: DrawerTabListArgs) {
    val ungroupedRows =
        args.state.lists.ungroupedTabs
            .chunked(2)
    items(ungroupedRows, key = { row ->
        "grid_${row.joinToString("+") { it.id.toString() }}"
    }, contentType = { "tab_grid_row" }) { rowTabs ->
        drawerGridTabRow(
            args = args,
            rowTabs = rowTabs,
            groupColorHex = null,
        )
    }
}

/** List rows for tabs that belong to no group. */
private fun LazyListScope.drawerUngroupedListItems(args: DrawerTabListArgs) {
    items(args.state.lists.ungroupedTabs, key = { it.id }, contentType = { "tab_row" }) { tab ->
        drawerSlimTabRow(
            args = args,
            tab = tab,
            groupColorHex = null,
        )
    }
}
