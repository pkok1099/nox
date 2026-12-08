package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.state.BrowserTab

/** Derived tab lists for the drawer sheet. */
internal data class DrawerTabLists(
    val modeTabs: List<BrowserTab>,
    val displayedTabs: List<BrowserTab>,
    val displayedTabMap: Map<Long, BrowserTab>,
    val activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    val groupedTabIds: Set<Long>,
    val ungroupedTabs: List<BrowserTab>,
    val rowGroupIds: Map<Long, Long?>,
    val orderedListTabIds: List<Long>,
    val orderedTabIndexMap: Map<Long, Int>,
)

/** Filters tabs to the current incognito mode. */
private fun filterModeTabs(tabs: List<BrowserTab>, isIncognitoMode: Boolean): List<BrowserTab> =
    tabs.filter { it.isIncognito == isIncognitoMode }

/** Filters mode tabs by the search query. */
private fun filterDisplayedTabs(modeTabs: List<BrowserTab>, searchQuery: String): List<BrowserTab> {
    val q = searchQuery.trim()
    if (q.isEmpty()) {
        return modeTabs
    }
    return modeTabs.filter { tab ->
        tab.title.contains(q, ignoreCase = true) ||
            tab.domain.contains(q, ignoreCase = true) ||
            tab.url.contains(q, ignoreCase = true)
    }
}

/** Groups with their visible members for the drawer sheet. */
private fun computeActiveGroups(
    tabGroups: List<TabGroup>,
    displayedTabMap: Map<Long, BrowserTab>,
    isIncognitoMode: Boolean,
    searchQuery: String,
): List<Pair<TabGroup, List<BrowserTab>>> {
    if (isIncognitoMode) {
        return emptyList()
    }
    return tabGroups.mapNotNull { group ->
        val members = group.memberTabIds.mapNotNull { displayedTabMap[it] }
        if (members.isEmpty() && searchQuery.isNotBlank()) {
            null
        } else {
            group to members
        }
    }
}

/** Ids of tabs that belong to a group. */
private fun computeGroupedTabIds(tabGroups: List<TabGroup>, isIncognitoMode: Boolean): Set<Long> {
    if (isIncognitoMode) {
        return emptySet()
    }
    return tabGroups.flatMap { it.memberTabIds }.toSet()
}

/** Maps each visible tab row to its group id, if any. */
private fun computeRowGroupIds(
    activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    ungroupedTabs: List<BrowserTab>,
): Map<Long, Long?> =
    buildMap<Long, Long?> {
        activeGroups.forEach { (group, members) ->
            if (!group.isCollapsed) {
                members.forEach { put(it.id, group.id) }
            }
        }
        ungroupedTabs.forEach { put(it.id, null) }
    }

/** Visible tab ids in list order, groups first. */
private fun computeOrderedListTabIds(
    activeGroups: List<Pair<TabGroup, List<BrowserTab>>>,
    ungroupedTabs: List<BrowserTab>,
): List<Long> =
    buildList {
        activeGroups.forEach { (group, members) ->
            if (!group.isCollapsed) {
                members.forEach { add(it.id) }
            }
        }
        ungroupedTabs.forEach { add(it.id) }
    }

/** Computes all derived tab lists for the drawer sheet. */
internal fun computeDrawerTabLists(
    tabs: List<BrowserTab>,
    tabGroups: List<TabGroup>,
    isIncognitoMode: Boolean,
    searchQuery: String,
): DrawerTabLists {
    val modeTabs = filterModeTabs(tabs, isIncognitoMode)
    val displayedTabs = filterDisplayedTabs(modeTabs, searchQuery)
    val displayedTabMap = displayedTabs.associateBy { it.id }
    val activeGroups = computeActiveGroups(tabGroups, displayedTabMap, isIncognitoMode, searchQuery)
    val groupedTabIds = computeGroupedTabIds(tabGroups, isIncognitoMode)
    val ungroupedTabs = displayedTabs.filterNot { it.id in groupedTabIds }
    val rowGroupIds = computeRowGroupIds(activeGroups, ungroupedTabs)
    val orderedListTabIds = computeOrderedListTabIds(activeGroups, ungroupedTabs)
    val orderedTabIndexMap = orderedListTabIds.withIndex().associate { (i, id) -> id to i }
    return DrawerTabLists(
        modeTabs,
        displayedTabs,
        displayedTabMap,
        activeGroups,
        groupedTabIds,
        ungroupedTabs,
        rowGroupIds,
        orderedListTabIds,
        orderedTabIndexMap,
    )
}

/** Requests thumbnails for visible grid rows lacking one. */
internal fun requestVisibleGridThumbnails(
    visibleKeys: List<Any?>,
    tabMap: Map<Long, BrowserTab>,
    thumbs: Map<Long, Bitmap>,
    onRequestThumbnail: (Long) -> Unit,
) {
    val tabIds =
        visibleKeys
            .mapNotNull { it as? String }
            .map { it.substringAfter("grid_", "") }
            .filter { it.isNotEmpty() }
            .flatMap { it.split('+') }
            .mapNotNull { it.toLongOrNull() }
    for (tabId in tabIds) {
        val tab = tabMap[tabId]
        val needsThumbnail = tab != null && !tab.isHomepage && thumbs[tabId] == null
        if (needsThumbnail) {
            onRequestThumbnail(tabId)
        }
    }
}
