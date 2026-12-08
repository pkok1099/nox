package com.onlasdan.nox.webview

import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderExtractorTest {
    /** Builds the five sample article blocks of different types. */
    private fun buildArticleBlocks(): org.json.JSONArray =
        org.json.JSONArray().apply {
            put(JSONObject().put("type", "HEADING").put("text", "Pendahuluan"))
            put(
                JSONObject()
                    .put("type", "PARAGRAPH")
                    .put("text", "WebView modern mendukung isolasi proses dan mode baca yang bersih."),
            )
            put(JSONObject().put("type", "QUOTE").put("text", "Privasi adalah fondasi utama."))
            put(JSONObject().put("type", "LIST_ITEM").put("text", "Pemblokir pelacak bawaan"))
            put(JSONObject().put("type", "CODE").put("text", "webView.evaluateJavascript(...)"))
        }

    /** Builds the JSON of a sample article with five blocks of different types. */
    private fun buildArticleJson(): String =
        JSONObject()
            .apply {
                put("title", "Arsitektur Browser Modern di Android")
                put("byline", "Tim Nox")
                put("siteName", "nox.dev")
                put("publishedTime", "2026-12-06")
                put("strippedCount", 12)
                put("extracted", true)
                put("blocks", buildArticleBlocks())
            }.toString()

    /** Asserts the metadata and block types of the parsed sample article. */
    private fun assertArticleResult(result: ReaderContent) {
        assertTrue(result.isArticleExtracted)
        assertEquals("Arsitektur Browser Modern di Android", result.title)
        assertEquals("Tim Nox", result.byline)
        assertEquals("nox.dev", result.siteName)
        assertEquals("2026-12-06", result.publishedTime)
        assertEquals(12, result.strippedClutterCount)
        assertEquals(5, result.blocks.size)
        assertEquals(ReaderBlockType.HEADING, result.blocks[0].type)
        assertEquals(ReaderBlockType.PARAGRAPH, result.blocks[1].type)
        assertEquals(ReaderBlockType.QUOTE, result.blocks[2].type)
        assertEquals(ReaderBlockType.LIST_ITEM, result.blocks[3].type)
        assertEquals(ReaderBlockType.CODE, result.blocks[4].type)
        assertTrue(result.wordCount > 10)
        assertTrue(result.estimatedReadMinutes >= 1)
    }

    @Test
    fun `parseResult extracts structured article blocks and metadata`() {
        // WebView.evaluateJavascript wraps string results in JSON string quotes
        val evalWrapped = JSONObject.quote(buildArticleJson())

        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = evalWrapped,
                fallbackTitle = "Fallback Title",
                fallbackUrl = "https://www.nox.dev/article/1",
            )

        assertArticleResult(result)
    }

    @Test
    fun `parseResult returns fallback when eval result is null or empty`() {
        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = "null",
                fallbackTitle = "Halaman Kosong",
                fallbackUrl = "https://contoh.id/page",
            )

        assertFalse(result.isArticleExtracted)
        assertEquals("Halaman Kosong", result.title)
        assertEquals("contoh.id", result.siteName)
        assertEquals(1, result.paragraphs.size)
    }

    @Test
    fun `parseResult handles malformed JSON gracefully`() {
        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = "\"{broken_json\"",
                fallbackTitle = "",
                fallbackUrl = "https://portal.example.org/news",
            )

        assertFalse(result.isArticleExtracted)
        assertEquals("Reader mode", result.title)
        assertEquals("portal.example.org", result.siteName)
    }

    @Test
    fun `extractionScript contains core clutter filtering logic`() {
        assertTrue(ReaderExtractor.extractionScript.contains("clutterRe"))
        assertTrue(ReaderExtractor.extractionScript.contains("JSON.stringify"))
    }
}
