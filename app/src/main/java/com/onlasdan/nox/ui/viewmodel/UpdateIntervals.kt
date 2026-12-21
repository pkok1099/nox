package com.onlasdan.nox.ui.viewmodel

private const val ONE_DAY_MILLIS = 24L * 60 * 60 * 1000
private const val THREE_DAYS_MILLIS = 3L * 24L * 60 * 60 * 1000
private const val ONE_WEEK_MILLIS = 7L * 24L * 60 * 60 * 1000

/** The stored update-interval labels shared by scripts and filter lists. */
internal val UPDATE_INTERVAL_OPTIONS: List<String> =
    listOf("Every day", "Every 3 days", "Every week", "Manual")

/**
 * Returns the next stored update interval after [current].
 *
 * An unknown stored value starts at the first option, preserving the long-standing
 * script interval cycle behavior.
 */
internal fun nextUpdateInterval(current: String): String {
    val index = UPDATE_INTERVAL_OPTIONS.indexOf(current).takeIf { it >= 0 } ?: 0
    return UPDATE_INTERVAL_OPTIONS[(index + 1) % UPDATE_INTERVAL_OPTIONS.size]
}

/**
 * Returns the auto-refresh period of an ad filter [interval] in milliseconds.
 *
 * "Manual" and unknown stored labels return `null`, so the periodic filter tick must not
 * refresh anything on their behalf.
 */
internal fun adFilterUpdateIntervalMillis(interval: String): Long? =
    when (interval.lowercase()) {
        "every day" -> ONE_DAY_MILLIS
        "every 3 days" -> THREE_DAYS_MILLIS
        "every week" -> ONE_WEEK_MILLIS
        else -> null
    }
