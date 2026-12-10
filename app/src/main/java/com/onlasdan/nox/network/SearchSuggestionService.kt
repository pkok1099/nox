package com.onlasdan.nox.network

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
import com.onlasdan.nox.data.repository.readTextLimited
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.Locale

/** Largest suggestion response accepted, in characters. */
private const val MAX_SUGGESTION_CHARS = 256 * 1024

private const val CACHE_LOAD_FACTOR = 0.75f
private const val DEFAULT_SUGGESTION_LIMIT = 6
private const val CONNECT_TIMEOUT_MS = 2500
private const val READ_TIMEOUT_MS = 2500
private const val HTTP_SUCCESS_MIN = 200
private const val HTTP_SUCCESS_MAX = 299
private const val MAX_PROXY_PORT = 65_535

/**
 * The search suggestion service singleton.
 */
public object SearchSuggestionService {
    private const val MAX_CACHE_ENTRIES = 64
    private const val CACHE_TTL_MS = 5 * 60 * 1000L

    private data class CacheEntry(
        /**
         * The items of the cache entry.
         */
        val items: List<String>,
        /**
         * The saved at ms of the cache entry.
         */
        val savedAtMs: Long,
    )

    private val cache: MutableMap<String, CacheEntry> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, CacheEntry>(MAX_CACHE_ENTRIES, CACHE_LOAD_FACTOR, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean =
                    size > MAX_CACHE_ENTRIES
            },
        )

    private val suggestUrlTemplates: Map<String, String> =
        mapOf(
            "google" to "https://suggestqueries.google.com/complete/search?client=firefox&q={q}",
            "duckduckgo" to "https://ac.duckduckgo.com/ac/?q={q}&type=list",
            "bing" to "https://api.bing.com/osjson.aspx?query={q}",
            "yahoo" to "https://search.yahoo.com/sugg/ff?output=fxjson&command={q}",
            "yandex" to "https://suggest.yandex.com/suggest-ff.cgi?part={q}",
            "baidu" to "https://suggestion.baidu.com/su?wd={q}&action=opensearch",
        )

    private const val DEFAULT_SUGGEST_URL_TEMPLATE = "https://ac.duckduckgo.com/ac/?q={q}&type=list"

    /**
     * Deletes the cache.
     */
    public fun clearCache() {
        cache.clear()
    }

    /**
     * Returns the suggestions.
     */
    public fun fetchSuggestions(
        query: String,
        engine: SearchEngine,
        settings: NoxSettings,
        limit: Int = DEFAULT_SUGGESTION_LIMIT,
    ): List<String> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return emptyList()
        }

        val cacheKey = "${engine.name.lowercase(Locale.ROOT)}|${cleanQuery.lowercase(Locale.ROOT)}"
        val now = System.currentTimeMillis()
        val cached = cache[cacheKey]?.takeIf { now - it.savedAtMs <= CACHE_TTL_MS }?.items?.take(limit)
        val fetched = cached ?: fetchFromNetwork(buildSuggestUrl(engine, cleanQuery), resolveProxy(settings), limit)
        if (cached == null && fetched.isNotEmpty()) {
            cache[cacheKey] = CacheEntry(items = fetched, savedAtMs = now)
        }
        return fetched
    }

    /**
     * Fetches suggestions from the endpoint.
     * @param endpoint the endpoint.
     * @param proxy the proxy.
     * @param limit the limit.
     * @return the fetched suggestions.
     */
    private fun fetchFromNetwork(
        endpoint: String,
        proxy: Proxy,
        limit: Int,
    ): List<String> =
        runCatching {
            val conn =
                (URL(endpoint).openConnection(proxy) as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Accept", "application/json, text/plain, */*")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NoxBrowser/1.0")
                }
            try {
                if (conn.responseCode !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
                    emptyList()
                } else {
                    // SECURITY: bounded read of a remote body.
                    val body =
                        conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use {
                            readTextLimited(it, MAX_SUGGESTION_CHARS, "Saran pencarian")
                        }
                    parseOpenSearchResponse(body, limit = limit)
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())

    internal fun buildSuggestUrl(engine: SearchEngine, query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val template = suggestUrlTemplates[engine.name.lowercase(Locale.ROOT)] ?: DEFAULT_SUGGEST_URL_TEMPLATE
        return template.replace("{q}", encoded)
    }

    internal fun parseOpenSearchResponse(rawBody: String, limit: Int = DEFAULT_SUGGESTION_LIMIT): List<String> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return emptyList()
        }

        val collected = LinkedHashSet<String>()
        if (trimmed.startsWith("[")) {
            collectFromJsonArray(JSONArray(trimmed), limit, collected)
        }
        return collected.toList()
    }

    /**
     * Collects suggestions from a JSON array response.
     * @param root the root.
     * @param limit the limit.
     * @param collected the collected.
     */
    private fun collectFromJsonArray(
        root: JSONArray,
        limit: Int,
        collected: LinkedHashSet<String>,
    ) {
        val collector = SuggestionCollector(limit, collected)
        if (root.length() >= 2 && root.optJSONArray(1) != null) {
            // Standard OpenSearch array: ["query", ["suggestion1", "suggestion2", ...]]
            val suggestionsArray = root.getJSONArray(1)
            collector.collect(suggestionsArray.length()) { index ->
                suggestionsArray.optString(index)
            }
        } else {
            // Object list fallback (e.g. [{"phrase": "..."}])
            collector.collect(root.length()) { index ->
                extractSuggestionValue(root.opt(index))
            }
        }
    }

    /** Collects suggestion values into [collected] until [limit] is reached. */
    private class SuggestionCollector(
        private val limit: Int,
        private val collected: LinkedHashSet<String>,
    ) {
        /** Collects suggestion values from [count] items read through [valueAt]. */
        fun collect(count: Int, valueAt: (Int) -> String) {
            for (i in 0 until count) {
                val value = valueAt(i).trim()
                if (value.isNotEmpty()) {
                    collected.add(value)
                }
                if (collected.size >= limit) {
                    break
                }
            }
        }
    }

    /**
     * Extracts a suggestion string from a JSON value.
     * @param item the item.
     * @return the suggestion string.
     */
    private fun extractSuggestionValue(item: Any?): String =
        when (item) {
            is JSONObject -> item.optString("phrase").ifBlank { item.optString("q") }
            is String -> item
            else -> ""
        }.trim()

    private fun resolveProxy(settings: NoxSettings): Proxy {
        val proxyConfigured = settings.proxyEnabled && settings.proxyHost.isNotBlank()
        val proxyPortValid = settings.proxyPort in 1..MAX_PROXY_PORT
        if (proxyConfigured && proxyPortValid) {
            return Proxy(
                Proxy.Type.HTTP,
                InetSocketAddress.createUnresolved(settings.proxyHost.trim(), settings.proxyPort),
            )
        }
        return Proxy.NO_PROXY
    }
}
