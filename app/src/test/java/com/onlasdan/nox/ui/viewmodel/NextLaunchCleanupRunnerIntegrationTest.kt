package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.repository.AppPreferences
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val RUNNER_TEST_LAST_AT = 1_000L
private const val RUNNER_TEST_SEED_AT = 500L

/**
 * Integration checks wiring the next-launch runner to the real silent
 * scheduled clear path: first-run baseline, backwards clock, failed retry and
 * timestamp-only-after-success.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class NextLaunchCleanupRunnerIntegrationTest {
    private lateinit var harness: ClearDataTestHarness

    @Before
    public fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        harness = ClearDataTestHarness(application)
    }

    @After
    public fun tearDown() {
        harness.close()
    }

    /** A first run only seeds the baseline and never clears or reports success. */
    @Test
    public fun `first run seeds baseline without clearing`() {
        val recorder =
            ClearTimestampRecorder(
                AppPreferences(nextLaunchCleanupEnabled = true, nextLaunchCleanupIntervalDays = 1),
            )
        val runner = harness.runner(RUNNER_TEST_SEED_AT, { recorder.preferences }, recorder::write)

        assertEquals(NextLaunchCleanupOutcome.FIRST_RUN_SEEDED, runBlocking { runner.runOnce() })
        assertEquals(RUNNER_TEST_SEED_AT, recorder.timestamp)
        assertEquals(false, recorder.cleared)
        assertTrue(harness.cacheCalls.isEmpty())
        assertTrue(harness.webDataCalls.isEmpty())
        assertTrue(harness.toasts.isEmpty())
    }

    /** A clock that moved backwards skips without clearing or rewriting the baseline. */
    @Test
    public fun `clock back skips without clearing`() {
        val recorder = ClearTimestampRecorder(duePreferences())
        val runner = harness.runner(RUNNER_TEST_LAST_AT - 1L, { recorder.preferences }, recorder::write)

        assertEquals(NextLaunchCleanupOutcome.CLOCK_BACK, runBlocking { runner.runOnce() })
        assertNull(recorder.timestamp)
        assertNull(recorder.cleared)
        assertTrue(harness.cacheCalls.isEmpty())
        assertTrue(harness.webDataCalls.isEmpty())
        assertTrue(harness.toasts.isEmpty())
    }

    /** A failed scheduled clear keeps the timestamp; the next launch retries and advances it. */
    @Test
    public fun `failed scheduled clear retries next launch`() {
        val now = RUNNER_TEST_LAST_AT + NEXT_LAUNCH_CLEANUP_DAY_MS
        val recorder = ClearTimestampRecorder(duePreferences())
        harness.operations.clearCacheDirs = { _, _, _ -> false }
        val failed = harness.runner(now, { recorder.preferences }, recorder::write)

        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { failed.runOnce() })
        assertNull(recorder.timestamp)
        assertNull(recorder.cleared)
        assertTrue(harness.toasts.isEmpty())

        harness.operations.clearCacheDirs = { _, _, _ -> true }
        val retry = harness.runner(now, { recorder.preferences }, recorder::write)

        assertEquals(NextLaunchCleanupOutcome.CLEARED, runBlocking { retry.runOnce() })
        assertEquals(now, recorder.timestamp)
        assertEquals(true, recorder.cleared)
        assertTrue(harness.toasts.isEmpty())
    }

    /** Due preferences with a fixed first timestamp. */
    private fun duePreferences(): AppPreferences =
        AppPreferences(
            nextLaunchCleanupEnabled = true,
            nextLaunchCleanupIntervalDays = 1,
            lastNextLaunchCleanupAt = RUNNER_TEST_LAST_AT,
        )
}
