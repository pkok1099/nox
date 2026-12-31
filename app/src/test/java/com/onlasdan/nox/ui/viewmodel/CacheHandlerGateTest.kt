package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.repository.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val CACHE_TEST_LAST_AT = 1_000L

/** Creates a cache handler with an unconfined test scope. */
private fun cacheHandler(
    application: Application,
    gate: NextLaunchCleanupWebViewGate,
    deleteEntry: (File) -> Boolean = { file -> file.deleteRecursively() },
): CacheHandler =
    CacheHandler(
        application = application,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        webViewGate = gate,
        deleteEntry = deleteEntry,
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

/** One cache-directory clear request used by the WebView-start race tests. */
private data class CacheClearRequest(
    val policy: CacheClearPolicy,
    val startSequence: Long?,
)

/** A delete hook that blocks while deleting the detached WebView cache folder. */
private class BlockingDelete {
    val started = CountDownLatch(1)
    val release = CountDownLatch(1)
    val detached = mutableListOf<File>()

    /** Builds a cache handler whose WebView tombstone deletion blocks. */
    fun handlerFor(application: Application, gate: NextLaunchCleanupWebViewGate): CacheHandler =
        cacheHandler(application, gate) { file ->
            if (file.name.startsWith("WebView$WEBVIEW_CLEAR_TOMBSTONE_SUFFIX")) {
                detached += file
                started.countDown()
                release.await(5, TimeUnit.SECONDS)
            }
            file.deleteRecursively()
        }
}

/** Starts a WebView on another thread so a blocked gate cannot deadlock the test. */
private class WebViewStartProbe(private val gate: NextLaunchCleanupWebViewGate) {
    private val startReturned = CountDownLatch(1)
    private val starter =
        Thread {
            gate.markWebViewStart()
            startReturned.countDown()
        }

    /** Starts the probe thread. */
    fun start() {
        starter.start()
    }

    /** Waits for [markWebViewStart][NextLaunchCleanupWebViewGate.markWebViewStart] to return. */
    fun awaitReturned(): Boolean = startReturned.await(2, TimeUnit.SECONDS)

    /** Marks the creation finished and joins the probe thread. */
    fun finish() {
        gate.markWebViewStartFinished()
        starter.join(2_000L)
    }
}

/** The observable result of a WebView folder delete that races a start. */
private data class WebViewDeleteRaceResult(
    val startUnblocked: Boolean,
    val clearSucceeded: Boolean,
    val liveFolderExists: Boolean,
    val tombstoneExists: Boolean,
)

/**
 * Clears the WebView folder while its deletion blocks, then starts a WebView
 * on another thread and creates the live folder the new WebView would use.
 */
private fun concurrentWebViewDelete(
    application: Application,
    gate: NextLaunchCleanupWebViewGate,
    request: CacheClearRequest,
): WebViewDeleteRaceResult {
    File(application.cacheDir, "WebView").apply { writeCacheFile() }
    val blocker = BlockingDelete()
    val handler = blocker.handlerFor(application, gate)
    val clearResult = AtomicBoolean(false)
    val job =
        CoroutineScope(Dispatchers.IO).launch {
            clearResult.set(handler.clearCacheDirs(false, request.policy, request.startSequence))
        }
    assertTrue(blocker.started.await(5, TimeUnit.SECONDS))
    val probe = WebViewStartProbe(gate)
    probe.start()
    val startUnblocked = probe.awaitReturned()
    val liveFolder = File(application.cacheDir, "WebView").apply { writeCacheFile() }
    blocker.release.countDown()
    probe.finish()
    runBlocking { job.join() }
    return WebViewDeleteRaceResult(
        startUnblocked = startUnblocked,
        clearSucceeded = clearResult.get(),
        liveFolderExists = liveFolder.exists(),
        tombstoneExists = blocker.detached.single().exists(),
    )
}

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
        gate.markWebViewStartFinished()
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

    /** A manual clear skips the WebView folder when a WebView starts after its snapshot. */
    @Test
    public fun `manual clear skips when a webview starts after the snapshot`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val gate = NextLaunchCleanupWebViewGate()
        val snapshotSequence = gate.startSequence()
        gate.markWebViewStart()
        gate.markWebViewStartFinished()
        val handler = cacheHandler(application, gate)

        val result =
            runBlocking {
                handler.clearCacheDirs(
                    hasActiveWebViews = false,
                    policy = CacheClearPolicy.MANUAL,
                    webViewStartSequence = snapshotSequence,
                )
            }

        assertFalse(result)
        assertTrue(webViewCache.exists())
    }

    /** A manual clear skips the WebView folder while a WebView creation is still running. */
    @Test
    public fun `manual clear skips while a webview creation is running`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val webViewCache = File(application.cacheDir, "WebView").apply { writeCacheFile() }
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        val snapshotSequence = gate.startSequence()
        val handler = cacheHandler(application, gate)

        val result =
            runBlocking {
                handler.clearCacheDirs(
                    hasActiveWebViews = false,
                    policy = CacheClearPolicy.MANUAL,
                    webViewStartSequence = snapshotSequence,
                )
            }

        assertFalse(result)
        assertTrue(webViewCache.exists())
    }

    /** A scheduled folder delete detaches the folder before deleting it, so a start is not blocked. */
    @Test
    public fun `scheduled folder delete does not block a webview start`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val result =
            concurrentWebViewDelete(
                application,
                NextLaunchCleanupWebViewGate(),
                CacheClearRequest(CacheClearPolicy.SCHEDULED, startSequence = null),
            )

        assertTrue(result.startUnblocked)
        assertTrue(result.clearSucceeded)
        assertTrue(result.liveFolderExists)
        assertFalse(result.tombstoneExists)
    }

    /** A manual folder delete detaches the folder before deleting it, so a start is not blocked. */
    @Test
    public fun `manual folder delete does not block a webview start`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        gate.markWebViewStartFinished()
        val snapshotSequence = gate.startSequence()
        val result =
            concurrentWebViewDelete(
                application,
                gate,
                CacheClearRequest(CacheClearPolicy.MANUAL, snapshotSequence),
            )

        assertTrue(result.startUnblocked)
        assertTrue(result.clearSucceeded)
        assertTrue(result.liveFolderExists)
        assertFalse(result.tombstoneExists)
    }
}
