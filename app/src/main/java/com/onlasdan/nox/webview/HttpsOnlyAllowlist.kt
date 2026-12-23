package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.NoxSettings
import java.net.URI
import java.util.Locale

private const val HTTP_SCHEME_PREFIX = "http://"
private const val SCHEME_SEPARATOR = "://"
private const val MAX_HOST_AND_PORT = 300

private val INPUT_REGEX = Regex("^\\S{1,$MAX_HOST_AND_PORT}$")

/** Parsing and lookup helpers for the exact HTTP allowlist. */
internal object HttpsOnlyAllowlist {
    /**
     * Returns the canonical `host:port` entry for an explicit user input, or null
     * when the input is not an exact HTTP host (no wildcard, path, query or userinfo).
     */
    internal fun parseInput(rawInput: String): String? {
        val trimmed = rawInput.trim()
        return if (!isPlausibleInput(trimmed)) {
            null
        } else {
            parseInputUri(trimmed)
        }
    }

    /** Returns the deduplicated canonical entries currently stored in [settings]. */
    internal fun canonicalEntries(settings: NoxSettings): List<String> =
        settings.privacy.httpAllowlist
            .mapNotNull { parseInput(it) }
            .distinct()

    /** Returns whether the canonical allowlist contains the HTTP origin of [url]. */
    internal fun contains(url: String, settings: NoxSettings): Boolean {
        val entry = HttpsOnlyOrigins.httpOriginEntry(url) ?: return false
        return entry in canonicalEntries(settings)
    }

    private fun isPlausibleInput(input: String): Boolean = INPUT_REGEX.matches(input) && !input.startsWith("//")

    private fun parseInputUri(input: String): String? {
        val raw =
            if (input.contains(SCHEME_SEPARATOR)) {
                input
            } else {
                HTTP_SCHEME_PREFIX + input
            }
        val uri = runCatching { URI(raw) }.getOrNull()
        return if (uri != null && isAllowlistUri(uri)) {
            HttpsOnlyUrlParser.parse(raw)?.let { HttpsOnlyOrigins.originEntry(it) }
        } else {
            null
        }
    }

    private fun isAllowlistUri(uri: URI): Boolean =
        when {
            uri.scheme?.lowercase(Locale.ROOT) != "http" -> false
            uri.rawUserInfo != null -> false
            hasPathOrQuery(uri) -> false
            else -> true
        }

    private fun hasPathOrQuery(uri: URI): Boolean = hasPath(uri) || hasQueryOrFragment(uri)

    private fun hasPath(uri: URI): Boolean {
        val path = uri.rawPath.orEmpty()
        return path.isNotEmpty() && path != "/"
    }

    private fun hasQueryOrFragment(uri: URI): Boolean = uri.rawQuery != null || uri.rawFragment != null
}
