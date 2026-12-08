package com.onlasdan.nox.data.repository

import android.net.Uri
import android.webkit.URLUtil
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SearchEngine
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val BYTES_PER_KB = 1024.0

/**
 * The resolved input.
 */
public data class ResolvedInput(
    /**
     * The URL of the resolved input.
     */
    val url: String,
    /**
     * Whether it is search.
     */
    val isSearch: Boolean,
    /**
     * The search query of the resolved input.
     */
    val searchQuery: String? = null,
)

/**
 * The suggestion query target.
 */
public data class SuggestionQueryTarget(
    /**
     * The engine of the suggestion query target.
     */
    val engine: SearchEngine,
    /**
     * The query of the suggestion query target.
     */
    val query: String,
    /**
     * The shortcut prefix of the suggestion query target.
     */
    val shortcutPrefix: String = "",
)

/**
 * The url helper singleton.
 */
public object UrlHelper {
    private val domainRegex =
        Regex(
            "^(localhost|[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+)(:\\d+)?(/.*)?$",
        )
    private val ipRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")

    /**
     * Returns the extract domain.
     * @param url the url.
     * @return the domain.
     */
    public fun extractDomain(url: String): String {
        if (url.isBlank() || url == "about:blank") {
            return "nox."
        }
        return runCatching {
            val host = Uri.parse(url).host
            if (!host.isNullOrBlank()) {
                host.removePrefix("www.")
            } else {
                url
            }
        }.getOrDefault(url)
    }

    /**
     * Returns the all search engines.
     * @param settings the settings.
     * @return the search engines.
     */
    public fun allSearchEngines(settings: NoxSettings): List<SearchEngine> =
        NoxDefaults.builtinSearchEngines + settings.customSearchEngines

    /**
     * Returns the active search engine.
     * @param settings the settings.
     * @return the search engine.
     */
    public fun activeSearchEngine(settings: NoxSettings): SearchEngine =
        allSearchEngines(settings).firstOrNull { it.name == settings.searchEngineName }
            ?: NoxDefaults.builtinSearchEngines.first()

