package com.onlasdan.nox.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.onlasdan.nox.data.model.DEFAULT_CONTEXT_MENU_ITEMS
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.sanitizeActiveMenuItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.IOException

/** The lowest read-aloud speech rate callers may store. */
internal const val MIN_SPEECH_RATE: Float = 0.5f

/** The highest read-aloud speech rate callers may store. */
internal const val MAX_SPEECH_RATE: Float = 2.5f

/** The persisted settings schema version written alongside the settings payload. */
internal const val CURRENT_SCHEMA_VERSION: Int = 2

/** The next-launch cleanup daily interval, in days. */
internal const val NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_DAY: Int = 1

/** The next-launch cleanup three-day interval, in days. */
internal const val NEXT_LAUNCH_CLEANUP_INTERVAL_THREE_DAYS: Int = 3

/** The next-launch cleanup weekly interval, in days. */
internal const val NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK: Int = 7

/** The only next-launch cleanup intervals, in days, that may run. */
internal val NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS: Set<Int> =
    setOf(
        NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_DAY,
        NEXT_LAUNCH_CLEANUP_INTERVAL_THREE_DAYS,
        NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK,
    )

/**
 * The mutable state shared by the settings stores: the DataStore, the write
 * mutex serializing read-modify-write cycles, and the shared [StateFlow]s
 * every settings store publishes through.
 */
internal class SettingsState(val dataStore: DataStore<Preferences>) {
    val writeMutex = Mutex()

    val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    val safeData: Flow<Preferences> =
        dataStore.data
            .catch { cause ->
                if (cause is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw cause
                }
            }

    val settingsFlow = MutableStateFlow(NoxSettings())
    val dynamicColorFlow = MutableStateFlow(false)
    val appPreferencesFlow = MutableStateFlow(AppPreferences())
    val isLoadedFlow = MutableStateFlow(false)

    suspend fun editSerialized(block: (MutablePreferences) -> Unit) {
        writeMutex.withLock {
            val resultingPrefs = dataStore.edit(block)
            publishFromPreferences(resultingPrefs)
        }
    }

    fun publishFromPreferences(prefs: Preferences) {
        val dynamicEnabled = resolveDynamicColor(prefs)
        val decodedSettings = decodeSettings(prefs, dynamicEnabled)
        val decodedAppPrefs = decodeAppPreferences(prefs)
        dynamicColorFlow.value = dynamicEnabled
        settingsFlow.value = decodedSettings
        appPreferencesFlow.value = decodedAppPrefs
    }

    fun resolveDynamicColor(prefs: Preferences): Boolean {
        if (prefs[SettingsRepository.Keys.DYNAMIC_COLOR_USER_SET] != true) {
            return false
        }
        return prefs[SettingsRepository.Keys.DYNAMIC_COLOR_ENABLED] ?: false
    }

    fun decodeSettings(prefs: Preferences, resolvedDynamicColor: Boolean = resolveDynamicColor(prefs)): NoxSettings {
        val raw = prefs[SettingsRepository.Keys.SETTINGS_JSON]
        val base =
            if (raw.isNullOrBlank()) {
                NoxSettings()
            } else {
                runCatching { json.decodeFromString<NoxSettings>(raw) }
                    .getOrDefault(NoxSettings())
            }
        val mergedContext = sanitizeMenuItems(mergeMissingContextItems(base))
        return if (mergedContext.dynamicColorEnabled == resolvedDynamicColor) {
            mergedContext
        } else {
            mergedContext.copy(dynamicColorEnabled = resolvedDynamicColor)
        }
    }

    /** Removes unavailable and duplicate active menu items from [settings]. */
    private fun sanitizeMenuItems(settings: NoxSettings): NoxSettings {
        val sanitized = sanitizeActiveMenuItems(settings.activeMenuItems)
        return if (sanitized == settings.activeMenuItems) {
            settings
        } else {
            settings.copy(activeMenuItems = sanitized)
        }
    }

