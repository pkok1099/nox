package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val longTitleFixture = "T".repeat(MAX_HISTORY_TITLE_CHARS + 10)

private val longUrlFixture = "https://long.example/" + "p".repeat(MAX_IMPORTED_URL_CHARS)

private val blankAndOversizedHistory =
    listOf(
        historyEntity(
            title = "   ",
            url = "https://www.blanktitle.example/",
            domain = "wrong.example",
            visitedAt = 4_000L,
        ),
        historyEntity(
            title = "A\u0000B\nC\tD",
            url = "https://control.example/",
            domain = "control.example",
            visitedAt = 3_000L,
        ),
        historyEntity(
            title = longTitleFixture,
            url = "https://longtitle.example/",
            domain = "x".repeat(5_000),
            visitedAt = 2_000L,
        ),
        historyEntity(
            title = "Long url",
            url = longUrlFixture,
            domain = "long.example",
            visitedAt = 1_000L,
        ),
        historyEntity(
            title = "Blank url",
            url = "",
            domain = "blank.example",
            visitedAt = 500L,
        ),
    )

private val blankAndOversizedExpectedHistory =
    listOf(
        ExportedHistoryEntry(
            title = "blanktitle.example",
            url = "https://www.blanktitle.example/",
            domain = "blanktitle.example",
            visitedAt = 4_000L,
        ),
        ExportedHistoryEntry(
            title = "A B C D",
            url = "https://control.example/",
            domain = "control.example",
            visitedAt = 3_000L,
        ),
        ExportedHistoryEntry(
            title = "T".repeat(MAX_HISTORY_TITLE_CHARS),
            url = "https://longtitle.example/",
            domain = "longtitle.example",
            visitedAt = 2_000L,
        ),
    )

/** Tests history import validation, limits and malformed input handling. */
public class HistoryImportParserValidationTest {
    /** Verifies the formula guard is stripped only before spreadsheet-dangerous characters. */
    @Test
    public fun `csv formula guard decodes only guarded values`() {
        val guarded =
            listOf(
                "'=SUM(A1:A2)" to "=SUM(A1:A2)",
                "'+cmd" to "+cmd",
                "'-2" to "-2",
                "'@evil" to "@evil",
                "'\tindented" to "\tindented",
                "'\rcarriage" to "\rcarriage",
            )
        guarded.forEach { (raw, expected) ->
            assertEquals(expected, unescapeHistoryCsvFormula(raw))
        }
        val unguarded = listOf("'normal", HISTORY_TEST_APOSTROPHE, "''", "normal", "=", "'  =x")
        unguarded.forEach { raw ->
            assertEquals(raw, unescapeHistoryCsvFormula(raw))
        }
    }

    /** Verifies malformed, empty and unsupported input return clear whole-input failures. */
    @Test
    public fun `malformed empty and unsupported input returns failures`() {
        listOf("", "   ", "\n\n", HISTORY_TEST_BOM).forEach { raw ->
            assertFailure(raw, HistoryImportFailureReason.EMPTY_INPUT)
        }
        listOf("random text", "[1,2,3]", "title,url,domain\r\n").forEach { raw ->
            assertFailure(raw, HistoryImportFailureReason.UNSUPPORTED_FORMAT)
        }
        listOf(
            """{"app":"Nox","version":1,"exportedAt":1,"history":[""",
            """{"app":"Nox","version":1,"exportedAt":"not-a-number"}""",
            """{"app":"Nox","version":1}""",
        ).forEach { raw ->
            assertFailure(raw, HistoryImportFailureReason.MALFORMED_JSON)
        }
        assertFailure(
            HISTORY_CSV_HEADER + "\r\n\"unterminated,https://bad.example/,bad.example,1",
            HistoryImportFailureReason.MALFORMED_CSV,
        )
        assertFailure("\"unterminated header", HistoryImportFailureReason.MALFORMED_CSV)
    }

    /** Verifies blank titles fall back, controls are sanitized and oversized fields are bounded. */
    @Test
    public fun `blank and oversized fields are sanitized bounded or skipped`() {
        val raw =
            encodeHistoryExportJson(
                history = blankAndOversizedHistory,
                searchHistory = emptyList(),
                exportedAt = HISTORY_TEST_EXPORTED_AT,
            )

        val result = parseSuccess(raw)

        assertEquals(2, result.skippedInvalid)
        assertEquals(blankAndOversizedExpectedHistory, result.history)
    }

    /** Verifies oversized input and over-limit entry counts are whole-input failures. */
    @Test
    public fun `oversized input and entry counts are rejected`() {
        val oversized = "{" + " ".repeat(MAX_HISTORY_IMPORT_CHARS)
        assertFailure(oversized, HistoryImportFailureReason.TOO_LARGE)

        val tooManyCsv = HISTORY_CSV_HEADER + "\n" + ",,,\n".repeat(MAX_HISTORY_IMPORT_ENTRIES + 1)
        assertFailure(tooManyCsv, HistoryImportFailureReason.TOO_MANY_ENTRIES)

        val atLimitCsv = HISTORY_CSV_HEADER + "\n" + ",,,\n".repeat(MAX_HISTORY_IMPORT_ENTRIES)
        val atLimit = parseSuccess(atLimitCsv)
        assertEquals(HistoryExportFormat.CSV, atLimit.format)
        assertEquals(MAX_HISTORY_IMPORT_ENTRIES, atLimit.skippedInvalid)
        assertTrue(atLimit.history.isEmpty())

        val searchEntries =
            (0..MAX_HISTORY_IMPORT_ENTRIES).joinToString(",") {
                """{"query":"q","searchedAt":1}"""
            }
        val tooManyJson =
            """{"app":"Nox","version":1,"exportedAt":1,"searchHistory":[$searchEntries]}"""
        assertFailure(tooManyJson, HistoryImportFailureReason.TOO_MANY_ENTRIES)
    }
}
