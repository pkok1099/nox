package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val DUCK_DUCK_GO = NoxDefaults.builtinSearchEngines.first()

private val BING = NoxDefaults.builtinSearchEngines.first { it.name == "Bing" }

private val CUSTOM_ENGINE =
    SearchEngine(
        name = "Kagi",
        shortcut = "kg",
        searchUrlTemplate = "https://kagi.com/search?q=%s",
        isCustom = true,
    )

private val CUSTOM_SETTINGS =
    NoxSettings(
        searchEngineName = CUSTOM_ENGINE.name,
        customSearchEngines = listOf(CUSTOM_ENGINE),
    )

/** Tests [UrlHelper] search engine selection and suggestion query targeting. */
public class UrlHelperSearchEngineTest {
    /** Verifies all search engines returns builtins first followed by custom engines. */
    @Test
    public fun `all search engines keeps builtins before custom engines`() {
        assertEquals(NoxDefaults.builtinSearchEngines, UrlHelper.allSearchEngines(NoxSettings()))
        val settings = NoxSettings(customSearchEngines = listOf(CUSTOM_ENGINE))
        val all = UrlHelper.allSearchEngines(settings)
        assertEquals(NoxDefaults.builtinSearchEngines.size + 1, all.size)
        assertEquals(NoxDefaults.builtinSearchEngines, all.dropLast(1))
        assertEquals(CUSTOM_ENGINE, all.last())
    }

    /** Verifies active engine selection returns the matching builtin engine. */
    @Test
    public fun `active search engine selects known builtin names`() {
        assertEquals(DUCK_DUCK_GO, UrlHelper.activeSearchEngine(NoxSettings()))
        assertEquals(BING, UrlHelper.activeSearchEngine(NoxSettings(searchEngineName = "Bing")))
        assertEquals(
            BING,
            UrlHelper.activeSearchEngine(NoxSettings(searchEngineName = BING.name)),
        )
    }

    /** Verifies an unknown or empty engine name falls back to the first builtin engine. */
    @Test
    public fun `active search engine falls back for missing names`() {
        val missingSettings =
            NoxSettings(
                searchEngineName = "Missing",
                customSearchEngines = listOf(CUSTOM_ENGINE),
            )
        assertEquals(DUCK_DUCK_GO, UrlHelper.activeSearchEngine(missingSettings))
        assertEquals(DUCK_DUCK_GO, UrlHelper.activeSearchEngine(NoxSettings(searchEngineName = "")))
    }

    /** Verifies a matching custom engine is returned and builtins win on duplicate names. */
    @Test
    public fun `active search engine returns custom engines after builtins`() {
        assertEquals(CUSTOM_ENGINE, UrlHelper.activeSearchEngine(CUSTOM_SETTINGS))
        val shadow =
            CUSTOM_ENGINE.copy(
                name = DUCK_DUCK_GO.name,
                shortcut = "dd2",
            )
        val shadowedSettings =
            NoxSettings(
                searchEngineName = DUCK_DUCK_GO.name,
                customSearchEngines = listOf(shadow),
            )
        val selected = UrlHelper.activeSearchEngine(shadowedSettings)
        assertEquals(DUCK_DUCK_GO, selected)
        assertFalse(selected.isCustom)
    }

