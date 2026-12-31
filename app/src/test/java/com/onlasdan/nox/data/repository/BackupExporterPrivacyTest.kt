package com.onlasdan.nox.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.SavedPageDao
import com.onlasdan.nox.data.local.SavedPasswordDao
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.TabDao
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

private val DESTRUCTIVE_SELECTION = ClearDataSelection(true, true, true, true, true, true, true)
private val SAFE_EXPORT_SELECTION = ClearDataSelection(false, false, false, false, false, false, false)
private val LEGACY_DESTRUCTIVE_BACKUP =
    """
    {
      "version": 1,
      "settings": {
        "clearDataOnExitEnabled": true,
        "clearDataSelection": {
          "cache": true,
          "formData": true,
          "history": true,
          "closedTabs": true,
          "webStorage": true,
          "cookies": true,
          "appCache": true
        },
        "nightMode": true
      }
    }
    """.trimIndent()

/**
 * Regression tests for the full-backup export privacy boundary: HTTPS-only and
 * its intranet allowlist must not leak into the unencrypted backup file, while
 * old payloads still decode and restore still keeps the current protection.
 */
public class BackupExporterPrivacyTest {
    /** The real export path redacts HTTPS-only, its allowlist and the WebDAV password. */
    @Test
    public fun `export redacts https only allowlist and webdav password`() {
        val repository =
            settingsRepositoryWith(
                protectedSettings(listOf("intranet.example:80", "10.0.0.5:8080")),
            )
        val exported = runBlocking { exporter(repository).exportFullBackupJson() }

        assertFalse(exported.contains("intranet.example"))
        assertFalse(exported.contains("10.0.0.5"))
        assertFalse(exported.contains("secret-token"))
        assertFalse(exported.contains("\"httpsOnly\": true"))
        val settings = repositoryJson.decodeFromString(FullBackupPayload.serializer(), exported).settings
        assertNotNull(settings)
        assertFalse(settings!!.privacy.httpsOnly)
        assertTrue(settings.privacy.httpAllowlist.isEmpty())
        assertEquals("", settings.webDavSync.encryptedPassword)
        assertEquals("https://dav.example/remote.php", settings.webDavSync.serverUrl)
    }

    /** Exporting never carries destructive cleanup choices, while safe settings remain. */
    @Test
    public fun `export neutralizes destructive cleanup settings and keeps safe settings`() {
        val config =
            protectedSettings(listOf("intranet.example:80"))
                .copy(clearDataOnExitEnabled = true, clearDataSelection = DESTRUCTIVE_SELECTION)
                .copy(nightMode = true, searchEngineName = "Startpage")
        val exported = runBlocking { exporter(settingsRepositoryWith(config)).exportFullBackupJson() }
        val payload = repositoryJson.decodeFromString(FullBackupPayload.serializer(), exported)
        val settings = requireNotNull(payload.settings)

        assertEquals(2, payload.version)
        assertFalse(exported.contains("\"clearDataOnExitEnabled\": true"))
        assertFalse(exported.contains("\"cookies\": true"))
        assertFalse(settings.clearDataOnExitEnabled)
        assertEquals(SAFE_EXPORT_SELECTION, settings.clearDataSelection)
        assertTrue(settings.nightMode)
        assertEquals("Startpage", settings.searchEngineName)
        assertFalse(settings.privacy.httpsOnly)
        assertTrue(settings.privacy.httpAllowlist.isEmpty())
        assertEquals("", settings.webDavSync.encryptedPassword)
        assertEquals("https://dav.example/remote.php", settings.webDavSync.serverUrl)
    }

    /** Old backups with destructive fields decode and cannot change the current cleanup settings. */
    @Test
    public fun `version one backup with destructive settings cannot change current cleanup settings`() {
        val payload = repositoryJson.decodeFromString(FullBackupPayload.serializer(), LEGACY_DESTRUCTIVE_BACKUP)
        val incoming = requireNotNull(payload.settings)
        assertTrue(incoming.clearDataOnExitEnabled)
        assertEquals(DESTRUCTIVE_SELECTION, incoming.clearDataSelection)

        var stored =
            protectedSettings(listOf("current.example:80"))
                .copy(clearDataOnExitEnabled = false, clearDataSelection = SAFE_EXPORT_SELECTION)
        val importer = BackupSettingsImporter { transform -> stored = transform(stored) }
        runBlocking { importer.importBackupSettings(payload, importSettings = true, importAdFilters = false) }

        assertFalse(stored.clearDataOnExitEnabled)
        assertEquals(SAFE_EXPORT_SELECTION, stored.clearDataSelection)
        assertTrue(stored.nightMode)
        assertTrue(stored.privacy.httpsOnly)
        assertEquals(listOf("current.example:80"), stored.privacy.httpAllowlist)
    }

