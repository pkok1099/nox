package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab

private const val CACHE_REFRESH_DELAY_MS = 150L

/**
 * Closes all tabs or all incognito tabs, destroying their WebViews.
 */
internal class TabCloseAllHandler(
    private val state: TabNavigationState,
    private val destroyTab: (Long, Boolean, Boolean) -> Unit,
    private val purgeIncognitoSessionTraces: (Set<Long>) -> Unit,
    private val ui: TabCloseUi,
    private val onClearClosedTabsUiState: () -> Unit,
) {
    /**
     * Destroys the WebViews of all tabs.
     * @param tabs the tabs to destroy.
     * @param hadIncognito whether any tab is incognito.
     */
    private fun destroyAllTabs(tabs: List<BrowserTab>, hadIncognito: Boolean) {
        tabs.forEachIndexed { idx, tab ->
            destroyTab(
                tab.id,
                tab.isIncognito,
                hadIncognito && idx == tabs.lastIndex,
            )
        }
    }

    /**
     * Shows the toast for closing all tabs.
     * @param hadIncognito whether any tab was incognito.
     */
    private fun showCloseAllTabsToast(hadIncognito: Boolean) {
        if (hadIncognito) {
            ui.refreshCacheSize(CACHE_REFRESH_DELAY_MS)
            ui.showToast(ui.localize(R.string.msg_all_tabs_closed_incognito_cleared), false)
        } else {
            ui.showToast(ui.localize(R.string.msg_all_tabs_closed), false)
        }
    }

    /**
     * Closes the all tabs.
     */
    public fun closeAllTabs() {
        val current = state.tabs.value
        if (current.isEmpty()) {
            return
        }
        val incognitoIds = current.filter { it.isIncognito }.map { it.id }.toSet()
        val hadIncognito = incognitoIds.isNotEmpty()
        if (hadIncognito) {
            purgeIncognitoSessionTraces(incognitoIds)
        }
        destroyAllTabs(current, hadIncognito)
        ui.setRecentlyClosedTabs(addClosedTabs(ui.getRecentlyClosedTabs(), current))
        state.tabs.value = emptyList()
        state.activeTabId.value = null
        onClearClosedTabsUiState()
        state.onPersistTabs()
        showCloseAllTabsToast(hadIncognito)
    }

    /**
     * Destroys the WebViews of all incognito tabs.
     * @param tabs the incognito tabs to destroy.
     * @param noNormalTabsLeft whether no normal tab remains.
     */
    private fun destroyIncognitoTabs(tabs: List<BrowserTab>, noNormalTabsLeft: Boolean) {
        tabs.forEachIndexed { idx, tab ->
            destroyTab(
                tab.id,
                true,
                noNormalTabsLeft && idx == tabs.lastIndex,
            )
        }
    }

    /**
     * Closes the all incognito tabs.
     */
    public fun closeAllIncognitoTabs() {
        val current = state.tabs.value
        val incognitoTabs = current.filter { it.isIncognito }
        if (incognitoTabs.isEmpty()) {
            return
        }
        val incognitoIds = incognitoTabs.map { it.id }.toSet()
        val remaining = current.filterNot { it.isIncognito }
        purgeIncognitoSessionTraces(incognitoIds)
        ui.setRecentlyClosedTabs(purgeIncognitoClosedTabs(ui.getRecentlyClosedTabs()))
        val noNormalTabsLeft = remaining.none { !it.isIncognito }
        destroyIncognitoTabs(incognitoTabs, noNormalTabsLeft)
        state.tabs.value = remaining
        if (state.activeTabId.value in incognitoIds) {
            state.activeTabId.value = remaining.lastOrNull()?.id
        }
        onClearClosedTabsUiState()
        state.onPersistTabs()
        ui.refreshCacheSize(CACHE_REFRESH_DELAY_MS)
        ui.showToast(ui.localize(R.string.msg_all_incognito_tabs_closed), false)
    }
}
