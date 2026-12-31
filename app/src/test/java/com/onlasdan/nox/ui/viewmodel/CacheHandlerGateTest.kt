package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.repository.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val CACHE_TEST_LAST_AT = 1_000L

/** Creates a cache handler with an unconfined test scope. */
private fun cacheHandler(application: Application, gate: NextLaunchCleanupWebViewGate): CacheHandler =
    CacheHandler(
        application = application,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        webViewGate = gate,
    )

/** Due preferences with a fixed first timestamp. */
private fun duePreferences(): AppPreferences =
    AppPreferences(
        nextLaunchCleanupEnabled = true,
        nextLaunchCleanupIntervalDays = 1,
        lastNextLaunchCleanupAt = CACHE_TEST_LAST_AT,
    )

/** Creates a directory with one cache file inside. */
private fun File.writeCacheFile() {
    mkdirs()
    File(this, "entry").writeText("cache")
}

/** Builds a next-launch runner over the supplied cache handler and timestamp receiver. */
private fun nextLaunchRunner(
    handler: CacheHandler,
    nowMs: Long,
    onWrite: (Long, Boolean) -> Unit,
): NextLaunchCleanupRunner =
    NextLaunchCleanupRunner(
        clockMs = { nowMs },
        readPreferences = { duePreferences() },
        writeLastCleanupAt = { timestampMs, cleared -> onWrite(timestampMs, cleared) },
        readGuard = { NextLaunchCleanupGuardState() },
        clearCache = {
            handler.clearCacheDirs(hasActiveWebViews = false, policy = CacheClearPolicy.SCHEDULED)
        },
    )

/**
 * Robolectric checks that the cache cleanup deletes the app cache, separates
 * the startup gate from a manual clear and propagates partial-deletion
 * failures to the next-launch run.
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

    /** The scheduled gate keeps the WebView cache folder after any WebView ever started. */
    @Test
    public fun `scheduled cleanup lets an existing webview keep its cache folder`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val otherCache = File(application.cacheDir, "other-cache").apply { writeCacheFile() }
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        val handler = cacheHandler(application, gate)

        val result =
            runBlocking {
                handler.clearCacheDirs(hasActiveWebViews = false, policy = CacheClearPolicy.SCHEDULED)
            }

        assertFalse(result)
        assertTrue(webViewCache.exists())
        assertFalse(otherCache.exists())
    }

    /** A manual clear still deletes the WebView folder after a WebView has existed but is inactive. */
    @Test
    public fun `manual clear after webview start deletes the inactive webview folder`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val otherCache = File(application.cacheDir, "other-cache").apply { writeCacheFile() }
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        val handler = cacheHandler(application, gate)

        val result =
            runBlocking {
                handler.clearCacheDirs(hasActiveWebViews = false, policy = CacheClearPolicy.MANUAL)
            }

        assertTrue(result)
        assertFalse(otherCache.exists())
        assertFalse(webViewCache.exists())
    }

    /** An active WebView keeps its cache folder during a manual clear. */
    @Test
    public fun `manual clear with an active webview keeps its cache folder`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val otherCache = File(application.cacheDir, "other-cache").apply { writeCacheFile() }
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val handler = cacheHandler(application, NextLaunchCleanupWebViewGate())

        val result = runBlocking { handler.clearCacheDirs(hasActiveWebViews = true) }

        assertTrue(result)
        assertFalse(otherCache.exists())
        assertTrue(webViewCache.exists())
    }

    /** A cache entry that cannot be deleted makes the clear fail instead of claiming success. */
    @Test
    public fun `cache cleanup reports a partial deletion failure`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val locked = File(application.cacheDir, "locked-cache").apply { writeCacheFile() }
        val handler = cacheHandler(application, NextLaunchCleanupWebViewGate())
        locked.setWritable(false)
        try {
            val result =
                runBlocking {
                    handler.clearCacheDirs(hasActiveWebViews = false, policy = CacheClearPolicy.MANUAL)
                }

            assertFalse(result)
            assertTrue(locked.exists())
        } finally {
            locked.setWritable(true)
        }
    }

    /** A failed cache deletion keeps the next-launch timestamp for a later retry. */
    @Test
    public fun `failed scheduled cache keeps the timestamp`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val locked = File(application.cacheDir, "locked-cache").apply { writeCacheFile() }
        val handler = cacheHandler(application, NextLaunchCleanupWebViewGate())
        val recorder = ClearTimestampRecorder(duePreferences())
        val runner = nextLaunchRunner(handler, CACHE_TEST_LAST_AT + NEXT_LAUNCH_CLEANUP_DAY_MS, recorder::write)
        locked.setWritable(false)
        try {
            val outcome = runBlocking { runner.runOnce() }

            assertEquals(NextLaunchCleanupOutcome.FAILED, outcome)
            assertNull(recorder.timestamp)
            assertNull(recorder.cleared)
        } finally {
            locked.setWritable(true)
        }
    }

    /** A successful scheduled cache advances the timestamp and marks it as a cleanup. */
    @Test
    public fun `successful scheduled cache advances the timestamp`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val handler = cacheHandler(application, NextLaunchCleanupWebViewGate())
        val recorder = ClearTimestampRecorder(duePreferences())
        val now = CACHE_TEST_LAST_AT + NEXT_LAUNCH_CLEANUP_DAY_MS
        val runner = nextLaunchRunner(handler, now, recorder::write)

        val outcome = runBlocking { runner.runOnce() }

        assertEquals(NextLaunchCleanupOutcome.CLEARED, outcome)
        assertEquals(now, recorder.timestamp)
        assertEquals(true, recorder.cleared)
        assertFalse(webViewCache.exists())
    }
}
