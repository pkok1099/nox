package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot

/** Maximum number of recently closed tabs kept in memory. */
internal const val MAX_RECENTLY_CLOSED_TABS = 10

/**
 * The newest closed tab together with the list after taking it.
 */
internal data class ClosedTabSelection(
    /** The taken closed tab snapshot. */
    val snapshot: ClosedTabSnapshot,
    /** The remaining closed tab snapshots. */
    val remaining: List<ClosedTabSnapshot>,
)

/**
 * A closed tab restored into the tab list.
 */
internal data class RestoredClosedTab(
    /** The restored tab, possibly with a new id on collision. */
    val tab: BrowserTab,
    /** The tab list after inserting the restored tab. */
    val tabs: List<BrowserTab>,
)

/**
 * Drops incognito snapshots and applies the memory cap.
 * @param snapshots the snapshots to sanitize.
 */
internal fun sanitizeClosedTabs(snapshots: List<ClosedTabSnapshot>): List<ClosedTabSnapshot> =
    snapshots.filterNot { it.tab.isIncognito }.take(MAX_RECENTLY_CLOSED_TABS)

/**
 * Removes any incognito snapshots from the recently closed list.
 * @param snapshots the current snapshots.
 */
internal fun purgeIncognitoClosedTabs(snapshots: List<ClosedTabSnapshot>): List<ClosedTabSnapshot> =
    snapshots.filterNot { it.tab.isIncognito }

/**
 * Records one closed tab, keeping incognito tabs out of the list.
 * @param current the current snapshots, newest first.
 * @param target the closed tab.
 * @param index the closed tab index.
 */
internal fun addClosedTab(
    current: List<ClosedTabSnapshot>,
    target: BrowserTab,
    index: Int,
): List<ClosedTabSnapshot> {
    val next =
        if (target.isIncognito) {
            purgeIncognitoClosedTabs(current)
        } else {
            listOf(ClosedTabSnapshot(target, index)) + current
        }
    return sanitizeClosedTabs(next)
}

/**
 * Records every tab closed by close-all ahead of the older snapshots.
 * @param current the current snapshots, newest first.
 * @param tabs the tabs being closed in their original order.
 */
internal fun addClosedTabs(current: List<ClosedTabSnapshot>, tabs: List<BrowserTab>): List<ClosedTabSnapshot> {
    val snapshots =
        tabs.mapIndexedNotNull { index, tab ->
            if (tab.isIncognito) {
                null
            } else {
                ClosedTabSnapshot(tab, index)
            }
        }
    return sanitizeClosedTabs(snapshots + current)
}

/**
 * Takes the newest closed tab, removing it from the list.
 * @param current the current snapshots, newest first.
 */
internal fun takeNewestClosedTab(current: List<ClosedTabSnapshot>): ClosedTabSelection? {
    val clean = sanitizeClosedTabs(current)
    val snapshot = clean.firstOrNull() ?: return null
    return ClosedTabSelection(snapshot, clean.drop(1))
}

/**
 * Takes one closed tab by id, removing it from the list.
 * @param current the current snapshots, newest first.
 * @param tabId the closed tab id.
 */
internal fun takeClosedTab(current: List<ClosedTabSnapshot>, tabId: Long): ClosedTabSelection? {
    val clean = sanitizeClosedTabs(current)
    val snapshot = clean.firstOrNull { it.tab.id == tabId } ?: return null
    return ClosedTabSelection(snapshot, clean.filterNot { it.tab.id == tabId })
}

/**
 * Restores a closed tab at its original index, clamped to the current list.
 * A colliding live id gets a fresh id; incognito snapshots are rejected.
 * @param tabs the current tabs.
 * @param snapshot the snapshot to restore.
 * @param nextId creates a fresh tab id when the snapshot id collides.
 */
internal fun restoreClosedTab(
    tabs: List<BrowserTab>,
    snapshot: ClosedTabSnapshot,
    nextId: () -> Long,
): RestoredClosedTab? {
    if (snapshot.tab.isIncognito) {
        return null
    }
    val tab =
        if (tabs.any { it.id == snapshot.tab.id }) {
            snapshot.tab.copy(id = nextId())
        } else {
            snapshot.tab
        }
    val restoredTabs = tabs.toMutableList()
    restoredTabs.add(snapshot.index.coerceIn(0, restoredTabs.size), tab)
    return RestoredClosedTab(tab, restoredTabs)
}

/**
 * Applies the closed tabs selection to the in-memory recently closed list.
 * @param current the current snapshots.
 * @param plan the clear data plan shared by manual and exit clearing.
 */
internal fun closedTabsAfterClear(current: List<ClosedTabSnapshot>, plan: ClearDataPlan): List<ClosedTabSnapshot> =
    if (plan.closedTabs) {
        emptyList()
    } else {
        current
    }
