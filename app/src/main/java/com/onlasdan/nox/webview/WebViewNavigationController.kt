package com.onlasdan.nox.webview

import android.webkit.WebSettings
import android.webkit.WebView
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
        val wv = tabs.getOrCreateWebView(tab, settings)
        wv.onResume()
        wv.settings.cacheMode = settingsApplier.resolveCacheMode(wv.context, tab.isIncognito)
        clearPreviousPageIfNeeded(wv, url)
        loadUrlWithPrivacyHeaders(wv, url, settings)
    }

    /**
     * Clears the page currently shown by the WebView with about:blank before
     * loading a different URL, so the previous page (e.g. A after A -> Home
     * -> B) does not flash while the new page loads. Skipped when the view
     * is fresh/blank or the target is the same URL, so reloads and fresh
     * tabs do not get a white flash.
     */
    private fun clearPreviousPageIfNeeded(wv: WebView, url: String) {
        val currentUrl = wv.url
        if (currentUrl.isNullOrBlank() || currentUrl == ABOUT_BLANK_URL || currentUrl == url) {
            return
        }
        wv.loadUrl(ABOUT_BLANK_URL)
    }

    /**
     * Performs the reload operation.
     * @param tabId the tab id.
     */
    override fun reload(tabId: Long) {
        state.views[tabId]?.let { wv ->
            val isIncognito = !wv.settings.domStorageEnabled
            wv.settings.cacheMode = settingsApplier.resolveCacheMode(wv.context, isIncognito)
            wv.reload()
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
    override fun goBack(tabId: Long, withoutReloading: Boolean): Boolean {
        val wv = state.views[tabId] ?: return false
        val isIncognito = !wv.settings.domStorageEnabled
        return if (wv.canGoBack()) {
            wv.settings.cacheMode =
                if (withoutReloading && !isIncognito) {
                    WebSettings.LOAD_CACHE_ELSE_NETWORK
                } else {
                    settingsApplier.resolveCacheMode(wv.context, isIncognito)
                }
            wv.goBack()
            if (!withoutReloading) {
                wv.postDelayed({ wv.reload() }, RELOAD_DELAY_MS)
            } else {
                wv.postDelayed({
                    wv.settings.cacheMode = settingsApplier.resolveCacheMode(wv.context, isIncognito)
                }, CACHE_MODE_RESTORE_DELAY_MS)
            }
            true
        } else {
            false
        }
    }

    /**
     * Returns the go forward.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the forward.
     */
    override fun goForward(tabId: Long, withoutReloading: Boolean): Boolean {
        val wv = state.views[tabId] ?: return false
        val isIncognito = !wv.settings.domStorageEnabled
        return if (wv.canGoForward()) {
            wv.settings.cacheMode =
                if (withoutReloading && !isIncognito) {
                    WebSettings.LOAD_CACHE_ELSE_NETWORK
                } else {
                    settingsApplier.resolveCacheMode(wv.context, isIncognito)
                }
            wv.goForward()
            if (!withoutReloading) {
                wv.postDelayed({ wv.reload() }, RELOAD_DELAY_MS)
            } else {
                wv.postDelayed({
                    wv.settings.cacheMode = settingsApplier.resolveCacheMode(wv.context, isIncognito)
                }, CACHE_MODE_RESTORE_DELAY_MS)
            }
            true
        } else {
            false
        }
    }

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
