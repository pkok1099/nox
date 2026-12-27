package com.onlasdan.nox.data.repository

/** Why a history export was rejected as a whole. */
internal enum class HistoryImportFailureReason {
    /** The input contained no non-whitespace content. */
    EMPTY_INPUT,

    /** The input exceeded [MAX_HISTORY_IMPORT_CHARS] characters. */
    TOO_LARGE,

    /** The input contained more than [MAX_HISTORY_IMPORT_ENTRIES] entries. */
    TOO_MANY_ENTRIES,

    /** The input is neither a JSON history export nor a CSV with the documented header. */
    UNSUPPORTED_FORMAT,

    /** A JSON history export was produced by an application other than Nox. */
    UNSUPPORTED_APP,

    /** A JSON history export carries a version this parser does not support. */
    UNSUPPORTED_VERSION,

    /** The input started like JSON but could not be decoded as a history export. */
    MALFORMED_JSON,

    /** The CSV input had an unterminated quoted field. */
    MALFORMED_CSV,
}

/**
 * Outcome of parsing a history export. A [Success] contains validated entries and the number of
 * entries skipped as invalid; a [Failure] rejects the whole input without throwing.
 */
internal sealed interface HistoryImportResult {
    /**
     * Parsed history export. [history] and [searchHistory] preserve their input order and contain
     * only validated, normalized entries. Duplicate suppression is left to the import layer.
     */
    data class Success(
        val format: HistoryExportFormat,
        val history: List<ExportedHistoryEntry>,
        val searchHistory: List<ExportedSearchHistory>,
        val skippedInvalid: Int,
    ) : HistoryImportResult

    /** Whole-input rejection with [reason]. */
    data class Failure(val reason: HistoryImportFailureReason) : HistoryImportResult
}
