package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.BookmarkImportResult
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private const val BLANK_JSON = " \n\t"
private const val SAMPLE_JSON = """{"bookmarks":[]}"""
private const val IMPORTED_BOOKMARKS = 3
private const val RAW_IMPORT_FAILURE = "import failed"

/** Tests the blank-input guard and diagnostics of the bookmark JSON import path. */
public class BookmarksJsonHandlerImportTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies a blank JSON document is rejected with one unreadable diagnostic. */
    @Test
    public fun `blank bookmark json records one unreadable diagnostic`(): Unit =
        runTest {
            val result =
                importBookmarkJsonTextWith(raw = BLANK_JSON) {
                    throw AssertionError("blank JSON must not be imported")
                }
            assertNull(result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BOOKMARK, entry.area)
            assertEquals("bookmark_import_unreadable", entry.code)
            assertTrue(entry.detail.contains("empty"))
        }

    /** Verifies a null read result leaves the reader's own diagnostic as the only entry. */
    @Test
    public fun `null bookmark json leaves the reader diagnostic as the only entry`(): Unit =
        runTest {
            val result =
                importBookmarkJsonTextWith(raw = null) {
                    throw AssertionError("null JSON must not be imported")
                }
            assertNull(result)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }

    /** Verifies a valid import is returned without recording diagnostics. */
    @Test
    public fun `valid bookmark json is imported without diagnostics`(): Unit =
        runTest {
            val result =
                importBookmarkJsonTextWith(raw = SAMPLE_JSON) { raw ->
                    assertEquals(SAMPLE_JSON, raw)
                    BookmarkImportResult(added = IMPORTED_BOOKMARKS)
                }
            assertEquals(IMPORTED_BOOKMARKS, result?.added)
            assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
        }

    /** Verifies an invalid-format result records its own diagnostic. */
    @Test
    public fun `invalid bookmark json records an invalid format diagnostic`(): Unit =
        runTest {
            val result =
                importBookmarkJsonTextWith(raw = SAMPLE_JSON) {
                    BookmarkImportResult(invalidFormat = true)
                }
            assertEquals(true, result?.invalidFormat)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BOOKMARK, entry.area)
            assertEquals("bookmark_import_invalid_format", entry.code)
        }

    /** Verifies a failing import is mapped into one bookmark diagnostic. */
    @Test
    public fun `failed bookmark import records one mapped diagnostic`(): Unit =
        runTest {
            val result =
                importBookmarkJsonTextWith(raw = SAMPLE_JSON) {
                    throw IOException(RAW_IMPORT_FAILURE)
                }
            assertNull(result)
            val entry = NoxErrorDiagnostics.snapshot().single()
            assertEquals(NoxErrorArea.BOOKMARK, entry.area)
            assertEquals("file_read_failed", entry.code)
            assertTrue(entry.detail.contains(RAW_IMPORT_FAILURE))
        }
}
