package com.onlasdan.nox.data.repository

import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock

/**
 * The simple scalar key-value preferences operations of [SettingsRepository]:
 * the [AppPreferences] snapshot and its individual setters.
 */
public interface AppPreferencesOperations {
    /**
     * The current app preferences as a flow.
     */
    public val appPreferences: StateFlow<AppPreferences>

    /**
     * Returns a snapshot of the app preferences snapshot.
     * @return the app preferences snapshot.
     */
    public suspend fun getAppPreferencesSnapshot(): AppPreferences

    /**
     * Sets the read aloud speech rate.
     * @param rate the rate.
     */
    public suspend fun setReadAloudSpeechRate(rate: Float)

    /**
     * Sets the game mode enabled.
     * @param enabled the enabled.
     */
    public suspend fun setGameModeEnabled(enabled: Boolean)

    /**
     * Sets the last active tab id.
     * @param tabId the tab id.
     */
    public suspend fun setLastActiveTabId(tabId: Long?)

    /**
     * Increments the ads blocked.
     * @param delta the delta.
     */
    public suspend fun incrementAdsBlocked(delta: Long = 1L)

    /**
     * Sets the last filter update at.
     * @param timestampMs the timestamp ms.
     */
    public suspend fun setLastFilterUpdateAt(timestampMs: Long)

    /**
     * Sets the last script update at.
     * @param timestampMs the timestamp ms.
     */
    public suspend fun setLastScriptUpdateAt(timestampMs: Long)
}

/**
 * The device-local next-launch cleanup scheduling operations of
 * [SettingsRepository]. This state is never part of a backup or WebDAV sync.
 */
public interface NextLaunchCleanupPreferencesOperations {
    /**
     * Sets whether the opt-in next-launch cache cleanup is enabled.
     * @param enabled the enabled.
     */
    public suspend fun setNextLaunchCleanupEnabled(enabled: Boolean)

    /**
     * Sets the next-launch cleanup interval in days. Only 1, 3 and 7 are
     * stored; any other value is ignored.
     * @param days the interval days.
     */
    public suspend fun setNextLaunchCleanupIntervalDays(days: Int)

    /**
     * Sets the device-local last successful next-launch cleanup time and marks
     * the stored timestamp as a real cleanup.
     * @param timestampMs the timestamp ms.
     */
    public suspend fun setLastNextLaunchCleanupAt(timestampMs: Long)

    /**
     * Sets the device-local next-launch cleanup timestamp and whether it is a
     * successful cleanup or the first-run baseline seed.
     * @param timestampMs the timestamp ms.
     * @param cleared whether a cleanup really ran.
     */
    public suspend fun setNextLaunchCleanupRun(timestampMs: Long, cleared: Boolean)
}

/** Implements [AppPreferencesOperations] over the shared [SettingsState]. */
internal class AppPreferencesStore(private val state: SettingsState) : AppPreferencesOperations {
    override val appPreferences: StateFlow<AppPreferences> = state.appPreferencesFlow.asStateFlow()

    override suspend fun getAppPreferencesSnapshot(): AppPreferences {
        val prefs = state.safeData.first()
        state.publishFromPreferences(prefs)
        state.isLoadedFlow.value = true
        return state.decodeAppPreferences(prefs)
    }

    override suspend fun setReadAloudSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)
        state.editSerialized { it[SettingsRepository.Keys.READ_ALOUD_SPEECH_RATE] = clamped }
    }

    override suspend fun setGameModeEnabled(enabled: Boolean) {
        state.editSerialized { it[SettingsRepository.Keys.GAME_MODE_ENABLED] = enabled }
    }

    override suspend fun setLastActiveTabId(tabId: Long?) {
        state.writeMutex.withLock {
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    if (tabId == null) {
                        prefs.remove(SettingsRepository.Keys.LAST_ACTIVE_TAB_ID)
                    } else {
                        prefs[SettingsRepository.Keys.LAST_ACTIVE_TAB_ID] = tabId
                    }
                }
            state.publishFromPreferences(resultingPrefs)
        }
    }

    override suspend fun incrementAdsBlocked(delta: Long) {
        if (delta <= 0L) {
            return
        }
        state.writeMutex.withLock {
            val resultingPrefs =
                state.dataStore.edit { prefs ->
                    val current = prefs[SettingsRepository.Keys.TOTAL_ADS_BLOCKED] ?: 0L
                    prefs[SettingsRepository.Keys.TOTAL_ADS_BLOCKED] = current + delta
                }
            state.publishFromPreferences(resultingPrefs)
        }
    }

    override suspend fun setLastFilterUpdateAt(timestampMs: Long) {
        state.editSerialized { it[SettingsRepository.Keys.LAST_FILTER_UPDATE_AT] = timestampMs }
    }

    override suspend fun setLastScriptUpdateAt(timestampMs: Long) {
        state.editSerialized { it[SettingsRepository.Keys.LAST_SCRIPT_UPDATE_AT] = timestampMs }
    }
}

/** Implements [NextLaunchCleanupPreferencesOperations] over the shared [SettingsState]. */
internal class NextLaunchCleanupPreferencesStore(private val state: SettingsState) :
    NextLaunchCleanupPreferencesOperations {
    override suspend fun setNextLaunchCleanupEnabled(enabled: Boolean) {
        state.editSerialized { it[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_ENABLED] = enabled }
    }

    override suspend fun setNextLaunchCleanupIntervalDays(days: Int) {
        if (days !in NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS) {
            return
        }
        state.editSerialized { it[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS] = days }
    }

    override suspend fun setLastNextLaunchCleanupAt(timestampMs: Long) {
        setNextLaunchCleanupRun(timestampMs, cleared = true)
    }

    override suspend fun setNextLaunchCleanupRun(timestampMs: Long, cleared: Boolean) {
        state.editSerialized {
            it[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_LAST_AT] = timestampMs
            it[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_LAST_RUN_CLEARED] = cleared
        }
    }
}
