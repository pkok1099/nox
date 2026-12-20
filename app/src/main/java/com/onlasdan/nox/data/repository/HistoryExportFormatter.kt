package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import kotlinx.serialization.json.Json

/** CSV column header shared by every history export. */
private const val HISTORY_CSV_HEADER = "title,url,domain,visitedAt"

/** Separator and line ending defined by RFC 4180. */
private const val CSV_SEPARATOR = ','
private const val CSV_LINE_END = "\r\n"

/** Characters that make a CSV cell dangerous for spreadsheet applications. */
private val CSV_FORMULA_STARTS = charArrayOf('=', '+', '-', '@', '\t', '\r')

/** Prefix used to keep a formula-looking cell as text. */
private const val CSV_FORMULA_PREFIX = "'"

/** Deterministic output order: newest first, then URL and title as stable tie-breakers. */
private val HISTORY_EXPORT_ORDER =
    compareByDescending<ExportedHistoryEntry> { it.visitedAt }
        .thenBy { it.url }
        .thenBy { it.title }

/** Deterministic search-history order: newest first, then query. */
private val SEARCH_EXPORT_ORDER =
    compareByDescending<ExportedSearchHistory> { it.searchedAt }
        .thenBy { it.query }

/** Codec used for history exports; compact enough for large histories while still readable. */
private val historyExportJson: Json =
    Json {
        prettyPrint = true
        encodeDefaults = true
    }

/**
 * Encodes history and search history as a self-describing [HistoryExportPayload] JSON document.
 * Only fields already stored for history are included; no password, token or secret is exported.
 */
internal fun encodeHistoryExportJson(
    history: List<HistoryEntity>,
    searchHistory: List<SearchHistoryEntity>,
    exportedAt: Long,
): String {
    val payload =
        HistoryExportPayload(
            exportedAt = exportedAt,
            history = toExportedHistory(history),
            searchHistory = toExportedSearchHistory(searchHistory),
        )
    return historyExportJson.encodeToString(HistoryExportPayload.serializer(), payload)
}

/**
 * Encodes history as RFC 4180 CSV with a `title,url,domain,visitedAt` header. Commas, quotes and
 * line breaks are quoted and escaped; cells that a spreadsheet would evaluate as a formula
 * (`=`, `+`, `-`, `@`, tab or CR) are prefixed with an apostrophe to keep them as text.
 */
internal fun encodeHistoryExportCsv(history: List<HistoryEntity>): String =
    buildString {
        append(HISTORY_CSV_HEADER).append(CSV_LINE_END)
        toExportedHistory(history).forEach { entry ->
            append(csvCell(entry.title)).append(CSV_SEPARATOR)
            append(csvCell(entry.url)).append(CSV_SEPARATOR)
            append(csvCell(entry.domain)).append(CSV_SEPARATOR)
            append(entry.visitedAt).append(CSV_LINE_END)
        }
    }

/** Maps stored history rows to the documented export entry shape, sorted deterministically. */
private fun toExportedHistory(history: List<HistoryEntity>): List<ExportedHistoryEntry> =
    history
        .map { entity ->
            ExportedHistoryEntry(
                title = entity.title,
                url = entity.url,
                domain = entity.domain,
                visitedAt = entity.visitedAt,
            )
        }.sortedWith(HISTORY_EXPORT_ORDER)

/** Maps stored search history rows to the documented export entry shape. */
private fun toExportedSearchHistory(searchHistory: List<SearchHistoryEntity>): List<ExportedSearchHistory> =
    searchHistory
        .map { entity ->
            ExportedSearchHistory(
                query = entity.query,
                searchedAt = entity.searchedAt,
            )
        }.sortedWith(SEARCH_EXPORT_ORDER)

/** Escapes one CSV cell: spreadsheet-formula protection plus RFC 4180 quoting when needed. */
private fun csvCell(value: String): String {
    val protected = protectCsvFormula(value)
    val needsQuote = protected.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    return if (needsQuote) {
        "\"" + protected.replace("\"", "\"\"") + "\""
    } else {
        protected
    }
}

/** Prefixes formula-looking values with an apostrophe so spreadsheets keep them as text. */
private fun protectCsvFormula(value: String): String {
    if (value.isEmpty()) {
        return value
    }
    val first = value.first()
    val firstMeaningful = value.firstOrNull { !it.isWhitespace() } ?: first
    val dangerous = first in CSV_FORMULA_STARTS || firstMeaningful in CSV_FORMULA_STARTS
    return if (dangerous) {
        CSV_FORMULA_PREFIX + value
    } else {
        value
    }
}
