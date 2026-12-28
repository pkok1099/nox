package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.data.repository.HistoryImportFailureReason
import com.onlasdan.nox.data.repository.HistoryImportSummary
import com.onlasdan.nox.data.repository.MAX_HISTORY_IMPORT_CHARS
import com.onlasdan.nox.data.repository.readBytesLimited
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

private const val SAMPLE_CSV = "title,url,domain,visitedAt\n"
private const val READ_FAILURE = "read failed"
private const val IMPORT_FAILURE = "import failed"
private const val TOO_LARGE_DETAIL = "too big"
private const val BYTE_LIMIT = 4
private val IMPORTED_SUMMARY = HistoryImportSummary.Success(historyAdded = 2, skippedDuplicates = 1)

/** Tests bounded history file reading, failure mapping and diagnostics without Android. */
public class HistoryImportHandlerSupportTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies UTF-8 text is read intact within the bounds. */
    @Test
    public fun `history text reads utf8 content within bounds`() {
        val content = "\uFEFFRiwayat é"
        val input = ByteArrayInputStream(content.toByteArray(Charsets.UTF_8))

        assertEquals(content, readHistoryImportText(input))
    }

    /** Verifies the byte reader rejects input above a small explicit cap. */
    @Test
    public fun `byte reader rejects input above the cap`() {
        val input = ByteArrayInputStream(ByteArray(BYTE_LIMIT + 1) { 'a'.code.toByte() })

        val error = runCatching { readBytesLimited(input = input, maxBytes = BYTE_LIMIT, what = "test") }

        assertTrue(error.exceptionOrNull() is BodyTooLargeException)
    }

    /** Verifies the history reader rejects input above the 4M character cap. */
    @Test
    public fun `history text rejects input above the character cap`() {
        val oversized = ByteArray(MAX_HISTORY_IMPORT_CHARS + 1) { 'a'.code.toByte() }

        val error = runCatching { readHistoryImportText(ByteArrayInputStream(oversized)) }

        assertTrue(error.exceptionOrNull() is BodyTooLargeException)
    }

    /** Verifies a valid document is imported once and returns the success summary. */
    @Test
    public fun `valid document is read and imported with summary`(): TestResult =
        runTest {
            var received: String? = null
            val result =
                readAndImportHistory(
                    openStream = { ByteArrayInputStream(SAMPLE_CSV.toByteArray(Charsets.UTF_8)) },
                    importHistory = { raw ->
                        received = raw
                        IMPORTED_SUMMARY
                    },
                )

            assertEquals(HistoryDocumentImportResult.Imported(summary = IMPORTED_SUMMARY), result)
            assertEquals(SAMPLE_CSV, received)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }

    /** Verifies a missing stream maps to read failed with one unreadable diagnostic. */
    @Test
    public fun `null stream maps to read failed and records diagnostic`(): TestResult =
        runTest {
            val result =
                readAndImportHistory(
                    openStream = { null },
                    importHistory = { throw AssertionError("null stream must not import") },
                )

            assertEquals(HistoryDocumentImportResult.ReadFailed, result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.FILE_IO, entry.area)
            assertEquals("history_import_unreadable", entry.code)
        }

    /** Verifies an IO read failure maps to read failed with one mapped diagnostic. */
    @Test
    public fun `read failure maps to read failed and records diagnostic`(): TestResult =
        runTest {
            val result =
                readAndImportHistory(
                    openStream = { throw IOException(READ_FAILURE) },
                    importHistory = { throw AssertionError("failed read must not import") },
                )

            assertEquals(HistoryDocumentImportResult.ReadFailed, result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.FILE_IO, entry.area)
            assertTrue(entry.detail.contains(READ_FAILURE))
        }

    /** Verifies an oversized stream maps to the too-large rejection with its diagnostic. */
    @Test
    public fun `oversized stream maps to too large rejection`(): TestResult =
        runTest {
            val failingStream =
                object : InputStream() {
                    override fun read(): Int = throw BodyTooLargeException(TOO_LARGE_DETAIL)

                    override fun read(
                        b: ByteArray,
                        off: Int,
                        len: Int,
                    ): Int = throw BodyTooLargeException(TOO_LARGE_DETAIL)
                }
            val result =
                readAndImportHistory(
                    openStream = { failingStream },
                    importHistory = { throw AssertionError("oversized file must not import") },
                )

            assertEquals(
                HistoryDocumentImportResult.Rejected(reason = HistoryImportFailureReason.TOO_LARGE),
                result,
            )
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.FILE_IO, entry.area)
            assertEquals("history_import_too_large", entry.code)
        }

    /** Verifies a repository rejection maps to a rejected result and one diagnostic. */
    @Test
    public fun `repository rejection maps to rejected result and records diagnostic`(): TestResult =
        runTest {
            val result =
                readAndImportHistory(
                    openStream = { ByteArrayInputStream(SAMPLE_CSV.toByteArray(Charsets.UTF_8)) },
                    importHistory = {
                        HistoryImportSummary.Failure(reason = HistoryImportFailureReason.UNSUPPORTED_FORMAT)
                    },
                )

            assertEquals(
                HistoryDocumentImportResult.Rejected(reason = HistoryImportFailureReason.UNSUPPORTED_FORMAT),
                result,
            )
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.FILE_IO, entry.area)
            assertEquals("history_import_unsupported", entry.code)
        }

    /** Verifies an unexpected import exception maps to failed and records one diagnostic. */
    @Test
    public fun `unexpected import failure maps to failed and records diagnostic`(): TestResult =
        runTest {
            val result =
                readAndImportHistory(
                    openStream = { ByteArrayInputStream(SAMPLE_CSV.toByteArray(Charsets.UTF_8)) },
                    importHistory = { throw IOException(IMPORT_FAILURE) },
                )

            assertEquals(HistoryDocumentImportResult.Failed, result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.FILE_IO, entry.area)
            assertTrue(entry.detail.contains(IMPORT_FAILURE))
        }
}
