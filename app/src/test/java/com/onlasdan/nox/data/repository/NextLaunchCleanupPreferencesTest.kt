package com.onlasdan.nox.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

/**
 * Verifies that the next-launch cleanup opt-in, interval and timestamp live in
 * the device-local AppPreferences, keep invalid stored intervals visible and
 * never enter a full backup.
 */
public class NextLaunchCleanupPreferencesTest {
    /** The local keys roundtrip through the preferences snapshot and flow. */
    @Test
    public fun `next launch cleanup keys roundtrip locally`() {
        val fixture = repository()
        runBlocking {
            fixture.repository.setNextLaunchCleanupEnabled(true)
            fixture.repository.setNextLaunchCleanupIntervalDays(3)
            fixture.repository.setLastNextLaunchCleanupAt(7_000L)
        }
        val snapshot = runBlocking { fixture.repository.getAppPreferencesSnapshot() }
        assertTrue(snapshot.nextLaunchCleanupEnabled)
        assertEquals(3, snapshot.nextLaunchCleanupIntervalDays)
        assertEquals(7_000L, snapshot.lastNextLaunchCleanupAt)
        assertTrue(snapshot.nextLaunchCleanupLastRunCleared)
        val flow = fixture.repository.appPreferences.value
        assertTrue(flow.nextLaunchCleanupEnabled)
        assertEquals(3, flow.nextLaunchCleanupIntervalDays)
        assertEquals(7_000L, flow.lastNextLaunchCleanupAt)
        assertTrue(flow.nextLaunchCleanupLastRunCleared)
    }

    /** The first-run baseline is stored locally without claiming a cleanup ran. */
    @Test
    public fun `baseline seed is distinguishable from a successful cleanup`() {
        val fixture = repository()
        runBlocking {
            fixture.repository.setNextLaunchCleanupRun(timestampMs = 9_000L, cleared = false)
        }
        val seeded = runBlocking { fixture.repository.getAppPreferencesSnapshot() }
        assertEquals(9_000L, seeded.lastNextLaunchCleanupAt)
        assertFalse(seeded.nextLaunchCleanupLastRunCleared)

        runBlocking {
            fixture.repository.setNextLaunchCleanupRun(timestampMs = 10_000L, cleared = true)
        }
        val cleared = runBlocking { fixture.repository.getAppPreferencesSnapshot() }
        assertEquals(10_000L, cleared.lastNextLaunchCleanupAt)
        assertTrue(cleared.nextLaunchCleanupLastRunCleared)
    }

    /** Invalid interval setters are ignored; invalid stored values stay invalid on decode. */
    @Test
    public fun `invalid interval setter is ignored and stored invalid stays invalid`() {
        val fixture = repository()
        runBlocking {
            fixture.repository.setNextLaunchCleanupIntervalDays(3)
            fixture.repository.setNextLaunchCleanupIntervalDays(2)
            fixture.repository.setNextLaunchCleanupIntervalDays(0)
            fixture.repository.setNextLaunchCleanupIntervalDays(-1)
        }
        assertEquals(3, runBlocking { fixture.repository.getAppPreferencesSnapshot() }.nextLaunchCleanupIntervalDays)

        runBlocking {
            fixture.state.dataStore.edit { prefs ->
                prefs[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS] = 2
            }
        }
        val decoded = runBlocking { fixture.repository.getAppPreferencesSnapshot() }
        assertEquals(2, decoded.nextLaunchCleanupIntervalDays)
    }

    /** A full backup export contains no next-launch cleanup keys or values. */
    @Test
    public fun `full backup does not contain next launch cleanup state`() {
        val fixture = repository()
        runBlocking {
            fixture.repository.setNextLaunchCleanupEnabled(true)
            fixture.repository.setNextLaunchCleanupIntervalDays(1)
            fixture.repository.setLastNextLaunchCleanupAt(123_456_789L)
        }
        val exported = runBlocking { exporter(fixture.repository).exportFullBackupJson() }
        assertFalse(exported.contains("next_launch_cleanup"))
        assertFalse(exported.contains("nextLaunchCleanup"))
        assertFalse(exported.contains("lastNextLaunchCleanupAt"))
        assertFalse(exported.contains("last_run_cleared"))
        val payload = repositoryJson.decodeFromString(FullBackupPayload.serializer(), exported)
        assertNotNull(payload.settings)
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

    /** The isolated repository and its settings state. */
    private data class RepositoryFixture(
        val repository: SettingsRepository,
        val state: SettingsState,
    )

    /** Creates an isolated repository backed by a mutable in-memory data store. */
    private fun repository(): RepositoryFixture {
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
        runBlocking { repository.settings.first() }
        return RepositoryFixture(repository = repository, state = state)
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
