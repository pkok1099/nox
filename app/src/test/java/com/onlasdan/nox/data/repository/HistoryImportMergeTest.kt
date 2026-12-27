package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryDao
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryDao
import com.onlasdan.nox.data.local.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val URL_A = "https://a.example/"
private const val URL_A_UPPER = "https://A.example/"
private const val URL_B = "https://b.example/"
private const val URL_C = "https://c.example/"
private const val URL_D = "https://d.example/"

private fun exportedHistory(
    title: String,
    url: String,
    visitedAt: Long,
): ExportedHistoryEntry =
    ExportedHistoryEntry(
        title = title,
        url = url,
        domain = url.substringAfter("//").substringBefore("/"),
        visitedAt = visitedAt,
    )

private fun exportedSearch(query: String, searchedAt: Long): ExportedSearchHistory =
    ExportedSearchHistory(query = query, searchedAt = searchedAt)

private class FakeHistoryDao(initial: List<HistoryEntity> = emptyList()) : HistoryDao {
    private val rows = initial.toMutableList()
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1
    private val state = MutableStateFlow(initial)

    var insertCount: Int = 0
        private set

    var updateCount: Int = 0
        private set

    fun snapshot(): List<HistoryEntity> = rows.toList()

    override fun observeRecent(): Flow<List<HistoryEntity>> = state

    override suspend fun getAllSnapshot(): List<HistoryEntity> = rows.sortedByDescending { it.visitedAt }

    override fun search(query: String): Flow<List<HistoryEntity>> =
        state.map { list ->
            list.filter { entry ->
                entry.title.contains(query) || entry.domain.contains(query) || entry.url.contains(query)
            }
        }

    override suspend fun insert(entry: HistoryEntity) {
        insertCount++
        val id = if (entry.id != 0L) entry.id else nextId++
        rows.removeAll { it.id == id }
        rows.add(entry.copy(id = id))
        publish()
    }

    override suspend fun updateLatestByUrl(
        url: String,
        title: String,
        visitedAt: Long,
    ): Int {
        val latest = rows.filter { it.url == url }.maxByOrNull { it.visitedAt } ?: return 0
        val index = rows.indexOf(latest)
        rows[index] = latest.copy(title = title, visitedAt = visitedAt)
        updateCount++
        publish()
        return 1
    }

    override suspend fun deleteById(id: Long) {
        rows.removeAll { it.id == id }
        publish()
    }

    override suspend fun clearAll() {
        rows.clear()
        publish()
    }

    override suspend fun insertEntity(entity: HistoryEntity): Long {
        insert(entity)
        return entity.id
    }

    override suspend fun insertEntities(entities: List<HistoryEntity>): List<Long> {
        entities.forEach { insert(it) }
        return entities.map { it.id }
    }

    override suspend fun updateEntity(entity: HistoryEntity) {
        val index = rows.indexOfFirst { it.id == entity.id }
        if (index >= 0) {
            rows[index] = entity
            publish()
        }
    }

    override suspend fun deleteEntity(entity: HistoryEntity) {
        deleteById(entity.id)
    }

    override suspend fun deleteEntities(entities: List<HistoryEntity>) {
        entities.forEach { deleteById(it.id) }
    }

    private fun publish() {
        state.value = rows.toList()
    }
}

private class FakeSearchHistoryDao(initial: List<SearchHistoryEntity> = emptyList()) : SearchHistoryDao {
    private val rows = initial.toMutableList()
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1
    private val state = MutableStateFlow(initial)

    var insertCount: Int = 0
        private set

    fun snapshot(): List<SearchHistoryEntity> = rows.toList()

    override fun observeRecent(): Flow<List<SearchHistoryEntity>> = state

    override suspend fun getAllSnapshot(): List<SearchHistoryEntity> = rows.sortedByDescending { it.searchedAt }

    override suspend fun insert(item: SearchHistoryEntity) {
        insertCount++
        val id = if (item.id != 0L) item.id else nextId++
        rows.removeAll { it.id == id }
        rows.add(item.copy(id = id))
        publish()
    }

    override suspend fun deleteByQueryIgnoreCase(query: String) {
        rows.removeAll { it.query.equals(query, ignoreCase = true) }
        publish()
    }

    override suspend fun deleteById(id: Long) {
        rows.removeAll { it.id == id }
        publish()
    }

    override suspend fun clearAll() {
        rows.clear()
        publish()
    }

    override suspend fun insertEntity(entity: SearchHistoryEntity): Long {
        insert(entity)
        return entity.id
    }

    override suspend fun insertEntities(entities: List<SearchHistoryEntity>): List<Long> {
        entities.forEach { insert(it) }
        return entities.map { it.id }
    }

    override suspend fun updateEntity(entity: SearchHistoryEntity) {
        val index = rows.indexOfFirst { it.id == entity.id }
        if (index >= 0) {
            rows[index] = entity
            publish()
        }
    }

