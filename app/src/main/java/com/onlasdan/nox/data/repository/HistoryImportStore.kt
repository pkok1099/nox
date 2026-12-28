package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.SearchHistoryDao

/** Implements [HistoryImportOperations] over [HistoryDao] and [SearchHistoryDao]. */
internal class HistoryImportStore(
    private val historyDao: HistoryDao,
    private val searchHistoryDao: SearchHistoryDao,
) : HistoryImportOperations {
    override suspend fun importHistory(raw: String): HistoryImportSummary =
        when (val parsed = HistoryImportParser.parse(raw)) {
            is HistoryImportResult.Failure -> {
                HistoryImportSummary.Failure(reason = parsed.reason)
            }

            is HistoryImportResult.Success -> {
                importParsedHistory(
                    parsed = parsed,
                    historyDao = historyDao,
                    searchHistoryDao = searchHistoryDao,
                )
            }
        }
}
