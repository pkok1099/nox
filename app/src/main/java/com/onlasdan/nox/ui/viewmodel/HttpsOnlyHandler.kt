package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.screens.PrivacyHttpsOnlyActions
import com.onlasdan.nox.ui.state.httpsOnlyRecoveryBlock
import com.onlasdan.nox.webview.HttpsOnlyAllowlist
import com.onlasdan.nox.webview.HttpsOnlyOrigins
import kotlinx.coroutines.launch

/**
 * Owns explicit HTTPS-only actions: the global opt-in, the exact HTTP
 * allowlist, and the recovery actions of a blocked page.
 */
internal class HttpsOnlyHandler(
    private val state: BrowserState,
    private val tabAddressHandler: TabAddressHandler,
) {
    /** Returns the privacy-screen actions bound to the current settings snapshot. */
    public fun uiActions(currentlyEnabled: Boolean): PrivacyHttpsOnlyActions =
        PrivacyHttpsOnlyActions(
            onToggle = { setHttpsOnly(!currentlyEnabled) },
            onAddAllowlist = ::addAllowlist,
            onRemoveAllowlist = ::removeAllowlist,
        )

    /** Updates the opt-in flag; enabling re-checks the active HTTP page immediately. */
    public fun setHttpsOnly(enabled: Boolean) {
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(privacy = cfg.privacy.copy(httpsOnly = enabled))
            }
            applyToPool(state.settings.value)
            if (enabled) {
                reloadActiveHttpTab()
            }
        }
    }

    /** Adds one exact HTTP host entry after explicit user input. Invalid input is ignored. */
    public fun addAllowlist(rawInput: String) {
        val entry = HttpsOnlyAllowlist.parseInput(rawInput) ?: return
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    privacy =
                        cfg.privacy.copy(
                            httpAllowlist = (HttpsOnlyAllowlist.canonicalEntries(cfg) + entry).distinct(),
                        ),
                )
            }
            applyToPool(state.settings.value)
        }
    }

    /** Removes one exact HTTP host entry; other entries are untouched. */
    public fun removeAllowlist(entry: String) {
        val canonical = HttpsOnlyAllowlist.parseInput(entry) ?: return
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    privacy =
                        cfg.privacy.copy(
                            httpAllowlist =
                                HttpsOnlyAllowlist
                                    .canonicalEntries(cfg)
                                    .filterNot { it == canonical },
                        ),
                )
            }
            applyToPool(state.settings.value)
        }
    }

    /** Retries the blocked URL with one ephemeral grant that is not stored anywhere. */
    public fun openBlockedOnce() {
        val tab = state.activeTab.value ?: return
        val block = tab.httpsOnlyRecoveryBlock() ?: return
        tabAddressHandler.loadUrlInTab(
            tabId = tab.id,
            url = block.url,
            fallbackTitle = UrlHelper.extractDomain(block.url),
            onceHttpOrigin = HttpsOnlyOrigins.httpOriginEntry(block.url),
        )
    }

    /** Adds the blocked host to the allowlist after an explicit user action, then retries. */
    public fun allowBlockedHost() {
        val tab = state.activeTab.value ?: return
        val block = tab.httpsOnlyRecoveryBlock()?.takeIf { it.host.isNotBlank() && it.port > 0 } ?: return
        val entry = "${block.host}:${block.port}"
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(
                    privacy =
                        cfg.privacy.copy(
                            httpsOnly = true,
                            httpAllowlist = (HttpsOnlyAllowlist.canonicalEntries(cfg) + entry).distinct(),
                        ),
                )
            }
            applyToPool(state.settings.value)
            tabAddressHandler.loadUrlInTab(
                tabId = tab.id,
                url = block.url,
                fallbackTitle = UrlHelper.extractDomain(block.url),
            )
        }
    }

    /** Turns the opt-in off after the UI confirmation and reloads the blocked URL. */
    public fun disableAndReload() {
        val tab = state.activeTab.value
        val block = tab?.httpsOnlyRecoveryBlock()
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                cfg.copy(privacy = cfg.privacy.copy(httpsOnly = false))
            }
            applyToPool(state.settings.value)
            if (tab != null && block != null) {
                tabAddressHandler.loadUrlInTab(
                    tabId = tab.id,
                    url = block.url,
                    fallbackTitle = UrlHelper.extractDomain(block.url),
                )
            }
        }
    }

    private fun applyToPool(settings: NoxSettings) {
        state.webViewPool?.updateAllTabsSettings(state.tabsMutable.value, settings)
    }

    private fun reloadActiveHttpTab() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            return
        }
        if (tab.url.startsWith("http://", ignoreCase = true)) {
            tabAddressHandler.loadUrlInTab(
                tabId = tab.id,
                url = tab.url,
                fallbackTitle = UrlHelper.extractDomain(tab.url),
            )
        }
    }
}
