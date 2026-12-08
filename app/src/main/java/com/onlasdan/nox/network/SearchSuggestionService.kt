package com.onlasdan.nox.network

import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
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
        cache[cacheKey]?.let { hit ->
            if (now - hit.savedAtMs <= CACHE_TTL_MS) {
                return hit.items.take(limit)
            }
        }

        val endpoint = buildSuggestUrl(engine, cleanQuery)
        val proxy = resolveProxy(settings)

        val fetched =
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
                        return@runCatching emptyList()
                    }
                    val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
                    parseOpenSearchResponse(body, limit = limit)
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(emptyList())

        if (fetched.isNotEmpty()) {
            cache[cacheKey] = CacheEntry(items = fetched, savedAtMs = now)
        }
        return fetched
    }

    internal fun buildSuggestUrl(engine: SearchEngine, query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return when (engine.name.lowercase(Locale.ROOT)) {
            "google" -> "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
            "duckduckgo" -> "https://ac.duckduckgo.com/ac/?q=$encoded&type=list"
            "bing" -> "https://api.bing.com/osjson.aspx?query=$encoded"
            "yahoo" -> "https://search.yahoo.com/sugg/ff?output=fxjson&command=$encoded"
            "yandex" -> "https://suggest.yandex.com/suggest-ff.cgi?part=$encoded"
            "baidu" -> "https://suggestion.baidu.com/su?wd=$encoded&action=opensearch"
            else -> "https://ac.duckduckgo.com/ac/?q=$encoded&type=list"
        }
    }

    internal fun parseOpenSearchResponse(rawBody: String, limit: Int = DEFAULT_SUGGESTION_LIMIT): List<String> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return emptyList()
        }

        val collected = LinkedHashSet<String>()
        if (trimmed.startsWith("[")) {
            val root = JSONArray(trimmed)
            if (root.length() >= 2 && root.optJSONArray(1) != null) {
                // Standard OpenSearch array: ["query", ["suggestion1", "suggestion2", ...]]
                val suggestionsArray = root.getJSONArray(1)
                for (i in 0 until suggestionsArray.length()) {
                    val value = suggestionsArray.optString(i).trim()
                    if (value.isNotEmpty()) {
                        collected.add(value)
                    }
                    if (collected.size >= limit) {
                        break
                    }
                }
            } else {
                // Object list fallback (e.g. [{"phrase": "..."}])
                for (i in 0 until root.length()) {
                    val item = root.opt(i)
                    val value =
                        when (item) {
                            is JSONObject -> item.optString("phrase").ifBlank { item.optString("q") }
                            is String -> item
                            else -> ""
                        }.trim()
                    if (value.isNotEmpty()) {
                        collected.add(value)
                    }
                    if (collected.size >= limit) {
                        break
                    }
                }
            }
        }
        return collected.toList()
    }

    private fun resolveProxy(settings: NoxSettings): Proxy {
        if (settings.proxyEnabled && settings.proxyHost.isNotBlank() && settings.proxyPort in 1..MAX_PROXY_PORT) {
            return Proxy(
                Proxy.Type.HTTP,
                InetSocketAddress.createUnresolved(settings.proxyHost.trim(), settings.proxyPort),
            )
        }
        return Proxy.NO_PROXY
    }
}
