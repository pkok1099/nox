package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow

/** The additive history import operation of [NoxRepository]. */
public interface HistoryImportOperations {
    /**
     * Additively imports browsing history and search history from a Nox JSON or CSV export.
     * Malformed input returns a [HistoryImportSummary.Failure] instead of throwing.
     * @param raw the history export document.
     * @return the import counts or whole-file failure reason.
     */
    public suspend fun importHistory(raw: String): HistoryImportSummary
}

/** The browsing-history and search-history operations of [NoxRepository]. */
public interface HistoryOperations : HistoryImportOperations {
    /**
     * The history as a flow.
     */
    public val history: Flow<List<HistoryEntity>>

    /**
     * The search history as a flow.
     */
    public val searchHistory: Flow<List<SearchHistoryEntity>>

    /**
     * Performs the record history operation.
     */
    public suspend fun recordHistory(
        title: String,
        url: String,
        domain: String,
    )

    /**
     * Returns the search history.
     * @param query the query.
     * @return a flow emitting the history entity.
     */
    public fun searchHistory(query: String): Flow<List<HistoryEntity>>

    /**
     * Deletes the history item.
     * @param id the id.
     */
    public suspend fun deleteHistoryItem(id: Long)

    /**
     * Deletes the history.
     */
    public suspend fun clearHistory()

    /**
     * Performs the record search query operation.
     * @param query the query.
     */
    public suspend fun recordSearchQuery(query: String)

    /**
     * Deletes the search history item.
     * @param id the id.
     */
    public suspend fun deleteSearchHistoryItem(id: Long)

    /**
     * Deletes the search history.
     */
    public suspend fun clearSearchHistory()

    /**
     * Returns the history snapshot as a self-describing JSON document with its entry count.
     */
    public suspend fun exportHistoryJson(): Pair<String, Int>

    /**
     * Returns the history snapshot as RFC 4180 CSV with its entry count.
     */
    public suspend fun exportHistoryCsv(): Pair<String, Int>
}

/** Implements [HistoryOperations] over [HistoryDao] and [SearchHistoryDao]. */
internal class HistoryStore(
    private val historyDao: HistoryDao,
    private val searchHistoryDao: SearchHistoryDao,
) : HistoryOperations,
    HistoryImportOperations by HistoryImportStore(historyDao, searchHistoryDao) {
    override val history: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    override val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeRecent()

    override suspend fun recordHistory(
        title: String,
        url: String,
        domain: String,
    ) {
        val isSkippedHistoryUrl = url.isBlank() || url.startsWith("about:") || url.startsWith("file:")
        if (isSkippedHistoryUrl) {
            return
        }
        val resolvedTitle = title.trim().ifBlank { domain }
        val now = System.currentTimeMillis()
        val updated =
            historyDao.updateLatestByUrl(
                url = url,
                title = resolvedTitle,
                visitedAt = now,
            )
        if (updated == 0) {
            historyDao.insert(
                HistoryEntity(
                    title = resolvedTitle,
                    url = url,
                    domain = domain,
                    visitedAt = now,
                ),
            )
        }
    }

    override fun searchHistory(query: String): Flow<List<HistoryEntity>> = historyDao.search(query.trim())

    override suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    override suspend fun clearHistory() {
        historyDao.clearAll()
        searchHistoryDao.clearAll()
    }

    override suspend fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchHistoryDao.deleteByQueryIgnoreCase(trimmed)
            searchHistoryDao.insert(SearchHistoryEntity(query = trimmed))
        }
    }

    override suspend fun deleteSearchHistoryItem(id: Long) {
        searchHistoryDao.deleteById(id)
    }

    override suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }

    override suspend fun exportHistoryJson(): Pair<String, Int> {
        val history = historyDao.getAllSnapshot()
        val searchHistory = searchHistoryDao.getAllSnapshot()
        val encoded =
            encodeHistoryExportJson(
                history = history,
                searchHistory = searchHistory,
                exportedAt = System.currentTimeMillis(),
            )
        return encoded to history.size
    }

    override suspend fun exportHistoryCsv(): Pair<String, Int> {
        val history = historyDao.getAllSnapshot()
        return encodeHistoryExportCsv(history) to history.size
    }
}
