package com.onlasdan.nox.data.repository

import androidx.datastore.preferences.core.Preferences

/**
 * The device-local next-launch cleanup scheduling values decoded from
 * AppPreferences.
 */
internal data class NextLaunchCleanupSchedule(
    /** Whether the opt-in is enabled. */
    val enabled: Boolean,
    /** The stored interval in days. */
    val intervalDays: Int,
    /** The last successful cleanup time, baseline seed time, or 0 when unseeded. */
    val lastCleanupAt: Long,
    /** Whether [lastCleanupAt] is a successful cleanup instead of the baseline seed. */
    val lastRunCleared: Boolean,
)

/**
 * Decodes the local next-launch cleanup schedule, keeping an invalid stored
 * interval raw so the due helper disables it instead of running early.
 * @param prefs the app preferences.
 * @return the decoded schedule.
 */
internal fun decodeNextLaunchCleanupSchedule(prefs: Preferences): NextLaunchCleanupSchedule =
    NextLaunchCleanupSchedule(
        enabled = prefs[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_ENABLED] == true,
        intervalDays =
            prefs[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_INTERVAL_DAYS]
                ?: NEXT_LAUNCH_CLEANUP_INTERVAL_ONE_WEEK,
        lastCleanupAt = prefs[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_LAST_AT] ?: 0L,
        lastRunCleared = prefs[SettingsRepository.Keys.NEXT_LAUNCH_CLEANUP_LAST_RUN_CLEARED] == true,
    )
