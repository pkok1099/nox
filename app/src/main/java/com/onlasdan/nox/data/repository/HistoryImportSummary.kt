package com.onlasdan.nox.data.repository

/**
 * Outcome of an additive browsing-history import from a Nox JSON or CSV export.
 */
public sealed interface HistoryImportSummary {
    /**
     * Additive import counts. Input order is preserved and malformed entries are skipped
     * individually instead of failing the whole file.
     */
    public data class Success(
        /**
         * Number of new history rows inserted.
         */
        public val historyAdded: Int = 0,
        /**
         * Number of existing history rows updated because the imported visit was newer.
         */
        public val historyUpdated: Int = 0,
        /**
         * Number of new search-history queries inserted.
         */
        public val searchHistoryAdded: Int = 0,
        /**
         * Number of duplicate history entries and search queries skipped.
         */
        public val skippedDuplicates: Int = 0,
        /**
         * Number of malformed entries skipped by the parser.
         */
        public val skippedInvalid: Int = 0,
    ) : HistoryImportSummary

    /**
     * Whole-file rejection with [reason]. Nothing was written to storage.
     */
    public data class Failure(
        /**
         * Why the history export was rejected.
         */
        public val reason: HistoryImportFailureReason,
    ) : HistoryImportSummary
}
