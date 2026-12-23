package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.clearPageError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Parameters for building a tab copy with a new url being loaded.
 * @param tab the tab to update.
 * @param url the url being loaded.
 * @param dom the url domain.
 * @param fallbackTitle the title while loading.
 */
internal data class TabLoadSpec(
    val tab: BrowserTab,
    val url: String,
    val dom: String,
    val fallbackTitle: String,
)

/**
 * Loads urls into tabs from the address bar and navigates back, forward
 * and home within tabs.
 */
internal class TabAddressHandler(
    private val state: TabNavigationState,
    private val web: TabNavigationWeb,
    private val ui: TabNavigationUi,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
) {
    /**
     * Records a search query from the address bar unless it is incognito.
     * @param isSearch whether the input resolved to a search.
     * @param searchQuery the search query, may be null.
     */
    public fun recordSearchQueryIfNeeded(isSearch: Boolean, searchQuery: String?) {
        val queryToRecord = searchQuery?.takeIf { isSearch && it.isNotBlank() } ?: return
        val active = state.activeTab.value
        val willBeIncognito = active?.isIncognito ?: web.pendingIncognito.value
        if (!willBeIncognito) {
            scope.launch { repository.recordSearchQuery(queryToRecord) }
        }
    }

    /**
     * Returns the tab id the address bar input loads into, creating one when needed.
     * @param resolvedUrl the resolved url.
     * @param cfg the effective settings.
     */
    private fun ensureAddressTargetTab(resolvedUrl: String, cfg: NoxSettings): Long {
        val current = state.activeTab.value
        if (current != null) {
            return current.id
        }
        val id = state.nextTabId()
        val tab =
            BrowserTab(
                id = id,
                title = UrlHelper.extractDomain(resolvedUrl),
                url = resolvedUrl,
                domain = UrlHelper.extractDomain(resolvedUrl),
                isHomepage = false,
                isIncognito = web.pendingIncognito.value,
                isDesktopSite = cfg.desktopSiteGlobal,
            )
        state.tabs.value = listOf(tab)
        state.activeTabId.value = id
        return id
    }

    /**
     * Copies a tab with a new url being loaded.
     * @param spec the tab load parameters.
     */
    private fun tabWithLoadedUrl(spec: TabLoadSpec): BrowserTab =
        spec.tab
            .copy(
                url = spec.url,
                domain = spec.dom,
                title = spec.fallbackTitle,
                isHomepage = false,
                isLoading = true,
                progress = 15,
            ).clearPageError()

    public fun loadUrlInTab(
        tabId: Long,
        url: String,
        fallbackTitle: String,
        onceHttpOrigin: String? = null,
    ) {
        val dom = UrlHelper.extractDomain(url)
        var targetTab: BrowserTab? = null
        state.tabs.value =
            state.tabs.value.map { tab ->
                if (tab.id == tabId) {
                    tabWithLoadedUrl(TabLoadSpec(tab, url, dom, fallbackTitle)).also { targetTab = it }
                } else {
                    tab
                }
            }
        state.onPersistTabs()
        targetTab?.let { tab ->
            val pool = web.getWebViewPool()
            if (onceHttpOrigin != null) {
                pool?.loadUrlOnce(tab, url, web.effectiveSettings())
            } else {
                pool?.loadUrl(tab, url, web.effectiveSettings())
            }
        }
    }

    /**
     * Performs the submit address bar input operation.
     * @param raw the raw.
     */
    public fun submitAddressBarInput(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return
        }
        val cfg = web.effectiveSettings()
        val resolved = UrlHelper.resolveAddressInput(trimmed, cfg)
        if (resolved.url.isBlank()) {
            return
        }
        recordSearchQueryIfNeeded(resolved.isSearch, resolved.searchQuery)
        val targetId = ensureAddressTargetTab(resolved.url, cfg)
        loadUrlInTab(targetId, resolved.url, UrlHelper.extractDomain(resolved.url))
        ui.setEditingAddress(false)
        ui.setExpandedUrl(false)
        ui.setToolbarsHidden(false)
        ui.collapsePillPanel()
        ui.setNavigateEvent(NoxRoute.Browser)
    }

    /**
     * Resets a tab to the homepage when there is no page to go back to.
     * @param tab the tab to reset.
     */
    public fun resetTabToHomepage(tab: BrowserTab) {
        state.tabs.value =
            state.tabs.value.map {
                if (it.id == tab.id) {
                    it
                        .copy(
                            isHomepage = true,
                            isLoading = false,
                            progress = 100,
                            canGoBack = false,
                            canGoForward = it.url.isNotBlank(),
                        ).clearPageError()
                } else {
                    it
                }
            }
        state.onPersistTabs()
    }

    /**
     * Marks a homepage tab as a restored page for a forward navigation.
     * @param tab the homepage tab.
     */
    private fun restoreHomepageTabForForward(tab: BrowserTab): BrowserTab? {
        var updatedTab: BrowserTab? = null
        state.tabs.value =
            state.tabs.value.map {
                if (it.id == tab.id) {
                    it
                        .copy(
                            isHomepage = false,
                            canGoBack = web.getWebViewPool()?.canGoBack(tab.id) == true,
                            canGoForward = false,
                        ).also { next -> updatedTab = next }
                } else {
                    it
                }
            }
        return updatedTab
    }

    /**
     * Goes forward from a homepage tab that still holds a url.
     * @param tab the homepage tab.
     */
    public fun goForwardFromHomepage(tab: BrowserTab) {
        if (tab.url.isBlank()) {
            return
        }
        val siteConfig = web.settings.value.effectiveSiteConfigFor(tab.domain)
        val withoutReload = siteConfig.goBackWithoutReloading
        val hasExistingWebView = web.getWebViewPool()?.hasWebView(tab.id) == true
        val updatedTab = restoreHomepageTabForForward(tab)
        state.onPersistTabs()
        if (!hasExistingWebView) {
            updatedTab?.let { web.getWebViewPool()?.loadUrl(it, tab.url, web.effectiveSettings()) }
        } else if (!withoutReload) {
            web.getWebViewPool()?.reload(tab.id)
        }
    }

    /**
     * Parks the active tab at the homepage.
     */
    public fun parkActiveTabAtHomepage() {
        val tab = state.activeTab.value ?: return
        web.getWebViewPool()?.parkAtHomepage(tab.id)
        state.tabs.value =
            state.tabs.value.map {
                if (it.id == tab.id) {
                    it.copy(isHomepage = true).clearPageError()
                } else {
                    it
                }
            }
        state.onPersistTabs()
    }
}
