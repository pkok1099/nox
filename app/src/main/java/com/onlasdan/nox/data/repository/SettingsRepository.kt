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
data class AppPreferences(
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
class SettingsRepository private constructor(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val SETTINGS_JSON = stringPreferencesKey("nox_settings_json")

        // Mirrored typed keys for core user settings (lightweight direct observation)
        val FOLLOW_SYSTEM_DARK_MODE = booleanPreferencesKey("follow_system_dark_mode")
        val NIGHT_MODE = booleanPreferencesKey("night_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val DYNAMIC_COLOR_USER_SET = booleanPreferencesKey("dynamic_color_user_set")
        val AD_BLOCKING_ENABLED = booleanPreferencesKey("ad_blocking_enabled")
        val SCRIPTS_ENABLED = booleanPreferencesKey("scripts_enabled")
        val SHOW_IMAGES = booleanPreferencesKey("show_images")
        val DESKTOP_SITE_GLOBAL = booleanPreferencesKey("desktop_site_global")
        val SEARCH_ENGINE_NAME = stringPreferencesKey("search_engine_name")
        val LANGUAGE = stringPreferencesKey("language")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val TRANSLATE_TARGET_LANG = stringPreferencesKey("translate_target_lang")
        val DNS_PROVIDER = stringPreferencesKey("dns_provider")

        // Simple key-value runtime/session preferences
        val READ_ALOUD_SPEECH_RATE = floatPreferencesKey("read_aloud_speech_rate")
        val GAME_MODE_ENABLED = booleanPreferencesKey("game_mode_enabled")
        val LAST_ACTIVE_TAB_ID = longPreferencesKey("last_active_tab_id")
        val TOTAL_ADS_BLOCKED = longPreferencesKey("total_ads_blocked")
        val LAST_FILTER_UPDATE_AT = longPreferencesKey("last_filter_update_at")
        val LAST_SCRIPT_UPDATE_AT = longPreferencesKey("last_script_update_at")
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
    val settings: StateFlow<NoxSettings> = _settings.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(false)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    private val _appPreferences = MutableStateFlow(AppPreferences())
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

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

    suspend fun getSettingsSnapshot(): NoxSettings {
        val prefs = safeData.first()
        publishFromPreferences(prefs)
        _isLoaded.value = true
        return decodeSettings(prefs)
    }

    suspend fun getAppPreferencesSnapshot(): AppPreferences {
        val prefs = safeData.first()
        publishFromPreferences(prefs)
        _isLoaded.value = true
        return decodeAppPreferences(prefs)
    }

    /**
     * Atomically reads the latest persisted [NoxSettings], applies [transform], writes the
     * result to DataStore, and updates the shared [StateFlow]s before releasing [writeMutex].
     */
    suspend fun updateSettings(transform: (NoxSettings) -> NoxSettings) {
        updateSettingsAndReturn(transform)
    }

    suspend fun updateSettingsAndReturn(transform: (NoxSettings) -> NoxSettings): NoxSettings =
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

    suspend fun resetSettings(): NoxSettings =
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

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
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

    suspend fun toggleDynamicColor(): Boolean =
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

    suspend fun setReadAloudSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.5f, 2.5f)
        setFloat(Keys.READ_ALOUD_SPEECH_RATE, clamped)
    }

    suspend fun setGameModeEnabled(enabled: Boolean) {
        setBoolean(Keys.GAME_MODE_ENABLED, enabled)
    }

    suspend fun setLastActiveTabId(tabId: Long?) {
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

    suspend fun incrementAdsBlocked(delta: Long = 1L) {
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

    suspend fun setLastFilterUpdateAt(timestampMs: Long) {
        setLong(Keys.LAST_FILTER_UPDATE_AT, timestampMs)
    }

    suspend fun setLastScriptUpdateAt(timestampMs: Long) {
        setLong(Keys.LAST_SCRIPT_UPDATE_AT, timestampMs)
    }

    // --- Generic type-safe key-value helpers ---

    fun observeBoolean(key: Preferences.Key<Boolean>, defaultValue: Boolean = false): Flow<Boolean> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        editSerialized { it[key] = value }
    }

    fun observeString(key: Preferences.Key<String>, defaultValue: String = ""): Flow<String> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    suspend fun setString(key: Preferences.Key<String>, value: String) {
        editSerialized { it[key] = value }
    }

    fun observeInt(key: Preferences.Key<Int>, defaultValue: Int = 0): Flow<Int> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        editSerialized { it[key] = value }
    }

    fun observeLong(key: Preferences.Key<Long>, defaultValue: Long = 0L): Flow<Long> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        editSerialized { it[key] = value }
    }

    fun observeFloat(key: Preferences.Key<Float>, defaultValue: Float = 0f): Flow<Float> =
        safeData.map { it[key] ?: defaultValue }.distinctUntilChanged()

    suspend fun setFloat(key: Preferences.Key<Float>, value: Float) {
        editSerialized { it[key] = value }
    }

    suspend fun <T> removeKey(key: Preferences.Key<T>) {
        editSerialized { it.remove(key) }
    }

    suspend fun clearAll() {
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

    companion object {
        @Volatile
        private var INSTANCE: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(
                    dataStore = context.applicationContext.noxDataStore,
                ).also { INSTANCE = it }
            }
    }
}
