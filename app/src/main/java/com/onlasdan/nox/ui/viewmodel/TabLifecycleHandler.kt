package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.flow.map

/**
 * Creates, selects and reopens tabs, and opens urls in new tabs.
 */
internal class TabLifecycleHandler(
    private val state: BrowserState,
    private val tabOpenHandler: TabOpenHandler,
) {
    /**
     * Creates a new new tab.
     * @param incognito the incognito.
     * @param switchToBrowser the switch to browser.
     */
    public fun createNewTab(incognito: Boolean = false, switchToBrowser: Boolean = true) {
        val id = state.nextTabId()
        val tab = state.tabInitialHandler.createInitialTab(id, state.settings.value, incognito = incognito)
        state.tabsMutable.value = state.tabsMutable.value + tab
        state.activeTabIdMutable.value = id
        state.isEditingAddressMutable.value = false
        state.isFindOpenMutable.value = false
        state.viewSourceHtmlMutable.value = null
        state.readerContentMutable.value = null
        state.toolbarsHiddenMutable.value = false
        state.persistTabs()
        if (switchToBrowser) {
            state.collapsePillPanel()
            state.navigateEventMutable.value = NoxRoute.Browser
        }
    }

    /**
     * Performs the select tab operation.
     * @param tabId the tab id.
     */
    public fun selectTab(tabId: Long) {
        state.activeTabIdMutable.value = tabId
        state.isEditingAddressMutable.value = false
        state.isFindOpenMutable.value = false
        state.viewSourceHtmlMutable.value = null
        state.readerContentMutable.value = null
        state.toolbarsHiddenMutable.value = false
        state.collapsePillPanel()
        state.persistTabs()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Performs the undo close tab operation.
     */
    public fun undoCloseTab() {
        val selection = takeNewestClosedTab(state.recentlyClosedTabsMutable.value) ?: return
        state.recentlyClosedTabsMutable.value = selection.remaining
        val restored =
            restoreClosedTab(state.tabsMutable.value, selection.snapshot) { state.nextTabId() } ?: return
        state.tabsMutable.value = restored.tabs
        state.activeTabIdMutable.value = restored.tab.id
        state.toastManager.dismissToast()
        state.persistTabs()
    }

    /**
     * Toggles the incognito for next tab.
     */
    public fun toggleIncognitoForNextTab() {
        val next = !state.pendingIncognitoMutable.value
        state.pendingIncognitoMutable.value = next
        state.showToast(
            if (next) {
                state.localizedString(R.string.msg_incognito_mode_on)
            } else {
                state.localizedString(R.string.msg_incognito_mode_off)
            },
        )
    }

    /**
     * Opens the new incognito tab immediately.
     */
    public fun openNewIncognitoTabImmediately() {
        createNewTab(incognito = true, switchToBrowser = true)
    }

    /**
     * Toggles the desktop site for active tab.
     */
    public fun toggleDesktopSiteForActiveTab() {
        val tab = state.activeTab.value ?: return
        val next = !tab.isDesktopSite
        val updatedTab = tab.copy(isDesktopSite = next)
        state.tabsMutable.value =
            state.tabsMutable.value.map {
                if (it.id == tab.id) {
                    updatedTab
                } else {
                    it
                }
            }
        val cfg = state.effectiveSettings()
        state.webViewPool?.getOrCreateWebView(updatedTab, cfg)?.let { wv ->
            state.webViewPool?.applySettings(wv, updatedTab, cfg)
            if (!updatedTab.isHomepage) {
                state.webViewPool?.reload(updatedTab.id)
            }
        }
        state.persistTabs()
    }

    /**
     * Performs the request tab thumbnail operation.
     * @param tabId the tab id.
     */
    public fun requestTabThumbnail(tabId: Long) {
        val tab = state.tabsMutable.value.firstOrNull { it.id == tabId }
        val isNotThumbnailed =
            state.tabThumbnailsMutable.value.containsKey(tabId) || tab == null || tab.isHomepage
        if (isNotThumbnailed) {
            return
        }
        val bmp = state.webViewPool?.captureTabThumbnail(tabId)
        if (bmp == null) {
            return
        }
        val current = state.tabThumbnailsMutable.value.toMutableMap()
        if (current.size >= MAX_THUMBNAILS) {
            val oldestKey = current.keys.firstOrNull { it != state.activeTabIdMutable.value }
            if (oldestKey != null) {
                current.remove(oldestKey)
            }
        }
        current[tabId] = bmp
        state.tabThumbnailsMutable.value = current
    }

    /**
     * Opens the url in new tab.
     * @param url the url.
     * @param isIncognito the is incognito.
     */
    public fun openUrlInNewTab(url: String, isIncognito: Boolean) {
        val cleanUrl =
            if (url.startsWith(HTTP_SCHEME_PREFIX, ignoreCase = true) ||
                url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
            ) {
                url
            } else {
                "https://$url"
            }
        val dom = UrlHelper.extractDomain(cleanUrl)
        val title = dom.ifBlank { state.localizedString(R.string.sidebar_new_tab) }
        val newTab =
            tabOpenHandler.newLoadingTab(NewLoadingTabSpec(cleanUrl, title, dom, isIncognito))
        state.tabsMutable.value = state.tabsMutable.value + newTab
        state.activeTabIdMutable.value = newTab.id
        state.isEditingAddressMutable.value = false
        state.toolbarsHiddenMutable.value = false
        state.collapsePillPanel()
        state.persistTabs()
        state.webViewPool?.loadUrl(newTab, cleanUrl, state.effectiveSettings())
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    // --- Ad Blocking Actions ---

    /**
     * Resets the shared tab ui state after closing tabs.
     */
    public fun clearClosedTabsUiState() {
        state.isEditingAddressMutable.value = false
        state.isFindOpenMutable.value = false
        state.viewSourceHtmlMutable.value = null
        state.readerContentMutable.value = null
        synchronized(state.networkBufferHandler.networkLock) {
            state.networkBufferHandler.tabBlockedCounts.value = emptyMap()
        }
    }
}
