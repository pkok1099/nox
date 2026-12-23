package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.webview.HttpsOnlyAllowlist
import com.onlasdan.nox.webview.HttpsOnlyEnforcement
import kotlinx.coroutines.launch

/**
 * Toggles full screen and game mode, and opens the page info sheet.
 */
internal class UiModeHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /**
     * Toggles the full screen.
     */
    public fun toggleFullScreen() {
        val next = !state.isFullScreenMutable.value
        state.isFullScreenMutable.value = next
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Performs the exit full screen operation.
     */
    public fun exitFullScreen() {
        state.isFullScreenMutable.value = false
    }

    /**
     * Toggles the game mode.
     */
    public fun toggleGameMode() {
        val next = !state.isGameModeMutable.value
        state.isGameModeMutable.value = next
        state.isFullScreenMutable.value = next
        state.scope.launch { state.repository.setGameModeEnabled(next) }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        state.showToast(
            if (next) {
                state.localizedString(R.string.msg_game_mode_on)
            } else {
                state.localizedString(R.string.msg_game_mode_off)
            },
        )
    }

    /**
     * Opens the page info sheet.
     */
    public fun openPageInfoSheet() {
        val tab = state.activeTab.value ?: return
        sheetHandler.pushSheet(pageInfoSheet(tab = tab, cfg = state.settings.value))
    }

    private fun pageInfoSheet(tab: BrowserTab, cfg: NoxSettings): NoxSheet.PageInfoSheet {
        val overrideBlock = cfg.siteConfigOverrides[tab.domain.lowercase()]?.adBlocking
        val effectiveBlock = overrideBlock ?: (cfg.adBlockingEnabled || cfg.siteConfig.adBlocking)
        val tabBlocked = state.networkBufferHandler.tabBlockedCounts.value[tab.id] ?: 0
        val isHttps = tab.url.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        val sslBypass = HttpsOnlyEnforcement.allowTlsBypass(cfg)
        return NoxSheet.PageInfoSheet(
            pageTitle = tab.title,
            url = tab.url.ifBlank { "nox://home" },
            domain = tab.domain,
            isHttps = isHttps,
            blockedCount = tabBlocked,
            sessionBlockedCount = state.blockedSessionCountMutable.value,
            isAdBlockActive = effectiveBlock,
            httpsOnlyEnabled = cfg.privacy.httpsOnly,
            httpAllowlisted = HttpsOnlyAllowlist.contains(tab.url, cfg),
            sslBypass = isHttps && sslBypass,
            sslBypassBlocked = isHttps && cfg.advanced.ignoreSslWarnings && !sslBypass,
            blocked = tab.httpsOnlyBlock != null,
            upgradeFailed = tab.httpsOnlyUpgradeFailed,
        )
    }
}
