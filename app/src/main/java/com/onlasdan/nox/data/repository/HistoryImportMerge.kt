package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.SearchHistoryEntity
import java.util.Locale

/** Action selected for one deduplicated history entry during import. */
internal enum class HistoryMergeAction {
    INSERT,
    UPDATE,
    SKIP_DUPLICATE,
}

/** One deduplicated history entry together with its merge action. */
internal data class HistoryMergeItem(
    val entry: ExportedHistoryEntry,
    val action: HistoryMergeAction,
)

/** Pure merge plan for one parsed history import. */
internal data class HistoryImportPlan(
    val historyItems: List<HistoryMergeItem>,
    val searchHistory: List<ExportedSearchHistory>,
    val historyAdded: Int,
    val historyUpdated: Int,
    val searchHistoryAdded: Int,
    val skippedDuplicates: Int,
    val skippedInvalid: Int,
)

/** Deduplicated history entries in first-seen order and the number of duplicates dropped. */
internal data class DedupedHistory(
    val entries: List<ExportedHistoryEntry>,
    val duplicates: Int,
)

/** Deduplicated search entries in first-seen order and the number of duplicates dropped. */
internal data class DedupedSearchHistory(
    val entries: List<ExportedSearchHistory>,
    val duplicates: Int,
)

/** Search-history entries accepted for insertion and the total duplicates skipped. */
internal data class PlannedSearchHistory(
    val entries: List<ExportedSearchHistory>,
    val duplicates: Int,
)

/**
 * Deduplicates imported history by exact, case-sensitive URL. The entry with the newest
 * [ExportedHistoryEntry.visitedAt] wins; equal timestamps keep the first occurrence. Output
 * preserves first-seen input order.
 */
internal fun dedupeImportedHistory(entries: List<ExportedHistoryEntry>): DedupedHistory {
    val byUrl = linkedMapOf<String, ExportedHistoryEntry>()
    entries.forEach { entry ->
        val current = byUrl[entry.url]
        if (current == null) {
            byUrl[entry.url] = entry
        } else if (entry.visitedAt > current.visitedAt) {
            byUrl[entry.url] = entry
        }
    }
    return DedupedHistory(entries = byUrl.values.toList(), duplicates = entries.size - byUrl.size)
}

/**
 * Deduplicates imported search-history queries case-insensitively. The entry with the newest
 * [ExportedSearchHistory.searchedAt] wins; equal timestamps keep the first occurrence. Output
 * preserves first-seen input order.
 */
internal fun dedupeImportedSearchHistory(entries: List<ExportedSearchHistory>): DedupedSearchHistory {
    val byQuery = linkedMapOf<String, ExportedSearchHistory>()
    entries.forEach { entry ->
        val key = entry.query.lowercase(Locale.ROOT)
        val current = byQuery[key]
        if (current == null) {
            byQuery[key] = entry
        } else if (entry.searchedAt > current.searchedAt) {
            byQuery[key] = entry
        }
    }
    return DedupedSearchHistory(entries = byQuery.values.toList(), duplicates = entries.size - byQuery.size)
}

/** Maps stored history rows to the latest visit timestamp per exact URL. */
internal fun latestHistoryVisitByUrl(history: List<HistoryEntity>): Map<String, Long> {
    val latest = mutableMapOf<String, Long>()
    history.forEach { entity ->
        val current = latest[entity.url]
        if (current == null) {
            latest[entity.url] = entity.visitedAt
        } else if (entity.visitedAt > current) {
            latest[entity.url] = entity.visitedAt
        }
    }
    return latest
}

/**
 * Chooses an insert, update or duplicate skip for each deduplicated history entry. A URL already
 * stored is updated only when the imported visit is strictly newer than the stored latest visit;
 * an older or equal visit is skipped as a duplicate.
 */
internal fun planHistoryItems(
    entries: List<ExportedHistoryEntry>,
    latestByUrl: Map<String, Long>,
): List<HistoryMergeItem> =
    entries.map { entry ->
        val latest = latestByUrl[entry.url]
        val action =
            when {
                latest == null -> HistoryMergeAction.INSERT
                entry.visitedAt > latest -> HistoryMergeAction.UPDATE
                else -> HistoryMergeAction.SKIP_DUPLICATE
            }
        HistoryMergeItem(entry = entry, action = action)
    }

/** Plans imported search history against stored queries case-insensitively. */
internal fun planSearchHistory(
    entries: List<ExportedSearchHistory>,
    existing: List<SearchHistoryEntity>,
): PlannedSearchHistory {
    val deduped = dedupeImportedSearchHistory(entries)
    val existingQueries = existing.map { it.query.lowercase(Locale.ROOT) }.toSet()
    val inserts = deduped.entries.filter { it.query.lowercase(Locale.ROOT) !in existingQueries }
    val existingDuplicates = deduped.entries.size - inserts.size
    return PlannedSearchHistory(entries = inserts, duplicates = deduped.duplicates + existingDuplicates)
}

/**
 * Builds the deterministic merge plan for [parsed]: duplicates are collapsed within the import
 * and against stored rows, stored history is updated only when the import is newer, stored
 * search queries are matched case-insensitively, and imported search timestamps are preserved.
 */
internal fun buildHistoryImportPlan(
    parsed: HistoryImportResult.Success,
    existingHistory: List<HistoryEntity>,
    existingSearchHistory: List<SearchHistoryEntity>,
): HistoryImportPlan {
    val history = dedupeImportedHistory(parsed.history)
    val items =
        planHistoryItems(
            entries = history.entries,
            latestByUrl = latestHistoryVisitByUrl(existingHistory),
        )
    val search = planSearchHistory(entries = parsed.searchHistory, existing = existingSearchHistory)
    val skippedHistory = items.count { it.action == HistoryMergeAction.SKIP_DUPLICATE }
    return HistoryImportPlan(
        historyItems = items,
        searchHistory = search.entries,
        historyAdded = items.count { it.action == HistoryMergeAction.INSERT },
        historyUpdated = items.count { it.action == HistoryMergeAction.UPDATE },
        searchHistoryAdded = search.entries.size,
        skippedDuplicates = history.duplicates + skippedHistory + search.duplicates,
        skippedInvalid = parsed.skippedInvalid,
    )
}

/** Builds, executes and summarizes the additive import for one parsed export. */
internal suspend fun importParsedHistory(
    parsed: HistoryImportResult.Success,
    historyDao: HistoryDao,
    searchHistoryDao: SearchHistoryDao,
): HistoryImportSummary.Success {
    val plan =
        buildHistoryImportPlan(
            parsed = parsed,
            existingHistory = historyDao.getAllSnapshot(),
            existingSearchHistory = searchHistoryDao.getAllSnapshot(),
        )
    executeHistoryImportPlan(
        plan = plan,
        historyDao = historyDao,
        searchHistoryDao = searchHistoryDao,
    )
    return HistoryImportSummary.Success(
        historyAdded = plan.historyAdded,
        historyUpdated = plan.historyUpdated,
        searchHistoryAdded = plan.searchHistoryAdded,
        skippedDuplicates = plan.skippedDuplicates,
        skippedInvalid = plan.skippedInvalid,
    )
}
