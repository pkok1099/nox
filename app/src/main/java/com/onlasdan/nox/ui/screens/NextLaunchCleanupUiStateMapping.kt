package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.repository.AppPreferences

/** Maps the device-local preferences to the visible next-launch cleanup state. */
internal fun AppPreferences.toNextLaunchCleanupUiState(): NextLaunchCleanupUiState =
    NextLaunchCleanupUiState(
        enabled = nextLaunchCleanupEnabled,
        intervalDays = nextLaunchCleanupIntervalDays,
        lastCleanupAt = lastNextLaunchCleanupAt,
        lastRunCleared = nextLaunchCleanupLastRunCleared,
    )

/** Whether the visible state records a real cleanup instead of the first-run seed. */
internal fun NextLaunchCleanupUiState.hasSuccessfulCleanup(): Boolean = lastRunCleared && lastCleanupAt > 0L
