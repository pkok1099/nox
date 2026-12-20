package com.onlasdan.nox.webview

import com.onlasdan.nox.ui.state.ReaderBlockType
import com.onlasdan.nox.ui.state.ReaderContent
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests [ReaderExtractor]: parsing the JSON produced by the extraction
 * script into structured article blocks and metadata, the fallback path
 * when extraction yields nothing usable, and the script contents itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class ReaderExtractorTest {
    private companion object {
        private const val EXPECTED_STRIPPED_CLUTTER_COUNT = 12
        private const val EXPECTED_BLOCK_COUNT = 5
        private const val QUOTE_BLOCK_INDEX = 3
        private const val CODE_BLOCK_INDEX = 4
        private const val MINIMUM_WORD_COUNT = 10
    }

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
                put("strippedCount", EXPECTED_STRIPPED_CLUTTER_COUNT)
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
        assertEquals(EXPECTED_STRIPPED_CLUTTER_COUNT, result.strippedClutterCount)
        assertEquals(EXPECTED_BLOCK_COUNT, result.blocks.size)
        assertEquals(ReaderBlockType.HEADING, result.blocks[0].type)
        assertEquals(ReaderBlockType.PARAGRAPH, result.blocks[1].type)
        assertEquals(ReaderBlockType.QUOTE, result.blocks[2].type)
        assertEquals(ReaderBlockType.LIST_ITEM, result.blocks[QUOTE_BLOCK_INDEX].type)
        assertEquals(ReaderBlockType.CODE, result.blocks[CODE_BLOCK_INDEX].type)
        assertTrue(result.wordCount > MINIMUM_WORD_COUNT)
        assertTrue(result.estimatedReadMinutes >= 1)
    }

    /**
     * Verifies a wrapped eval result parses into the five sample blocks
     * with their metadata, word count and read-time estimate.
     */
    @Test
    public fun `parseResult extracts structured article blocks and metadata`() {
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

    /**
     * Verifies a null eval result falls back to a non-extracted article
     * using the supplied title and the page host as the site name.
     */
    @Test
    public fun `parseResult returns fallback when eval result is null or empty`() {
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

    /**
     * Verifies malformed JSON does not crash parsing: the fallback title
     * and page host are used instead.
     */
    @Test
    public fun `parseResult handles malformed JSON gracefully`() {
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

    /**
     * Verifies an unknown raw block type does not crash and falls back to a
     * plain paragraph block.
     */
    @Test
    public fun `unknown block type falls back to paragraph`() {
        val json =
            JSONObject()
                .apply {
                    put("title", "Judul Artikel")
                    put("extracted", true)
                    put(
                        "blocks",
                        JSONArray().put(JSONObject().put("type", "UNKNOWN_TYPE").put("text", "Teks blok")),
                    )
                }.toString()

        val result =
            ReaderExtractor.parseResult(
                rawEvalResult = JSONObject.quote(json),
                fallbackTitle = "Fallback",
                fallbackUrl = "https://contoh.id/artikel",
            )

        assertTrue(result.isArticleExtracted)
        assertEquals(ReaderBlockType.PARAGRAPH, result.blocks.single().type)
        assertEquals("Teks blok", result.blocks.single().text)
    }

    /**
     * Verifies the extraction script still contains the clutter-filter
     * regex and serialises its result as JSON.
     */
    @Test
    public fun `extractionScript contains core clutter filtering logic`() {
        assertTrue(ReaderExtractor.extractionScript.contains("clutterRe"))
        assertTrue(ReaderExtractor.extractionScript.contains("JSON.stringify"))
    }
}
