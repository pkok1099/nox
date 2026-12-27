package com.onlasdan.nox.data.repository

/** Longest history export input accepted, in characters. */
internal const val MAX_HISTORY_IMPORT_CHARS = 4 * 1024 * 1024

/** Largest total number of history and search-history entries accepted. */
internal const val MAX_HISTORY_IMPORT_ENTRIES = 50_000

/** History export version understood by the importer. */
private const val SUPPORTED_HISTORY_EXPORT_VERSION = 1

/** Application name written by Nox history exports. */
private const val SUPPORTED_HISTORY_EXPORT_APP = "Nox"

/** First character of a JSON history export. */
private const val JSON_OBJECT_START = "{"

/** Number of columns in one history CSV row: title, url, domain and visitedAt. */
private const val HISTORY_CSV_COLUMNS = 4

/** Index of the `visitedAt` column in a history CSV row. */
private const val HISTORY_CSV_TIMESTAMP_INDEX = 3

/** Required history CSV header cells, in order. */
private val HISTORY_CSV_HEADER = listOf("title", "url", "domain", "visitedAt")

/**
 * Parser and validator for Nox browsing-history exports. It accepts the self-describing JSON
 * document produced by [encodeHistoryExportJson] and the RFC 4180 CSV produced by
 * [encodeHistoryExportCsv], and rejects everything else with a [HistoryImportResult.Failure].
 *
 * The parser is pure: it performs no I/O, network or Android framework calls. JSON is decoded
 * with unknown-key tolerance, but only app `Nox` (case-insensitive; missing uses the payload
 * default) and supported payload versions are accepted. CSV cells are decoded from Nox formula
 * protection, quoted fields may contain commas, escaped quotes and embedded line breaks, and a
 * UTF-8 BOM is removed before format detection.
 *
 * Every accepted entry uses only `http://` or `https://` URLs with a valid host as enforced by
 * [sanitizeImportedBookmarkUrl]. The stored domain is always derived from that URL host; any
 * exported domain value is ignored. Titles and queries have ISO control characters replaced by
 * spaces, are trimmed and are truncated to [MAX_HISTORY_TITLE_CHARS] and [MAX_HISTORY_QUERY_CHARS].
 * Timestamps must be non-negative and at most [MAX_HISTORY_TIMESTAMP_MILLIS]. Malformed entries are
 * skipped and counted in [HistoryImportResult.Success.skippedInvalid], while malformed, oversized,
 * unsupported or over-limit input returns [HistoryImportResult.Failure]. Duplicate suppression is
 * left to the import layer.
 */
internal object HistoryImportParser {
    /**
     * Parses [raw] as a Nox history export. Input over [MAX_HISTORY_IMPORT_CHARS] characters fails
     * with [HistoryImportFailureReason.TOO_LARGE]; input over [MAX_HISTORY_IMPORT_ENTRIES] entries
     * fails with [HistoryImportFailureReason.TOO_MANY_ENTRIES].
     */
    fun parse(raw: String): HistoryImportResult {
        if (raw.length > MAX_HISTORY_IMPORT_CHARS) {
            return failure(HistoryImportFailureReason.TOO_LARGE)
        }
        val document = stripUtf8Bom(raw)
        val trimmed = document.trim()
        return when {
            trimmed.isEmpty() -> failure(HistoryImportFailureReason.EMPTY_INPUT)
            trimmed.startsWith(JSON_OBJECT_START) -> parseJson(trimmed)
            else -> parseCsv(document)
        }
    }

    /** Decodes and validates a JSON history export. */
    private fun parseJson(trimmed: String): HistoryImportResult {
        val payload =
            runCatching { repositoryJson.decodeFromString(HistoryExportPayload.serializer(), trimmed) }
                .getOrNull() ?: return failure(HistoryImportFailureReason.MALFORMED_JSON)
        val entryCount = payload.history.size.toLong() + payload.searchHistory.size.toLong()
        return when {
            !payload.app.trim().equals(SUPPORTED_HISTORY_EXPORT_APP, ignoreCase = true) -> {
                failure(HistoryImportFailureReason.UNSUPPORTED_APP)
            }

            payload.version != SUPPORTED_HISTORY_EXPORT_VERSION -> {
                failure(HistoryImportFailureReason.UNSUPPORTED_VERSION)
            }

            entryCount > MAX_HISTORY_IMPORT_ENTRIES.toLong() -> {
                failure(HistoryImportFailureReason.TOO_MANY_ENTRIES)
            }

            else -> {
                buildJsonSuccess(payload)
            }
        }
    }