    override suspend fun deleteEntity(entity: SearchHistoryEntity) {
        deleteById(entity.id)
    }

    override suspend fun deleteEntities(entities: List<SearchHistoryEntity>) {
        entities.forEach { deleteById(it.id) }
    }

    private fun publish() {
        state.value = rows.toList()
    }
}

/** Tests history import merge planning, deduplication and DAO execution without Room. */
public class HistoryImportMergeTest {
    /** Verifies history dedupe keeps the newest visit per exact case-sensitive URL. */
    @Test
    public fun `history dedupe keeps newest visit per exact url in first seen order`() {
        val entries =
            listOf(
                exportedHistory(title = "Old", url = URL_A, visitedAt = 100L),
                exportedHistory(title = "Other", url = URL_B, visitedAt = 200L),
                exportedHistory(title = "New", url = URL_A, visitedAt = 300L),
                exportedHistory(title = "Tie", url = URL_B, visitedAt = 200L),
                exportedHistory(title = "Case sensitive", url = URL_A_UPPER, visitedAt = 400L),
            )

        val result = dedupeImportedHistory(entries)

        assertEquals(listOf("New", "Other", "Case sensitive"), result.entries.map { it.title })
        assertEquals(listOf(URL_A, URL_B, URL_A_UPPER), result.entries.map { it.url })
        assertEquals(2, result.duplicates)
    }

    /** Verifies search dedupe collapses queries case-insensitively and keeps the newest time. */
    @Test
    public fun `search dedupe keeps newest query case insensitively`() {
        val entries =
            listOf(
                exportedSearch(query = "Foo", searchedAt = 100L),
                exportedSearch(query = "bar", searchedAt = 50L),
                exportedSearch(query = "foo", searchedAt = 200L),
                exportedSearch(query = "BAR", searchedAt = 50L),
            )

        val result = dedupeImportedSearchHistory(entries)

        assertEquals(listOf("foo", "bar"), result.entries.map { it.query })
        assertEquals(listOf(200L, 50L), result.entries.map { it.searchedAt })
        assertEquals(2, result.duplicates)
    }

    /** Verifies a parsed export is planned against existing rows with documented counts. */
    @Test
    public fun `plan merges parsed export against existing rows and counts skips`() {
        val raw =
            """
            {
              "app": "Nox",
              "version": 1,
              "exportedAt": 1,
              "history": [
                {"title": "Newer", "url": "$URL_A", "domain": "a.example", "visitedAt": 300},
                {"title": "Equal", "url": "$URL_B", "domain": "b.example", "visitedAt": 100},
                {"title": "Existing newer", "url": "$URL_C", "domain": "c.example", "visitedAt": 200},
                {"title": "Dup older", "url": "$URL_A", "domain": "a.example", "visitedAt": 50},
                {"title": "New", "url": "$URL_D", "domain": "d.example", "visitedAt": 400}
              ],
              "searchHistory": [
                {"query": "Alpha", "searchedAt": 10},
                {"query": "alpha", "searchedAt": 20},
                {"query": "beta", "searchedAt": 30}
              ]
            }
            """.trimIndent()
        val parsed = parseSuccess(raw)
        val existingHistory =
            listOf(
                historyEntity(title = "Stored A", url = URL_A, visitedAt = 200L),
                historyEntity(title = "Stored B", url = URL_B, visitedAt = 100L),
                historyEntity(title = "Stored C", url = URL_C, visitedAt = 250L),
            )
        val existingSearch = listOf(SearchHistoryEntity(id = 1, query = "ALPHA", searchedAt = 5L))

        val plan = buildHistoryImportPlan(parsed, existingHistory, existingSearch)

        assertEquals(
            listOf(
                HistoryMergeAction.UPDATE,
                HistoryMergeAction.SKIP_DUPLICATE,
                HistoryMergeAction.SKIP_DUPLICATE,
                HistoryMergeAction.INSERT,
            ),
            plan.historyItems.map { it.action },
        )
        assertEquals(listOf("Newer", "Equal", "Existing newer", "New"), plan.historyItems.map { it.entry.title })
        assertEquals(listOf(exportedSearch(query = "beta", searchedAt = 30L)), plan.searchHistory)
        assertEquals(1, plan.historyAdded)
        assertEquals(1, plan.historyUpdated)
        assertEquals(1, plan.searchHistoryAdded)
        assertEquals(5, plan.skippedDuplicates)
        assertEquals(0, plan.skippedInvalid)
    }

