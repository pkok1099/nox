package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.repository.AppPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure and fake-clock tests for the opt-in next-launch cache cleanup: due
 * rules, clock failures, guards, selection mapping, one run per launch and
 * timestamp-only-after-success.
 */
public class NextLaunchCleanupTest {
    /** A fake clock, preferences, guard and clear runner. */
    private class Fake(
        var preferences: AppPreferences =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 0L,
            ),
        var clearResult: Boolean = true,
        var clearFailure: Throwable? = null,
        var writeFailure: Throwable? = null,
        var onClear: () -> Unit = {},
    ) {
        /** The fake wall clock. */
        var nowMs: Long = 1_000L

        /** The active guard snapshot. */
        var guard: NextLaunchCleanupGuardState = NextLaunchCleanupGuardState()

        /** How many times the cache clear ran. */
        var clearCalls: Int = 0

        /** The last stored timestamp, if written. */
        var storedTimestamp: Long? = null

        /** Whether the last stored timestamp records a real cleanup. */
        var storedCleared: Boolean? = null

        /** The failures reported by the runner. */
        val failures: MutableList<NextLaunchCleanupFailure> = mutableListOf()

        /** The runner under test. */
        val runner: NextLaunchCleanupRunner =
            NextLaunchCleanupRunner(
                clockMs = { nowMs },
                readPreferences = { preferences },
                writeLastCleanupAt = { timestampMs, cleared ->
                    writeFailure?.let { throw it }
                    storedTimestamp = timestampMs
                    storedCleared = cleared
                    preferences =
                        preferences.copy(
                            lastNextLaunchCleanupAt = timestampMs,
                            nextLaunchCleanupLastRunCleared = cleared,
                        )
                },
                readGuard = { guard },
                clearCache = {
                    clearCalls++
                    onClear()
                    clearFailure?.let { throw it }
                    clearResult
                },
                reportFailure = { failure, _ -> failures += failure },
            )
    }

    /** Disabled and invalid configurations never run, whatever the timestamp. */
    @Test
    public fun `disabled and invalid intervals never run`() {
        assertFalse(
            shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 1L, intervalDays = 7, enabled = false),
        )
        assertFalse(shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 1L, intervalDays = 0, enabled = true))
        assertFalse(
            shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 1L, intervalDays = -1, enabled = true),
        )
        assertFalse(shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 1L, intervalDays = 2, enabled = true))
        assertFalse(shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 1L, intervalDays = 8, enabled = true))
        assertTrue(isNextLaunchCleanupIntervalValid(1))
        assertTrue(isNextLaunchCleanupIntervalValid(3))
        assertTrue(isNextLaunchCleanupIntervalValid(7))
    }

    /** A missing timestamp is a first run and must never clear. */
    @Test
    public fun `first run never clears`() {
        assertFalse(shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = 0L, intervalDays = 7, enabled = true))
        assertFalse(
            shouldRunNextLaunchCleanup(nowMs = 10_000L, lastCleanupAtMs = -5L, intervalDays = 1, enabled = true),
        )
        assertNull(nextNextLaunchCleanupAt(lastCleanupAtMs = 0L, intervalDays = 7))
    }

    /** A backwards clock is skipped without resetting the timestamp. */
    @Test
    public fun `clock moving backwards is skipped`() {
        assertFalse(
            shouldRunNextLaunchCleanup(nowMs = 999L, lastCleanupAtMs = 1_000L, intervalDays = 1, enabled = true),
        )
    }

    /** Due starts exactly at the interval boundary for every supported interval. */
    @Test
    public fun `interval boundary is due`() {
        listOf(1, 3, 7).forEach { days ->
            val intervalMs = days.toLong() * NEXT_LAUNCH_CLEANUP_DAY_MS
            val last = 5_000L
            assertFalse(shouldRunNextLaunchCleanup(last + intervalMs - 1L, last, days, enabled = true))
            assertTrue(shouldRunNextLaunchCleanup(last + intervalMs, last, days, enabled = true))
            assertTrue(shouldRunNextLaunchCleanup(last + intervalMs + 1L, last, days, enabled = true))
        }
        assertFalse(shouldRunNextLaunchCleanup(5_000L, 5_000L, intervalDays = 7, enabled = true))
    }

    /** The next-at helper exposes the earliest possible run or null when unseeded/invalid. */
    @Test
    public fun `next at helper`() {
        assertEquals(1_000L + 3L * NEXT_LAUNCH_CLEANUP_DAY_MS, nextNextLaunchCleanupAt(1_000L, 3))
        assertNull(nextNextLaunchCleanupAt(0L, 7))
        assertNull(nextNextLaunchCleanupAt(1_000L, 2))
    }

    /** The WebView gate lets folder work run only before a WebView starts. */
    @Test
    public fun `webview gate serializes folder work`() {
        val gate = NextLaunchCleanupWebViewGate()
        assertFalse(gate.isStarted())
        var runs = 0
        assertNotNull(gate.claimIfNotStarted { runs++ })
        assertEquals(1, runs)
        gate.markWebViewStart()
        assertTrue(gate.isStarted())
        assertNull(gate.claimIfNotStarted { runs++ })
        assertEquals(1, runs)
        gate.markWebViewStartFinished()
        assertEquals(0, gate.startingCount())
        assertTrue(gate.isStarted())
    }

    /** The manual gate allows an inactive WebView folder but rejects a newer start. */
    @Test
    public fun `manual gate tracks starts and in progress creation`() {
        val gate = NextLaunchCleanupWebViewGate()
        gate.markWebViewStart()
        gate.markWebViewStartFinished()
        val inactiveSequence = gate.startSequence()

        assertNotNull(gate.claimIfNoStartSince(inactiveSequence) { true })
        gate.markWebViewStart()
        assertNull(gate.claimIfNoStartSince(inactiveSequence) { true })
        assertNull(gate.claimIfNoStartSince(gate.startSequence()) { true })
        gate.markWebViewStartFinished()
        assertNotNull(gate.claimIfNoStartSince(gate.startSequence()) { true })
    }

    /** Every guard blocks a due cleanup; only the all-clear snapshot allows it. */
    @Test
    public fun `guards block unsafe runs`() {
        assertTrue(canRunNextLaunchCleanup(NextLaunchCleanupGuardState()))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(clearOnExitEnabled = true)))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(manualClearInFlight = true)))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(backupRestorePending = true)))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(webDavSyncInFlight = true)))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(webViewLoadStarted = true)))
        assertFalse(canRunNextLaunchCleanup(NextLaunchCleanupGuardState(webViewsActive = true)))
    }

    /** The scheduled selection maps to cache only and never to the other categories. */
    @Test
    public fun `scheduled selection maps to cache only`() {
        val plan = clearDataPlan(NEXT_LAUNCH_CLEANUP_SELECTION)
        assertTrue(plan.cache)
        assertFalse(plan.formData)
        assertFalse(plan.webStorage)
        assertFalse(plan.cookies)
        assertFalse(plan.history)
        assertFalse(plan.closedTabs)
        assertEquals(
            ClearDataSelection(
                cache = true,
                formData = false,
                history = false,
                closedTabs = false,
                webStorage = false,
                cookies = false,
                appCache = true,
            ),
            NEXT_LAUNCH_CLEANUP_SELECTION,
        )
    }

    /** First run seeds the timestamp of the ready startup without clearing. */
    @Test
    public fun `first run seeds and does not clear`() {
        val fake = Fake()
        val outcome = runBlocking { fake.runner.runOnce() }
        assertEquals(NextLaunchCleanupOutcome.FIRST_RUN_SEEDED, outcome)
        assertEquals(0, fake.clearCalls)
        assertEquals(1_000L, fake.storedTimestamp)
        assertEquals(false, fake.storedCleared)
    }

    /** A due run clears and only then advances the timestamp to the run time. */
    @Test
    public fun `due run clears then advances timestamp`() {
        val fake = Fake(preferences = duePreferences(intervalDays = 3))
        val now = 1_000L + 3L * NEXT_LAUNCH_CLEANUP_DAY_MS
        fake.nowMs = now
        val outcome = runBlocking { fake.runner.runOnce() }
        assertEquals(NextLaunchCleanupOutcome.CLEARED, outcome)
        assertEquals(1, fake.clearCalls)
        assertEquals(now, fake.storedTimestamp)
        assertEquals(true, fake.storedCleared)
        assertTrue(fake.failures.isEmpty())
    }

    /** A not-due or clock-back run does nothing. */
    @Test
    public fun `not due and clock back do nothing`() {
        val fake = Fake(preferences = duePreferences(intervalDays = 7))
        fake.nowMs = 1_000L + 7L * NEXT_LAUNCH_CLEANUP_DAY_MS - 1L
        assertEquals(NextLaunchCleanupOutcome.NOT_DUE, runBlocking { fake.runner.runOnce() })
        assertEquals(0, fake.clearCalls)
        assertNull(fake.storedTimestamp)

        val clockBack = Fake(preferences = duePreferences(intervalDays = 7))
        clockBack.nowMs = 500L
        assertEquals(NextLaunchCleanupOutcome.CLOCK_BACK, runBlocking { clockBack.runner.runOnce() })
        assertEquals(0, clockBack.clearCalls)
        assertNull(clockBack.storedTimestamp)
    }

    /** Disabled and invalid stored intervals never clear. */
    @Test
    public fun `disabled and invalid runner outcomes`() {
        val disabled = Fake(preferences = AppPreferences(nextLaunchCleanupEnabled = false))
        assertEquals(NextLaunchCleanupOutcome.DISABLED, runBlocking { disabled.runner.runOnce() })
        assertEquals(0, disabled.clearCalls)

        val invalid =
            Fake(
                preferences =
                    AppPreferences(
                        nextLaunchCleanupEnabled = true,
                        nextLaunchCleanupIntervalDays = 2,
                        lastNextLaunchCleanupAt = 1L,
                    ),
            )
        assertEquals(NextLaunchCleanupOutcome.INVALID_INTERVAL, runBlocking { invalid.runner.runOnce() })
        assertEquals(0, invalid.clearCalls)
    }

    /** Every guard skips a due run without updating the timestamp. */
    @Test
    public fun `guard snapshot skips without timestamp`() {
        val guards =
            listOf(
                NextLaunchCleanupGuardState(clearOnExitEnabled = true),
                NextLaunchCleanupGuardState(manualClearInFlight = true),
                NextLaunchCleanupGuardState(backupRestorePending = true),
                NextLaunchCleanupGuardState(webDavSyncInFlight = true),
                NextLaunchCleanupGuardState(webViewLoadStarted = true),
                NextLaunchCleanupGuardState(webViewsActive = true),
            )
        guards.forEach { guard ->
            val fake = Fake(preferences = duePreferences(intervalDays = 1))
            fake.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
            fake.guard = guard
            assertEquals(NextLaunchCleanupOutcome.SKIPPED_GUARD, runBlocking { fake.runner.runOnce() })
            assertEquals(0, fake.clearCalls)
            assertNull(fake.storedTimestamp)
        }
    }

    /** A failed or throwing clear keeps the timestamp for a retry on the next launch. */
    @Test
    public fun `clear failure keeps timestamp`() {
        val falseResult = Fake(preferences = duePreferences(intervalDays = 1), clearResult = false)
        falseResult.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { falseResult.runner.runOnce() })
        assertEquals(1, falseResult.clearCalls)
        assertNull(falseResult.storedTimestamp)
        assertEquals(listOf(NextLaunchCleanupFailure.CLEAR), falseResult.failures)

        val crash = Fake(preferences = duePreferences(intervalDays = 1), clearFailure = IllegalStateException("boom"))
        crash.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { crash.runner.runOnce() })
        assertNull(crash.storedTimestamp)
        assertEquals(listOf(NextLaunchCleanupFailure.CLEAR), crash.failures)
    }

    /** A guard that becomes unsafe while the cache work runs keeps the timestamp. */
    @Test
    public fun `guard appearing during clear keeps timestamp`() {
        val fake = Fake(preferences = duePreferences(intervalDays = 1))
        fake.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        fake.onClear = {
            fake.guard = NextLaunchCleanupGuardState(backupRestorePending = true)
        }

        val outcome = runBlocking { fake.runner.runOnce() }

        assertEquals(NextLaunchCleanupOutcome.SKIPPED_GUARD, outcome)
        assertEquals(1, fake.clearCalls)
        assertNull(fake.storedTimestamp)
        assertTrue(fake.failures.isEmpty())
    }

    /** A timestamp write failure after the clear is a failure and does not advance. */
    @Test
    public fun `timestamp write failure is reported`() {
        val fake = Fake(preferences = duePreferences(intervalDays = 1), writeFailure = IllegalStateException("boom"))
        fake.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { fake.runner.runOnce() })
        assertEquals(1, fake.clearCalls)
        assertNull(fake.storedTimestamp)
        assertEquals(listOf(NextLaunchCleanupFailure.TIMESTAMP), fake.failures)
    }

    /** A failed launch retries safely on the next launch. */
    @Test
    public fun `next launch retries after failure`() {
        val failed = Fake(preferences = duePreferences(intervalDays = 1), clearResult = false)
        failed.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { failed.runner.runOnce() })
        assertNull(failed.storedTimestamp)

        val retry = Fake(preferences = failed.preferences)
        retry.nowMs = failed.nowMs
        assertEquals(NextLaunchCleanupOutcome.CLEARED, runBlocking { retry.runner.runOnce() })
        assertEquals(1, retry.clearCalls)
        assertEquals(retry.nowMs, retry.storedTimestamp)
    }

    /** One runner handles at most one cleanup per cold start. */
    @Test
    public fun `once per launch`() {
        val fake = Fake(preferences = duePreferences(intervalDays = 1))
        fake.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        assertEquals(NextLaunchCleanupOutcome.CLEARED, runBlocking { fake.runner.runOnce() })
        assertEquals(
            NextLaunchCleanupOutcome.ALREADY_HANDLED,
            runBlocking { fake.runner.runOnce() },
        )
        assertEquals(1, fake.clearCalls)
    }

    /** Reading the local preferences failing is a safe failure with no clear. */
    @Test
    public fun `read failure is reported`() {
        var reported: NextLaunchCleanupFailure? = null
        var clears = 0
        val runner =
            NextLaunchCleanupRunner(
                clockMs = { 1_000L },
                readPreferences = { error("unreadable") },
                writeLastCleanupAt = { _, _ -> },
                readGuard = { NextLaunchCleanupGuardState() },
                clearCache = {
                    clears++
                    true
                },
                reportFailure = { failure, _ -> reported = failure },
            )
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { runner.runOnce() })
        assertEquals(NextLaunchCleanupFailure.READ, reported)
        assertEquals(0, clears)
    }

    /** A failed first-run seed is reported and no clear happens. */
    @Test
    public fun `first run seed failure is reported`() {
        val fake = Fake(writeFailure = IllegalStateException("boom"))
        assertEquals(NextLaunchCleanupOutcome.FAILED, runBlocking { fake.runner.runOnce() })
        assertEquals(0, fake.clearCalls)
        assertNull(fake.storedTimestamp)
        assertEquals(listOf(NextLaunchCleanupFailure.TIMESTAMP), fake.failures)
    }

    /** The stored timestamp only claims a cleanup after a real success. */
    @Test
    public fun `seed and successful clear are distinguishable`() {
        val seeded = Fake()
        runBlocking { seeded.runner.runOnce() }
        assertFalse(seeded.preferences.nextLaunchCleanupLastRunCleared)

        val cleared = Fake(preferences = duePreferences(intervalDays = 1))
        cleared.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        runBlocking { cleared.runner.runOnce() }
        assertTrue(cleared.preferences.nextLaunchCleanupLastRunCleared)

        val failed = Fake(preferences = duePreferences(intervalDays = 1), clearResult = false)
        failed.nowMs = 1_000L + NEXT_LAUNCH_CLEANUP_DAY_MS
        runBlocking { failed.runner.runOnce() }
        assertFalse(failed.preferences.nextLaunchCleanupLastRunCleared)
        assertNull(failed.storedTimestamp)
    }

    /** Due preferences with a fixed first timestamp. */
    private fun duePreferences(intervalDays: Int): AppPreferences =
        AppPreferences(
            nextLaunchCleanupEnabled = true,
            nextLaunchCleanupIntervalDays = intervalDays,
            lastNextLaunchCleanupAt = 1_000L,
        )
}
