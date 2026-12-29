package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests multi-record CSV parsing used by password import. */
public class CsvRecordParserTest {
    /** Verifies empty and whitespace-only text produces no records. */
    @Test
    public fun `empty and blank input yields no records`() {
        assertEquals(emptyList<List<String>>(), parseCsvRecords(""))
        assertEquals(emptyList<List<String>>(), parseCsvRecords(" \n\t\r\n  "))
    }

    /** Verifies LF, CRLF and CR separators split records. */
    @Test
    public fun `parses lf crlf and cr record separators`() {
        val records = parseCsvRecords("a,b\nc,d\r\ne,f\r")

        assertEquals(
            listOf(listOf("a", "b"), listOf("c", "d"), listOf("e", "f")),
            records,
        )
    }

    /** Verifies quoted fields keep commas, doubled quotes and embedded newlines. */
    @Test
    public fun `quoted fields preserve commas quotes and newlines`() {
        val raw =
            "\"App, one\",\"https://example.com/a,b\",\"user\"\"name\",\"line1\nline2\"\r\n" +
                "next,url,u,p"

        val records = parseCsvRecords(raw)

        assertEquals(2, records.size)
        assertEquals(
            listOf("App, one", "https://example.com/a,b", "user\"name", "line1\nline2"),
            records.first(),
        )
        assertEquals(listOf("next", "url", "u", "p"), records.last())
    }

    /** Verifies blank physical lines are skipped while blank fields remain records. */
    @Test
    public fun `blank physical lines are skipped but blank fields are kept`() {
        val records = parseCsvRecords(",,\n\n\"\",,\n \nA,B\n")

        assertEquals(
            listOf(
                listOf("", "", ""),
                listOf("", "", ""),
                listOf("A", "B"),
            ),
            records,
        )
    }

    /** Verifies an unterminated quoted field consumes the rest of the input. */
    @Test
    public fun `unterminated quoted field consumes the rest of input`() {
        val records = parseCsvRecords("a,\"b,c\nd,e")

        assertEquals(listOf(listOf("a", "b,c\nd,e")), records)
    }

    /** Verifies a quote in the middle of a field toggles quoted mode. */
    @Test
    public fun `quotes in the middle of a field toggle quoting`() {
        val records = parseCsvRecords("ab\"cd,ef\",gh")

        assertEquals(listOf(listOf("abcd,ef", "gh")), records)
    }

    /** Verifies a leading byte-order mark stays in the first field. */
    @Test
    public fun `bom is preserved in the first field`() {
        val records = parseCsvRecords(PASSWORD_TEST_BOM + "name,url")

        assertEquals(listOf(listOf(PASSWORD_TEST_BOM + "name", "url")), records)
    }
}
