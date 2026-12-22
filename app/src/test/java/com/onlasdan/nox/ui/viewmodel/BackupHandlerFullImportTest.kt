package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private const val RAW_BACKUP = """{"version":1}"""
private val IMPORT_COUNTS = BackupImportCounts(bookmarks = 1)
private const val READ_FAILURE = "read failed"
private const val IMPORT_FAILURE = "import failed"
private const val UNREADABLE_CODE = "backup_unreadable"
private const val UNREADABLE_DETAIL = "Backup file was empty or unreadable"

/**
 * Tests the full-backup text helper: a read failure records one mapped
 * diagnostic, null or blank text records one unreadable diagnostic, and a
 * successful import leaves no failure entry.
 */
public class BackupHandlerFullImportTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies a read failure records one mapped entry and never a second unreadable entry. */
    @Test
    public fun `read failure records one mapped diagnostic`(): Unit =
        runTest {
            var importCalls = 0
            val result =
                importFullBackupText(
                    readRaw = { throw IOException(READ_FAILURE) },
                    importJson = {
                        importCalls++
                        IMPORT_COUNTS
                    },
                )
            assertEquals(FullBackupImportResult.Unreadable, result)
            assertEquals(0, importCalls)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals("file_read_failed", entry.code)
            assertNotEquals(UNREADABLE_CODE, entry.code)
            assertTrue(entry.detail.contains(READ_FAILURE))
        }

    /** Verifies a null read result records exactly one unreadable diagnostic. */
    @Test
    public fun `null read result records one unreadable diagnostic`(): Unit =
        runTest {
            var importCalls = 0
            val result =
                importFullBackupText(
                    readRaw = { null },
                    importJson = {
                        importCalls++
                        IMPORT_COUNTS
                    },
                )
            assertEquals(FullBackupImportResult.Unreadable, result)
            assertEquals(0, importCalls)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals(UNREADABLE_CODE, entry.code)
            assertEquals(UNREADABLE_DETAIL, entry.detail)
        }

    /** Verifies blank read text records exactly one unreadable diagnostic. */
    @Test
    public fun `blank read result records one unreadable diagnostic`(): Unit =
        runTest {
            var importCalls = 0
            val result =
                importFullBackupText(
                    readRaw = { " \n\t" },
                    importJson = {
                        importCalls++
                        IMPORT_COUNTS
                    },
                )
            assertEquals(FullBackupImportResult.Unreadable, result)
            assertEquals(0, importCalls)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals(UNREADABLE_CODE, entry.code)
            assertEquals(UNREADABLE_DETAIL, entry.detail)
        }

    /** Verifies a failing parse or import records exactly one mapped diagnostic. */
    @Test
    public fun `import failure records one mapped diagnostic`(): Unit =
        runTest {
            val result =
                importFullBackupText(
                    readRaw = { RAW_BACKUP },
                    importJson = { throw IllegalArgumentException(IMPORT_FAILURE) },
                )
            assertEquals(FullBackupImportResult.Invalid, result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BACKUP, entry.area)
            assertEquals("unknown", entry.code)
            assertTrue(entry.detail.contains(IMPORT_FAILURE))
        }

    /** Verifies valid backup text imports once with no diagnostic entries. */
    @Test
    public fun `valid backup imports once without diagnostics`(): Unit =
        runTest {
            var importCalls = 0
            var received: String? = null
            val result =
                importFullBackupText(
                    readRaw = { RAW_BACKUP },
                    importJson = { raw ->
                        importCalls++
                        received = raw
                        IMPORT_COUNTS
                    },
                )
            assertEquals(FullBackupImportResult.Imported(IMPORT_COUNTS), result)
            assertEquals(1, importCalls)
            assertEquals(RAW_BACKUP, received)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }
}
