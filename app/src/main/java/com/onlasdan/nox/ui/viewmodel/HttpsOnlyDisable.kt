package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.httpsOnlyRecoveryBlock
import com.onlasdan.nox.ui.state.withoutHttpsOnlyRecovery

/** Pushes the effective settings to every existing tab WebView. */
internal fun applyHttpsOnlyToPool(state: BrowserState, settings: NoxSettings) {
    state.webViewPool?.updateAllTabsSettings(state.tabsMutable.value, settings)
}

/**
 * Applies the settings after HTTPS-only is turned off: it clears the ephemeral
 * navigation state, removes the HTTPS-only error cards and retries every tab
 * whose block or failed upgrade has a recovery URL.
 */
internal fun applyDisabledHttpsOnly(state: BrowserState, tabAddressHandler: TabAddressHandler) {
    applyHttpsOnlyToPool(state, state.settings.value)
    state.webViewPool?.clearHttpsOnlyNavigationState()
    val tabs = state.tabsMutable.value
    val retries = tabs.mapNotNull { tab -> tab.httpsOnlyRecoveryBlock()?.let { tab.id to it.url } }
    state.tabsMutable.value = tabs.map { it.withoutHttpsOnlyRecovery() }
    state.persistTabs()
    retries.forEach { (tabId, url) ->
        if (state.webViewPool?.hasWebView(tabId) == true) {
            tabAddressHandler.loadUrlInTab(
                tabId = tabId,
                url = url,
                fallbackTitle = UrlHelper.extractDomain(url),
            )
        }
    }
}
