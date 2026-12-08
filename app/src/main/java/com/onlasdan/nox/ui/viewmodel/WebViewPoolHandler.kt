package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.launch

/**
 * Attaches and detaches the WebView pool.
 */
internal class WebViewPoolHandler(private val state: BrowserState) {
    /**
     * Performs the attach web view pool operation.
     * @param pool the pool.
     */
    public fun attachWebViewPool(pool: WebViewPool) {
        state.webViewPool = pool
        val cfg = state.effectiveSettings()
        pool.applyNetworkSettings(cfg)
        pool.updateAllTabsSettings(state.tabsMutable.value, cfg)
        pool.updateUserScripts(state.userScripts.value)
        state.scope.launch {
            state.adBlockerRebuildHandler.rebuildAdBlockerAsync(cfg, state.adFilterSubscriptions.value)
        }
    }

    /**
     * Performs the detach web view pool operation.
     */
    public fun detachWebViewPool() {
        state.webViewPool = null
    }
}
