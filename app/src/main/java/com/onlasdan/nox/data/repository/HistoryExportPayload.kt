package com.onlasdan.nox.data.repository

import kotlinx.serialization.Serializable

/** Export format offered for browsing history. */
public enum class HistoryExportFormat {
    /** A self-describing JSON document with history and search history. */
    JSON,

    /** A UTF-8 CSV with the `title,url,domain,visitedAt` columns. */
    CSV,
}

/**
 * Self-describing history export payload. It is separate from [FullBackupPayload]; no backup
 * version or schema changes when this payload evolves. `searchHistory` is only a list of queries
 * and their timestamps and contains no credentials.
 */
@Serializable
public data class HistoryExportPayload(
    /**
     * The app that produced the export.
     */
    val app: String = "Nox",
    /**
     * The payload version.
     */
    val version: Int = 1,
    /**
     * The export time in epoch milliseconds.
     */
    val exportedAt: Long,
    /**
     * The browsing history entries, newest first.
     */
    val history: List<ExportedHistoryEntry> = emptyList(),
    /**
     * The search history entries, newest first.
     */
    val searchHistory: List<ExportedSearchHistory> = emptyList(),
)
