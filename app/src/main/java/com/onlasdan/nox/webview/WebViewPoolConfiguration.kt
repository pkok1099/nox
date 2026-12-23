package com.onlasdan.nox.webview

import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab

/** Implements the configuration surface of a WebViewPool by delegating to its collaborators. */
internal class WebViewPoolConfigurationDelegate(
    private val state: WebViewPoolState,
    private val settingsApplier: WebViewSettingsApplier,
    private val networkConfigurator: WebViewNetworkConfigurator,
) : WebViewPoolConfiguration {
    /**
     * Updates the ad blocker.
     */
    override fun updateAdBlocker(
        enabled: Boolean,
        includeBuiltin: Boolean,
        customFilters: List<String>,
        customCosmeticByDomain: Map<String, List<String>>,
        subscriptionRulesTexts: List<String>,
    ) {
        state.adBlocker.rebuild(
            enabled = enabled,
            includeBuiltin = includeBuiltin,
            customFilters = customFilters,
            customCosmeticByDomain = customCosmeticByDomain,
            subscriptionRulesTexts = subscriptionRulesTexts,
        )
    }

    /**
     * Returns the total ad rules.
     * @return the ad rules.
     */
    override fun totalAdRules(): Int = state.adBlocker.totalActiveRules()

    /**
     * Updates the user scripts.
     * @param scripts the scripts.
     */
    override fun updateUserScripts(scripts: List<UserScriptEntity>) {
        state.activeScripts = scripts.filter { it.enabled }
    }

    /**
     * Applies the settings.
     */
    override fun applySettings(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    ) {
        settingsApplier.applySettings(webView, tab, settings)
    }

    /**
     * Updates the all tabs settings.
     * @param tabs the tabs.
     * @param settings the settings.
     */
    override fun updateAllTabsSettings(tabs: List<BrowserTab>, settings: NoxSettings) {
        state.currentSettings = settings
        tabs.forEach { tab ->
            state.views[tab.id]?.let { wv -> settingsApplier.applySettings(wv, tab, settings) }
        }
    }

    /**
     * Clears all ephemeral HTTPS-only navigation state after the policy is turned off.
     */
    override fun clearHttpsOnlyNavigationState() {
        state.clearHttpsOnlyNavigationState()
    }

    /**
     * Applies the network settings.
     * @param settings the settings.
     */
    override fun applyNetworkSettings(settings: NoxSettings) {
        networkConfigurator.applyNetworkSettings(settings)
    }

    /**
     * Applies the proxy.
     */
    override fun applyProxy(
        enabled: Boolean,
        host: String,
        port: Int,
    ) {
        networkConfigurator.applyNetworkSettings(
            state.currentSettings.copy(proxyEnabled = enabled, proxyHost = host, proxyPort = port),
        )
    }

    /**
     * Deletes the web data.
     */
    override fun clearWebData(
        cache: Boolean,
        formData: Boolean,
        webStorage: Boolean,
        cookies: Boolean,
    ) {
        if (cache) {
            state.dohResolver.clearCache()
            state.views.values.forEach { it.clearCache(true) }
        }
        if (formData) {
            state.views.values.forEach { it.clearFormData() }
        }
        if (webStorage) {
            WebStorage.getInstance().deleteAllData()
        }
        if (cookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }
}

/** Implements the interaction surface of a WebViewPool. */
internal class WebViewPoolInteractionDelegate(private val state: WebViewPoolState) : WebViewPoolInteraction {
    /**
     * Performs the enable next native text selection operation.
     */
    override fun enableNextNativeTextSelection() {
        state.allowNextNativeLongPress = true
    }

    /**
     * Sets the scroll observer.
     * @param tabId the tab id.
     * @param observer the observer.
     * @param scrollY the scroll y.
     */
    override fun setScrollObserver(tabId: Long, observer: ((scrollX: Int, scrollY: Int) -> Unit)?) {
        if (observer == null) {
            state.scrollObservers.remove(tabId)
        } else {
            state.scrollObservers[tabId] = observer
        }
    }
}