    /** Verifies malformed input returns a mapped failure without writing to either DAO. */
    @Test
    public fun `malformed input maps to failure without writes`(): TestResult =
        runTest {
            val historyDao = FakeHistoryDao()
            val searchDao = FakeSearchHistoryDao()
            val store = HistoryStore(historyDao, searchDao)

            assertEquals(
                HistoryImportSummary.Failure(reason = HistoryImportFailureReason.UNSUPPORTED_FORMAT),
                store.importHistory("not a history export"),
            )
            assertEquals(
                HistoryImportSummary.Failure(reason = HistoryImportFailureReason.EMPTY_INPUT),
                store.importHistory("   "),
            )
            assertEquals(
                HistoryImportSummary.Failure(reason = HistoryImportFailureReason.UNSUPPORTED_APP),
                store.importHistory("""{"app":"Other","version":1,"exportedAt":1}"""),
            )
            assertEquals(0, historyDao.insertCount)
            assertEquals(0, historyDao.updateCount)
            assertEquals(0, searchDao.insertCount)
        }

    /** Verifies a JSON import updates newer rows, skips older rows and preserves search timestamps. */
    @Test
    public fun `json import applies additive merge and dedupe rules`(): TestResult =
        runTest {
            val historyDao =
                FakeHistoryDao(
                    listOf(
                        HistoryEntity(
                            id = 1,
                            title = "Stored old",
                            url = URL_A,
                            domain = "a.example",
                            visitedAt = 200L,
                        ),
                        HistoryEntity(
                            id = 2,
                            title = "Stored newer",
                            url = URL_B,
                            domain = "b.example",
                            visitedAt = 500L,
                        ),
                    ),
                )
            val searchDao =
                FakeSearchHistoryDao(
                    listOf(SearchHistoryEntity(id = 1, query = "ALPHA", searchedAt = 5L)),
                )
            val raw =
                """
                {
                  "app": "Nox",
                  "version": 1,
                  "exportedAt": 1,
                  "history": [
                    {"title": "Imported new", "url": "$URL_A", "domain": "a.example", "visitedAt": 300},
                    {"title": "Imported older", "url": "$URL_B", "domain": "b.example", "visitedAt": 400},
                    {"title": "Imported D", "url": "$URL_D", "domain": "d.example", "visitedAt": 700},
                    {"title": "Dup older", "url": "$URL_A", "domain": "a.example", "visitedAt": 100}
                  ],
                  "searchHistory": [
                    {"query": "Alpha", "searchedAt": 10},
                    {"query": "alpha", "searchedAt": 20},
                    {"query": "beta", "searchedAt": 30}
                  ]
                }
                """.trimIndent()
            val store = HistoryStore(historyDao, searchDao)

            val summary = store.importHistory(raw)

            assertEquals(
                HistoryImportSummary.Success(
                    historyAdded = 1,
                    historyUpdated = 1,
                    searchHistoryAdded = 1,
                    skippedDuplicates = 4,
                    skippedInvalid = 0,
                ),
                summary,
            )
            val rows = historyDao.snapshot()
            assertEquals(3, rows.size)
            assertEquals("Imported new", rows.first { it.id == 1L }.title)
            assertEquals(300L, rows.first { it.id == 1L }.visitedAt)
            assertEquals("Stored newer", rows.first { it.id == 2L }.title)
            assertEquals(500L, rows.first { it.id == 2L }.visitedAt)
            assertEquals(listOf(URL_D), rows.filter { it.id != 1L && it.id != 2L }.map { it.url })
            assertEquals(1, historyDao.insertCount)
            assertEquals(1, historyDao.updateCount)

            val searches = searchDao.snapshot()
            assertEquals(2, searches.size)
            assertEquals("ALPHA", searches.first { it.id == 1L }.query)
            assertEquals(5L, searches.first { it.id == 1L }.searchedAt)
            val insertedSearch = searches.first { it.id != 1L }
            assertEquals("beta", insertedSearch.query)
            assertEquals(30L, insertedSearch.searchedAt)
            assertEquals(1, searchDao.insertCount)
        }

    /** Verifies CSV import adds new history rows and reports duplicates and skips. */
    @Test
    public fun `csv import adds history and reports skipped duplicates`(): TestResult =
        runTest {
            val historyDao =
                FakeHistoryDao(
                    listOf(
                        HistoryEntity(
                            id = 1,
                            title = "Stored",
                            url = URL_A,
                            domain = "a.example",
                            visitedAt = 500L,
                        ),
                    ),
                )
            val searchDao = FakeSearchHistoryDao()
            val raw =
                "title,url,domain,visitedAt\n" +
                    "Older,$URL_A,a.example,100\n" +
                    "New,$URL_B,b.example,700\n" +
                    "Bad,javascript:alert(1),bad.example,10\n"
            val store = HistoryStore(historyDao, searchDao)

            val summary = store.importHistory(raw)

            assertEquals(
                HistoryImportSummary.Success(
                    historyAdded = 1,
                    historyUpdated = 0,
                    searchHistoryAdded = 0,
                    skippedDuplicates = 1,
                    skippedInvalid = 1,
                ),
                summary,
            )
            assertTrue(historyDao.snapshot().any { it.url == URL_B && it.visitedAt == 700L })
            assertEquals(0, searchDao.insertCount)
        }
}
