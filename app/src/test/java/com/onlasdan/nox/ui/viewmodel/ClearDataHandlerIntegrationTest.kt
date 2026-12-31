package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ClearDataSelection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Fake-driven integration checks for [ClearDataHandler]: the silent scheduled
 * path, the shared clear slot, the manual exit/cache-only/padam paths and the
 * user feedback on cache success or failure.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class ClearDataHandlerIntegrationTest {
    private lateinit var application: Application
    private lateinit var harness: ClearDataTestHarness

    @Before
    public fun setUp() {
        application = ApplicationProvider.getApplicationContext<Application>()
        harness = ClearDataTestHarness(application)
    }

    @After
    public fun tearDown() {
        harness.close()
    }

    /** The scheduled path clears only cache, stays silent and never persists a selection. */
    @Test
    public fun `scheduled cache clear is silent and cache only`() {
        val before = harness.state.settings.value.clearDataSelection

        val result = runBlocking { harness.handler.clearScheduledCache() }

        assertTrue(result)
        assertEquals(
            listOf(WebDataCall(cache = true, formData = false, webStorage = false, cookies = false)),
            harness.webDataCalls,
        )
        assertEquals(
            listOf(CacheCall(hasActiveWebViews = false, policy = CacheClearPolicy.SCHEDULED)),
            harness.cacheCalls,
        )
        assertEquals(before, harness.state.settings.value.clearDataSelection)
        assertTrue(harness.persistedSelections.isEmpty())
        assertTrue(harness.toasts.isEmpty())
        assertEquals(0, harness.historyClearCalls)
        assertEquals(0, harness.tabClearCalls)
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A WebView that already started makes the scheduled clear skip without any work. */
    @Test
    public fun `scheduled cache clear skips after webview start`() {
        harness.state.nextLaunchCleanupWebViewGate.markWebViewStart()

        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        assertTrue(harness.webDataCalls.isEmpty())
        assertTrue(harness.cacheCalls.isEmpty())
        assertTrue(harness.toasts.isEmpty())
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A currently active WebView also makes the scheduled clear skip. */
    @Test
    public fun `scheduled cache clear skips with active webview`() {
        harness.activeWebViews = true

        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        assertTrue(harness.webDataCalls.isEmpty())
        assertTrue(harness.cacheCalls.isEmpty())
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** The shared count rises while a scheduled cache clear is running and falls afterwards. */
    @Test
    public fun `active clear count follows a scheduled run`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearCacheDirs = { _, _, _ ->
            started.complete(Unit)
            release.await()
            true
        }
        var result = false
        val job =
            CoroutineScope(Dispatchers.Default).launch {
                result = harness.handler.clearScheduledCache()
            }

        runBlocking { started.await() }
        assertTrue(harness.handler.clearInFlight)
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        release.complete(Unit)
        runBlocking { job.join() }
        assertTrue(result)
        assertFalse(harness.handler.clearInFlight)
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A manual clear holding the slot makes the scheduled path skip. */
    @Test
    public fun `scheduled cache clear skips while manual clear holds the slot`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearHistory = {
            started.complete(Unit)
            release.await()
        }

        harness.handler.executeClearData(ClearDataSelection(history = true))
        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        val webDataBeforeScheduled = harness.webDataCalls.size
        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        assertEquals(webDataBeforeScheduled, harness.webDataCalls.size)
        release.complete(Unit)
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 }
        assertEquals(listOf(ClearDataSelection(history = true)), harness.persistedSelections)
        assertEquals(1, harness.toasts.size)
    }

    /** A clear-on-exit holding the slot makes the scheduled path skip. */
    @Test
    public fun `scheduled cache clear skips while clear on exit holds the slot`() {
        runBlocking {
            harness.state.repository.updateSettings {
                it.copy(clearDataSelection = ClearDataSelection(history = true))
            }
        }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearHistory = {
            started.complete(Unit)
            release.await()
        }

        harness.handler.clearOnExit()
        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        release.complete(Unit)
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 }
        assertTrue(harness.persistedSelections.isEmpty())
        assertTrue(harness.toasts.isEmpty())
    }

    /** A cache-only clear holding the slot makes the scheduled path skip. */
    @Test
    public fun `scheduled cache clear skips while cache only holds the slot`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearCacheDirs = { hasActive, policy, webViewStartSequence ->
            harness.cacheCalls += CacheCall(hasActive, policy)
            harness.cacheStartSequences += webViewStartSequence
            started.complete(Unit)
            release.await()
            true
        }

        harness.handler.clearCacheOnly()
        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        release.complete(Unit)
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 && harness.toasts.isNotEmpty() }
        assertTrue(harness.persistedSelections.isEmpty())
    }

    /** A padam holding the slot makes the scheduled path skip. */
    @Test
    public fun `scheduled cache clear skips while padam holds the slot`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearTabs = {
            started.complete(Unit)
            release.await()
        }

        harness.handler.confirmPadam()
        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertFalse(runBlocking { harness.handler.clearScheduledCache() })
        release.complete(Unit)
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 }
        assertTrue(harness.persistedSelections.isEmpty())
        assertEquals(
            listOf(harness.state.localizedString(R.string.msg_all_tabs_closed_data_cleared)),
            harness.toasts,
        )
    }

    /** A successful manual cache clear keeps the normal success message. */
    @Test
    public fun `manual cache clear success keeps the success toast`() {
        val previousMb = harness.state.cacheHandler.cacheSizeMb.value
        val expected =
            if (previousMb >= MIN_CACHE_FREED_MB) {
                harness.state.localizedString(
                    R.string.msg_cache_cleared_mb,
                    String.format(Locale.US, "%.2f", previousMb),
                )
            } else {
                harness.state.localizedString(R.string.msg_cache_cleared)
            }

        harness.handler.clearCacheOnly()
        waitForClearTest { harness.toasts.isNotEmpty() }

        assertEquals(listOf(expected), harness.toasts)
        assertEquals(
            listOf(CacheCall(hasActiveWebViews = false, policy = CacheClearPolicy.MANUAL)),
            harness.cacheCalls,
        )
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A failed manual cache clear reports failure instead of claiming success. */
    @Test
    public fun `manual cache clear failure does not toast success`() {
        harness.operations.clearCacheDirs = { hasActive, policy, webViewStartSequence ->
            harness.cacheCalls += CacheCall(hasActive, policy)
            harness.cacheStartSequences += webViewStartSequence
            false
        }

        harness.handler.clearCacheOnly()
        waitForClearTest { harness.toasts.isNotEmpty() }

        assertEquals(
            listOf(harness.state.localizedString(R.string.msg_cache_clear_failed)),
            harness.toasts,
        )
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A cache-only clear holds the slot from its first work, not only the background part. */
    @Test
    public fun `cache only clear claims the slot before its first work`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearWebData = { _, _, _, _ ->
            started.complete(Unit)
            runBlocking { release.await() }
        }
        var finished = false
        val job =
            CoroutineScope(Dispatchers.Default).launch {
                harness.handler.clearCacheOnly()
                finished = true
            }

        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertTrue(harness.handler.clearInFlight)
        release.complete(Unit)
        runBlocking { job.join() }
        waitForClearTest { harness.toasts.isNotEmpty() && harness.handler.activeClearCountSnapshot == 0 }

        assertTrue(finished)
        assertTrue(harness.cacheCalls.isNotEmpty())
    }

    /** A throw before the background work still releases the cache-only slot. */
    @Test
    public fun `cache only clear releases the slot when web data clearing throws`() {
        harness.operations.clearWebData = { _, _, _, _ -> error("boom") }

        assertThrows(IllegalStateException::class.java) { harness.handler.clearCacheOnly() }

        assertEquals(0, harness.handler.activeClearCountSnapshot)
        assertFalse(harness.handler.clearInFlight)
        assertTrue(harness.cacheCalls.isEmpty())
        assertTrue(harness.toasts.isEmpty())
    }

    /** A cancelled state scope does not leak the cache-only slot. */
    @Test
    public fun `cache only clear releases the slot when the scope is already cancelled`() {
        harness.cancelStateScope()

        harness.handler.clearCacheOnly()

        assertEquals(0, harness.handler.activeClearCountSnapshot)
        assertTrue(harness.cacheCalls.isEmpty())
        assertTrue(harness.toasts.isEmpty())
    }

    /** Cancelling the background cache work still releases the cache-only slot. */
    @Test
    public fun `cache only clear releases the slot when its work is cancelled`() {
        val started = CompletableDeferred<Unit>()
        val never = CompletableDeferred<Unit>()
        harness.operations.clearCacheDirs = { _, _, _ ->
            started.complete(Unit)
            never.await()
            true
        }

        harness.handler.clearCacheOnly()
        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        harness.cancelStateScope()
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 }

        assertTrue(harness.toasts.isEmpty())
    }

    /** A cache-only clear passes the WebView start sequence snapshot to the cache handler. */
    @Test
    public fun `cache only clear passes the webview start sequence snapshot`() {
        val gate = harness.state.nextLaunchCleanupWebViewGate
        gate.markWebViewStart()
        gate.markWebViewStartFinished()
        val snapshotSequence = gate.startSequence()

        harness.handler.clearCacheOnly()
        waitForClearTest { harness.toasts.isNotEmpty() && harness.handler.activeClearCountSnapshot == 0 }

        assertEquals(listOf(snapshotSequence), harness.cacheStartSequences)
    }

    /** Padam claims the slot before its first wipe and releases it when the work ends. */
    @Test
    public fun `padam claims the slot before its first work`() {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        harness.operations.clearWebData = { _, _, _, _ ->
            started.complete(Unit)
            runBlocking { release.await() }
        }
        var finished = false
        val job =
            CoroutineScope(Dispatchers.Default).launch {
                harness.handler.confirmPadam()
                finished = true
            }

        runBlocking { started.await() }
        assertEquals(1, harness.handler.activeClearCountSnapshot)
        assertTrue(harness.handler.clearInFlight)
        release.complete(Unit)
        runBlocking { job.join() }
        waitForClearTest { harness.handler.activeClearCountSnapshot == 0 }

        assertTrue(finished)
        assertTrue(harness.toasts.isNotEmpty())
    }

    /** A failed padam releases the slot so the scheduled cleanup is not blocked forever. */
    @Test
    public fun `failed padam releases the slot and allows a later scheduled cleanup`() {
        harness.operations.clearHistory = { error("boom") }

        harness.handler.confirmPadam()
        waitForClearTest {
            harness.handler.activeClearCountSnapshot == 0 && harness.uncaughtExceptions.isNotEmpty()
        }

        assertTrue(runBlocking { harness.handler.clearScheduledCache() })
        assertEquals(0, harness.handler.activeClearCountSnapshot)
    }

    /** A manual clear with an already cancelled scope does not leak the slot. */
    @Test
    public fun `manual clear releases the slot when the scope is already cancelled`() {
        harness.cancelStateScope()

        harness.handler.executeClearData(ClearDataSelection(history = true))

        assertEquals(0, harness.handler.activeClearCountSnapshot)
        assertEquals(0, harness.historyClearCalls)
    }
}
