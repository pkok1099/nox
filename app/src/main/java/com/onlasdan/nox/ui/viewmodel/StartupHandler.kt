package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch

/**
 * Restores tabs and preferences on startup and starts background updates.
 */
internal class StartupHandler(
    private val state: BrowserState,
    private val tabRestoreHandler: TabRestoreHandler,
    private val adFilterSubscriptionHandler: AdFilterSubscriptionHandler,
    private val suggestionHandler: SuggestionHandler,
    private val nextLaunchCleanupHandler: NextLaunchCleanupHandler,
) {
    /**
     * Restores tabs and preferences and starts background updates.
     */
    public fun start() {
        tabRestoreHandler.restoreTabsOnStartup()
        restoreAppPreferencesOnStartup()
        state.cacheHandler.refreshCacheSize()
        adFilterSubscriptionHandler.startPeriodicFilterAutoUpdate()
        observeSettingsForPool()
        state.scope.launch {
            combine(state.settings, state.adFilterSubscriptions) { cfg, subs -> cfg to subs }
                .collect { (cfg, subs) ->
                    state.adBlockerRebuildHandler.rebuildAdBlockerAsync(cfg, subs)
                }
        }
        state.scope.launch {
            state.userScripts.collect { list ->
                state.webViewPool?.updateUserScripts(list)
            }
        }
        suggestionHandler.startRemoteFetch()
        scheduleNextLaunchCleanupWhenReady()
    }

    /**
     * Runs the opt-in next-launch cache cleanup once per cold start, after the
     * settings and the tab restore finished and without blocking the UI. The
     * cleanup itself rechecks its guards and only writes the timestamp after a
     * successful clear.
     */
    private fun scheduleNextLaunchCleanupWhenReady() {
        state.scope.launch {
            combine(
                state.repository.settingsLoaded,
                state.tabsRestoreCompletedFlow,
            ) { settingsLoaded, tabsRestored -> settingsLoaded && tabsRestored }
                .filter { it }
                .take(1)
                .collect { nextLaunchCleanupHandler.runOnce() }
        }
    }

    private fun observeSettingsForPool() {
        state.scope.launch {
            combine(state.settings, state.systemDarkMode) { cfg, _ ->
                state.effectiveSettings(cfg)
            }.collect { cfg ->
                state.webViewPool?.updateAllTabsSettings(state.tabsMutable.value, cfg)
                state.webViewPool?.applyNetworkSettings(cfg)
            }
        }
    }

    private fun restoreAppPreferencesOnStartup() {
        state.scope.launch {
            val prefs = state.repository.getAppPreferencesSnapshot()
            state.readAloudEngine.setSpeechRate(prefs.readAloudSpeechRate)
            if (prefs.gameModeEnabled) {
                state.isGameModeMutable.value = true
                state.isFullScreenMutable.value = true
            }
        }
    }
}
