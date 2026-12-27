package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val DEFAULT_SETTINGS = NoxSettings()

private val CUSTOM_ENGINE =
    SearchEngine(
        name = "Local",
        shortcut = "lc",
        searchUrlTemplate = "https://search.local/find?query=%s",
        isCustom = true,
    )

private val CUSTOM_SETTINGS =
    NoxSettings(
        searchEngineName = CUSTOM_ENGINE.name,
        customSearchEngines = listOf(CUSTOM_ENGINE),
    )

private val TEMPLATE_ENGINE =
    SearchEngine(
        name = "Template",
        shortcut = "tpl",
        searchUrlTemplate = "https://search.example/q=%s&lang=en",
    )

private val APPEND_ENGINE =
    SearchEngine(
        name = "Append",
        shortcut = "ap",
        searchUrlTemplate = "https://search.example/q=",
    )

private val MULTI_ENGINE =
    SearchEngine(
        name = "Multi",
        shortcut = "mu",
        searchUrlTemplate = "https://search.example/?a=%s&b=%s",
    )

/** Tests [UrlHelper] address resolution, domain extraction and search URL building. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class UrlHelperAddressInputTest {
    /** Verifies empty and whitespace-only input resolves to an empty non-search result. */
    @Test
    public fun `blank input resolves to empty non search`() {
        val expected = ResolvedInput(url = "", isSearch = false)
        assertEquals(expected, UrlHelper.resolveAddressInput("", DEFAULT_SETTINGS))
        assertEquals(expected, UrlHelper.resolveAddressInput("   \t\n  ", DEFAULT_SETTINGS))
    }

    /** Verifies direct scheme URLs are trimmed, preserved and marked non-search. */
    @Test
    public fun `direct scheme urls are returned trimmed unchanged`() {
        val directUrls =
            listOf(
                "https://example.com/path?q=1#top",
                "http://example.com",
                "HTTP://Example.com/Upper",
                "HtTpS://Example.com/Secure",
                "about:blank",
                "ABOUT:CONFIG",
                "file:///sdcard/index.html",
                "FILE:///sdcard/other.html",
            )
        directUrls.forEach { url ->
            val expected = ResolvedInput(url = url, isSearch = false)
            assertEquals(expected, UrlHelper.resolveAddressInput(url, DEFAULT_SETTINGS))
        }
        val padded = "  https://example.com/a?b=1#c  "
        assertEquals(
            ResolvedInput(url = "https://example.com/a?b=1#c", isSearch = false),
            UrlHelper.resolveAddressInput(padded, DEFAULT_SETTINGS),
        )
    }

    /** Verifies bare domains and paths resolve to https addresses without searching. */
    @Test
    public fun `bare domains resolve to https addresses`() {
        val cases =
            listOf(
                "example.com" to "https://example.com",
                "www.example.com" to "https://www.example.com",
                "example.com/path?q=1" to "https://example.com/path?q=1",
                "example.com:8080" to "https://example.com:8080",
                "sub.example.co.uk:8443/a" to "https://sub.example.co.uk:8443/a",
                "  example.com  " to "https://example.com",
            )
        cases.forEach { (input, expectedUrl) ->
            assertEquals(
                ResolvedInput(url = expectedUrl, isSearch = false),
                UrlHelper.resolveAddressInput(input, DEFAULT_SETTINGS),
            )
        }
    }

    /** Verifies localhost and IPv4 hosts resolve over plain http without search. */
    @Test
    public fun `localhost and ipv4 hosts resolve over http`() {
        val localhost = UrlHelper.resolveAddressInput("localhost", DEFAULT_SETTINGS)
        assertFalse(localhost.isSearch)
        assertTrue(localhost.url.startsWith("http://"))
        val localhostPort = UrlHelper.resolveAddressInput("localhost:8080/admin", DEFAULT_SETTINGS)
        assertFalse(localhostPort.isSearch)
        assertTrue(localhostPort.url.startsWith("http://"))
        assertTrue(localhostPort.url.contains(":8080"))
        assertTrue(localhostPort.url.endsWith("/admin"))
        assertEquals(
            ResolvedInput(url = "http://127.0.0.1/", isSearch = false),
            UrlHelper.resolveAddressInput("127.0.0.1", DEFAULT_SETTINGS),
        )
        assertEquals(
            ResolvedInput(url = "http://127.0.0.1:8080/", isSearch = false),
            UrlHelper.resolveAddressInput("127.0.0.1:8080", DEFAULT_SETTINGS),
        )
        assertEquals(
            ResolvedInput(url = "http://192.168.1.20/admin?x=1", isSearch = false),
            UrlHelper.resolveAddressInput("192.168.1.20/admin?x=1", DEFAULT_SETTINGS),
        )
    }

    /** Verifies plain text searches use the active engine and encode the query. */
    @Test
    public fun `plain text searches use the active engine`() {
        val defaultResolved = UrlHelper.resolveAddressInput("kotlin tutorial", DEFAULT_SETTINGS)
        assertEquals("https://duckduckgo.com/?q=kotlin+tutorial", defaultResolved.url)
        assertTrue(defaultResolved.isSearch)
        assertEquals("kotlin tutorial", defaultResolved.searchQuery)
        val bingSettings = NoxSettings(searchEngineName = "Bing")
        val bingResolved = UrlHelper.resolveAddressInput("  a b  ", bingSettings)
        assertEquals("https://www.bing.com/search?q=a+b", bingResolved.url)
        assertTrue(bingResolved.isSearch)
        assertEquals("a b", bingResolved.searchQuery)
        val customResolved = UrlHelper.resolveAddressInput("a&b", CUSTOM_SETTINGS)
        assertEquals("https://search.local/find?query=a%26b", customResolved.url)
        assertTrue(customResolved.isSearch)
        assertEquals("a&b", customResolved.searchQuery)
    }

    /** Verifies dangerous and unsupported schemes become search queries instead of direct URLs. */
    @Test
    public fun `dangerous and non direct schemes become search queries`() {
        val cases =
            listOf(
                "javascript:alert(1)" to "javascript%3Aalert%281%29",
                "data:text/html;base64,PHNjcmlwdD4=" to "data%3Atext%2Fhtml%3Bbase64%2CPHNjcmlwdD4%3D",
                "vbscript:msgbox(1)" to "vbscript%3Amsgbox%281%29",
                "mailto:user@example.com" to "mailto%3Auser%40example.com",
                "ftp://example.com/file" to "ftp%3A%2F%2Fexample.com%2Ffile",
            )
        cases.forEach { (input, encoded) ->
            val resolved = UrlHelper.resolveAddressInput(input, DEFAULT_SETTINGS)
            assertEquals("https://duckduckgo.com/?q=$encoded", resolved.url)
            assertTrue(resolved.isSearch)
            assertEquals(input, resolved.searchQuery)
        }
    }

    /** Verifies shortcut-prefixed input searches the shortcut engine regardless of active engine. */
    @Test
    public fun `shortcut prefixed input searches its engine`() {
        val shortcutResolved = UrlHelper.resolveAddressInput("dd kotlin", DEFAULT_SETTINGS)
        assertEquals("https://duckduckgo.com/?q=kotlin", shortcutResolved.url)
        assertTrue(shortcutResolved.isSearch)
        assertEquals("kotlin", shortcutResolved.searchQuery)
        val mixedResolved = UrlHelper.resolveAddressInput("  DD  kotlin tutorials  ", DEFAULT_SETTINGS)
        assertEquals("https://duckduckgo.com/?q=kotlin+tutorials", mixedResolved.url)
        assertEquals("kotlin tutorials", mixedResolved.searchQuery)
        val bingSettings = NoxSettings(searchEngineName = "Bing")
        val bingShortcut = UrlHelper.resolveAddressInput("bn nox browser", bingSettings)
        assertEquals("https://www.bing.com/search?q=nox+browser", bingShortcut.url)
        val customShortcut = UrlHelper.resolveAddressInput("  lc rust lang  ", CUSTOM_SETTINGS)
        assertEquals("https://search.local/find?query=rust+lang", customShortcut.url)
        assertEquals("rust lang", customShortcut.searchQuery)
        val noQuery = UrlHelper.resolveAddressInput("dd", DEFAULT_SETTINGS)
        assertEquals("https://duckduckgo.com/?q=dd", noQuery.url)
        assertEquals("dd", noQuery.searchQuery)
    }

    /** Verifies search URL building substitutes %s or appends to templates and encodes queries. */
    @Test
    public fun `build search url encodes queries for template variants`() {
        assertEquals(
            "https://search.example/q=caf%C3%A9+100%25&lang=en",
            UrlHelper.buildSearchUrl(TEMPLATE_ENGINE, "café 100%"),
        )
        assertEquals("https://search.example/q=a+b", UrlHelper.buildSearchUrl(APPEND_ENGINE, "a b"))
        assertEquals("https://search.example/q=", UrlHelper.buildSearchUrl(APPEND_ENGINE, ""))
        assertEquals(
            "https://search.example/?a=x+y&b=x+y",
            UrlHelper.buildSearchUrl(MULTI_ENGINE, "x y"),
        )
    }

    /** Verifies domain extraction strips www, keeps ports and honours URL hosts. */
    @Test
    public fun `extract domain strips www and extracts hosts`() {
        val cases =
            listOf(
                "https://www.example.com/path" to "example.com",
                "https://example.com:8443/x" to "example.com",
                "http://user:pass@www.example.com:443/path" to "example.com",
                "http://www.example.com?x=1" to "example.com",
                "https://www.example.com#frag" to "example.com",
                "https://sub.www.example.com" to "sub.www.example.com",
                "https://www2.example.com" to "www2.example.com",
                "https://example.com" to "example.com",
                "HTTPS://Example.com/Path" to "Example.com",
                "http://127.0.0.1:8080/x" to "127.0.0.1",
            )
        cases.forEach { (url, expected) -> assertEquals(url, expected, UrlHelper.extractDomain(url)) }
    }
}
