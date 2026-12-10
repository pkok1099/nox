package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal data class TabNavigationState(
    val tabs: MutableStateFlow<List<BrowserTab>>,
    val activeTabId: MutableStateFlow<Long?>,
    val activeTab: StateFlow<BrowserTab?>,
    val nextTabId: () -> Long,
    val onPersistTabs: () -> Unit,
)

internal data class TabNavigationWeb(
    val settings: StateFlow<NoxSettings>,
    val pendingIncognito: StateFlow<Boolean>,
    val getWebViewPool: () -> WebViewPool?,
    val effectiveSettings: () -> NoxSettings,
)

internal data class TabNavigationUi(
    val setEditingAddress: (Boolean) -> Unit,
    val setToolbarsHidden: (Boolean) -> Unit,
    val setNavigateEvent: (NoxRoute) -> Unit,
    val setExpandedUrl: (Boolean) -> Unit,
    val collapsePillPanel: () -> Unit,
)

/**
 * Parameters for creating a new loading tab for a url.
 * @param cleanUrl the normalized url.
 * @param title the tab title.
 * @param dom the url domain.
 * @param incognitoMode whether the tab is incognito.
 */
internal data class NewLoadingTabSpec(
    val cleanUrl: String,
    val title: String,
    val dom: String,
    val incognitoMode: Boolean,
)

/**
 * Opens urls in new or existing tabs and switches between tabs.
 */
internal class TabOpenHandler(
    private val state: TabNavigationState,
    private val web: TabNavigationWeb,
    private val ui: TabNavigationUi,
    private val loadUrlInTab: (Long, String, String) -> Unit,
) {
    /**
     * Adds an https scheme to a url that has none.
     * @param url the raw url.
     */
    private fun ensureHttpScheme(url: String): String =
        if (url.startsWith(HTTP_SCHEME_PREFIX) || url.startsWith(HTTPS_SCHEME_PREFIX)) {
            url
        } else {
            "https://$url"
        }

    /**
     * Resets the shared tab switch state after switching tabs.
     */
    private fun finishTabSwitch() {
        ui.setEditingAddress(false)
        ui.setToolbarsHidden(false)
        ui.collapsePillPanel()
        state.onPersistTabs()
        ui.setNavigateEvent(NoxRoute.Browser)
    }

    /**
     * Finds an existing tab that can serve a url, exact url first, then same domain.
     * @param cleanUrl the normalized url.
     * @param dom the url domain.
     * @param incognitoMode the incognito mode to match.
     */
    private fun findSwitchableTab(
        cleanUrl: String,
        dom: String,
        incognitoMode: Boolean,
    ): BrowserTab? =
        state.tabs.value.firstOrNull {
            !it.isHomepage && it.url == cleanUrl && it.isIncognito == incognitoMode
        } ?: state.tabs.value.firstOrNull {
            !it.isHomepage && it.domain == dom && it.isIncognito == incognitoMode
        }

    /**
     * Switches to an existing tab for a url, true when a tab was switched to.
     * @param cleanUrl the normalized url.
     * @param dom the url domain.
     * @param title the fallback title.
     * @param incognitoMode the incognito mode to match.
     */
    private fun switchToExistingTab(
        cleanUrl: String,
        dom: String,
        title: String? = null,
        incognitoMode: Boolean,
    ): Boolean {
        val match = findSwitchableTab(cleanUrl, dom, incognitoMode) ?: return false
        state.activeTabId.value = match.id
        if (match.url != cleanUrl) {
            loadUrlInTab(match.id, cleanUrl, title ?: dom)
        }
        finishTabSwitch()
        return true
    }

    /**
     * Finds the reusable homepage tab for a url, or null when there is none.
     * @param forceNewTab whether a new tab is forced.
     * @param incognitoMode the incognito mode to match.
     */
    private fun reusableHomepageTab(forceNewTab: Boolean, incognitoMode: Boolean): BrowserTab? {
        if (forceNewTab) {
            return null
        }
        return state.activeTab.value?.takeIf { it.isHomepage && it.isIncognito == incognitoMode }
    }

    /**
     * Resets the shared state after reusing the homepage tab for a url.
     */
    private fun finishHomepageReuse() {
        ui.setEditingAddress(false)
        ui.setToolbarsHidden(false)
        ui.collapsePillPanel()
        ui.setNavigateEvent(NoxRoute.Browser)
    }

    /**
     * Creates a new loading tab for a url.
     * @param spec the new loading tab parameters.
     */
    public fun newLoadingTab(spec: NewLoadingTabSpec): BrowserTab =
        BrowserTab(
            id = state.nextTabId(),
            title = spec.title,
            url = spec.cleanUrl,
            domain = spec.dom,
            isHomepage = false,
            isIncognito = spec.incognitoMode,
            isDesktopSite = web.settings.value.desktopSiteGlobal,
            isLoading = true,
            progress = 10,
        )

    private fun openNewTabForUrl(
        cleanUrl: String,
        title: String? = null,
        dom: String,
        incognitoMode: Boolean,
    ) {
        val newTab = newLoadingTab(NewLoadingTabSpec(cleanUrl, title ?: dom, dom, incognitoMode))
        state.tabs.value = state.tabs.value + newTab
        state.activeTabId.value = newTab.id
        ui.setEditingAddress(false)
        ui.setToolbarsHidden(false)
        ui.collapsePillPanel()
        state.onPersistTabs()
        web.getWebViewPool()?.loadUrl(newTab, cleanUrl, web.effectiveSettings())
        ui.setNavigateEvent(NoxRoute.Browser)
    }

    /**
     * Opens the or switch to url.
     */
    public fun openOrSwitchToUrl(
        url: String,
        title: String? = null,
        forceNewTab: Boolean = false,
    ) {
        val cleanUrl = ensureHttpScheme(url)
        val dom = UrlHelper.extractDomain(cleanUrl)
        // SECURITY: a link opened from a private tab stays private. The pending drawer toggle
        // used to be the only source, so "open in new tab" turned a private page into a
        // persisted, normal-mode tab.
        val incognitoMode = web.pendingIncognito.value || state.activeTab.value?.isIncognito == true
        if (!forceNewTab && switchToExistingTab(cleanUrl, dom, title, incognitoMode)) {
            return
        }
        val reusedHomepage = reusableHomepageTab(forceNewTab, incognitoMode)
        if (reusedHomepage != null) {
            loadUrlInTab(reusedHomepage.id, cleanUrl, title ?: dom)
            finishHomepageReuse()
            return
        }
        openNewTabForUrl(cleanUrl, title, dom, incognitoMode)
    }
}
