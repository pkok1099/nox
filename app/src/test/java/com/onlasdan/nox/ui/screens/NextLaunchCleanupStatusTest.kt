package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.ui.viewmodel.NEXT_LAUNCH_CLEANUP_DAY_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the Privacy status does not present the first-run baseline as a
 * completed cleanup, while a successful run is shown as the last cleanup.
 */
public class NextLaunchCleanupStatusTest {
    /** A seeded baseline timestamp is never labelled as a successful cleanup. */
    @Test
    public fun `baseline seed is not a successful cleanup`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 1_000L,
                nextLaunchCleanupLastRunCleared = false,
            ).toNextLaunchCleanupUiState()

        assertFalse(state.hasSuccessfulCleanup())
    }

    /** Only a timestamp written by a real clear is shown as the last cleanup. */
    @Test
    public fun `successful clear is shown as the last cleanup`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 1_000L,
                nextLaunchCleanupLastRunCleared = true,
            ).toNextLaunchCleanupUiState()

        assertTrue(state.hasSuccessfulCleanup())
    }

    /** An unseeded or failed state never claims a previous cleanup. */
    @Test
    public fun `unseeded state never claims a cleanup`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 0L,
                nextLaunchCleanupLastRunCleared = true,
            ).toNextLaunchCleanupUiState()

        assertFalse(state.hasSuccessfulCleanup())
    }

    /** An unseeded state points at the first interval, never at the next open. */
    @Test
    public fun `unseeded state schedules after first interval`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 0L,
                nextLaunchCleanupLastRunCleared = false,
            ).toNextLaunchCleanupUiState()

        val label = state.resolveNextLaunchCleanupNextLabel(effectiveEnabled = true, nowMs = 10_000L)

        assertEquals(NextLaunchCleanupNextLabel.AfterFirst, label)
        assertNotEquals(NextLaunchCleanupNextLabel.OnOpen, label)
    }

    /** A baseline seed schedules the first cleanup at seed time plus the interval. */
    @Test
    public fun `seeded baseline schedules last plus interval`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 3,
                lastNextLaunchCleanupAt = 1_000L,
                nextLaunchCleanupLastRunCleared = false,
            ).toNextLaunchCleanupUiState()
        val dueAt = 1_000L + 3L * NEXT_LAUNCH_CLEANUP_DAY_MS
        val effectiveEnabled = state.isEffectivelyEnabled()
        assertTrue(effectiveEnabled)

        assertEquals(
            NextLaunchCleanupNextLabel.At(dueAt),
            state.resolveNextLaunchCleanupNextLabel(effectiveEnabled = effectiveEnabled, nowMs = dueAt - 1L),
        )
        assertEquals(
            NextLaunchCleanupNextLabel.OnOpen,
            state.resolveNextLaunchCleanupNextLabel(effectiveEnabled = effectiveEnabled, nowMs = dueAt),
        )
    }

    /** A successful clear schedules the next cleanup at clear time plus the interval. */
    @Test
    public fun `successful clear schedules last plus interval`() {
        val state =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 2_000L,
                nextLaunchCleanupLastRunCleared = true,
            ).toNextLaunchCleanupUiState()
        val dueAt = 2_000L + 7L * NEXT_LAUNCH_CLEANUP_DAY_MS

        assertEquals(
            NextLaunchCleanupNextLabel.At(dueAt),
            state.resolveNextLaunchCleanupNextLabel(effectiveEnabled = true, nowMs = dueAt - 1L),
        )
        assertEquals(
            NextLaunchCleanupNextLabel.OnOpen,
            state.resolveNextLaunchCleanupNextLabel(effectiveEnabled = true, nowMs = dueAt),
        )
    }

    /** A disabled opt-in hides the interval and shows inactive. */
    @Test
    public fun `disabled opt-in hides the schedule`() {
        val disabled =
            AppPreferences(
                nextLaunchCleanupEnabled = false,
                nextLaunchCleanupIntervalDays = 7,
                lastNextLaunchCleanupAt = 1_000L,
                nextLaunchCleanupLastRunCleared = true,
            ).toNextLaunchCleanupUiState()
        assertFalse(disabled.isEffectivelyEnabled())
        assertEquals(
            NextLaunchCleanupNextLabel.Off,
            disabled.resolveNextLaunchCleanupNextLabel(
                effectiveEnabled = disabled.isEffectivelyEnabled(),
                nowMs = 1_000L,
            ),
        )
    }

    /** An unsupported interval hides the interval and shows inactive. */
    @Test
    public fun `invalid interval hides the schedule`() {
        val invalid =
            AppPreferences(
                nextLaunchCleanupEnabled = true,
                nextLaunchCleanupIntervalDays = 2,
                lastNextLaunchCleanupAt = 1_000L,
                nextLaunchCleanupLastRunCleared = true,
            ).toNextLaunchCleanupUiState()
        assertFalse(invalid.isEffectivelyEnabled())
        assertEquals(
            NextLaunchCleanupNextLabel.Off,
            invalid.resolveNextLaunchCleanupNextLabel(
                effectiveEnabled = invalid.isEffectivelyEnabled(),
                nowMs = 1_000L,
            ),
        )
    }
}
