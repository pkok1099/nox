package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.SearchHistoryEntity

/** Applies [plan] to the DAOs in deterministic input order. */
internal suspend fun executeHistoryImportPlan(
    plan: HistoryImportPlan,
    historyDao: HistoryDao,
    searchHistoryDao: SearchHistoryDao,
) {
    plan.historyItems.forEach { item ->
        applyHistoryMergeItem(item = item, historyDao = historyDao)
    }
    plan.searchHistory.forEach { entry ->
        searchHistoryDao.insert(
            SearchHistoryEntity(
                query = entry.query,
                searchedAt = entry.searchedAt,
            ),
        )
    }
}

/** Executes one history merge action against [historyDao]. */
private suspend fun applyHistoryMergeItem(item: HistoryMergeItem, historyDao: HistoryDao) {
    when (item.action) {
        HistoryMergeAction.INSERT -> insertImportedHistory(entry = item.entry, historyDao = historyDao)
        HistoryMergeAction.UPDATE -> updateImportedHistory(entry = item.entry, historyDao = historyDao)
        HistoryMergeAction.SKIP_DUPLICATE -> Unit
    }
}

/** Inserts one new imported history row. */
private suspend fun insertImportedHistory(entry: ExportedHistoryEntry, historyDao: HistoryDao) {
    historyDao.insert(
        HistoryEntity(
            title = entry.title,
            url = entry.url,
            domain = entry.domain,
            visitedAt = entry.visitedAt,
        ),
    )
}

/** Updates the latest stored row for an imported visit that is newer, inserting if it vanished. */
private suspend fun updateImportedHistory(entry: ExportedHistoryEntry, historyDao: HistoryDao) {
    val updated =
        historyDao.updateLatestByUrl(
            url = entry.url,
            title = entry.title,
            visitedAt = entry.visitedAt,
        )
    if (updated == 0) {
        insertImportedHistory(entry = entry, historyDao = historyDao)
    }
}
