package com.onlasdan.nox.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val DATASTORE_NAME = "nox_settings"

internal val Context.noxDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATASTORE_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Simple scalar key-value preferences persisted independently of the full [NoxSettings] payload.
 */
public data class AppPreferences(
    /**
     * The read aloud speech rate of the app preferences.
     */
    val readAloudSpeechRate: Float = 1.0f,
    /**
     * Whether it has game mode enabled.
     */
    val gameModeEnabled: Boolean = false,
    /**
     * The last active tab id of the app preferences.
     */
    val lastActiveTabId: Long? = null,
    /**
     * The total ads blocked of the app preferences.
     */
    val totalAdsBlocked: Long = 0L,
    /**
     * The last filter update at of the app preferences.
     */
    val lastFilterUpdateAt: Long = 0L,
    /**
     * The last script update at of the app preferences.
     */
    val lastScriptUpdateAt: Long = 0L,
    /**
     * Whether the opt-in next-launch cache cleanup is enabled.
     *
     * This scheduling state is device-local and is never part of a backup or
     * WebDAV sync.
     */
    val nextLaunchCleanupEnabled: Boolean = false,
    /**
     * The stored next-launch cleanup interval, in days. Only 1, 3 and 7 are
     * valid; an invalid stored value keeps the cleanup disabled.
     */
    val nextLaunchCleanupIntervalDays: Int = 7,
    /**
     * The device-local epoch time of the last successful next-launch cleanup,
     * or the baseline seed when [nextLaunchCleanupLastRunCleared] is false.
     *
     * This timestamp is never part of a backup or WebDAV sync.
     */
    val lastNextLaunchCleanupAt: Long = 0L,
    /**
     * Whether [lastNextLaunchCleanupAt] records a successful cleanup rather
     * than the first-run baseline seed.
     *
     * This flag is never part of a backup or WebDAV sync.
     */
    val nextLaunchCleanupLastRunCleared: Boolean = false,
)

/**
 * Single source of truth for all Jetpack Preferences DataStore reads and writes.
 *
 * Exposes shared [StateFlow] instances ([settings], [dynamicColorEnabled], [appPreferences])
 * so every UI layer observes the exact same state stream, and serializes all mutations behind
 * a shared mutex to eliminate read-modify-write race conditions when multiple settings are
 * toggled concurrently. The operations live in [SettingsCore], [AppPreferencesStore],
 * [KeyValueReadStore] and [KeyValueWriteStore] over the shared [SettingsState].
 */
