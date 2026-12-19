package com.onlasdan.nox.data.repository

import android.webkit.URLUtil
import androidx.core.net.toUri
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

/** Schemes that mark an address-bar input as a URL to navigate to directly. */
private val KNOWN_NAVIGABLE_SCHEMES = listOf("http://", "https://", "about:", "file://")

private val domainRegex =
    Regex(
        "^(localhost|[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+)(:\\d+)?(/.*)?$",
    )
private val ipRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")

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
            val host = url.toUri().host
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
        if (isNonSearchSuggestionInput(trimmed)) {
            return null
        }
        val shortcut = matchShortcut(trimmed, settings)
        return when {
            shortcut != null && shortcut.second.isNotEmpty() -> {
                shortcutSuggestionTarget(trimmed, shortcut)
            }

            shortcut != null -> {
                null
            }

            else -> {
                SuggestionQueryTarget(
                    engine = activeSearchEngine(settings),
                    query = trimmed,
                )
            }
        }
    }

    /**
     * Returns the resolve address input.
     * @param rawInput the raw input.
     * @param settings the settings.
     * @return the address input.
     */
    public fun resolveAddressInput(rawInput: String, settings: NoxSettings): ResolvedInput {
        val trimmed = rawInput.trim()
        return when {
            trimmed.isEmpty() -> ResolvedInput(url = "", isSearch = false)
            isDirectSchemeUrl(trimmed) -> ResolvedInput(url = trimmed, isSearch = false)
            else -> resolveNonDirectInput(trimmed, settings)
        }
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
     * Returns the format timestamp, using [yesterdayLabel] for the previous calendar day.
     * @param millis the millis.
     * @param yesterdayLabel the localized label for yesterday.
     * @return the timestamp.
     */
    public fun formatTimestamp(millis: Long, yesterdayLabel: String): String {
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
                yesterdayLabel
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

/** Returns whether the input can never yield a search suggestion (empty, URL, or bare address). */
internal fun isNonSearchSuggestionInput(trimmed: String): Boolean =
    trimmed.isEmpty() || isDirectSchemeUrl(trimmed) || isBareDomainOrIp(trimmed)

/** Builds the suggestion target for a shortcut-prefixed input with a non-empty query. */
internal fun shortcutSuggestionTarget(trimmed: String, shortcut: Pair<SearchEngine, String>): SuggestionQueryTarget {
    val prefix = trimmed.substring(0, trimmed.indexOf(' ')).lowercase(Locale.ROOT)
    return SuggestionQueryTarget(
        engine = shortcut.first,
        query = shortcut.second,
        shortcutPrefix = "$prefix ",
    )
}

/** Returns whether the input already carries a scheme that can be navigated to directly. */
internal fun isDirectSchemeUrl(trimmed: String): Boolean =
    KNOWN_NAVIGABLE_SCHEMES.any { trimmed.startsWith(it, ignoreCase = true) }

/**
 * Returns whether [url] is an absolute https URL with a host.
 *
 * Used for sources whose content becomes active in the browser (a filter-list subscription
 * and a userscript source): a cleartext or non-http(s) source lets an on-path attacker or an
 * imported backup decide what rules or code are applied to every page.
 */
internal fun isHttpsUrlWithHost(url: String): Boolean {
    val parsed = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return false
    return parsed.scheme?.lowercase(Locale.ROOT) == "https" && !parsed.host.isNullOrBlank()
}

/** Returns whether the input is a bare domain or IP address without spaces. */
private fun isBareDomainOrIp(trimmed: String): Boolean {
    val hasNoSpaces = !trimmed.contains(' ')
    val looksLikeAddress = domainRegex.matches(trimmed) || ipRegex.matches(trimmed)
    return hasNoSpaces && looksLikeAddress
}

/**
 * Returns the shortcut engine and query for a keyword-prefixed input, or null if the
 * input carries no shortcut prefix. The query may be blank when the prefix matched
 * but no query followed it; callers decide how to handle that case.
 */
internal fun matchShortcut(trimmed: String, settings: NoxSettings): Pair<SearchEngine, String>? {
    val spaceIdx = trimmed.indexOf(' ')
    return if (spaceIdx <= 0) {
        null
    } else {
        val prefix = trimmed.substring(0, spaceIdx).lowercase(Locale.ROOT)
        val query = trimmed.substring(spaceIdx + 1).trim()
        val engine =
            UrlHelper.allSearchEngines(settings).firstOrNull {
                it.shortcut.equals(prefix, ignoreCase = true) && it.shortcut.isNotBlank()
            }
        engine?.let { it to query }
    }
}

/** Resolves an input that is neither empty nor a direct scheme URL. */
internal fun resolveNonDirectInput(trimmed: String, settings: NoxSettings): ResolvedInput {
    val shortcut = matchShortcut(trimmed, settings)
    val shortcutQuery = shortcut?.second.orEmpty()
    return when {
        shortcut != null && shortcutQuery.isNotEmpty() -> {
            shortcutResolvedInput(shortcut, shortcutQuery)
        }

        isBareDomainOrIp(trimmed) -> {
            ResolvedInput(
                url = guessUrlFor(trimmed),
                isSearch = false,
            )
        }

        else -> {
            val engine = UrlHelper.activeSearchEngine(settings)
            ResolvedInput(
                url = UrlHelper.buildSearchUrl(engine, trimmed),
                isSearch = true,
                searchQuery = trimmed,
            )
        }
    }
}

/** Builds the resolved input for a shortcut-prefixed search query. */
private fun shortcutResolvedInput(shortcut: Pair<SearchEngine, String>, shortcutQuery: String): ResolvedInput =
    ResolvedInput(
        url = UrlHelper.buildSearchUrl(shortcut.first, shortcutQuery),
        isSearch = true,
        searchQuery = shortcutQuery,
    )

/** Guesses a navigable URL for a bare domain or IP, preferring https over plain http. */
private fun guessUrlFor(trimmed: String): String {
    val guessed = URLUtil.guessUrl(trimmed)
    val guessedPlainHttp = guessed.startsWith("http://")
    val upgradeToHttps =
        guessedPlainHttp && !trimmed.startsWith("localhost") && !ipRegex.matches(trimmed)
    return if (upgradeToHttps) {
        "https://$trimmed"
    } else {
        guessed
    }
}
