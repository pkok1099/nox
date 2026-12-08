package com.onlasdan.nox.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.onlasdan.nox.data.model.DEFAULT_CONTEXT_MENU_ITEMS
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private const val DATASTORE_NAME = "nox_settings"
private const val CURRENT_SCHEMA_VERSION = 2

private val Context.noxDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATASTORE_NAME,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Simple scalar key-value preferences persisted independently of the full [NoxSettings] payload.
 */
public data class AppPreferences(
    val readAloudSpeechRate: Float = 1.0f,
    val gameModeEnabled: Boolean = false,
    val lastActiveTabId: Long? = null,
    val totalAdsBlocked: Long = 0L,
    val lastFilterUpdateAt: Long = 0L,
    val lastScriptUpdateAt: Long = 0L,
)

/**
 * Single source of truth for all Jetpack Preferences DataStore reads and writes.
 *
 * Exposes shared [StateFlow] instances ([settings], [dynamicColorEnabled], [appPreferences])
 * so every UI layer observes the exact same state stream, and serializes all mutations behind
 * [writeMutex] to eliminate read-modify-write race conditions when multiple settings are toggled
 * concurrently.
 */
public class SettingsRepository private constructor(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    public object Keys {
        public val SCHEMA_VERSION: Preferences.Key<Int> = intPreferencesKey("schema_version")
        public val SETTINGS_JSON: Preferences.Key<String> = stringPreferencesKey("nox_settings_json")

        // Mirrored typed keys for core user settings (lightweight direct observation)
        public val FOLLOW_SYSTEM_DARK_MODE: Preferences.Key<Boolean> = booleanPreferencesKey("follow_system_dark_mode")
        public val NIGHT_MODE: Preferences.Key<Boolean> = booleanPreferencesKey("night_mode")
        public val DYNAMIC_COLOR_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("dynamic_color_enabled")
        public val DYNAMIC_COLOR_USER_SET: Preferences.Key<Boolean> = booleanPreferencesKey("dynamic_color_user_set")
        public val AD_BLOCKING_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("ad_blocking_enabled")
        public val SCRIPTS_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("scripts_enabled")
        public val SHOW_IMAGES: Preferences.Key<Boolean> = booleanPreferencesKey("show_images")
        public val DESKTOP_SITE_GLOBAL: Preferences.Key<Boolean> = booleanPreferencesKey("desktop_site_global")
        public val SEARCH_ENGINE_NAME: Preferences.Key<String> = stringPreferencesKey("search_engine_name")
        public val LANGUAGE: Preferences.Key<String> = stringPreferencesKey("language")
        public val FONT_CHOICE: Preferences.Key<String> = stringPreferencesKey("font_choice")
        public val TRANSLATE_TARGET_LANG: Preferences.Key<String> = stringPreferencesKey("translate_target_lang")
        public val DNS_PROVIDER: Preferences.Key<String> = stringPreferencesKey("dns_provider")

        // Simple key-value runtime/session preferences
        public val READ_ALOUD_SPEECH_RATE: Preferences.Key<Float> = floatPreferencesKey("read_aloud_speech_rate")
        public val GAME_MODE_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("game_mode_enabled")
        public val LAST_ACTIVE_TAB_ID: Preferences.Key<Long> = longPreferencesKey("last_active_tab_id")
        public val TOTAL_ADS_BLOCKED: Preferences.Key<Long> = longPreferencesKey("total_ads_blocked")
        public val LAST_FILTER_UPDATE_AT: Preferences.Key<Long> = longPreferencesKey("last_filter_update_at")
        public val LAST_SCRIPT_UPDATE_AT: Preferences.Key<Long> = longPreferencesKey("last_script_update_at")
    }

    private val writeMutex = Mutex()

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val safeData: Flow<Preferences> =
        dataStore.data
            .catch { cause ->
                if (cause is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw cause
                }
            }

    private val _settings = MutableStateFlow(NoxSettings())
    public val settings: StateFlow<NoxSettings> = _settings.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(false)
    public val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    private val _appPreferences = MutableStateFlow(AppPreferences())
    public val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    public val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        scope.launch {
            safeData.collect { prefs ->
                publishFromPreferences(prefs)
                if (!_isLoaded.value) {
                    _isLoaded.value = true
                }
            }
        }
    }

    public suspend fun getSettingsSnapshot(): NoxSettings {
        val prefs = safeData.first()
        publishFromPreferences(prefs)
        _isLoaded.value = true
        return decodeSettings(prefs)
    }

    public suspend fun getAppPreferencesSnapshot(): AppPreferences {
        val prefs = safeData.first()
        publishFromPreferences(prefs)
        _isLoaded.value = true
        return decodeAppPreferences(prefs)
    }

    /**
     * Atomically reads the latest persisted [NoxSettings], applies [transform], writes the
     * result to DataStore, and updates the shared [StateFlow]s before releasing [writeMutex].
     */
    public suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        updateSettingsAndReturn(transform)
    }

    public suspend fun updateSettingsAndReturn(transform: (NoxSettings) -> NoxSettings): NoxSettings =
        writeMutex.withLock {
            var committed = _settings.value
            val resultingPrefs =
                dataStore.edit { prefs ->
                    val current = decodeSettings(prefs)
                    val updated = transform(current)
                    committed = writeSettings(prefs, updated)
                }
            publishFromPreferences(resultingPrefs)
            committed
        }

    public suspend fun resetSettings(): NoxSettings =
        writeMutex.withLock {
            val resultingPrefs =
                dataStore.edit { prefs ->
                    prefs[Keys.DYNAMIC_COLOR_ENABLED] = false
                    prefs[Keys.DYNAMIC_COLOR_USER_SET] = false
                    writeSettings(prefs, NoxSettings())
                }
            publishFromPreferences(resultingPrefs)
            _settings.value
        }

    public suspend fun setDynamicColorEnabled(enabled: Boolean) {
        writeMutex.withLock {
            val resultingPrefs =
                dataStore.edit { prefs ->
                    prefs[Keys.DYNAMIC_COLOR_ENABLED] = enabled
                    prefs[Keys.DYNAMIC_COLOR_USER_SET] = true
                    val current = decodeSettings(prefs).copy(dynamicColorEnabled = enabled)
                    writeSettings(prefs, current)
                }
            publishFromPreferences(resultingPrefs)
        }
    }

    public suspend fun toggleDynamicColor(): Boolean =
        writeMutex.withLock {
            var next = false
            val resultingPrefs =
                dataStore.edit { prefs ->
                    next = !resolveDynamicColor(prefs)
                    prefs[Keys.DYNAMIC_COLOR_ENABLED] = next
                    prefs[Keys.DYNAMIC_COLOR_USER_SET] = true
                    val current = decodeSettings(prefs).copy(dynamicColorEnabled = next)
                    writeSettings(prefs, current)
                }
            publishFromPreferences(resultingPrefs)
            next
        }

    // --- Typed setters for simple key-value preferences ---

    public suspend fun setReadAloudSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.5f)
        setFloat(Keys.READ_ALOUD_SPEECH_RATE, clamped)
    }

    public suspend fun setGameModeEnabled(enabled: Boolean) {
        setBoolean(Keys.GAME_MODE_ENABLED, enabled)
    }

    public suspend fun setLastActiveTabId(tabId: Long?) {
        writeMutex.withLock {
            val resultingPrefs =
                dataStore.edit { prefs ->
                    if (tabId == null) {
                        prefs.remove(Keys.LAST_ACTIVE_TAB_ID)
                    } else {
                        prefs[Keys.LAST_ACTIVE_TAB_ID] = tabId
                    }
                }
            publishFromPreferences(resultingPrefs)
        }
    }

    public suspend fun incrementAdsBlocked(delta: Long = 1L) {
        if (delta <= 0L) return
        writeMutex.withLock {
            val resultingPrefs =
                dataStore.edit { prefs ->
                    val current = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L
                    prefs[Keys.TOTAL_ADS_BLOCKED] = current + delta
                }
            publishFromPreferences(resultingPrefs)
        }
    }

    public suspend fun setLastFilterUpdateAt(timestampMs: Long) {
        setLong(Keys.LAST_FILTER_UPDATE_AT, timestampMs)
    }

    public suspend fun setLastScriptUpdateAt(timestampMs: Long) {
        setLong(Keys.LAST_SCRIPT_UPDATE_AT, timestampMs)
    }

    // --- Generic type-safe key-value helpers ---

    public fun observeBoolean(key: Preferences.Key<Boolean>, defaultValue: Boolean = false): Flow<Boolean> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    public suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        editSerialized { it[key] = value }
    }

    public fun observeString(key: Preferences.Key<String>, defaultValue: String = ""): Flow<String> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    public suspend fun setString(key: Preferences.Key<String>, value: String) {
        editSerialized { it[key] = value }
    }

    public fun observeInt(key: Preferences.Key<Int>, defaultValue: Int = 0): Flow<Int> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    public suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        editSerialized { it[key] = value }
    }

    public fun observeLong(key: Preferences.Key<Long>, defaultValue: Long = 0L): Flow<Long> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    public suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        editSerialized { it[key] = value }
    }

    public fun observeFloat(key: Preferences.Key<Float>, defaultValue: Float = 0f): Flow<Float> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    public suspend fun setFloat(key: Preferences.Key<Float>, value: Float) {
        editSerialized { it[key] = value }
    }

    public suspend fun <T> removeKey(key: Preferences.Key<T>) {
        editSerialized { it.remove(key) }
    }

    public suspend fun clearAll() {
        editSerialized { it.clear() }
    }

    private suspend fun editSerialized(block: (MutablePreferences) -> Unit) {
        writeMutex.withLock {
            val resultingPrefs = dataStore.edit(block)
            publishFromPreferences(resultingPrefs)
        }
    }

    private fun publishFromPreferences(prefs: Preferences) {
        val dynamicEnabled = resolveDynamicColor(prefs)
        val decodedSettings = decodeSettings(prefs, dynamicEnabled)
        val decodedAppPrefs = decodeAppPreferences(prefs)
        _dynamicColorEnabled.value = dynamicEnabled
        _settings.value = decodedSettings
        _appPreferences.value = decodedAppPrefs
    }

    private fun resolveDynamicColor(prefs: Preferences): Boolean {
        if (prefs[Keys.DYNAMIC_COLOR_USER_SET] != true) return false
        return prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false
    }

    private fun decodeSettings(
        prefs: Preferences,
        resolvedDynamicColor: Boolean = resolveDynamicColor(prefs),
    ): NoxSettings {
        val raw = prefs[Keys.SETTINGS_JSON]
        val base =
            if (raw.isNullOrBlank()) {
                NoxSettings()
            } else {
                runCatching { json.decodeFromString<NoxSettings>(raw) }
                    .getOrDefault(NoxSettings())
            }
        val existingIds = base.contextMenuItems.mapTo(HashSet()) { it.id }
        val missingContextItems = DEFAULT_CONTEXT_MENU_ITEMS.filter { it.id !in existingIds }
        val mergedContext =
            if (missingContextItems.isEmpty()) {
                base
            } else {
                base.copy(contextMenuItems = base.contextMenuItems + missingContextItems)
            }
        return if (mergedContext.dynamicColorEnabled == resolvedDynamicColor) {
            mergedContext
        } else {
            mergedContext.copy(dynamicColorEnabled = resolvedDynamicColor)
        }
    }

    private fun writeSettings(prefs: MutablePreferences, settings: NoxSettings): NoxSettings {
        val effectiveDynamic =
            if (prefs[Keys.DYNAMIC_COLOR_USER_SET] == true) {
                settings.dynamicColorEnabled
            } else {
                false
            }
        val normalized =
            if (settings.dynamicColorEnabled == effectiveDynamic) {
                settings
            } else {
                settings.copy(dynamicColorEnabled = effectiveDynamic)
            }
        prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
        prefs[Keys.SETTINGS_JSON] = json.encodeToString(normalized)
        // Mirror core scalar keys for lightweight key-level inspection/observation
        prefs[Keys.FOLLOW_SYSTEM_DARK_MODE] = normalized.followSystemDarkMode
        prefs[Keys.NIGHT_MODE] = normalized.nightMode
        prefs[Keys.DYNAMIC_COLOR_ENABLED] = normalized.dynamicColorEnabled
        prefs[Keys.AD_BLOCKING_ENABLED] = normalized.adBlockingEnabled
        prefs[Keys.SCRIPTS_ENABLED] = normalized.scriptsEnabled
        prefs[Keys.SHOW_IMAGES] = normalized.showImages
        prefs[Keys.DESKTOP_SITE_GLOBAL] = normalized.desktopSiteGlobal
        prefs[Keys.SEARCH_ENGINE_NAME] = normalized.searchEngineName
        prefs[Keys.LANGUAGE] = normalized.language
        prefs[Keys.FONT_CHOICE] = normalized.fontChoice
        prefs[Keys.TRANSLATE_TARGET_LANG] = normalized.translateTargetLang
        prefs[Keys.DNS_PROVIDER] = normalized.dnsProvider.name
        return normalized
    }

    private fun decodeAppPreferences(prefs: Preferences): AppPreferences =
        AppPreferences(
            readAloudSpeechRate = (prefs[Keys.READ_ALOUD_SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 2.5f),
            gameModeEnabled = prefs[Keys.GAME_MODE_ENABLED] ?: false,
            lastActiveTabId = prefs[Keys.LAST_ACTIVE_TAB_ID],
            totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
            lastFilterUpdateAt = prefs[Keys.LAST_FILTER_UPDATE_AT] ?: 0L,
            lastScriptUpdateAt = prefs[Keys.LAST_SCRIPT_UPDATE_AT] ?: 0L,
        )

    public companion object {
        @Volatile
        private var INSTANCE: SettingsRepository? = null

        public fun getInstance(context: Context): SettingsRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(
                    dataStore = context.applicationContext.noxDataStore,
                ).also { INSTANCE = it }
            }
    }
}
