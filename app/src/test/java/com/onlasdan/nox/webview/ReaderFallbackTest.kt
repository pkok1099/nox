package com.onlasdan.nox.webview

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxReaderErrorMapper
import com.onlasdan.nox.ui.error.ReaderFallbackReason
import com.onlasdan.nox.ui.state.ReaderBlockType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEST_SDK = 34
private const val FALLBACK_TITLE = "Judul Cadangan"
private const val FALLBACK_URL = "https://example.org/article"
private const val NO_CONTENT_MESSAGE = "custom-no-content"
private const val NO_MAIN_MESSAGE = "custom-no-main-content"
private const val EXTRACT_FAILED_MESSAGE = "custom-extract-failed"
private const val NO_ACTIVE_MESSAGE = "custom-no-active-page"

private val FALLBACK_MESSAGES =
    ReaderFallbackMessages(
        noContent = NO_CONTENT_MESSAGE,
        noMainContent = NO_MAIN_MESSAGE,
        extractFailed = EXTRACT_FAILED_MESSAGE,
        noActivePage = NO_ACTIVE_MESSAGE,
    )

/** Builds the wrapped JSON of an article with no content blocks. */
private fun emptyArticleEvalResult(): String {
    val article =
        JSONObject()
            .put("title", FALLBACK_TITLE)
            .put("extracted", false)
            .put("blocks", JSONArray())
            .toString()
    return JSONObject.quote(article)
}

/**
 * Verifies reader fallbacks use the supplied localized messages and retain the
 * original technical detail in [NoxErrorDiagnostics].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class ReaderFallbackTest {
    /** Clears diagnostics before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies a null extraction result uses the supplied no-content message and records it. */
    @Test
    public fun `null result uses supplied no-content message`() {
        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = "null",
                fallbackTitle = FALLBACK_TITLE,
                fallbackUrl = FALLBACK_URL,
                fallbackMessages = FALLBACK_MESSAGES,
            )
        assertEquals(listOf(NO_CONTENT_MESSAGE), result.paragraphs)
        assertEquals(listOf(NO_CONTENT_MESSAGE), result.blocks.map { block -> block.text })
        assertEquals(ReaderBlockType.PARAGRAPH, result.blocks.single().type)
        assertFalse(result.isArticleExtracted)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.READER, entry.area)
        assertEquals("reader_no_content", entry.code)
    }

    /** Verifies malformed JSON uses the supplied extraction message and records the JSON detail. */
    @Test
    public fun `malformed json records extraction failure detail`() {
        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = "\"{broken_json\"",
                fallbackTitle = FALLBACK_TITLE,
                fallbackUrl = FALLBACK_URL,
                fallbackMessages = FALLBACK_MESSAGES,
            )
        assertEquals(listOf(EXTRACT_FAILED_MESSAGE), result.paragraphs)
        assertFalse(result.isArticleExtracted)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.READER, entry.area)
        assertEquals("reader_extract_failed", entry.code)
        assertTrue(entry.detail.contains("JSONException"))
    }

    /** Verifies an article without blocks uses the supplied main-content message and records it. */
    @Test
    public fun `empty article uses supplied main-content message`() {
        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = emptyArticleEvalResult(),
                fallbackTitle = FALLBACK_TITLE,
                fallbackUrl = FALLBACK_URL,
                fallbackMessages = FALLBACK_MESSAGES,
            )
        assertEquals(listOf(NO_MAIN_MESSAGE), result.paragraphs)
        assertEquals(NO_MAIN_MESSAGE, result.blocks.single().text)
        assertFalse(result.isArticleExtracted)
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals("reader_no_main_content", entry.code)
    }

    /** Verifies every fallback reason maps to its stable code and message resource. */
    @Test
    public fun `fallback reasons map to stable codes and resources`() {
        val noContent = NoxReaderErrorMapper.mapFallback(reason = ReaderFallbackReason.NO_CONTENT)
        assertEquals("reader_no_content", noContent.code)
        assertEquals(R.string.error_reader_no_content, noContent.messageRes)
        val extractFailed = NoxReaderErrorMapper.mapFallback(reason = ReaderFallbackReason.EXTRACT_FAILED)
        assertEquals("reader_extract_failed", extractFailed.code)
        assertEquals(R.string.error_reader_extract_failed, extractFailed.messageRes)
        val noMainContent = NoxReaderErrorMapper.mapFallback(reason = ReaderFallbackReason.NO_MAIN_CONTENT)
        assertEquals("reader_no_main_content", noMainContent.code)
        assertEquals(R.string.error_reader_no_main_content, noMainContent.messageRes)
        val noActivePage = NoxReaderErrorMapper.mapFallback(reason = ReaderFallbackReason.NO_ACTIVE_PAGE)
        assertEquals("reader_no_active_page", noActivePage.code)
        assertEquals(R.string.error_reader_no_active_page, noActivePage.messageRes)
    }
}
