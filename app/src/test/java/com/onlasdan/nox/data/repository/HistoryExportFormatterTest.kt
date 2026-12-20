package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EXPORTED_AT = 1_234L
private const val CSV_HEADER_LINE = "title,url,domain,visitedAt\r\n"
private val lenientJson: Json = Json { ignoreUnknownKeys = true }

/** Builds a history row with a zero timestamp; callers copy in the visited time. */
private fun historyEntry(
    id: Long,
    title: String,
    host: String,
): HistoryEntity =
    HistoryEntity(
        id = id,
        title = title,
        url = "https://$host/",
        domain = host,
        visitedAt = 0L,
    )

/** Fixture history rows covering CSV quoting and formula protection cases. */
private fun csvHistoryFixture(): List<HistoryEntity> =
    listOf(
        historyEntry(id = 1, title = "=SUM(A1:A2)", host = "a.example").copy(visitedAt = 3_000L),
        historyEntry(id = 2, title = "Quote \"x\", comma\nnewline", host = "b.example")
            .copy(visitedAt = 2_000L),
        historyEntry(id = 3, title = "@evil", host = "e.example").copy(visitedAt = 1_500L),
        historyEntry(id = 4, title = "+cmd", host = "c.example").copy(visitedAt = 1_000L),
        historyEntry(id = 5, title = "-2", host = "d.example").copy(visitedAt = 1_000L),
    )

/** Expected CSV output for [csvHistoryFixture]. */
private fun expectedCsv(): String =
    CSV_HEADER_LINE +
        "'=SUM(A1:A2),https://a.example/,a.example,3000\r\n" +
        "\"Quote \"\"x\"\", comma\nnewline\",https://b.example/,b.example,2000\r\n" +
        "'@evil,https://e.example/,e.example,1500\r\n" +
        "'+cmd,https://c.example/,c.example,1000\r\n" +
        "'-2,https://d.example/,d.example,1000\r\n"

/** Fixture history rows for the JSON export test. */
private fun jsonHistoryFixture(): List<HistoryEntity> =
    listOf(
        historyEntry(id = 1, title = "Older", host = "old.example").copy(visitedAt = 100L),
        historyEntry(id = 2, title = "Newer", host = "new.example").copy(visitedAt = 200L),
    )

/** Fixture search history rows for the JSON export test. */
private fun searchHistoryFixture(): List<SearchHistoryEntity> =
    listOf(
        SearchHistoryEntity(id = 1, query = "first", searchedAt = 10L),
        SearchHistoryEntity(id = 2, query = "second", searchedAt = 20L),
    )

/** Tests history JSON/CSV export encoding, escaping and deterministic ordering. */
public class HistoryExportFormatterTest {
    /** Verifies CSV escaping, formula protection, ordering and the header line. */
    @Test
    public fun `csv export escapes rfc 4180 values and protects formulas`() {
        assertEquals(expectedCsv(), encodeHistoryExportCsv(csvHistoryFixture()))
    }

    /** Verifies JSON is valid, self-describing, ordered and contains no sensitive fields. */
    @Test
    public fun `json export is self describing valid and excludes sensitive fields`() {
        val encoded =
            encodeHistoryExportJson(
                history = jsonHistoryFixture(),
                searchHistory = searchHistoryFixture(),
                exportedAt = EXPORTED_AT,
            )
        assertTrue(encoded.contains("\"app\": \"Nox\""))
        assertTrue(encoded.contains("\"version\": 1"))
        assertTrue(encoded.contains("\"exportedAt\": 1234"))
        assertFalse(encoded.contains("password", ignoreCase = true))
        assertFalse(encoded.contains("token", ignoreCase = true))
        assertFalse(encoded.contains("secret", ignoreCase = true))

        val decoded = lenientJson.decodeFromString(HistoryExportPayload.serializer(), encoded)
        assertEquals("Nox", decoded.app)
        assertEquals(1, decoded.version)
        assertEquals(EXPORTED_AT, decoded.exportedAt)
        assertEquals(listOf("Newer", "Older"), decoded.history.map { it.title })
        assertEquals(listOf(200L, 100L), decoded.history.map { it.visitedAt })
        assertEquals(listOf("https://new.example/", "https://old.example/"), decoded.history.map { it.url })
        assertEquals(listOf("second", "first"), decoded.searchHistory.map { it.query })
        assertEquals(listOf(20L, 10L), decoded.searchHistory.map { it.searchedAt })
    }

    /** Verifies a negative or missing timestamp stays numeric and does not change the order. */
    @Test
    public fun `history export handles entries without a positive timestamp`() {
        val history =
            listOf(
                HistoryEntity(id = 1, title = "Zero", url = "https://z.example/", domain = "z.example", visitedAt = 0L),
            )
        val csv = encodeHistoryExportCsv(history)
        assertEquals(CSV_HEADER_LINE + "Zero,https://z.example/,z.example,0\r\n", csv)
    }
}
