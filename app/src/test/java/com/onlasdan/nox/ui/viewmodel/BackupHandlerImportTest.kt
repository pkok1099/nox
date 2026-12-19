package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private const val CSV_SOURCE = "content://nox/passwords.csv"
private const val BLANK_CSV = " \n\t"
private const val SAMPLE_CSV = "name,url\ncontoh,https://example.com\n"
private const val IMPORTED_COUNT = 2
private const val RAW_IMPORT_FAILURE = "import failed"

/** Tests the blank-input guard and diagnostics of the password CSV import path. */
public class BackupHandlerImportTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies a blank CSV is rejected with one diagnostic naming its source. */
    @Test
    public fun `blank password csv records one unreadable diagnostic`(): Unit =
        runTest {
            val result =
                importPasswordCsvText(raw = BLANK_CSV, source = CSV_SOURCE) {
                    throw AssertionError("blank CSV must not be imported")
                }
            assertNull(result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals("password_csv_unreadable", entry.code)
            assertTrue(entry.detail.contains(CSV_SOURCE))
            assertTrue(entry.detail.contains("empty"))
        }

    /** Verifies a null read result leaves the reader's own diagnostic as the only entry. */
    @Test
    public fun `null password csv leaves the reader diagnostic as the only entry`(): Unit =
        runTest {
            val result =
                importPasswordCsvText(raw = null, source = CSV_SOURCE) {
                    throw AssertionError("null CSV must not be imported")
                }
            assertNull(result)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }

    /** Verifies a non-blank CSV is imported without recording diagnostics. */
    @Test
    public fun `non blank password csv is imported without diagnostics`(): Unit =
        runTest {
            val result =
                importPasswordCsvText(raw = SAMPLE_CSV, source = CSV_SOURCE) { raw ->
                    assertEquals(SAMPLE_CSV, raw)
                    IMPORTED_COUNT
                }
            assertEquals(IMPORTED_COUNT, result)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }

    /** Verifies a failing import is mapped into one backup diagnostic. */
    @Test
    public fun `failed password csv import records one mapped diagnostic`(): Unit =
        runTest {
            val result =
                importPasswordCsvText(raw = SAMPLE_CSV, source = CSV_SOURCE) {
                    throw IOException(RAW_IMPORT_FAILURE)
                }
            assertNull(result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals("file_read_failed", entry.code)
            assertTrue(entry.detail.contains(RAW_IMPORT_FAILURE))
        }
}
