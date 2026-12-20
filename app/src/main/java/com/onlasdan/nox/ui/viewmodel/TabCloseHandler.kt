package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ClosedTabSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val CACHE_REFRESH_DELAY_MS = 150L

internal data class TabCloseDeps(
    val repository: NoxRepository,
    val scope: CoroutineScope,
    val networkBufferHandler: NetworkBufferHandler,
    val destroyTab: (Long, Boolean, Boolean) -> Unit,
    val showUndoCloseTabToast: () -> Boolean,
    val selectTab: (Long) -> Unit,
)

internal data class TabCloseUi(
    val getRecentlyClosedTabs: () -> List<ClosedTabSnapshot>,
    val setRecentlyClosedTabs: (List<ClosedTabSnapshot>) -> Unit,
    val removeTabMedia: (Long) -> Unit,
    val showToast: (String, Boolean) -> Unit,
    val refreshCacheSize: (Long) -> Unit,
    val localize: (Int) -> String,
)

/**
 * Closes a single tab: records the undo snapshot, destroys its WebView,
 * cleans its groups and blocked count, and toasts.
 */
internal class TabCloseHandler(
    private val state: TabNavigationState,
    private val deps: TabCloseDeps,
    private val ui: TabCloseUi,
    private val removeTabFromGroupEntry: (TabGroup, Long) -> TabGroup?,
) {
    private fun removeTabFromGroupsOnClose(cfg: NoxSettings, tabId: Long): NoxSettings {
        val updatedGroups = cfg.tabGroups.mapNotNull { g -> removeTabFromGroupEntry(g, tabId) }
        return if (updatedGroups == cfg.tabGroups) {
            cfg
        } else {
            cfg.copy(tabGroups = updatedGroups)
        }
    }

    /**
     * Persists the tab group cleanup for a closed tab.
     * @param tabId the closed tab id.
     */
    private fun handleClosedTabGroups(tabId: Long) {
        deps.scope.launch {
            deps.repository.updateSettings { cfg -> removeTabFromGroupsOnClose(cfg, tabId) }
        }
    }

    /**
     * Records the undo snapshot or purges the traces of a closed tab.
     * @param target the closed tab.
     * @param index the closed tab index.
     */
    private fun recordClosedTab(target: BrowserTab, index: Int) {
        if (target.isIncognito) {
            ui.setRecentlyClosedTabs(purgeIncognitoClosedTabs(ui.getRecentlyClosedTabs()))
            purgeIncognitoSessionTraces(setOf(target.id))
        } else {
            ui.setRecentlyClosedTabs(addClosedTab(ui.getRecentlyClosedTabs(), target, index))
        }
    }

    /**
     * Destroys the WebView of a closed tab.
     * @param tabId the closed tab id.
     * @param target the closed tab.
     * @param remaining the tabs left after closing.
     */
    private fun destroyClosedTab(
        tabId: Long,
        target: BrowserTab,
        remaining: List<BrowserTab>,
    ) {
        deps.destroyTab(
            tabId,
            target.isIncognito,
            target.isIncognito && remaining.none { !it.isIncognito },
        )
    }

    /**
     * Clears the blocked count of a closed tab.
     * @param tabId the closed tab id.
     */
    private fun clearBlockedCountForTab(tabId: Long) {
        synchronized(deps.networkBufferHandler.networkLock) {
            val counts = deps.networkBufferHandler.tabBlockedCounts
            if (counts.value.containsKey(tabId)) {
                counts.value = counts.value - tabId
            }
        }
    }

    /**
     * Shows the toast for a closed tab.
     * @param target the closed tab.
     */
    private fun showCloseTabToast(target: BrowserTab) {
        if (target.isIncognito) {
            ui.refreshCacheSize(CACHE_REFRESH_DELAY_MS)
            ui.showToast(ui.localize(R.string.msg_incognito_tab_closed), false)
        } else if (deps.showUndoCloseTabToast()) {
            ui.showToast(ui.localize(R.string.msg_tab_closed), true)
        }
    }

    public fun purgeIncognitoSessionTraces(tabIds: Set<Long>) {
        if (tabIds.isEmpty()) {
            return
        }
        val handler = deps.networkBufferHandler
        synchronized(handler.networkLock) {
            handler.networkLogBuffer.removeAll { it.tabId in tabIds }
            handler.sniffedBuffer.removeAll { it.tabId in tabIds }
            tabIds.forEach { handler.pendingTabBlockedDelta.remove(it) }
            handler.networkDirty = false
            handler.sniffedDirty = false
            handler.networkLogsState.value = handler.networkLogBuffer.toList()
            handler.sniffedResourcesState.value = handler.sniffedBuffer.toList()
            handler.tabBlockedCounts.value = handler.tabBlockedCounts.value - tabIds
        }
    }

    /**
     * Restores one recently closed tab and opens the browser.
     * @param tabId the closed tab id.
     */
    public fun reopenClosedTab(tabId: Long) {
        val selection = takeClosedTab(ui.getRecentlyClosedTabs(), tabId) ?: return
        ui.setRecentlyClosedTabs(selection.remaining)
        val restored = restoreClosedTab(state.tabs.value, selection.snapshot, state.nextTabId) ?: return
        state.tabs.value = restored.tabs
        deps.selectTab(restored.tab.id)
    }

    /**
     * Closes the tab.
     * @param tabId the tab id.
     */
    public fun closeTab(tabId: Long) {
        val list = state.tabs.value
        val index = list.indexOfFirst { it.id == tabId }
        if (index < 0) {
            return
        }
        val target = list[index]
        val remaining = list.filterNot { it.id == tabId }
        recordClosedTab(target, index)
        state.tabs.value = remaining
        if (state.activeTabId.value == tabId) {
            state.activeTabId.value = remaining.getOrNull(index.coerceAtMost(remaining.lastIndex))?.id
        }
        ui.removeTabMedia(tabId)
        if (!target.isIncognito) {
            handleClosedTabGroups(tabId)
        }
        destroyClosedTab(tabId, target, remaining)
        clearBlockedCountForTab(tabId)
        state.onPersistTabs()
        showCloseTabToast(target)
    }
}
