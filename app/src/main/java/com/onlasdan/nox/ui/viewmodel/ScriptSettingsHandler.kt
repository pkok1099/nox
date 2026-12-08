package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.launch

/**
 * Toggles user scripts and their update interval.
 */
internal class ScriptSettingsHandler(private val state: BrowserState) {
    /**
     * Toggles the scripts enabled.
     */
    public fun toggleScriptsEnabled() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(scriptsEnabled = !it.scriptsEnabled) }
        }
    }

    /**
     * Performs the cycle scripts update interval operation.
     */
    public fun cycleScriptsUpdateInterval() {
        val options = listOf("Every day", "Every 3 days", "Every week", "Manual")
        state.scope.launch {
            state.repository.updateSettings { cfg ->
                val idx = options.indexOf(cfg.scriptsUpdateInterval).takeIf { it >= 0 } ?: 0
                cfg.copy(scriptsUpdateInterval = options[(idx + 1) % options.size])
            }
        }
    }
}
