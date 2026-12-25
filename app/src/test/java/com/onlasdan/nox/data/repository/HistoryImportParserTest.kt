package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val UTF8_BOM = "\uFEFF"
private const val CSV_HEADER = "title,url,domain,visitedAt"
private const val EXPORTED_AT = 1_700_000_000_000L
private const val VALID_TIME = 1_000L
private const val APOSTROPHE = "'"

/** Parses [raw] and requires a success result. */
private fun parseSuccess(raw: String): HistoryImportResult.Success =
    when (val result = HistoryImportParser.parse(raw)) {
        is HistoryImportResult.Success -> result
        is HistoryImportResult.Failure -> throw AssertionError("expected success but was $result")
    }

/** Parses [raw] and requires a failure result. */
private fun parseFailure(raw: String): HistoryImportResult.Failure =
    when (val result = HistoryImportParser.parse(raw)) {
        is HistoryImportResult.Success -> throw AssertionError("expected failure but was $result")
        is HistoryImportResult.Failure -> result
    }

/** Asserts that parsing [raw] fails with [reason]. */
private fun assertFailure(raw: String, reason: HistoryImportFailureReason) {
    assertEquals(reason, parseFailure(raw).reason)
}

/** Builds a history fixture row with all fields explicit. */
private fun historyEntity(
    title: String,
    url: String,
    domain: String,
    visitedAt: Long,
): HistoryEntity =
    HistoryEntity(
        title = title,
        url = url,
        domain = domain,
        visitedAt = visitedAt,
    )

/** Tests parsing and validation of Nox history export JSON and CSV. */
public class HistoryImportParserTest {
    /** Verifies a real JSON export round trip keeps entries and search history. */
    @Test
    public fun `json export round trips history and search history`() {
        val history =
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
        val searchHistory =
            listOf(
                SearchHistoryEntity(query = "first", searchedAt = 10L),
                SearchHistoryEntity(query = "second", searchedAt = 20L),
            )
        val raw =
            encodeHistoryExportJson(
                history = history,
                searchHistory = searchHistory,
                exportedAt = EXPORTED_AT,
            )

        val result = parseSuccess(raw)

        assertEquals(HistoryExportFormat.JSON, result.format)
        assertEquals(0, result.skippedInvalid)
        assertEquals(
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
            ),
            result.history,
        )
        assertEquals(
            listOf(
                ExportedSearchHistory(query = "second", searchedAt = 20L),
                ExportedSearchHistory(query = "first", searchedAt = 10L),
            ),
            result.searchHistory,
        )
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
        val invalidUrls =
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
        val invalidEntries =
            invalidUrls.map { url ->
                historyEntity(
                    title = "Invalid",
                    url = url,
                    domain = "ignored.example",
                    visitedAt = VALID_TIME,
                )
            }
        val history =
            invalidEntries +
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
        val raw = encodeHistoryExportJson(history = history, searchHistory = emptyList(), exportedAt = EXPORTED_AT)

        val result = parseSuccess(raw)

        assertEquals(
            listOf(
                ExportedHistoryEntry(
                    title = "Valid",
                    url = "https://valid.example/a",
                    domain = "valid.example",
                    visitedAt = 500L,
                ),
            ),
            result.history,
        )
        assertEquals(invalidUrls.size + 2, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
    }