    /** Verifies plain text suggestion queries target the active engine without a prefix. */
    @Test
    public fun `suggestion query uses active engine for plain text`() {
        val settings = NoxSettings()
        val defaultTarget = UrlHelper.extractSuggestionQuery("  kotlin tutorials  ", settings)
        assertEquals(SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "kotlin tutorials"), defaultTarget)
        val bingTarget = UrlHelper.extractSuggestionQuery("rust", NoxSettings(searchEngineName = "Bing"))
        assertEquals(SuggestionQueryTarget(engine = BING, query = "rust"), bingTarget)
        val customTarget = UrlHelper.extractSuggestionQuery("space query", CUSTOM_SETTINGS)
        assertEquals(SuggestionQueryTarget(engine = CUSTOM_ENGINE, query = "space query"), customTarget)
        val spacedDomain = UrlHelper.extractSuggestionQuery("example.com tutorial", settings)
        assertEquals(SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "example.com tutorial"), spacedDomain)
    }

    /** Verifies shortcut-prefixed suggestion queries carry the shortcut prefix and engine. */
    @Test
    public fun `suggestion query uses shortcut engine and prefix`() {
        val defaultTarget = UrlHelper.extractSuggestionQuery("dd kotlin", NoxSettings())
        assertEquals(
            SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "kotlin", shortcutPrefix = "dd "),
            defaultTarget,
        )
        val mixedTarget = UrlHelper.extractSuggestionQuery("  DD   kotlin tutorials  ", NoxSettings())
        assertEquals(
            SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "kotlin tutorials", shortcutPrefix = "dd "),
            mixedTarget,
        )
        val customTarget = UrlHelper.extractSuggestionQuery("KG rust", CUSTOM_SETTINGS)
        assertEquals(
            SuggestionQueryTarget(engine = CUSTOM_ENGINE, query = "rust", shortcutPrefix = "kg "),
            customTarget,
        )
        val bingSettings = NoxSettings(searchEngineName = "Bing")
        val overrideTarget = UrlHelper.extractSuggestionQuery("dd query", bingSettings)
        assertEquals(
            SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "query", shortcutPrefix = "dd "),
            overrideTarget,
        )
    }

    /** Verifies empty input, direct URLs and bare domain inputs produce no suggestion query. */
    @Test
    public fun `suggestion query rejects urls domains and blank input`() {
        val settings = NoxSettings()
        val rejected =
            listOf(
                "",
                "   ",
                " https://example.com ",
                "HTTP://Example.com/path",
                "about:blank",
                "about:config",
                "file:///sdcard/a.html",
                "example.com",
                "www.example.com/path",
                "localhost",
                "localhost:8080",
                "127.0.0.1",
                "127.0.0.1:8080/x",
                "example.com:8443/path",
            )
        rejected.forEach { raw -> assertNull(raw, UrlHelper.extractSuggestionQuery(raw, settings)) }
    }

    /** Verifies shortcut matching returns the engine and trimmed query or null without a prefix. */
    @Test
    public fun `match shortcut parses prefix and query`() {
        val settings = NoxSettings()
        assertEquals(DUCK_DUCK_GO to "kotlin", matchShortcut("dd kotlin", settings))
        assertEquals(DUCK_DUCK_GO to "ko tlin", matchShortcut("DD   ko tlin  ", settings))
        assertEquals(DUCK_DUCK_GO to "", matchShortcut("dd   ", settings))
        assertEquals(CUSTOM_ENGINE to "rust", matchShortcut("kg rust", CUSTOM_SETTINGS))
        assertNull(matchShortcut("dd", settings))
        assertNull(matchShortcut(" dd kotlin", settings))
        assertNull(matchShortcut("unknown query", settings))
    }

    /** Verifies shortcut targets normalize prefix casing and non-search helper classifies input. */
    @Test
    public fun `shortcut target and non search helper classify input`() {
        val customTarget = shortcutSuggestionTarget("KG   rust", CUSTOM_ENGINE to "rust")
        assertEquals(
            SuggestionQueryTarget(engine = CUSTOM_ENGINE, query = "rust", shortcutPrefix = "kg "),
            customTarget,
        )
        val defaultTarget = shortcutSuggestionTarget("DD kotlin", DUCK_DUCK_GO to "kotlin")
        assertEquals(
            SuggestionQueryTarget(engine = DUCK_DUCK_GO, query = "kotlin", shortcutPrefix = "dd "),
            defaultTarget,
        )
        assertTrue(isNonSearchSuggestionInput(""))
        assertTrue(isNonSearchSuggestionInput("example.com"))
        assertTrue(isNonSearchSuggestionInput("https://example.com"))
        assertFalse(isNonSearchSuggestionInput("kotlin"))
        assertFalse(isNonSearchSuggestionInput("example.com query"))
        assertFalse(isNonSearchSuggestionInput("javascript:alert(1)"))
    }
}
