package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests single-line CSV parsing used when exporting fields. */
public class CsvLineParserTest {
    /** Verifies plain fields, empty input and trailing or leading separators. */
    @Test
    public fun `parses plain fields and empty input`() {
        assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
        assertEquals(listOf(""), parseCsvLine(""))
        assertEquals(listOf("a", ""), parseCsvLine("a,"))
        assertEquals(listOf("", "a"), parseCsvLine(",a"))
    }

    /** Verifies quoted fields keep commas, doubled quotes and surrounding spaces. */
    @Test
    public fun `quoted fields preserve commas quotes and spaces`() {
        val fields = parseCsvLine("\"a,b\",\"say \"\"hi\"\"\", c ")

        assertEquals(listOf("a,b", "say \"hi\"", " c "), fields)
    }

    /** Verifies CR and LF characters are kept as field content by the line parser. */
    @Test
    public fun `line parser keeps carriage return and newline characters`() {
        assertEquals(listOf("a\r\nb", "c"), parseCsvLine("\"a\r\nb\",c"))
        assertEquals(listOf("a\r\nb", "c"), parseCsvLine("a\r\nb,c"))
    }

    /** Verifies quotes inside an unquoted field toggle quoting and are dropped. */
    @Test
    public fun `quotes inside unquoted fields are dropped`() {
        assertEquals(listOf("abcdef"), parseCsvLine("ab\"cd\"ef"))
        assertEquals(listOf("ab,cd", "e"), parseCsvLine("a\"b,c\"d,e"))
    }

    /** Verifies an unterminated quote consumes the rest of the line. */
    @Test
    public fun `unterminated quoted field consumes the rest of line`() {
        assertEquals(listOf("x", "a,b,c"), parseCsvLine("x,\"a,b,c"))
    }
}
