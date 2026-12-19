package com.onlasdan.nox.ui.screens

import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.SniffedCategory

/** Returns the display label resource of the history bucket for a visit time. */
@StringRes
internal fun historyBucketLabelRes(visitedAt: Long, dayStarts: Triple<Long, Long, Long>): Int =
    when {
        visitedAt >= dayStarts.first -> R.string.data_history_today
        visitedAt >= dayStarts.second -> R.string.data_history_yesterday
        visitedAt >= dayStarts.third -> R.string.data_history_last_week
        else -> R.string.data_history_older
    }

/**
 * Returns the display label resource of a stored download status.
 *
 * The stored sentinel values must stay unchanged; unknown values return `null` so callers fall
 * back to the raw stored status.
 */
@StringRes
internal fun downloadStatusLabelRes(status: String): Int? =
    when (status) {
        "Selesai" -> R.string.action_done
        "Gagal" -> R.string.data_download_status_failed
        "Dijeda" -> R.string.data_download_status_paused
        "Mengunduh" -> R.string.data_download_status_downloading
        else -> null
    }

/**
 * Returns the display label resource of a stored download location.
 *
 * The default sentinel is mapped to a localized label; custom folder names return `null` so
 * callers display the stored folder name unchanged.
 */
@StringRes
internal fun downloadLocationLabelRes(location: String): Int? =
    if (location == "Default location") {
        R.string.download_location_default
    } else {
        null
    }

/**
 * Returns the display label resource of a stored script update interval.
 *
 * Unknown intervals return `null` so callers fall back to the raw stored value.
 */
@StringRes
internal fun scriptsIntervalLabelRes(interval: String): Int? =
    when (interval) {
        "Every day" -> R.string.data_scripts_interval_daily
        "Every 3 days" -> R.string.data_scripts_interval_three_days
        "Every week" -> R.string.data_scripts_interval_weekly
        "Manual" -> R.string.data_scripts_interval_manual
        else -> null
    }

/** Returns the display label resource of a sniffed resource category. */
@StringRes
internal fun sniffedCategoryLabelRes(category: SniffedCategory): Int =
    when (category) {
        SniffedCategory.VIDEO -> R.string.data_sniffer_category_video
        SniffedCategory.AUDIO -> R.string.data_sniffer_category_audio
        SniffedCategory.IMAGE -> R.string.data_sniffer_category_image
        SniffedCategory.OTHER -> R.string.section_other
    }