public class SettingsRepository private constructor(
    dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val state: SettingsState = SettingsState(dataStore),
) : SettingsCoreOperations by SettingsCore(state),
    AppPreferencesOperations by AppPreferencesStore(state),
    NextLaunchCleanupPreferencesOperations by NextLaunchCleanupPreferencesStore(state),
    KeyValueReadOperations by KeyValueReadStore(state),
    KeyValueWriteOperations by KeyValueWriteStore(state) {
    /**
     * The keys singleton.
     */
    public object Keys {
        /**
         * The schema version.
         */
        public val SCHEMA_VERSION: Preferences.Key<Int> = intPreferencesKey("schema_version")

        /**
         * The settings json.
         */
        public val SETTINGS_JSON: Preferences.Key<String> = stringPreferencesKey("nox_settings_json")

        // Mirrored typed keys for core user settings (lightweight direct observation)

        /**
         * The follow system dark mode.
         */
        public val FOLLOW_SYSTEM_DARK_MODE: Preferences.Key<Boolean> = booleanPreferencesKey("follow_system_dark_mode")

        /**
         * The night mode.
         */
        public val NIGHT_MODE: Preferences.Key<Boolean> = booleanPreferencesKey("night_mode")

        /**
         * The dynamic color enabled.
         */
        public val DYNAMIC_COLOR_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("dynamic_color_enabled")

        /**
         * The dynamic color user set.
         */
        public val DYNAMIC_COLOR_USER_SET: Preferences.Key<Boolean> = booleanPreferencesKey("dynamic_color_user_set")

        /**
         * The ad blocking enabled.
         */
        public val AD_BLOCKING_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("ad_blocking_enabled")

        /**
         * The scripts enabled.
         */
        public val SCRIPTS_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("scripts_enabled")

        /**
         * Whether show images.
         */
        public val SHOW_IMAGES: Preferences.Key<Boolean> = booleanPreferencesKey("show_images")

        /**
         * The desktop site global.
         */
        public val DESKTOP_SITE_GLOBAL: Preferences.Key<Boolean> = booleanPreferencesKey("desktop_site_global")

        /**
         * The search engine name.
         */
        public val SEARCH_ENGINE_NAME: Preferences.Key<String> = stringPreferencesKey("search_engine_name")

        /**
         * The language.
         */
        public val LANGUAGE: Preferences.Key<String> = stringPreferencesKey("language")

        /**
         * The font choice.
         */
        public val FONT_CHOICE: Preferences.Key<String> = stringPreferencesKey("font_choice")

        /**
         * The translate target lang.
         */
        public val TRANSLATE_TARGET_LANG: Preferences.Key<String> = stringPreferencesKey("translate_target_lang")

        /**
         * The dns provider.
         */
        public val DNS_PROVIDER: Preferences.Key<String> = stringPreferencesKey("dns_provider")

        // Simple key-value runtime/session preferences

        /**
         * The read aloud speech rate.
         */
        public val READ_ALOUD_SPEECH_RATE: Preferences.Key<Float> = floatPreferencesKey("read_aloud_speech_rate")

        /**
         * The game mode enabled.
         */
        public val GAME_MODE_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("game_mode_enabled")

        /**
         * The last active tab id.
         */
        public val LAST_ACTIVE_TAB_ID: Preferences.Key<Long> = longPreferencesKey("last_active_tab_id")

        /**
         * The total ads blocked.
         */
        public val TOTAL_ADS_BLOCKED: Preferences.Key<Long> = longPreferencesKey("total_ads_blocked")

        /**
         * The last filter update at.
         */
        public val LAST_FILTER_UPDATE_AT: Preferences.Key<Long> = longPreferencesKey("last_filter_update_at")

        /**
         * The last script update at.
         */
        public val LAST_SCRIPT_UPDATE_AT: Preferences.Key<Long> = longPreferencesKey("last_script_update_at")

        /**
         * The device-local next-launch cleanup opt-in. Never exported.
         */
        public val NEXT_LAUNCH_CLEANUP_ENABLED: Preferences.Key<Boolean> =
            booleanPreferencesKey("next_launch_cleanup_enabled")

        /**
         * The device-local next-launch cleanup interval in days. Never exported.
         */
        public val NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS: Preferences.Key<Int> =
            intPreferencesKey("next_launch_cleanup_interval_days")

        /**
         * The device-local last successful next-launch cleanup epoch time. Never exported.
         */
        public val NEXT_LAUNCH_CLEANUP_LAST_AT: Preferences.Key<Long> =
            longPreferencesKey("next_launch_cleanup_last_at")

        /**
         * Whether the local next-launch cleanup timestamp is a real cleanup
         * instead of the first-run baseline seed. Never exported.
         */
        public val NEXT_LAUNCH_CLEANUP_LAST_RUN_CLEARED: Preferences.Key<Boolean> =
            booleanPreferencesKey("next_launch_cleanup_last_run_cleared")
    }

    /**
     * The current is loaded as a flow.
     */
    public val isLoaded: StateFlow<Boolean> = state.isLoadedFlow.asStateFlow()

    init {
        scope.launch {
            state.safeData.collect { prefs ->
                state.publishFromPreferences(prefs)
                if (!state.isLoadedFlow.value) {
                    state.isLoadedFlow.value = true
                }
            }
        }
    }

    /**
     * The companion object.
     */
    public companion object {
        @Volatile
        private var instance: SettingsRepository? = null

        /**
         * Returns the instance.
         * @param context the context.
         * @return the instance.
         */
        public fun getInstance(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(
                    dataStore = context.applicationContext.noxDataStore,
                ).also { instance = it }
            }
    }
}
