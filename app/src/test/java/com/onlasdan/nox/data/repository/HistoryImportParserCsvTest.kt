package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SUM_FORMULA_TITLE = "=SUM(A1:A2)"
private const val AT_EVIL_TITLE = "@evil"

private val csvRoundTripHistory =
    listOf(
        historyEntity(
            title = SUM_FORMULA_TITLE,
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
            title = AT_EVIL_TITLE,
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

private val csvRoundTripExpectedHistory =
    listOf(
        ExportedHistoryEntry(
            title = SUM_FORMULA_TITLE,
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
            title = AT_EVIL_TITLE,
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
    )

private val lfCsvDocument =
    HISTORY_CSV_HEADER + "\n" +
        "\"multi\nline, comma \"\"q\"\"\",\"https://one.example/a,b?x=1\",one.example,100\n" +
        "Second,https://two.example/,two.example,200"

private val lfCsvExpectedHistory =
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
    )

private val formulaTitlesCsv =
    HISTORY_CSV_HEADER + "\n" +
        "'=SUM(A1:A2),https://sum.example/,sum.example,1000\n" +
        "'+cmd,https://plus.example/,plus.example,1100\n" +
        "'-2,https://minus.example/,minus.example,1200\n" +
        "'@evil,https://at.example/,at.example,1300\n" +
        "'normal,https://normal.example/,normal.example,1400\n" +
        "'',https://empty.example/,empty.example,1500\n"

private val timestampsCsv =
    HISTORY_CSV_HEADER + "\n" +
        "Neg,https://neg.example/,neg.example,-1\n" +
        "Future,https://future.example/,future.example,${MAX_HISTORY_TIMESTAMP_MILLIS + 1L}\n" +
        "Text,https://text.example/,text.example,abc\n" +
        "Fraction,https://fraction.example/,fraction.example,1.5\n" +
        "Empty,https://empty.example/,empty.example,\n" +
        "Plus,https://plus.example/,plus.example,+1\n" +
        "Zero,https://zero.example/,zero.example,0\n" +
        "Max,https://max.example/,max.example,$MAX_HISTORY_TIMESTAMP_MILLIS\n" +
        "Spaced,https://spaced.example/,spaced.example, 500 \n"

private val malformedRowsCsv =
    HISTORY_CSV_HEADER + "\n" +
        "valid,https://valid.example/,valid.example,100\n" +
        "only,three,cols\n" +
        "too,many,cols,here,extra\n" +
        ",https://blank-title.example/,ignored.example,200\n" +
        "bad-url,javascript:alert(1),x,300\n" +
        "bad-time,https://time.example/,time.example,-5\n"

private val malformedRowsExpectedHistory =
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
    )

private val derivedDomainsCsv =
    HISTORY_CSV_HEADER + "\n" +
        "  Trim  ,  https://WWW.Example.COM:8443/Path?q=1  ,evil.example,100\n" +
        "Ipv6,http://[::1]:8080/x,[::1],200\n" +
        "Idn,https://bücher.example/,ignored.example,300\n"

private val derivedDomainsExpectedHistory =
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
    )

/** Tests CSV history export parsing, quoting and domain normalization. */
public class HistoryImportParserCsvTest {
    /** Verifies a real CSV export round trip handles BOM, CRLF, quoting and formulas. */
    @Test
    public fun `csv export round trips with bom crlf quoting and formula protection`() {
        val raw = HISTORY_TEST_BOM + encodeHistoryExportCsv(csvRoundTripHistory)

        val result = parseSuccess(raw)

        assertEquals(HistoryExportFormat.CSV, result.format)
        assertEquals(0, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
        assertEquals(csvRoundTripExpectedHistory, result.history)
    }

    /** Verifies LF endings, embedded newlines, escaped quotes and a missing final newline. */
    @Test
    public fun `csv accepts lf line endings embedded newlines and no trailing newline`() {
        val result = parseSuccess(lfCsvDocument)

        assertEquals(HistoryExportFormat.CSV, result.format)
        assertEquals(0, result.skippedInvalid)
        assertTrue(result.searchHistory.isEmpty())
        assertEquals(lfCsvExpectedHistory, result.history)
    }

    /** Verifies CSV import strips formula guards from exported titles. */
    @Test
    public fun `csv import decodes formula protected titles`() {
        val result = parseSuccess(formulaTitlesCsv)

        assertEquals(0, result.skippedInvalid)
        assertEquals(
            listOf(SUM_FORMULA_TITLE, "+cmd", "-2", AT_EVIL_TITLE, "'normal", "''"),
            result.history.map { it.title },
        )
    }

    /** Verifies CSV timestamps reject negative, malformed and far-future values. */
    @Test
    public fun `csv timestamps enforce non negative and bounded values`() {
        val result = parseSuccess(timestampsCsv)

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
        val result = parseSuccess(malformedRowsCsv)

        assertEquals(4, result.skippedInvalid)
        assertEquals(malformedRowsExpectedHistory, result.history)
    }

    /** Verifies domains are derived from the URL host and exported domain values are ignored. */
    @Test
    public fun `csv derives domains from urls and ignores exported domain values`() {
        val result = parseSuccess(derivedDomainsCsv)

        assertEquals(derivedDomainsExpectedHistory, result.history)
    }

    /** Verifies the URL length boundary on CSV import. */
    @Test
    public fun `url at length limit is accepted and one character over is skipped`() {
        val prefix = "https://max.example/"
        val maxUrl = prefix + "a".repeat(MAX_IMPORTED_URL_CHARS - prefix.length)
        val overUrl = maxUrl + "a"
        val raw =
            HISTORY_CSV_HEADER + "\n" +
                "At max,$maxUrl,max.example,100\n" +
                "Over,$overUrl,max.example,200\n"

        val result = parseSuccess(raw)

        assertEquals(1, result.history.size)
        assertEquals(maxUrl, result.history.single().url)
        assertEquals(1, result.skippedInvalid)
    }

    /** Verifies header whitespace/case tolerance and header-only CSV input. */
    @Test
    public fun `csv header accepts whitespace, case differences and header only input`() {
        val headerOnly = parseSuccess(" $HISTORY_CSV_HEADER \r\n")
        assertEquals(HistoryExportFormat.CSV, headerOnly.format)
        assertTrue(headerOnly.history.isEmpty())
        assertEquals(0, headerOnly.skippedInvalid)

        val mixedCase = parseSuccess("Title, URL, Domain, VisitedAt\n")
        assertEquals(HistoryExportFormat.CSV, mixedCase.format)
        assertTrue(mixedCase.history.isEmpty())
    }
}
