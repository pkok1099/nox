package com.onlasdan.nox.ui.viewmodel

import android.app.Application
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
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.NoxRepositoryContent
import com.onlasdan.nox.data.repository.NoxRepositoryCore
import com.onlasdan.nox.data.repository.SettingsRepository
import com.onlasdan.nox.data.repository.SettingsState
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/** A recorded WebView cache call. */
internal data class WebDataCall(
    val cache: Boolean,
    val formData: Boolean,
    val webStorage: Boolean,
    val cookies: Boolean,
)

/** A recorded cache-directory call. */
internal data class CacheCall(
    val hasActiveWebViews: Boolean,
    val policy: CacheClearPolicy,
)

/**
 * A fake-driven [ClearDataHandler] with spy operations, isolated settings and
 * no real WebViews or cache directories.
 */
internal class ClearDataTestHarness(application: Application) {
    val webDataCalls = mutableListOf<WebDataCall>()
    val cacheCalls = mutableListOf<CacheCall>()
    val cacheStartSequences = mutableListOf<Long>()
    val toasts = mutableListOf<String>()
    val uncaughtExceptions = mutableListOf<Throwable>()
    val persistedSelections = mutableListOf<ClearDataSelection>()
    var activeWebViews = false
    var historyClearCalls = 0
    var tabClearCalls = 0

    private val stateScope =
        CoroutineScope(
            SupervisorJob() +
                Dispatchers.Unconfined +
                CoroutineExceptionHandler { _, failure -> uncaughtExceptions += failure },
        )
    private val exitScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val state = BrowserState(application, repository(application), stateScope)
    val operations =
        ClearDataOperations(state).apply {
            clearWebData = { cache, formData, webStorage, cookies ->
                webDataCalls += WebDataCall(cache, formData, webStorage, cookies)
            }
            hasActiveWebViews = { activeWebViews }
            clearCacheDirs = { hasActive, policy, webViewStartSequence ->
                cacheCalls += CacheCall(hasActive, policy)
                cacheStartSequences += webViewStartSequence
                true
            }
            clearHistory = { historyClearCalls++ }
            persistSelection = { selection -> persistedSelections += selection }
            clearTabs = { tabClearCalls++ }
            refreshCacheSize = {}
            showToast = { message -> toasts += message }
        }
    val handler = ClearDataHandler(state, exitScope, operations)

    /** Builds a next-launch runner wired to the harness and its scheduled clear. */
    fun runner(
        nowMs: Long,
        readPreferences: () -> AppPreferences,
        onWrite: (Long, Boolean) -> Unit,
    ): NextLaunchCleanupRunner =
        NextLaunchCleanupRunner(
            clockMs = { nowMs },
            readPreferences = { readPreferences() },
            writeLastCleanupAt = { timestampMs, cleared -> onWrite(timestampMs, cleared) },
            readGuard = { NextLaunchCleanupGuardState() },
            clearCache = { handler.clearScheduledCache() },
        )

    /** Cancels the browser-state scope to exercise cancellation paths. */
    fun cancelStateScope() {
        stateScope.cancel()
    }

    /** Cancels the coroutine scopes owned by this harness. */
    fun close() {
        stateScope.cancel()
        exitScope.cancel()
    }
}

/** Records the timestamp and its cleared/baseline meaning for a fake schedule. */
internal class ClearTimestampRecorder(var preferences: AppPreferences) {
    var timestamp: Long? = null
    var cleared: Boolean? = null

    /** Stores one written timestamp into the local fake preferences. */
    fun write(timestampMs: Long, wasCleared: Boolean) {
        timestamp = timestampMs
        cleared = wasCleared
        preferences =
            preferences.copy(
                lastNextLaunchCleanupAt = timestampMs,
                nextLaunchCleanupLastRunCleared = wasCleared,
            )
    }
}

/** Waits until [condition] holds so asynchronous clear work finishes deterministically. */
internal fun waitForClearTest(condition: () -> Boolean) {
    runBlocking {
        withTimeout(3_000L) {
            while (!condition()) {
                delay(5L)
            }
        }
    }
}

/** Builds the repository over isolated settings and empty DAOs. */
private fun repository(application: Application): NoxRepository {
    val settingsRepository = settingsRepository()
    return NoxRepository(
        core =
            NoxRepositoryCore(
                settingsRepository = settingsRepository,
                bookmarkDao = dao(BookmarkDao::class.java),
                historyDao = dao(HistoryDao::class.java),
                downloadDao = dao(DownloadDao::class.java),
                tabDao = dao(TabDao::class.java),
            ),
        content =
            NoxRepositoryContent(
                searchHistoryDao = dao(SearchHistoryDao::class.java),
                savedPasswordDao = dao(SavedPasswordDao::class.java),
                userScriptDao = dao(UserScriptDao::class.java),
                savedPageDao = dao(SavedPageDao::class.java),
                adFilterSubscriptionDao = dao(AdFilterSubscriptionDao::class.java),
                savedPagesDir = File(application.filesDir, "saved_pages"),
            ),
    )
}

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
    val settingsState = SettingsState(dataStore)
    val constructor =
        SettingsRepository::class.java.getDeclaredConstructor(
            DataStore::class.java,
            CoroutineScope::class.java,
            SettingsState::class.java,
        )
    constructor.isAccessible = true
    val repository = constructor.newInstance(dataStore, scope, settingsState) as SettingsRepository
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