    /** An exported payload restored into a protected profile cannot weaken the current values. */
    @Test
    public fun `restore of an exported payload keeps the current https only state`() {
        val current =
            PrivacySettings(
                httpsOnly = true,
                httpAllowlist = listOf("current.example:80"),
            )
        val repository = settingsRepositoryWith(NoxSettings(privacy = current))
        val exported = runBlocking { exporter(repository).exportFullBackupJson() }
        val payload = repositoryJson.decodeFromString(FullBackupPayload.serializer(), exported)
        var stored = NoxSettings(privacy = current)
        val importer = BackupSettingsImporter { transform -> stored = transform(stored) }

        runBlocking { importer.importBackupSettings(payload, importSettings = true, importAdFilters = false) }

        assertTrue(stored.privacy.httpsOnly)
        assertEquals(listOf("current.example:80"), stored.privacy.httpAllowlist)
    }

    /** Old backups that still carry these fields decode and cannot change current protection. */
    @Test
    public fun `legacy backup with privacy fields still decodes and cannot weaken current state`() {
        val legacy =
            """
            {
              "version": 1,
              "settings": {
                "privacy": {
                  "httpsOnly": false,
                  "httpAllowlist": ["evil.example:80", "*"]
                }
              }
            }
            """.trimIndent()
        val payload = repositoryJson.decodeFromString(FullBackupPayload.serializer(), legacy)
        assertEquals(false, payload.settings?.privacy?.httpsOnly)

        var stored = protectedSettings(listOf("current.example:80"))
        val importer = BackupSettingsImporter { transform -> stored = transform(stored) }
        runBlocking { importer.importBackupSettings(payload, importSettings = true, importAdFilters = false) }

        assertTrue(stored.privacy.httpsOnly)
        assertEquals(listOf("current.example:80"), stored.privacy.httpAllowlist)
    }

    /** Builds settings with an enabled HTTPS-only opt-in, allowlist and a WebDAV secret. */
    private fun protectedSettings(allowlist: List<String>): NoxSettings =
        NoxSettings(
            privacy = PrivacySettings(httpsOnly = true, httpAllowlist = allowlist),
            webDavSync =
                WebDavSyncSettings(
                    serverUrl = "https://dav.example/remote.php",
                    encryptedPassword = "secret-token",
                ),
        )

    /** Creates an isolated repository primed with [settings]. */
    private fun settingsRepositoryWith(settings: NoxSettings): SettingsRepository {
        val repository = settingsRepository()
        runBlocking { repository.updateSettings { settings } }
        return repository
    }

    /** Builds the real exporter over isolated, in-memory settings and empty DAOs. */
    private fun exporter(repository: SettingsRepository): BackupExporter =
        BackupExporter(
            bookmarkDao = dao(BookmarkDao::class.java),
            userScriptDao = dao(UserScriptDao::class.java),
            adFilterSubscriptionDao = dao(AdFilterSubscriptionDao::class.java),
            settingsRepository = repository,
            json = repositoryJson,
            historyDao = dao(HistoryDao::class.java),
            tabDao = dao(TabDao::class.java),
            downloadDao = dao(DownloadDao::class.java),
            savedPasswordDao = dao(SavedPasswordDao::class.java),
            savedPageDao = dao(SavedPageDao::class.java),
            searchHistoryDao = dao(SearchHistoryDao::class.java),
        )

    /** Returns an empty DAO whose snapshot is empty and whose observers are empty. */
    private fun <T> dao(clazz: Class<T>): T {
        val handler =
            InvocationHandler { _, method, _ ->
                when {
                    method.name == "getAllSnapshot" -> emptyList<Any>()
                    method.returnType == Flow::class.java -> flowOf(emptyList<Any>())
                    else -> Unit
                }
            }
        return clazz.cast(Proxy.newProxyInstance(clazz.classLoader, arrayOf(clazz), handler)) ?: error("proxy failed")
    }

    /** Creates an isolated settings repository backed by a mutable in-memory data store. */
    private fun settingsRepository(): SettingsRepository {
        val dataStore = InMemoryPreferencesDataStore()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val state = SettingsState(dataStore)
        val constructor =
            SettingsRepository::class.java.getDeclaredConstructor(
                DataStore::class.java,
                CoroutineScope::class.java,
                SettingsState::class.java,
            )
        constructor.isAccessible = true
        val repository = constructor.newInstance(dataStore, scope, state) as SettingsRepository
        // Let the repository's init collector seed the settings flow.
        runBlocking { repository.settings.first() }
        return repository
    }

    /** Minimal mutable data store for preferences kept entirely in memory. */
    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value.toMutablePreferences())
            state.value = updated.toPreferences()
            return updated
        }
    }
}
