package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * The [NoxSettings] payload operations of [NoxRepository]: snapshots,
 * atomic updates, resets, and dynamic-color toggles.
 */
public interface SettingsOperations {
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
     * Updates the settings.
     * @param transform the transform.
     */
    public suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings)

    /**
     * Resets the settings.
     */
    public suspend fun resetSettings()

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

/** Implements [SettingsOperations] by delegating to [SettingsRepository]. */
internal class SettingsStore(private val settingsRepository: SettingsRepository) : SettingsOperations {
    override val settings: StateFlow<NoxSettings> = settingsRepository.settings
    override val dynamicColorEnabled: StateFlow<Boolean> = settingsRepository.dynamicColorEnabled

    override suspend fun getSettingsSnapshot(): NoxSettings = settingsRepository.getSettingsSnapshot()

    override suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        settingsRepository.updateSettings(transform)
    }

    override suspend fun resetSettings() {
        settingsRepository.resetSettings()
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        settingsRepository.setDynamicColorEnabled(enabled)
    }

    override suspend fun toggleDynamicColor(): Boolean = settingsRepository.toggleDynamicColor()
}