    /**
     * Returns the extract suggestion query.
     * @param rawInput the raw input.
     * @param settings the settings.
     * @return the suggestion query, or null if not found.
     */
    public fun extractSuggestionQuery(rawInput: String, settings: NoxSettings): SuggestionQueryTarget? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return null
        }

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            return null
        }

        if (!trimmed.contains(' ') && (domainRegex.matches(trimmed) || ipRegex.matches(trimmed))) {
            return null
        }

        val spaceIdx = trimmed.indexOf(' ')
        if (spaceIdx > 0) {
            val prefix = trimmed.substring(0, spaceIdx).lowercase(Locale.ROOT)
            val query = trimmed.substring(spaceIdx + 1).trim()
            val matchedEngine =
                allSearchEngines(settings).firstOrNull {
                    it.shortcut.equals(prefix, ignoreCase = true) && it.shortcut.isNotBlank()
                }
            if (matchedEngine != null) {
                return if (query.isNotEmpty()) {
                    SuggestionQueryTarget(
                        engine = matchedEngine,
                        query = query,
                        shortcutPrefix = "$prefix ",
                    )
                } else {
                    null
                }
            }
        }

        return SuggestionQueryTarget(
            engine = activeSearchEngine(settings),
            query = trimmed,
        )
    }

    /**
     * Returns the resolve address input.
     * @param rawInput the raw input.
     * @param settings the settings.
     * @return the address input.
     */
    public fun resolveAddressInput(rawInput: String, settings: NoxSettings): ResolvedInput {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ResolvedInput(url = "", isSearch = false)
        }

        // Direct scheme URLs
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            return ResolvedInput(url = trimmed, isSearch = false)
        }

        // Check keyword shortcut prefix (e.g. "dd privacy browser" or "gg kotlin")
        val spaceIdx = trimmed.indexOf(' ')
        if (spaceIdx > 0) {
            val prefix = trimmed.substring(0, spaceIdx).lowercase(Locale.ROOT)
            val query = trimmed.substring(spaceIdx + 1).trim()
            val matchedEngine =
                allSearchEngines(settings).firstOrNull {
                    it.shortcut.equals(prefix, ignoreCase = true) && it.shortcut.isNotBlank()
                }
            if (matchedEngine != null && query.isNotEmpty()) {
                return ResolvedInput(
                    url = buildSearchUrl(matchedEngine, query),
                    isSearch = true,
                    searchQuery = query,
                )
            }
        }

        // Domain or IP without spaces
        if (!trimmed.contains(' ') && (domainRegex.matches(trimmed) || ipRegex.matches(trimmed))) {
            val guessed = URLUtil.guessUrl(trimmed)
            return ResolvedInput(
                url =
                    if (guessed.startsWith("http://") &&
                        !trimmed.startsWith("localhost") &&
                        !ipRegex.matches(trimmed)
                    ) {
                        "https://$trimmed"
                    } else {
                        guessed
                    },
                isSearch = false,
            )
        }

        // Fallback: search using active search engine
        val engine = activeSearchEngine(settings)
        return ResolvedInput(
            url = buildSearchUrl(engine, trimmed),
            isSearch = true,
            searchQuery = trimmed,
        )
    }

    /**
     * Builds the search url.
     * @param engine the engine.
     * @param query the query.
     * @return the search url.
     */
    public fun buildSearchUrl(engine: SearchEngine, query: String): String {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return if (engine.searchUrlTemplate.contains("%s")) {
            engine.searchUrlTemplate.replace("%s", encoded)
        } else {
            "${engine.searchUrlTemplate}$encoded"
        }
    }

    /**
     * Returns the resolve user agent string.
     * @param settings the settings.
     * @param desktopSite the desktop site.
     * @return the user agent string, or null if not found.
     */
    public fun resolveUserAgentString(settings: NoxSettings, desktopSite: Boolean): String? {
        if (desktopSite) {
            return NoxDefaults.builtinUserAgents.firstOrNull { it.name == "desktop" }?.userAgentString
        }
        if (settings.userAgentName == "Default") {
            // Use genuine system WebView User-Agent so UA matches Sec-CH-UA Client
            // Hints (avoids Google reCAPTCHA mismatch)
            return null
        }
        val all = NoxDefaults.builtinUserAgents + settings.customUserAgents
        val chosen = all.firstOrNull { it.name == settings.userAgentName }
        val resolvedUa =
            chosen?.userAgentString?.takeIf { it.isNotBlank() }
                ?: NoxDefaults.builtinUserAgents.firstOrNull { it.name == "Default" }?.userAgentString
                ?: return null
        return if (settings.userAgentReduction) {
            // Keep major OS/engine version without detailed device hardware model
            resolvedUa.replace(Regex("SAMSUNG SM-[A-Z0-9]+"), "Android 14")
        } else {
            resolvedUa
        }
    }

    /**
     * Returns the format timestamp.
     * @param millis the millis.
     * @return the timestamp.
     */
    public fun formatTimestamp(millis: Long): String {
        val cal = Calendar.getInstance()
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        val todayYear = cal.get(Calendar.YEAR)

        val target = Calendar.getInstance().apply { timeInMillis = millis }
        val targetDay = target.get(Calendar.DAY_OF_YEAR)
        val targetYear = target.get(Calendar.YEAR)

        return when {
            todayYear == targetYear && todayDay == targetDay -> {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
            }

            todayYear == targetYear && todayDay - targetDay == 1 -> {
                "Kemarin"
            }

            else -> {
                SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
            }
        }
    }

    /**
     * Returns the format bytes.
     * @param bytes the bytes.
     * @return the bytes.
     */
    public fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) {
            return "—"
        }
        val kb = bytes / BYTES_PER_KB
        val mb = kb / BYTES_PER_KB
        return when {
            mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.getDefault(), "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
