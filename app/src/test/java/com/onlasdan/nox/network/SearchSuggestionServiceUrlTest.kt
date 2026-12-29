package com.onlasdan.nox.network

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PLACEHOLDER_TEMPLATE = "https://example.com/?q=%s"
private const val ENGINE_GOOGLE = "Google"
private const val ENGINE_DUCK_DUCK_GO = "DuckDuckGo"

private fun engine(name: String): SearchEngine =
    SearchEngine(name = name, shortcut = "s", searchUrlTemplate = PLACEHOLDER_TEMPLATE)

/** Tests suggestion URL construction and blank-query handling in [SearchSuggestionService]. */
public class SearchSuggestionServiceUrlTest {
    /** Verifies each known engine name maps to its own suggestion endpoint. */
    @Test
    public fun `known engines map to their suggestion endpoints`() {
        val expectedByEngine =
            mapOf(
                ENGINE_GOOGLE to "https://suggestqueries.google.com/complete/search?client=firefox&q=test",
                ENGINE_DUCK_DUCK_GO to "https://ac.duckduckgo.com/ac/?q=test&type=list",
                "Bing" to "https://api.bing.com/osjson.aspx?query=test",
                "Yahoo" to "https://search.yahoo.com/sugg/ff?output=fxjson&command=test",
                "Yandex" to "https://suggest.yandex.com/suggest-ff.cgi?part=test",
                "Baidu" to "https://suggestion.baidu.com/su?wd=test&action=opensearch",
            )

        expectedByEngine.forEach { (name, expected) ->
            assertEquals(expected, SearchSuggestionService.buildSuggestUrl(engine = engine(name), query = "test"))
        }
    }

    /** Verifies unknown and custom engine names use the DuckDuckGo endpoint. */
    @Test
    public fun `unknown engines use the duckduckgo fallback endpoint`() {
        val fallback = "https://ac.duckduckgo.com/ac/?q=fallback&type=list"
        val startPage =
            SearchSuggestionService.buildSuggestUrl(
                engine = engine("StartPage"),
                query = "fallback",
            )
        val custom =
            SearchSuggestionService.buildSuggestUrl(
                engine = engine("Kagi"),
                query = "fallback",
            )

        assertEquals(fallback, startPage)
        assertEquals(fallback, custom)
    }

    /** Verifies engine name lookup is case insensitive. */
    @Test
    public fun `engine name lookup ignores case`() {
        val google = "https://suggestqueries.google.com/complete/search?client=firefox&q=CASE"
        val bing = "https://api.bing.com/osjson.aspx?query=CASE"

        assertEquals(google, SearchSuggestionService.buildSuggestUrl(engine = engine("GOOGLE"), query = "CASE"))
        assertEquals(bing, SearchSuggestionService.buildSuggestUrl(engine = engine("bInG"), query = "CASE"))
    }

    /** Verifies query characters are form-encoded as implemented by URLEncoder. */
    @Test
    public fun `query is encoded as form data`() {
        val expected = "https://ac.duckduckgo.com/ac/?q=a+b%26c%3Dd%2Be%2Ff&type=list"

        val result =
            SearchSuggestionService.buildSuggestUrl(
                engine = engine(ENGINE_DUCK_DUCK_GO),
                query = "a b&c=d+e/f",
            )

        assertEquals(expected, result)
    }

    /** Verifies non-ASCII queries are percent-encoded as UTF-8. */
    @Test
    public fun `non ascii query is encoded as utf8`() {
        val expected = "https://suggestqueries.google.com/complete/search?client=firefox&q=caf%C3%A9+%E6%97%A5%E6%9C%AC"
        val emojiExpected =
            "https://suggestqueries.google.com/complete/search?client=firefox&q=%F0%9F%98%80"

        val unicode = SearchSuggestionService.buildSuggestUrl(engine = engine(ENGINE_GOOGLE), query = "café 日本")
        val emoji = SearchSuggestionService.buildSuggestUrl(engine = engine(ENGINE_GOOGLE), query = "\uD83D\uDE00")

        assertEquals(expected, unicode)
        assertEquals(emojiExpected, emoji)
    }

    /** Verifies an empty query still produces the engine endpoint with an empty parameter. */
    @Test
    public fun `empty query produces empty query parameter`() {
        val expected = "https://api.bing.com/osjson.aspx?query="

        val result = SearchSuggestionService.buildSuggestUrl(engine = engine("Bing"), query = "")

        assertEquals(expected, result)
    }

    /** Verifies blank queries return immediately without any network access. */
    @Test
    public fun `blank query returns empty list without network`() {
        SearchSuggestionService.clearCache()

        val blank =
            SearchSuggestionService.fetchSuggestions(
                query = "   ",
                engine = engine(ENGINE_DUCK_DUCK_GO),
                settings = NoxSettings(),
            )
        val empty =
            SearchSuggestionService.fetchSuggestions(
                query = "",
                engine = engine("Bing"),
                settings = NoxSettings(),
            )

        assertTrue(blank.isEmpty())
        assertTrue(empty.isEmpty())
    }
}
