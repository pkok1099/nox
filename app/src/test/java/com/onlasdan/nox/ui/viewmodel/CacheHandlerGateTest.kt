package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Robolectric checks that the startup cache cleanup really deletes the app
 * cache and handles the WebView cache folder atomically with WebView creation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class CacheHandlerGateTest {
    /** The cleanup deletes the app cache and the WebView cache folder when no WebView started. */
    @Test
    public fun `cache cleanup deletes cache and webview folder before webview starts`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val otherCache = File(application.cacheDir, "other-cache").apply { writeCacheFile() }
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val handler = cacheHandler(application, NextLaunchCleanupWebViewGate())

        val result = runBlocking { handler.clearCacheDirs(hasActiveWebViews = false) }

        assertTrue(result)
        assertFalse(otherCache.exists())
        assertFalse(webViewCache.exists())
    }

    /** A WebView that started first keeps its cache folder and makes the run unproven. */
    @Test
    public fun `cache cleanup lets an existing webview keep its cache folder`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val otherCache = File(application.cacheDir, "other-cache").apply { writeCacheFile() }
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        val handler = cacheHandler(application, gate)

        val result = runBlocking { handler.clearCacheDirs(hasActiveWebViews = false) }

        assertFalse(result)
        assertTrue(webViewCache.exists())
        assertFalse(otherCache.exists())
    }

    /** Creates a cache handler with an unconfined test scope. */
    private fun cacheHandler(application: Application, gate: NextLaunchCleanupWebViewGate): CacheHandler =
        CacheHandler(
            application = application,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            webViewGate = gate,
        )

    /** Creates a directory with one cache file inside. */
    private fun File.writeCacheFile() {
        mkdirs()
        File(this, "entry").writeText("cache")
    }
}
