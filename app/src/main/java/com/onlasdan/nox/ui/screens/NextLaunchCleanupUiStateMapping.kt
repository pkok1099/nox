package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.ui.viewmodel.isNextLaunchCleanupIntervalValid
import com.onlasdan.nox.ui.viewmodel.nextNextLaunchCleanupAt
import com.onlasdan.nox.ui.viewmodel.shouldRunNextLaunchCleanup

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

/** Whether the opt-in and its stored interval make the schedule effective. */
internal fun NextLaunchCleanupUiState.isEffectivelyEnabled(): Boolean =
    enabled && isNextLaunchCleanupIntervalValid(intervalDays)

/**
 * Maps the visible state to the next-cleanup label without reading the clock.
 * @param effectiveEnabled whether the opt-in and interval are effective.
 * @param nowMs the current wall-clock time.
 * @return the label to show.
 */
internal fun NextLaunchCleanupUiState.resolveNextLaunchCleanupNextLabel(
    effectiveEnabled: Boolean,
    nowMs: Long,
): NextLaunchCleanupNextLabel =
    when {
        !effectiveEnabled -> {
            NextLaunchCleanupNextLabel.Off
        }

        lastCleanupAt <= 0L -> {
            NextLaunchCleanupNextLabel.AfterFirst
        }

        shouldRunNextLaunchCleanup(
            nowMs = nowMs,
            lastCleanupAtMs = lastCleanupAt,
            intervalDays = intervalDays,
        ) -> {
            NextLaunchCleanupNextLabel.OnOpen
        }

        else -> {
            val nextAt = nextNextLaunchCleanupAt(lastCleanupAt, intervalDays)
            if (nextAt == null) {
                NextLaunchCleanupNextLabel.AfterFirst
            } else {
                NextLaunchCleanupNextLabel.At(nextAt)
            }
        }
    }
