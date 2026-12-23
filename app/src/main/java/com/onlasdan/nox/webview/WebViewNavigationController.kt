package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab

/** Loads, navigates, and searches inside a tab's WebView. */
internal class WebViewNavigationController(
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val settingsApplier: WebViewSettingsApplier,
    private val tabs: WebViewPoolTabs,
) : WebViewPoolNavigation {
    /**
     * Returns the url.
     */
    override fun loadUrl(
        tab: BrowserTab,
        url: String,
        settings: NoxSettings,
    ) {
        WebViewHttpsOnlyNavigation.loadTab(
            TabLoadArgs(
                deps =
                    NavigationDeps(
                        state = state,
                        callbacks = callbacks,
                        settingsApplier = settingsApplier,
                        tabs = tabs,
                    ),
                tab = tab,
                url = url,
                settings = settings,
            ),
        )
    }

    /** Loads [url] with one ephemeral HTTP-origin grant bound to this navigation only. */
    override fun loadUrlOnce(
        tab: BrowserTab,
        url: String,
        settings: NoxSettings,
    ) {
        WebViewHttpsOnlyNavigation.loadTab(
            TabLoadArgs(
                deps =
                    NavigationDeps(
                        state = state,
                        callbacks = callbacks,
                        settingsApplier = settingsApplier,
                        tabs = tabs,
                    ),
                tab = tab,
                url = url,
                settings = settings,
                onceOrigin = HttpsOnlyOrigins.httpOriginEntry(url),
            ),
        )
    }

    /**
     * Performs the reload operation.
     * @param tabId the tab id.
     */
    override fun reload(tabId: Long) {
        state.views[tabId]?.let { wv ->
            val isIncognito = !wv.settings.domStorageEnabled
            wv.settings.cacheMode = settingsApplier.resolveCacheMode(wv.context, isIncognito)
            WebViewHttpsOnlyNavigation.reload(
                policyBase(PolicyBaseArgs(state = state, callbacks = callbacks, tabId = tabId, webView = wv)),
            )
        }
    }

    /**
     * Returns whether can go back.
     * @param tabId the tab id.
     * @return the go back.
     */
    override fun canGoBack(tabId: Long): Boolean = state.views[tabId]?.canGoBack() == true

    /**
     * Returns the go back.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the back.
     */
    override fun goBack(tabId: Long, withoutReloading: Boolean): Boolean =
        navigateHistoryWithPolicy(
            HistoryPolicyNavigationArgs(
                state = state,
                callbacks = callbacks,
                settingsApplier = settingsApplier,
                tabId = tabId,
                withoutReloading = withoutReloading,
                forward = false,
                reload = { id -> reload(id) },
            ),
        )

    /**
     * Returns the go forward.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the forward.
     */
    override fun goForward(tabId: Long, withoutReloading: Boolean): Boolean =
        navigateHistoryWithPolicy(
            HistoryPolicyNavigationArgs(
                state = state,
                callbacks = callbacks,
                settingsApplier = settingsApplier,
                tabId = tabId,
                withoutReloading = withoutReloading,
                forward = true,
                reload = { id -> reload(id) },
            ),
        )

    /**
     * Returns the in page.
     * @param tabId the tab id.
     * @param query the query.
     */
    override fun findInPage(tabId: Long, query: String) {
        val wv = state.views[tabId] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            callbacks.onFindResult(tabId, 0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    /**
     * Returns the next.
     * @param tabId the tab id.
     * @param forward the forward.
     */
    override fun findNext(tabId: Long, forward: Boolean) {
        state.views[tabId]?.findNext(forward)
    }

    /**
     * Deletes the find.
     * @param tabId the tab id.
     */
    override fun clearFind(tabId: Long) {
        state.views[tabId]?.clearMatches()
    }
}
