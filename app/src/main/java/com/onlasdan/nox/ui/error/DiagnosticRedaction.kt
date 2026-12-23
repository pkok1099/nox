package com.onlasdan.nox.ui.error

import java.net.URI
import java.util.Locale

private val URL_PATTERN = Regex("[A-Za-z][A-Za-z0-9+.-]*://[^\\s]+")
private val HTTP_URL_PATTERN = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)

/**
 * Redacts every URL in [text] to its scheme, host and explicit port.
 *
 * Diagnostics keep enough to identify the target but never the path, query,
 * fragment, userinfo or exception body. A URL that cannot be reduced to an
 * origin becomes `[url]`.
 */
internal fun redactUrlsInText(text: String): String =
    URL_PATTERN.replace(text) { match -> redactUrlForDiagnostic(match.value) ?: "[url]" }

/** Redacts HTTP(S) URLs in [text], preserving local content/file URIs used by diagnostics. */
internal fun redactHttpUrlsInText(text: String): String =
    HTTP_URL_PATTERN.replace(text) { match -> redactUrlForDiagnostic(match.value) ?: "[url]" }

/**
 * Returns the redacted `scheme://host[:port]` origin of [raw], or null when it
 * cannot be reduced safely.
 */
internal fun redactUrlForDiagnostic(raw: String): String? {
    val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
    val host = uri.host ?: return null
    return if (uri.port > 0) {
        "$scheme://$host:${uri.port}"
    } else {
        "$scheme://$host"
    }
}
