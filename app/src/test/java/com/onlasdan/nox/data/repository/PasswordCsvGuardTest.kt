package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the CSV formula guard: formula-like values stay inert for spreadsheets
 * while every value, including one that already starts with an apostrophe,
 * survives export, CSV parsing and unescaping unchanged.
 */
class PasswordCsvGuardTest {
    private val roundTripValues =
        listOf(
            "'=abc",
            "'-x",
            "'@y",
            "'\tz",
            "'\rabc",
            "=abc",
            "-abc",
            "+abc",
            "@abc",
            "\tabc",
            "\rabc",
            "normal",
            "'normal",
            "'",
            "''",
            "a,b",
            "a\"b",
        )

    /** Exports [value] as one CSV field, parses it back, and removes the guard. */
    private fun roundTrip(value: String): String =
        unescapeCsvFormulaGuard(parseCsvLine(csvEscape(value)).first())

    /**
     * Verifies a literal password starting with an apostrophe and a formula
     * character is not mistaken for a guarded value and loses its apostrophe.
     */
    @Test
    fun `round trip preserves literal apostrophe before formula characters`() {
        assertEquals("'=abc", roundTrip("'=abc"))
        assertEquals("'-x", roundTrip("'-x"))
        assertEquals("'@y", roundTrip("'@y"))
        assertEquals("'\tz", roundTrip("'\tz"))
    }

    /**
     * Verifies every sample value, plain, formula-guarded or apostrophe-prefixed,
     * survives a full export and import cycle unchanged.
     */
    @Test
    fun `round trip preserves every guarded and plain value`() {
        roundTripValues.forEach { value ->
            assertEquals(value, roundTrip(value))
        }
    }

    /**
     * Verifies formula-like values still receive the guard apostrophe on export
     * while the import helper removes exactly that guard.
     */
    @Test
    fun `formula values keep guard and unescape to the original value`() {
        val exported = parseCsvLine(csvEscape("=SUM(A1:A2)")).first()
        assertTrue(exported.startsWith("'="))
        assertEquals("=SUM(A1:A2)", unescapeCsvFormulaGuard(exported))
    }
}
