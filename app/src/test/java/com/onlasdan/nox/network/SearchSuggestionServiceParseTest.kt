package com.onlasdan.nox.network

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val LIMIT_ONE = 1
private const val LIMIT_TWO = 2
private const val ALPHA = "alpha"

/** Tests pure OpenSearch response parsing in [SearchSuggestionService]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class SearchSuggestionServiceParseTest {
    /** Verifies the standard OpenSearch array returns suggestions in order. */
    @Test
    public fun `standard open search array returns suggestions in order`() {
        val body = "[\"kotlin\", [\"kotlin tutorial\", \"kotlin coroutines\"]]"

        val result = SearchSuggestionService.parseOpenSearchResponse(rawBody = body)

        assertEquals(listOf("kotlin tutorial", "kotlin coroutines"), result)
    }

    /** Verifies surrounding whitespace is ignored and extra root elements are not read. */
    @Test
    public fun `standard array ignores whitespace and extra root elements`() {
        val padded = "  \n[\"kotlin\", [\"alpha\"], \"ignored\"]\n  "

        val result = SearchSuggestionService.parseOpenSearchResponse(rawBody = padded)

        assertEquals(listOf(ALPHA), result)
    }

    /** Verifies object entries prefer phrase, fall back to q, and accept plain strings. */
    @Test
    public fun `object list fallback reads phrase q and plain strings`() {
        val body =
            "[{\"phrase\":\"alpha\"},{\"phrase\":\"   \",\"q\":\"beta\"}," +
                "{\"q\":\"gamma\"},\"delta\",{\"phrase\":\"preferred\",\"q\":\"ignored\"}]"

        val result = SearchSuggestionService.parseOpenSearchResponse(rawBody = body)

        assertEquals(listOf(ALPHA, "beta", "gamma", "delta", "preferred"), result)
    }

    /** Verifies non-string scalar entries in the fallback list are skipped. */
    @Test
    public fun `fallback list skips numbers booleans and nulls`() {
        val body = "[42, true, null, {\"phrase\": \"kept\"}]"

        val result = SearchSuggestionService.parseOpenSearchResponse(rawBody = body)

        assertEquals(listOf("kept"), result)
    }

    /** Verifies duplicates are removed after trimming while first occurrence order is kept. */
    @Test
    public fun `suggestions are trimmed and deduplicated preserving order`() {
        val body = "[\"q\", [\"  alpha  \", \"alpha\", \"beta\", \" beta \", \"alpha \"]]"

        val result = SearchSuggestionService.parseOpenSearchResponse(rawBody = body)

        assertEquals(listOf(ALPHA, "beta"), result)
    }

    /** Verifies the limit truncates results while duplicates do not consume a slot. */
    @Test
    public fun `limit truncates results and duplicates do not consume slots`() {
        val body = "[\"q\", [\"alpha\", \"alpha\", \"beta\", \"gamma\"]]"

        val limited = SearchSuggestionService.parseOpenSearchResponse(rawBody = body, limit = LIMIT_TWO)
        val single = SearchSuggestionService.parseOpenSearchResponse(rawBody = body, limit = LIMIT_ONE)

        assertEquals(listOf(ALPHA, "beta"), limited)
        assertEquals(listOf(ALPHA), single)
    }

    /** Verifies blank suggestion values are skipped in standard and fallback shapes. */
    @Test
    public fun `blank suggestion values are skipped`() {
        val standard = "[\"q\", [\"\", \"   \", \"real\"]]"
        val fallback = "[{\"phrase\": \"\"}, {\"phrase\": \"  \", \"q\": \" \"}, \"kept\"]"

        assertEquals(listOf("real"), SearchSuggestionService.parseOpenSearchResponse(rawBody = standard))
        assertEquals(listOf("kept"), SearchSuggestionService.parseOpenSearchResponse(rawBody = fallback))
    }

    /** Verifies blank, non-array and object payloads return an empty list. */
    @Test
    public fun `blank and non array payloads return empty list`() {
        val payloads = listOf("", "   ", "not a json array", "{\"query\": [\"a\"]}", "null")

        payloads.forEach { raw ->
            assertTrue(SearchSuggestionService.parseOpenSearchResponse(rawBody = raw).isEmpty())
        }
    }

    /** Verifies arrays without a standard suggestions element fall back to flat values. */
    @Test
    public fun `arrays without standard suggestions shape fall back to flat values`() {
        assertEquals(
            listOf("only"),
            SearchSuggestionService.parseOpenSearchResponse(rawBody = "[\"only\"]"),
        )
        assertEquals(
            listOf("first", "second"),
            SearchSuggestionService.parseOpenSearchResponse(rawBody = "[\"first\", \"second\"]"),
        )
        assertTrue(SearchSuggestionService.parseOpenSearchResponse(rawBody = "[]").isEmpty())
        assertTrue(SearchSuggestionService.parseOpenSearchResponse(rawBody = "[\"q\", []]").isEmpty())
    }

    /** Verifies malformed JSON arrays raise JSONException for the network wrapper to catch. */
    @Test
    public fun `malformed json array raises JSONException`() {
        assertThrows(JSONException::class.java) {
            SearchSuggestionService.parseOpenSearchResponse(rawBody = "[not json")
        }
    }
}