    /** Validates all JSON entries and builds the success result with skip accounting. */
    private fun buildJsonSuccess(payload: HistoryExportPayload): HistoryImportResult {
        val history = payload.history.mapNotNull { validateHistoryEntry(it) }
        val searchHistory = payload.searchHistory.mapNotNull { validateSearchHistoryEntry(it) }
        val skippedHistory = payload.history.size - history.size
        val skippedSearch = payload.searchHistory.size - searchHistory.size
        return HistoryImportResult.Success(
            format = HistoryExportFormat.JSON,
            history = history,
            searchHistory = searchHistory,
            skippedInvalid = skippedHistory + skippedSearch,
        )
    }

    /** Parses a non-JSON document as CSV, requiring the documented header. */
    private fun parseCsv(document: String): HistoryImportResult {
        val reader = HistoryImportCsvReader(document)
        val header = reader.nextRecord()
        if (!isHistoryCsvHeader(header)) {
            val reason =
                if (reader.isMalformed) {
                    HistoryImportFailureReason.MALFORMED_CSV
                } else {
                    HistoryImportFailureReason.UNSUPPORTED_FORMAT
                }
            return failure(reason)
        }
        return readCsvRows(reader)
    }

    /** Reads CSV data rows after the header, enforcing the entry bound and malformed checks. */
    private fun readCsvRows(reader: HistoryImportCsvReader): HistoryImportResult {
        val history = mutableListOf<ExportedHistoryEntry>()
        var skippedInvalid = 0
        var row = reader.nextRecord()
        while (row != null) {
            if (history.size + skippedInvalid >= MAX_HISTORY_IMPORT_ENTRIES) {
                return failure(HistoryImportFailureReason.TOO_MANY_ENTRIES)
            }
            val entry = parseCsvHistoryRow(row)
            if (entry == null) {
                skippedInvalid++
            } else {
                history.add(entry)
            }
            row = reader.nextRecord()
        }
        return csvRowsResult(reader = reader, history = history, skippedInvalid = skippedInvalid)
    }

    /** Converts the collected CSV rows and reader state into a success or malformed failure. */
    private fun csvRowsResult(
        reader: HistoryImportCsvReader,
        history: List<ExportedHistoryEntry>,
        skippedInvalid: Int,
    ): HistoryImportResult =
        if (reader.isMalformed) {
            failure(HistoryImportFailureReason.MALFORMED_CSV)
        } else {
            HistoryImportResult.Success(
                format = HistoryExportFormat.CSV,
                history = history,
                searchHistory = emptyList(),
                skippedInvalid = skippedInvalid,
            )
        }

    /** Converts one four-column CSV row into a validated entry, or null when malformed or invalid. */
    private fun parseCsvHistoryRow(row: List<String>): ExportedHistoryEntry? {
        val timestamp =
            if (row.size == HISTORY_CSV_COLUMNS) {
                parseHistoryTimestamp(row[HISTORY_CSV_TIMESTAMP_INDEX])
            } else {
                null
            }
        return timestamp?.let { visitedAt ->
            validateHistoryEntry(
                ExportedHistoryEntry(
                    title = unescapeHistoryCsvFormula(row[0]),
                    url = unescapeHistoryCsvFormula(row[1]),
                    domain = "",
                    visitedAt = visitedAt,
                ),
            )
        }
    }

    /** Returns whether [record] is the `title,url,domain,visitedAt` header. */
    private fun isHistoryCsvHeader(record: List<String>?): Boolean {
        if (record == null || record.size != HISTORY_CSV_COLUMNS) {
            return false
        }
        return record.indices.all { index ->
            record[index].trim().equals(HISTORY_CSV_HEADER[index], ignoreCase = true)
        }
    }

    /** Builds a whole-input failure for [reason]. */
    private fun failure(reason: HistoryImportFailureReason): HistoryImportResult = HistoryImportResult.Failure(reason)
}
