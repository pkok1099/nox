package com.onlasdan.nox.ui.screens

import android.content.res.Resources
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.viewmodel.webDavStatusText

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
        DOWNLOAD_STATUS_DONE -> R.string.action_done
        DOWNLOAD_STATUS_FAILED -> R.string.data_download_status_failed
        DOWNLOAD_STATUS_PAUSED -> R.string.data_download_status_paused
        DOWNLOAD_STATUS_DOWNLOADING -> R.string.data_download_status_downloading
        else -> null
    }

/**
 * Returns the display label resource of the default download location sentinel.
 *
 * Custom folder names return `null` so callers display the stored folder name unchanged.
 */
@StringRes
internal fun downloadLocationLabelRes(location: String): Int? =
    if (location == DOWNLOAD_LOCATION_DEFAULT) {
        R.string.download_location_default
    } else {
        null
    }

/** Returns the display label resource of a downloads list sort option. */
@StringRes
internal fun downloadSortLabelRes(sort: DownloadSort): Int =
    when (sort) {
        DownloadSort.NEWEST -> R.string.downloads_sort_newest
        DownloadSort.OLDEST -> R.string.downloads_sort_oldest
        DownloadSort.NAME_AZ -> R.string.downloads_sort_name
        DownloadSort.STATUS -> R.string.downloads_sort_status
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

/**
 * Returns the display label resource of a stored WebDAV last-sync status.
 *
 * Only stable status messages persisted by `WebDavSyncHandler` are mapped;
 * dynamic or unknown values return `null` so callers fall back to the raw stored status.
 */
@StringRes
internal fun lastSyncStatusLabelRes(status: String): Int? = lastSyncStatusLabels[status]

/**
 * Resolves the WebDAV last-sync status text in the language of [resources].
 *
 * The structured code and its numeric arguments are rendered first, so a
 * language change re-renders the same stored settings. A missing or unknown
 * code falls back to the stable legacy message map and then to the raw stored
 * value.
 */
internal fun lastSyncStatusText(cfg: WebDavSyncSettings, resources: Resources): String =
    webDavStatusText(code = cfg.lastSyncStatusCode, args = cfg.lastSyncStatusArgs, resources = resources)
        ?: lastSyncStatusLabelRes(cfg.lastSyncStatus)?.let { resources.getString(it) }
        ?: cfg.lastSyncStatus

private val lastSyncStatusLabels: Map<String, Int> =
    mapOf(
        "Belum pernah sinkron" to R.string.data_webdav_status_never_synced,
        "Format backup tidak valid." to R.string.data_webdav_status_invalid_backup,
        "Impor backup dibatalkan." to R.string.data_webdav_status_import_cancelled,
        "Backup melebihi batas ukuran 32 MB. Unduhan ditolak." to
            R.string.data_webdav_status_backup_too_large,
        "Versi envelope backup tidak dikenal. Perbarui aplikasi untuk mengimpornya." to
            R.string.data_webdav_status_unknown_envelope_version,
        "Server menyajikan backup tidak terenkripsi padahal enkripsi aktif. " +
            "Unduhan ditolak; periksa server atau matikan enkripsi untuk mengimpor backup polos." to
            R.string.data_webdav_status_plaintext_rejected,
        "Backup ini terenkripsi. Aktifkan enkripsi dan isi passphrase untuk mengunduhnya." to
            R.string.data_webdav_status_encryption_required,
        "Passphrase enkripsi belum diisi." to R.string.data_webdav_status_passphrase_missing,
        "Passphrase salah. Backup tidak dapat dibuka." to R.string.data_webdav_status_wrong_passphrase,
        "Backup rusak atau telah diubah. Unduhan ditolak." to R.string.data_webdav_status_tampered_backup,
        "Parameter enkripsi backup tidak dikenal. Perbarui aplikasi untuk mengimpornya." to
            R.string.data_webdav_status_unknown_encryption_suite,
        "Gagal membuka backup terenkripsi." to R.string.data_webdav_status_decrypt_failed,
    )

/** Returns the display label resource of a sniffed resource category. */
@StringRes
internal fun sniffedCategoryLabelRes(category: SniffedCategory): Int =
    when (category) {
        SniffedCategory.VIDEO -> R.string.data_sniffer_category_video
        SniffedCategory.AUDIO -> R.string.data_sniffer_category_audio
        SniffedCategory.IMAGE -> R.string.data_sniffer_category_image
        SniffedCategory.OTHER -> R.string.section_other
    }
