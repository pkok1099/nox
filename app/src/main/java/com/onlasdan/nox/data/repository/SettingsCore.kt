package com.onlasdan.nox.data.repository

import androidx.datastore.preferences.core.edit
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock

/**
 * The [NoxSettings] payload operations of [SettingsRepository]: snapshots,
 * atomic updates, resets, and dynamic-color toggles.
 */
public interface SettingsCoreOperations {
    /**
     * The current settings as a flow.
     */
    public val settings: StateFlow<NoxSettings>

    /**
     * The current dynamic color enabled as a flow.
     */
    public val dynamicColorEnabled: StateFlow<Boolean>

    /**
     * Returns a snapshot of the settings snapshot.
     * @return the settings snapshot.
     */
    public suspend fun getSettingsSnapshot(): NoxSettings

    /**
     * Atomically reads the latest persisted [NoxSettings], applies [transform], writes the
     * result to DataStore, and updates the shared [StateFlow]s.
     */
    public suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings)

    /**
     * Updates the settings and return.
     * @param transform the transform.
     * @return the settings and return.
     */
    public suspend fun updateSettingsAndReturn(transform: (NoxSettings) -> NoxSettings): NoxSettings

    /**
     * Resets the settings.
     * @return the settings.
     */
    public suspend fun resetSettings(): NoxSettings

    /**
     * Sets the dynamic color enabled.
     * @param enabled the enabled.
     */
    public suspend fun setDynamicColorEnabled(enabled: Boolean)

    /**
     * Toggles the dynamic color.
     * @return the dynamic color.
     */
    public suspend fun toggleDynamicColor(): Boolean
}

/** Implements [SettingsCoreOperations] over the shared [SettingsState]. */
internal class SettingsCore(private val state: SettingsState) : SettingsCoreOperations {
    override val settings: StateFlow<NoxSettings> = state.settingsFlow.asStateFlow()
    override val dynamicColorEnabled: StateFlow<Boolean> = state.dynamicColorFlow.asStateFlow()

    override suspend fun getSettingsSnapshot(): NoxSettings {
        val prefs = state.safeData.first()
        state.publishFromPreferences(prefs)
        state.isLoadedFlow.value = true
        return state.decodeSettings(prefs)
    }

    override suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        updateSettingsAndReturn(transform)
    }

    override suspend fun updateSettingsAndReturn(transform: (NoxSettings) -> NoxSettings): NoxSettings =
        state.writeMutex.withLock {
            var committed = state.settingsFlow.value
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    val current = state.decodeSettings(prefs)
                    val updated = transform(current)
                    committed = state.writeSettings(prefs, updated)
                }
            state.publishFromPreferences(resultingPrefs)
            committed
        }

    override suspend fun resetSettings(): NoxSettings =
        state.writeMutex.withLock {
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_ENABLED] = false
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_USER_SET] = false
                    state.writeSettings(prefs, NoxSettings())
                }
            state.publishFromPreferences(resultingPrefs)
            state.settingsFlow.value
        }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        state.writeMutex.withLock {
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_ENABLED] = enabled
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_USER_SET] = true
                    val current = state.decodeSettings(prefs).copy(dynamicColorEnabled = enabled)
                    state.writeSettings(prefs, current)
                }
            state.publishFromPreferences(resultingPrefs)
        }
    }

    override suspend fun toggleDynamicColor(): Boolean =
        state.writeMutex.withLock {
            var next = false
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    next = !state.resolveDynamicColor(prefs)
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_ENABLED] = next
                    prefs[SettingsRepository.Keys.DYNAMIC_COLOR_USER_SET] = true
                    val current = state.decodeSettings(prefs).copy(dynamicColorEnabled = next)
                    state.writeSettings(prefs, current)
                }
            state.publishFromPreferences(resultingPrefs)
            next
        }
}
