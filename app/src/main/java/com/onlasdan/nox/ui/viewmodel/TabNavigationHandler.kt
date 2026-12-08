package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.ui.state.NoxRoute

/**
 * Navigates back, forward, home and reloads within the active tab.
 */
internal class TabNavigationHandler(
    private val state: BrowserState,
    private val tabAddressHandler: TabAddressHandler,
    private val tabOpenHandler: TabOpenHandler,
) {
    /**
     * Performs the navigate back in tab operation.
     */
    public fun navigateBackInTab() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage) {
            return
        }
        val withoutReload =
            state.settings.value
                .effectiveSiteConfigFor(tab.domain)
                .goBackWithoutReloading
        val wentBack = state.webViewPool?.goBack(tab.id, withoutReloading = withoutReload) == true
        if (!wentBack) {
            // Return to homepage instead of closing the app on the first visited page
            tabAddressHandler.resetTabToHomepage(tab)
        }
    }

    /**
     * Performs the navigate forward in tab operation.
     */
    public fun navigateForwardInTab() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage) {
            tabAddressHandler.goForwardFromHomepage(tab)
            return
        }
        val withoutReload =
            state.settings.value
                .effectiveSiteConfigFor(tab.domain)
                .goBackWithoutReloading
        state.webViewPool?.goForward(tab.id, withoutReloading = withoutReload)
    }

    /**
     * Performs the reload active tab operation.
     */
    public fun reloadActiveTab() {
        val tab = state.activeTab.value ?: return
        if (!tab.isHomepage && tab.url.isNotBlank()) {
            state.webViewPool?.reload(tab.id)
        }
    }

    /**
     * Performs the go home for active tab operation.
     */
    public fun goHomeForActiveTab() {
        val cfg = state.settings.value
        state.collapsePillPanel()
        when (cfg.homepageMode) {
            HomepageMode.BOOKMARKS -> {
                state.navigateEventMutable.value = NoxRoute.Bookmarks
            }

            HomepageMode.WEBPAGE -> {
                val url = cfg.customHomepageUrl.ifBlank { "https://developer.android.com" }
                tabOpenHandler.openOrSwitchToUrl(url)
            }

            else -> {
                tabAddressHandler.parkActiveTabAtHomepage()
                state.navigateEventMutable.value = NoxRoute.Browser
            }
        }
    }
}
