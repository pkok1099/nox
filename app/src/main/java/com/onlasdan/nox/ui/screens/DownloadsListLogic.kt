package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.local.DownloadEntity

/** Stable stored sentinel for a finished download. */
internal const val DOWNLOAD_STATUS_DONE = "Selesai"

/** Stable stored sentinel for a failed download. */
internal const val DOWNLOAD_STATUS_FAILED = "Gagal"

/** Stable stored sentinel for a paused download. */
internal const val DOWNLOAD_STATUS_PAUSED = "Dijeda"

/** Stable stored sentinel for a running download. */
internal const val DOWNLOAD_STATUS_DOWNLOADING = "Mengunduh"

/** Stable stored sentinel for the default download location. */
internal const val DOWNLOAD_LOCATION_DEFAULT = "Default location"

private const val STATUS_RANK_DOWNLOADING = 0
private const val STATUS_RANK_PAUSED = 1
private const val STATUS_RANK_FAILED = 2
private const val STATUS_RANK_DONE = 3
private const val STATUS_RANK_UNKNOWN = 4

private val NEWEST_DOWNLOAD_ORDER: Comparator<DownloadEntity> =
    compareByDescending<DownloadEntity> { it.createdAt }.thenByDescending { it.id }

private val OLDEST_DOWNLOAD_ORDER: Comparator<DownloadEntity> =
    compareBy<DownloadEntity> { it.createdAt }.thenBy { it.id }

private val NAME_DOWNLOAD_ORDER: Comparator<DownloadEntity> =
    compareBy<DownloadEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.fileName }
        .thenBy { it.id }

private val STATUS_DOWNLOAD_ORDER: Comparator<DownloadEntity> =
    compareBy<DownloadEntity> { downloadStatusSortRank(it.status) }
        .thenByDescending { it.createdAt }
        .thenByDescending { it.id }

/** Available ordering options of the downloads list. */
internal enum class DownloadSort {
    /** Newest first; the database default. */
    NEWEST,

    /** Oldest first. */
    OLDEST,

    /** File name from A to Z. */
    NAME_AZ,

    /** Grouped by status in download-lifecycle order. */
    STATUS,
}

/** The retry path chosen for a failed download entry. */
internal enum class DownloadRetryTarget {
    /** The system DownloadManager path. */
    SYSTEM,

    /** The user-chosen SAF folder path. */
    TREE,
}

/**
 * Filters downloads by file name, URL (including its domain) and stored status.
 *
 * Matching is case-insensitive; a blank query returns every entry unchanged.
 */
internal fun filterDownloads(downloads: List<DownloadEntity>, query: String): List<DownloadEntity> {
    val needle = query.trim()
    if (needle.isEmpty()) {
        return downloads
    }
    return downloads.filter { download ->
        download.fileName.contains(needle, ignoreCase = true) ||
            download.url.contains(needle, ignoreCase = true) ||
            download.status.contains(needle, ignoreCase = true)
    }
}

/**
 * Sorts downloads by the selected option without mutating the input list.
 *
 * Every option breaks ties deterministically by id so equal timestamps or
 * names keep a stable order across runs.
 */
internal fun sortDownloads(downloads: List<DownloadEntity>, sort: DownloadSort): List<DownloadEntity> =
    when (sort) {
        DownloadSort.NEWEST -> downloads.sortedWith(NEWEST_DOWNLOAD_ORDER)
        DownloadSort.OLDEST -> downloads.sortedWith(OLDEST_DOWNLOAD_ORDER)
        DownloadSort.NAME_AZ -> downloads.sortedWith(NAME_DOWNLOAD_ORDER)
        DownloadSort.STATUS -> downloads.sortedWith(STATUS_DOWNLOAD_ORDER)
    }

/**
 * Returns whether the entry is a failed download with a non-blank URL that
 * may be retried safely. Finished, paused and running entries are not eligible.
 */
internal fun canRetryDownload(download: DownloadEntity): Boolean =
    download.status == DOWNLOAD_STATUS_FAILED && download.url.isNotBlank()

/**
 * Resolves which download handler should perform a retry, or null when the
 * entry is not eligible.
 *
 * System downloads (a recorded DownloadManager id) and installs without a SAF
 * tree URI retry through DownloadManager; SAF entries with a current tree URI
 * retry through the custom-folder handler.
 */
internal fun resolveDownloadRetryTarget(download: DownloadEntity, treeUri: String): DownloadRetryTarget? {
    if (!canRetryDownload(download)) {
        return null
    }
    return if (download.systemDownloadId >= 0L || treeUri.isBlank()) {
        DownloadRetryTarget.SYSTEM
    } else {
        DownloadRetryTarget.TREE
    }
}

/** Returns the lifecycle rank used by [DownloadSort.STATUS]. */
private fun downloadStatusSortRank(status: String): Int =
    when (status) {
        DOWNLOAD_STATUS_DOWNLOADING -> STATUS_RANK_DOWNLOADING
        DOWNLOAD_STATUS_PAUSED -> STATUS_RANK_PAUSED
        DOWNLOAD_STATUS_FAILED -> STATUS_RANK_FAILED
        DOWNLOAD_STATUS_DONE -> STATUS_RANK_DONE
        else -> STATUS_RANK_UNKNOWN
    }