    /** Verifies search history bounds, control sanitization, and skip accounting. */
    @Test
    public fun `json search history validates queries timestamps and sanitizes controls`() {
        val longQuery = "q".repeat(MAX_HISTORY_QUERY_CHARS + 20)
        val raw =
            """
            {
              "app": "Nox",
              "version": 1,
              "exportedAt": 1,
              "searchHistory": [
                {"query": "  first query  ", "searchedAt": 100},
                {"query": "second\nline", "searchedAt": 0},
                {"query": "$longQuery", "searchedAt": 50},
                {"query": "negative", "searchedAt": -1},
                {"query": "future", "searchedAt": ${MAX_HISTORY_TIMESTAMP_MILLIS + 1L}},
                {"query": "   ", "searchedAt": 5}
              ]
            }
            """.trimIndent()

        val result = parseSuccess(raw)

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

    /** Verifies a real CSV export round trip handles BOM, CRLF, quoting and formulas. */
    @Test
    public fun `csv export round trips with bom crlf quoting and formula protection`() {
        val history =
            listOf(
                historyEntity(
                    title = "=SUM(A1:A2)",
                    url = "https://sum.example/",
                    domain = "sum.example",
                    visitedAt = 3_000L,
                ),
                historyEntity(
                    title = "Quote \"x\", comma",
                    url = "https://quote.example/",
                    domain = "quote.example",
                    visitedAt = 2_000L,
                ),
                historyEntity(
                    title = "@evil",
                    url = "https://at.example/",
                    domain = "at.example",
                    visitedAt = 1_500L,
                ),
                historyEntity(
                    title = "Line one\nline two",
                    url = "https://line.example/",
                    domain = "line.example",
                    visitedAt = 1_000L,
                ),
            )
        val raw = UTF8_BOM + encodeHistoryExportCsv(history)

        val result = parseSuccess(raw)

        assertEquals(HistoryExportFormat.CSV, result.format)
        assertEquals(0, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
        assertEquals(
            listOf(
                ExportedHistoryEntry(
                    title = "=SUM(A1:A2)",
                    url = "https://sum.example/",
                    domain = "sum.example",
                    visitedAt = 3_000L,
                ),
                ExportedHistoryEntry(
                    title = "Quote \"x\", comma",
                    url = "https://quote.example/",
                    domain = "quote.example",
                    visitedAt = 2_000L,
                ),
                ExportedHistoryEntry(
                    title = "@evil",
                    url = "https://at.example/",
                    domain = "at.example",
                    visitedAt = 1_500L,
                ),
                ExportedHistoryEntry(
                    title = "Line one line two",
                    url = "https://line.example/",
                    domain = "line.example",
                    visitedAt = 1_000L,
                ),
            ),
            result.history,
        )
    }

    /** Verifies LF endings, embedded newlines, escaped quotes and a missing final newline. */
    @Test
    public fun `csv accepts lf line endings embedded newlines and no trailing newline`() {
        val raw =
            CSV_HEADER + "\n" +
                "\"multi\nline, comma \"\"q\"\"\",\"https://one.example/a,b?x=1\",one.example,100\n" +
                "Second,https://two.example/,two.example,200"

        val result = parseSuccess(raw)

        assertEquals(HistoryExportFormat.CSV, result.format)
        assertEquals(0, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
        assertEquals(
            listOf(
                ExportedHistoryEntry(
                    title = "multi line, comma \"q\"",
                    url = "https://one.example/a,b?x=1",
                    domain = "one.example",
                    visitedAt = 100L,
                ),
                ExportedHistoryEntry(
                    title = "Second",
                    url = "https://two.example/",
                    domain = "two.example",
                    visitedAt = 200L,
                ),
            ),
            result.history,
        )
    }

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
        val unguarded = listOf("'normal", APOSTROPHE, "''", "normal", "=", "'  =x")
        unguarded.forEach { raw ->
            assertEquals(raw, unescapeHistoryCsvFormula(raw))
        }
    }

    /** Verifies CSV import strips formula guards from exported titles. */
    @Test
    public fun `csv import decodes formula protected titles`() {
        val raw =
            CSV_HEADER + "\n" +
                "'=SUM(A1:A2),https://sum.example/,sum.example,1000\n" +
                "'+cmd,https://plus.example/,plus.example,1100\n" +
                "'-2,https://minus.example/,minus.example,1200\n" +
                "'@evil,https://at.example/,at.example,1300\n" +
                "'normal,https://normal.example/,normal.example,1400\n" +
                "'',https://empty.example/,empty.example,1500\n"

        val result = parseSuccess(raw)

        assertEquals(0, result.skippedInvalid)
        assertEquals(
            listOf("=SUM(A1:A2)", "+cmd", "-2", "@evil", "'normal", "''"),
            result.history.map { it.title },
        )
    }

    /** Verifies malformed, empty and unsupported input return clear whole-input failures. */
    @Test
    public fun `malformed empty and unsupported input returns failures`() {
        listOf("", "   ", "\n\n", UTF8_BOM).forEach { raw ->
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
            CSV_HEADER + "\r\n\"unterminated,https://bad.example/,bad.example,1",
            HistoryImportFailureReason.MALFORMED_CSV,
        )
        assertFailure("\"unterminated header", HistoryImportFailureReason.MALFORMED_CSV)
    }

    /** Verifies CSV timestamps reject negative, malformed and far-future values. */
    @Test
    public fun `csv timestamps enforce non negative and bounded values`() {
        val raw =
            CSV_HEADER + "\n" +
                "Neg,https://neg.example/,neg.example,-1\n" +
                "Future,https://future.example/,future.example,${MAX_HISTORY_TIMESTAMP_MILLIS + 1L}\n" +
                "Text,https://text.example/,text.example,abc\n" +
                "Fraction,https://fraction.example/,fraction.example,1.5\n" +
                "Empty,https://empty.example/,empty.example,\n" +
                "Plus,https://plus.example/,plus.example,+1\n" +
                "Zero,https://zero.example/,zero.example,0\n" +
                "Max,https://max.example/,max.example,$MAX_HISTORY_TIMESTAMP_MILLIS\n" +
                "Spaced,https://spaced.example/,spaced.example, 500 \n"

        val result = parseSuccess(raw)

        assertEquals(6, result.skippedInvalid)
        assertEquals(listOf("Zero", "Max", "Spaced"), result.history.map { it.title })
        assertEquals(
            listOf(0L, MAX_HISTORY_TIMESTAMP_MILLIS, 500L),
            result.history.map { it.visitedAt },
        )
    }

    /** Verifies malformed CSV rows and invalid entries are skipped with accounting. */
    @Test
    public fun `csv skips malformed rows and invalid entries with accounting`() {
        val raw =
            CSV_HEADER + "\n" +
                "valid,https://valid.example/,valid.example,100\n" +
                "only,three,cols\n" +
                "too,many,cols,here,extra\n" +
                ",https://blank-title.example/,ignored.example,200\n" +
                "bad-url,javascript:alert(1),x,300\n" +
                "bad-time,https://time.example/,time.example,-5\n"

        val result = parseSuccess(raw)

        assertEquals(4, result.skippedInvalid)
        assertEquals(
            listOf(
                ExportedHistoryEntry(
                    title = "valid",
                    url = "https://valid.example/",
                    domain = "valid.example",
                    visitedAt = 100L,
                ),
                ExportedHistoryEntry(
                    title = "blank-title.example",
                    url = "https://blank-title.example/",
                    domain = "blank-title.example",
                    visitedAt = 200L,
                ),
            ),
            result.history,
        )
    }

    /** Verifies domains are derived from the URL host and exported domain values are ignored. */
    @Test
    public fun `csv derives domains from urls and ignores exported domain values`() {
        val raw =
            CSV_HEADER + "\n" +
                "  Trim  ,  https://WWW.Example.COM:8443/Path?q=1  ,evil.example,100\n" +
                "Ipv6,http://[::1]:8080/x,[::1],200\n" +
                "Idn,https://bücher.example/,ignored.example,300\n"

        val result = parseSuccess(raw)

        assertEquals(
            listOf(
                ExportedHistoryEntry(
                    title = "Trim",
                    url = "https://WWW.Example.COM:8443/Path?q=1",
                    domain = "example.com",
                    visitedAt = 100L,
                ),
                ExportedHistoryEntry(
                    title = "Ipv6",
                    url = "http://[::1]:8080/x",
                    domain = "[::1]",
                    visitedAt = 200L,
                ),
                ExportedHistoryEntry(
                    title = "Idn",
                    url = "https://bücher.example/",
                    domain = "bücher.example",
                    visitedAt = 300L,
                ),
            ),
            result.history,
        )
    }

    /** Verifies blank titles fall back, controls are sanitized and oversized fields are bounded. */
    @Test
    public fun `blank and oversized fields are sanitized bounded or skipped`() {
        val longTitle = "T".repeat(MAX_HISTORY_TITLE_CHARS + 10)
        val longUrl = "https://long.example/" + "p".repeat(MAX_IMPORTED_URL_CHARS)
        val history =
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
                    title = longTitle,
                    url = "https://longtitle.example/",
                    domain = "x".repeat(5_000),
                    visitedAt = 2_000L,
                ),
                historyEntity(
                    title = "Long url",
                    url = longUrl,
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
        val raw = encodeHistoryExportJson(history = history, searchHistory = emptyList(), exportedAt = EXPORTED_AT)

        val result = parseSuccess(raw)

        assertEquals(2, result.skippedInvalid)
        assertEquals(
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
            ),
            result.history,
        )
    }

    /** Verifies the URL length boundary on CSV import. */
    @Test
    public fun `url at length limit is accepted and one character over is skipped`() {
        val prefix = "https://max.example/"
        val maxUrl = prefix + "a".repeat(MAX_IMPORTED_URL_CHARS - prefix.length)
        val overUrl = maxUrl + "a"
        val raw =
            CSV_HEADER + "\n" +
                "At max,$maxUrl,max.example,100\n" +
                "Over,$overUrl,max.example,200\n"

        val result = parseSuccess(raw)

        assertEquals(1, result.history.size)
        assertEquals(maxUrl, result.history.single().url)
        assertEquals(1, result.skippedInvalid)
    }

    /** Verifies oversized input and over-limit entry counts are whole-input failures. */
    @Test
    public fun `oversized input and entry counts are rejected`() {
        val oversized = "{" + " ".repeat(MAX_HISTORY_IMPORT_CHARS)
        assertFailure(oversized, HistoryImportFailureReason.TOO_LARGE)

        val tooManyCsv = CSV_HEADER + "\n" + ",,,\n".repeat(MAX_HISTORY_IMPORT_ENTRIES + 1)
        assertFailure(tooManyCsv, HistoryImportFailureReason.TOO_MANY_ENTRIES)

        val atLimitCsv = CSV_HEADER + "\n" + ",,,\n".repeat(MAX_HISTORY_IMPORT_ENTRIES)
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

    /** Verifies header whitespace/case tolerance and header-only CSV input. */
    @Test
    public fun `csv header accepts whitespace, case differences and header only input`() {
        val headerOnly = parseSuccess(" $CSV_HEADER \r\n")
        assertEquals(HistoryExportFormat.CSV, headerOnly.format)
        assertTrue(headerOnly.history.isEmpty())
        assertEquals(0, headerOnly.skippedInvalid)

        val mixedCase = parseSuccess("Title, URL, Domain, VisitedAt\n")
        assertEquals(HistoryExportFormat.CSV, mixedCase.format)
        assertTrue(mixedCase.history.isEmpty())
    }
}
