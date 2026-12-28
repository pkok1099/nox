package com.onlasdan.nox.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MIXED_CASE_HEADER = " Name , URL , UserName , PASSWORD "
private const val THREE_ROWS = 3

/** Tests password CSV header detection, empty input and record line endings. */
public class PasswordCsvImporterHeaderTest {
    /** Verifies empty and whitespace-only CSV text imports nothing. */
    @Test
    public fun `empty and blank input imports no rows`() {
        runTest {
            val store = RecordingPasswordStore()
            listOf("", "   ", "\n\n", "\r\n \r\n").forEach { raw ->
                val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)
                assertEquals(0, imported)
            }
            assertTrue(store.saved.isEmpty())
        }
    }

    /** Verifies the four-column header row is skipped and the data row is saved. */
    @Test
    public fun `four column header row is skipped`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw = "$PASSWORD_TEST_HEADER\nBank,https://bank.example,alice,secret\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals(
                SavedPasswordInput(
                    title = "Bank",
                    url = "https://bank.example",
                    username = "alice",
                    password = "secret",
                ),
                store.saved.single(),
            )
        }
    }

    /** Verifies header matching ignores letter case and surrounding field whitespace. */
    @Test
    public fun `header matching ignores case and whitespace`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw = "$MIXED_CASE_HEADER\r\nBank,https://bank.example,alice,secret\r\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals("Bank", store.saved.single().title)
        }
    }

    /** Verifies a byte-order mark before the header does not stop header detection. */
    @Test
    public fun `bom prefixed header is still skipped`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                PASSWORD_TEST_BOM + PASSWORD_TEST_HEADER +
                    "\r\nBank,https://bank.example,alice,secret\r\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(1, imported)
            assertEquals("Bank", store.saved.single().title)
        }
    }

    /** Verifies a header-only CSV imports zero rows and saves nothing. */
    @Test
    public fun `header only input imports zero rows`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw = "$PASSWORD_TEST_HEADER\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(0, imported)
            assertTrue(store.saved.isEmpty())
        }
    }

    /** Verifies LF, CRLF and CR record endings are all accepted. */
    @Test
    public fun `lf crlf and cr line endings import every row`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\r\n" +
                    "Lf,https://lf.example,lfuser,lfpass\n" +
                    "CrLf,https://crlf.example,crlfuser,crlfpass\r\n" +
                    "Cr,https://cr.example,cruser,crpass\r"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(THREE_ROWS, imported)
            assertEquals(listOf("Lf", "CrLf", "Cr"), store.saved.map { it.title })
        }
    }

    /** Verifies blank physical lines between records are skipped. */
    @Test
    public fun `blank lines between records are ignored`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "$PASSWORD_TEST_HEADER\n\n" +
                    "First,https://first.example,firstuser,firstpass\n" +
                    "   \n\r\n" +
                    "Second,https://second.example,seconduser,secondpass\n"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(2, imported)
            assertEquals(listOf("First", "Second"), store.saved.map { it.title })
        }
    }

    /** Verifies headerless four-column input imports every row. */
    @Test
    public fun `headerless four column input is imported`() {
        runTest {
            val store = RecordingPasswordStore()
            val raw =
                "First,https://first.example,firstuser,firstpass\n" +
                    "Second,https://second.example,seconduser,secondpass"

            val imported = PasswordCsvImporter(store).importPasswordsCsv(raw)

            assertEquals(2, imported)
            assertEquals(listOf("First", "Second"), store.saved.map { it.title })
        }
    }
}
