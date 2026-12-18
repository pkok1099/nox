package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.SavedPasswordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the CSV formula guard and the exported CSV round trip: formula-like
 * values stay inert for spreadsheets while every Nox-exported value, including
 * one that already starts with an apostrophe, survives export, CSV parsing and
 * unescaping unchanged.
 *
 * Known limitation: a third-party CSV whose literal value starts with an
 * apostrophe followed by a formula character (for example `'=abc`) is
 * indistinguishable from a guarded `=abc` and loses that apostrophe on import.
 * Nox's own export doubles a leading apostrophe, so its round trip is lossless.
 */
public class PasswordCsvGuardTest {
    private companion object {
        private const val CSV_HEADER = "name,url,username,password\n"
        private const val COLUMN_COUNT = 4
        private const val APOSTROPHE_FORMULA = "'=abc"
        private const val CARRIAGE_RETURN = "\rabc"
        private const val APOSTROPHE_CARRIAGE_RETURN = "'\rabc"
    }

    private val roundTripValues =
        listOf(
            APOSTROPHE_FORMULA,
            "'-x",
            "'@y",
            "'\tz",
            APOSTROPHE_CARRIAGE_RETURN,
            "=abc",
            "-abc",
            "+abc",
            "@abc",
            "\tabc",
            CARRIAGE_RETURN,
            "normal",
            "'normal",
            "'",
            "''",
            "a,b",
            "a\"b",
            "a\nb",
            "a\r\nb",
            "a\rb",
        )

    /** Exports [value] as one CSV field, parses that field, and removes the guard. */
    private fun roundTrip(value: String): String = unescapeCsvFormulaGuard(parseCsvLine(csvEscape(value)).first())

    /**
     * Verifies a literal password starting with an apostrophe and a formula
     * character is not mistaken for a guarded value and loses its apostrophe.
     */
    @Test
    public fun `round trip preserves literal apostrophe before formula characters`() {
        assertEquals(APOSTROPHE_FORMULA, roundTrip(APOSTROPHE_FORMULA))
        assertEquals("'-x", roundTrip("'-x"))
        assertEquals("'@y", roundTrip("'@y"))
        assertEquals("'\tz", roundTrip("'\tz"))
    }

    /**
     * Verifies every sample value survives field escaping, one-line CSV parsing
     * and guard removal unchanged. The real import path is covered separately.
     */
    @Test
    public fun `round trip preserves every guarded and plain value`() {
        roundTripValues.forEach { value ->
            assertEquals(value, roundTrip(value))
        }
    }

    /**
     * Verifies formula-like values still receive the guard apostrophe on export
     * while the import helper removes exactly that guard.
     */
    @Test
    public fun `formula values keep guard and unescape to the original value`() {
        val exported = parseCsvLine(csvEscape("=SUM(A1:A2)")).first()
        assertTrue(exported.startsWith("'="))
        assertEquals("=SUM(A1:A2)", unescapeCsvFormulaGuard(exported))
    }

    /**
     * Verifies the carriage-return values that the previous line-splitting
     * importer corrupted, including `'\rabc` and `\rabc`, survive the real path.
     */
    @Test
    public fun `real import preserves carriage returns`() {
        runTest {
            assertEquals(CARRIAGE_RETURN, importSingleValue(CARRIAGE_RETURN).password)
            assertEquals(APOSTROPHE_CARRIAGE_RETURN, importSingleValue(APOSTROPHE_CARRIAGE_RETURN).password)
        }
    }

    /**
     * Verifies every sample value, in every column, survives CSV produced with
     * [csvEscape] and processed by [PasswordCsvImporter.importPasswordsCsv].
     */
    @Test
    public fun `real import preserves every exported value`() {
        runTest {
            roundTripValues.forEach { value ->
                val saved = importSingleValue(value)
                assertEquals(value, saved.title)
                assertEquals(value, saved.url)
                assertEquals(value, saved.username)
                assertEquals(value, saved.password)
            }
        }
    }

    /**
     * Verifies the importer still skips a header, honours quoted commas and
     * escaped quotes, and saves each data row.
     */
    @Test
    public fun `import keeps header and quoted field behaviour`() {
        runTest {
            val csv =
                CSV_HEADER +
                    "\"App, one\",\"https://example.com/a,b\",\"user\"\"name\",\"p,a\"\"ss\"\n" +
                    "two,https://two.example,user2,p2\n"
            val operations = RecordingPasswordOperations()

            val imported = PasswordCsvImporter(operations).importPasswordsCsv(csv)

            assertEquals(2, imported)
            assertQuotedRows(operations)
        }
    }

    /** Verifies the quoted rows saved by the header import test. */
    private fun assertQuotedRows(operations: RecordingPasswordOperations) {
        assertEquals(
            ImportedPassword(
                title = "App, one",
                url = "https://example.com/a,b",
                username = "user\"name",
                password = "p,a\"ss",
            ),
            operations.saved.first(),
        )
        assertEquals(
            ImportedPassword(
                title = "two",
                url = "https://two.example",
                username = "user2",
                password = "p2",
            ),
            operations.saved.last(),
        )
    }

    /** Exports [value] in every column through `csvEscape` and imports it for real. */
    private suspend fun importSingleValue(value: String): ImportedPassword {
        val row = List(COLUMN_COUNT) { csvEscape(value) }.joinToString(",")
        val operations = RecordingPasswordOperations()
        val imported = PasswordCsvImporter(operations).importPasswordsCsv(CSV_HEADER + row + "\n")
        assertEquals(1, imported)
        return operations.saved.single()
    }

    /** Captures the inputs [PasswordCsvImporter] passes to the password store. */
    private class RecordingPasswordOperations : PasswordOperations {
        val saved = mutableListOf<ImportedPassword>()

        override val savedPasswords: Flow<List<SavedPasswordEntity>> = flowOf(emptyList())

        override suspend fun savePassword(
            id: Long,
            title: String,
            url: String,
            username: String,
            plainPassword: String,
        ): Result<Unit> {
            saved.add(
                ImportedPassword(
                    title = title,
                    url = url,
                    username = username,
                    password = plainPassword,
                ),
            )
            return Result.success(Unit)
        }

        override suspend fun deletePassword(id: Long) = Unit

        override suspend fun exportPasswordsCsv(): String = ""
    }

    /** One password row captured by the fake store. */
    private data class ImportedPassword(
        val title: String,
        val url: String,
        val username: String,
        val password: String,
    )
}
