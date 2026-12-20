package com.onlasdan.nox.ui.viewmodel

import android.content.ActivityNotFoundException
import android.content.Intent
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.ReaderFallbackReason
import com.onlasdan.nox.ui.state.ReaderBlock
import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.webview.recordReaderFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

private const val TEST_SDK = 34

/** Tests the pure share-intent and HTML-export action helpers of the reader handler. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class ReaderHandlerShareTest {
    private companion object {
        private const val SHARE_FAILED_CODE = "reader_share_failed"
        private const val SHARE_FAILURE_MESSAGE = "no share target"
        private const val DENIED_MESSAGE = "denied"
    }

    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Builds a normal extracted article with markup that must be escaped. */
    private fun shareableContent(): ReaderContent =
        ReaderContent(
            title = "Judul Artikel",
            byline = "Tim Nox",
            paragraphs = emptyList(),
            blocks =
                listOf(
                    ReaderBlock(type = ReaderBlockType.PARAGRAPH, text = "<b>Isi</b> & teks"),
                    ReaderBlock(type = ReaderBlockType.CODE, text = "val x = 1"),
                ),
            siteName = "nox.dev",
            isArticleExtracted = true,
        )

    /** Builds fallback content that must never be shared or exported. */
    private fun fallbackContent(): ReaderContent =
        ReaderContent(
            title = "Judul Halaman",
            byline = "contoh.id",
            paragraphs = listOf("Konten artikel tidak ditemukan."),
            siteName = "contoh.id",
            isArticleExtracted = false,
        )

    /** Verifies the share intent carries the Markdown article as text/plain. */
    @Test
    public fun `share intent carries markdown article and subject`() {
        val intent = buildReaderShareIntent(content = shareableContent()) ?: error("expected share intent")

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals("Judul Artikel", intent.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(text.contains("# Judul Artikel"))
        assertTrue(text.contains("Tim Nox"))
        assertTrue(text.contains("<b>Isi</b> & teks"))
    }

    /** Verifies fallback and empty content produce no share intent. */
    @Test
    public fun `fallback and empty content produce no share intent`() {
        val empty =
            ReaderContent(
                title = "",
                byline = "",
                paragraphs = emptyList(),
                blocks = emptyList(),
                isArticleExtracted = true,
            )

        assertNull(buildReaderShareIntent(content = fallbackContent()))
        assertNull(buildReaderShareIntent(content = empty))
        assertNull(buildReaderShareIntent(content = null))
    }

    /** Verifies a successful export writes escaped UTF-8 HTML. */
    @Test
    public fun `export writes escaped utf8 html`() {
        val output = ByteArrayOutputStream()

        val result = writeReaderExportHtml(content = shareableContent(), openOutputStream = { output })

        assertEquals(ReaderExportResult.SUCCESS, result)
        val html = output.toString(Charsets.UTF_8.name())
        assertTrue(html.startsWith("<!doctype html>"))
        assertTrue(html.contains("&lt;b&gt;Isi&lt;/b&gt; &amp; teks"))
        assertTrue(html.contains("<pre><code>val x = 1</code></pre>"))
        assertFalse(html.contains("<script", ignoreCase = true))
    }

    /** Verifies fallback content is reported empty without opening a stream. */
    @Test
    public fun `fallback export is empty and does not open stream`() {
        var opened = false

        val result =
            writeReaderExportHtml(
                content = fallbackContent(),
                openOutputStream = {
                    opened = true
                    null
                },
            )

        assertEquals(ReaderExportResult.EMPTY, result)
        assertFalse(opened)
        assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
    }

    /** Verifies a null output stream is a failure with one file-open diagnostic. */
    @Test
    public fun `null export stream records file open failure`() {
        val result = writeReaderExportHtml(content = shareableContent(), openOutputStream = { null })

        assertEquals(ReaderExportResult.FAILURE, result)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.FILE_IO, entry.area)
        assertEquals("file_open_failed", entry.code)
    }

    /** Verifies a denied export stream is a failure with the original detail. */
    @Test
    public fun `denied export stream records security detail`() {
        val result =
            writeReaderExportHtml(
                content = shareableContent(),
                openOutputStream = { throw SecurityException(DENIED_MESSAGE) },
            )

        assertEquals(ReaderExportResult.FAILURE, result)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.FILE_IO, entry.area)
        assertTrue(entry.detail.contains("SecurityException"))
        assertTrue(entry.detail.contains(DENIED_MESSAGE))
    }

    /** Verifies share action failures are recorded under UI_ACTION with detail. */
    @Test
    public fun `share failure records ui action diagnostic`() {
        recordReaderActionFailure(
            code = SHARE_FAILED_CODE,
            failure = ActivityNotFoundException(SHARE_FAILURE_MESSAGE),
        )

        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.UI_ACTION, entry.area)
        assertEquals(SHARE_FAILED_CODE, entry.code)
        assertTrue(entry.detail.contains("ActivityNotFoundException"))
        assertTrue(entry.detail.contains(SHARE_FAILURE_MESSAGE))
    }

    /** Verifies a retry without a WebView records the reader no-active-page diagnostic. */
    @Test
    public fun `retry without webview records reader diagnostic`() {
        recordReaderFailure(reason = ReaderFallbackReason.NO_ACTIVE_PAGE, detail = "retry_no_active_page")

        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.READER, entry.area)
        assertEquals("reader_no_active_page", entry.code)
        assertEquals("retry_no_active_page", entry.detail)
    }
}
