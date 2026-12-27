package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.SearchHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val jsonRoundTripHistory =
    listOf(
        historyEntity(
            title = "Newer",
            url = "https://www.new.example/path",
            domain = "www.new.example",
            visitedAt = 2_000L,
        ),
        historyEntity(
            title = "Older",
            url = "http://old.example/",
            domain = "old.example",
            visitedAt = 1_000L,
        ),
    )

private val jsonRoundTripSearchHistory =
    listOf(
        SearchHistoryEntity(query = "first", searchedAt = 10L),
        SearchHistoryEntity(query = "second", searchedAt = 20L),
    )

private val jsonRoundTripExpectedHistory =
    listOf(
        ExportedHistoryEntry(
            title = "Newer",
            url = "https://www.new.example/path",
            domain = "new.example",
            visitedAt = 2_000L,
        ),
        ExportedHistoryEntry(
            title = "Older",
            url = "http://old.example/",
            domain = "old.example",
            visitedAt = 1_000L,
        ),
    )

private val jsonRoundTripExpectedSearchHistory =
    listOf(
        ExportedSearchHistory(query = "second", searchedAt = 20L),
        ExportedSearchHistory(query = "first", searchedAt = 10L),
    )

private val invalidHistoryUrls =
    listOf(
        "javascript:alert(1)",
        "data:text/html;base64,PHNjcmlwdD4=",
        "file:///etc/passwd",
        "about:blank",
        "content://com.example/file",
        "intent://example/#Intent;scheme=https;end",
        "/relative/path",
        "//example.com/no-scheme",
        "   ",
        "java\nscript:alert(1)",
        "https://exa mple.com/",
        "https://example.com/\u0000",
        "https://user:pass@example.com/",
        "https:///no-host",
    )

private val jsonMixedHistory =
    invalidHistoryUrls.map { url ->
        historyEntity(title = "Invalid", url = url, visitedAt = HISTORY_TEST_VALID_TIME)
    } +
        listOf(
            historyEntity(
                title = "Negative",
                url = "https://negative.example/",
                domain = "negative.example",
                visitedAt = -1L,
            ),
            historyEntity(
                title = "Future",
                url = "https://future.example/",
                domain = "future.example",
                visitedAt = MAX_HISTORY_TIMESTAMP_MILLIS + 1L,
            ),
            historyEntity(
                title = "Valid",
                url = "  https://valid.example/a  ",
                domain = "wrong.example",
                visitedAt = 500L,
            ),
        )

private val jsonMixedExpectedHistory =
    listOf(
        ExportedHistoryEntry(
            title = "Valid",
            url = "https://valid.example/a",
            domain = "valid.example",
            visitedAt = 500L,
        ),
    )

private val longSearchQuery = "q".repeat(MAX_HISTORY_QUERY_CHARS + 20)

private val jsonSearchHistoryDocument =
    """
    {
      "app": "Nox",
      "version": 1,
      "exportedAt": 1,
      "searchHistory": [
        {"query": "  first query  ", "searchedAt": 100},
        {"query": "second\nline", "searchedAt": 0},
        {"query": "$longSearchQuery", "searchedAt": 50},
        {"query": "negative", "searchedAt": -1},
        {"query": "future", "searchedAt": ${MAX_HISTORY_TIMESTAMP_MILLIS + 1L}},
        {"query": "   ", "searchedAt": 5}
      ]
    }
    """.trimIndent()

/** Tests JSON history export parsing and validation. */
public class HistoryImportParserJsonTest {
    /** Verifies a real JSON export round trip keeps entries and search history. */
    @Test
    public fun `json export round trips history and search history`() {
        val raw =
            encodeHistoryExportJson(
                history = jsonRoundTripHistory,
                searchHistory = jsonRoundTripSearchHistory,
                exportedAt = HISTORY_TEST_EXPORTED_AT,
            )

        val result = parseSuccess(raw)

        assertEquals(HistoryExportFormat.JSON, result.format)
        assertEquals(0, result.skippedInvalid)
        assertEquals(jsonRoundTripExpectedHistory, result.history)
        assertEquals(jsonRoundTripExpectedSearchHistory, result.searchHistory)
    }

    /** Verifies missing app/version defaults decode and app matching is case-insensitive. */
    @Test
    public fun `json accepts missing app and version defaults and case insensitive app`() {
        val missingDefaults = parseSuccess("""{"exportedAt":1}""")
        assertEquals(HistoryExportFormat.JSON, missingDefaults.format)
        assertTrue(missingDefaults.history.isEmpty())
        assertTrue(missingDefaults.searchHistory.isEmpty())

        val lowerCaseApp = parseSuccess("""{"app":"nox","version":1,"exportedAt":1}""")
        assertEquals(HistoryExportFormat.JSON, lowerCaseApp.format)
        assertTrue(lowerCaseApp.history.isEmpty())
    }

    /** Verifies wrong app names and unsupported versions are whole-input failures. */
    @Test
    public fun `json rejects wrong app and unsupported versions`() {
        assertFailure("""{"app":"Other","version":1,"exportedAt":1}""", HistoryImportFailureReason.UNSUPPORTED_APP)
        assertFailure("""{"app":"","version":1,"exportedAt":1}""", HistoryImportFailureReason.UNSUPPORTED_APP)
        assertFailure("""{"app":"Nox","version":2,"exportedAt":1}""", HistoryImportFailureReason.UNSUPPORTED_VERSION)
        assertFailure("""{"app":"Nox","version":0,"exportedAt":1}""", HistoryImportFailureReason.UNSUPPORTED_VERSION)
    }

    /** Verifies unsafe URLs and bad timestamps are skipped with accounting, not accepted. */
    @Test
    public fun `json skips unsafe urls and invalid timestamps with accounting`() {
        val raw =
            encodeHistoryExportJson(
                history = jsonMixedHistory,
                searchHistory = emptyList(),
                exportedAt = HISTORY_TEST_EXPORTED_AT,
            )

        val result = parseSuccess(raw)

        assertEquals(jsonMixedExpectedHistory, result.history)
        assertEquals(invalidHistoryUrls.size + 2, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
    }

    /** Verifies search history bounds, control sanitization, and skip accounting. */
    @Test
    public fun `json search history validates queries timestamps and sanitizes controls`() {
        val result = parseSuccess(jsonSearchHistoryDocument)

        assertEquals(HistoryExportFormat.JSON, result.format)
        assertTrue(result.history.isEmpty())
        assertEquals(3, result.skippedInvalid)
        assertEquals(
            listOf(
                ExportedSearchHistory(query = "first query", searchedAt = 100L),
                ExportedSearchHistory(query = "second line", searchedAt = 0L),
                ExportedSearchHistory(query = "q".repeat(MAX_HISTORY_QUERY_CHARS), searchedAt = 50L),
            ),
            result.searchHistory,
        )
    }
}