    /** Merges missing default context menu items into [base]. */
    fun mergeMissingContextItems(base: NoxSettings): NoxSettings {
        val existingIds = base.contextMenuItems.mapTo(HashSet()) { it.id }
        val missingContextItems = DEFAULT_CONTEXT_MENU_ITEMS.filter { it.id !in existingIds }
        if (missingContextItems.isEmpty()) {
            return base
        }
        return base.copy(contextMenuItems = base.contextMenuItems + missingContextItems)
    }

    fun writeSettings(prefs: MutablePreferences, settings: NoxSettings): NoxSettings {
        val effectiveDynamic =
            if (prefs[SettingsRepository.Keys.DYNAMIC_COLOR_USER_SET] == true) {
                settings.dynamicColorEnabled
            } else {
                false
            }
        val effectiveSettings = sanitizeMenuItems(settings)
        val normalized =
            if (effectiveSettings.dynamicColorEnabled == effectiveDynamic) {
                effectiveSettings
            } else {
                effectiveSettings.copy(dynamicColorEnabled = effectiveDynamic)
            }
        prefs[SettingsRepository.Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
        prefs[SettingsRepository.Keys.SETTINGS_JSON] = json.encodeToString(NoxSettings.serializer(), normalized)
        // Mirror core scalar keys for lightweight key-level inspection/observation
        mirrorScalarKeys(prefs, normalized)
        return normalized
    }

    /** Mirrors core scalar keys for lightweight key-level inspection/observation. */
    fun mirrorScalarKeys(prefs: MutablePreferences, normalized: NoxSettings) {
        prefs[SettingsRepository.Keys.FOLLOW_SYSTEM_DARK_MODE] = normalized.followSystemDarkMode
        prefs[SettingsRepository.Keys.NIGHT_MODE] = normalized.nightMode
        prefs[SettingsRepository.Keys.DYNAMIC_COLOR_ENABLED] = normalized.dynamicColorEnabled
        prefs[SettingsRepository.Keys.AD_BLOCKING_ENABLED] = normalized.adBlockingEnabled
        prefs[SettingsRepository.Keys.SCRIPTS_ENABLED] = normalized.scriptsEnabled
        prefs[SettingsRepository.Keys.SHOW_IMAGES] = normalized.showImages
        prefs[SettingsRepository.Keys.DESKTOP_SITE_GLOBAL] = normalized.desktopSiteGlobal
        prefs[SettingsRepository.Keys.SEARCH_ENGINE_NAME] = normalized.searchEngineName
        prefs[SettingsRepository.Keys.LANGUAGE] = normalized.language
        prefs[SettingsRepository.Keys.FONT_CHOICE] = normalized.fontChoice
        prefs[SettingsRepository.Keys.TRANSLATE_TARGET_LANG] = normalized.translateTargetLang
        prefs[SettingsRepository.Keys.DNS_PROVIDER] = normalized.dnsProvider.name
    }

    fun decodeAppPreferences(prefs: Preferences): AppPreferences {
        val nextLaunchCleanup = decodeNextLaunchCleanupSchedule(prefs)
        return AppPreferences(
            readAloudSpeechRate =
                (prefs[SettingsRepository.Keys.READ_ALOUD_SPEECH_RATE] ?: 1.0f).coerceIn(
                    MIN_SPEECH_RATE,
                    MAX_SPEECH_RATE,
                ),
            gameModeEnabled = prefs[SettingsRepository.Keys.GAME_MODE_ENABLED] == true,
            lastActiveTabId = prefs[SettingsRepository.Keys.LAST_ACTIVE_TAB_ID],
            totalAdsBlocked = prefs[SettingsRepository.Keys.TOTAL_ADS_BLOCKED] ?: 0L,
            lastFilterUpdateAt = prefs[SettingsRepository.Keys.LAST_FILTER_UPDATE_AT] ?: 0L,
            lastScriptUpdateAt = prefs[SettingsRepository.Keys.LAST_SCRIPT_UPDATE_AT] ?: 0L,
            nextLaunchCleanupEnabled = nextLaunchCleanup.enabled,
            nextLaunchCleanupIntervalDays = nextLaunchCleanup.intervalDays,
            lastNextLaunchCleanupAt = nextLaunchCleanup.lastCleanupAt,
            nextLaunchCleanupLastRunCleared = nextLaunchCleanup.lastRunCleared,
        )
    }
}
