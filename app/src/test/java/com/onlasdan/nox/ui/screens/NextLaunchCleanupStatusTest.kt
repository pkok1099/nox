package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.repository.AppPreferences
import org.junit.Assert.assertFalse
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
}
