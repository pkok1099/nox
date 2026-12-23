package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.webkit.WebView
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.BookmarkDao
import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.SavedPageDao
import com.onlasdan.nox.data.local.SavedPasswordDao
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.TabDao
import com.onlasdan.nox.data.local.UserScriptDao
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.NoxRepositoryContent
import com.onlasdan.nox.data.repository.NoxRepositoryCore
import com.onlasdan.nox.data.repository.SettingsRepository
import com.onlasdan.nox.data.repository.SettingsState
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import com.onlasdan.nox.webview.HttpsOnlyCodes
import com.onlasdan.nox.webview.RecordingHttpsOnlyCallbacks
import com.onlasdan.nox.webview.WebViewPool
import com.onlasdan.nox.webview.httpsOnlyTestSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowWebView
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * Regression tests for the D5 recovery actions and for turning HTTPS-only off:
 * open once (ephemeral), explicit allowlist, retry and disable-and-reload.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class HttpsOnlyHandlerTest {
    private lateinit var state: BrowserState
    private lateinit var handler: HttpsOnlyHandler
    private lateinit var pool: WebViewPool
    private lateinit var callbacks: RecordingHttpsOnlyCallbacks

    @Before
    public fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        callbacks = RecordingHttpsOnlyCallbacks()
        state =
            BrowserState(application, repository(application), CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))
        pool = WebViewPool(application, callbacks)
        state.webViewPool = pool
        handler = HttpsOnlyHandler(state, addressHandler())
    }

    @After
    public fun tearDown() {
        pool.destroyAll()
        state.scope.cancel()
    }

    /** "Open once" loads the blocked HTTP URL with an in-memory grant and clears the error card. */
    @Test
    public fun `open once loads blocked http url without adding to the allowlist`() {
        val blockedUrl = "http://intranet.example/private"
        val tab = tab(id = 1L, url = "https://example.com/start", block = block(blockedUrl))
        activate(tab)
        val view = pool.getOrCreateWebView(tab, state.settings.value)

        handler.openBlockedOnce()

        assertEquals(blockedUrl, shadowOf(view).lastLoadedUrl)
        assertNull(
            state.tabs.value
                .single()
                .httpsOnlyBlock,
        )
        assertTrue(
            state.settings.value.privacy.httpAllowlist
                .isEmpty(),
        )
    }

    /** "Allow host" adds exactly that host and port only after the explicit action, then retries. */
    @Test
    public fun `allow blocked host adds the exact origin and retries`() {
        val blockedUrl = "http://intranet.example/private"
        val tab = tab(id = 2L, url = "https://example.com/start", block = block(blockedUrl))
        activate(tab)
        val view = pool.getOrCreateWebView(tab, state.settings.value)

        handler.allowBlockedHost()

        assertTrue(state.settings.value.privacy.httpsOnly)
        assertEquals(listOf("intranet.example:80"), state.settings.value.privacy.httpAllowlist)
        assertEquals(blockedUrl, shadowOf(view).lastLoadedUrl)
        assertNull(
            state.tabs.value
                .single()
                .httpsOnlyBlock,
        )
    }

    /** Retry after a failed upgrade runs the original HTTP URL through the policy again. */
    @Test
    public fun `retry after a failed upgrade re-evaluates the original http url`() {
        val failedUrl = "http://example.com/retry"
        val tab = tab(id = 3L, url = failedUrl, upgradeFailed = true, upgradeFailedUrl = failedUrl)
        activate(tab)
        val view = pool.getOrCreateWebView(tab, state.settings.value)

        handler.retryBlockedUrl()

        assertEquals("https://example.com/retry", shadowOf(view).lastLoadedUrl)
        assertFalse(
            state.tabs.value
                .single()
                .httpsOnlyUpgradeFailed,
        )
        assertNull(
            state.tabs.value
                .single()
                .httpsOnlyUpgradeFailedUrl,
        )
    }

    /** Turning HTTPS-only off clears every recovery card and retries each tab's recovery URL. */
    @Test
    public fun `disable and reload clears recovery and loads the original urls`() {
        val blockedUrl = "http://intranet.example/private"
        val failedUrl = "http://example.com/retry"
        val blockedTab = tab(id = 4L, url = "https://example.com/blocked", block = block(blockedUrl))
        val failedTab = tab(id = 5L, url = failedUrl, upgradeFailed = true, upgradeFailedUrl = failedUrl)
        activate(blockedTab, failedTab)
        val blockedView = pool.getOrCreateWebView(blockedTab, state.settings.value)
        val failedView = pool.getOrCreateWebView(failedTab, state.settings.value)

        handler.disableAndReload()

        assertFalse(state.settings.value.privacy.httpsOnly)
        state.tabs.value.forEach { tab ->
            assertNull(tab.httpsOnlyBlock)
            assertFalse(tab.httpsOnlyUpgradeFailed)
            assertNull(tab.httpsOnlyUpgradeFailedUrl)
        }
        assertEquals(blockedUrl, shadowOf(blockedView).lastLoadedUrl)
        assertEquals(failedUrl, shadowOf(failedView).lastLoadedUrl)
    }

    private fun activate(vararg tabs: BrowserTab) {
        state.tabsMutable.value = tabs.toList()
        state.activeTabIdMutable.value = tabs.first().id
    }

    private fun block(url: String): HttpsOnlyPageBlock =
        HttpsOnlyPageBlock(
            code = HttpsOnlyCodes.HTTP_BLOCKED,
            url = url,
            host = url.substringAfter("://").substringBefore('/'),
            port = 80,
        )

    private fun tab(
        id: Long,
        url: String = "",
        block: HttpsOnlyPageBlock? = null,
        upgradeFailed: Boolean = false,
        upgradeFailedUrl: String? = null,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title = "Site",
            url = url,
            domain = "example.com",
            isHomepage = true,
            httpsOnlyBlock = block,
            httpsOnlyUpgradeFailed = upgradeFailed,
            httpsOnlyUpgradeFailedUrl = upgradeFailedUrl,
        )

    /** Builds the repository over isolated HTTPS-only settings and empty DAOs. */
    private fun repository(application: Application): NoxRepository {
        val settingsRepository = settingsRepository()
        runBlocking { settingsRepository.updateSettings { httpsOnlyTestSettings() } }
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

    /** Builds the address-bar handler used by the recovery actions. */
    private fun addressHandler(): TabAddressHandler =
        TabAddressHandler(
            state.tabNavigationState,
            state.tabNavigationWeb,
            state.tabNavigationUi,
            state.repository,
            state.scope,
        )

    private fun shadowOf(view: WebView): ShadowWebView = Shadows.shadowOf(view)

    /** Returns an empty DAO whose snapshots are empty and whose observers are empty. */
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
