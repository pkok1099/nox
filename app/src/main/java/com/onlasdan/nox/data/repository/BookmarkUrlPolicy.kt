package com.onlasdan.nox.data.repository

import java.util.Locale

/** Longest imported bookmark URL accepted, in characters. */
internal const val MAX_IMPORTED_URL_CHARS = 8_192

/** Schemes accepted for imported bookmarks. */
private val SUPPORTED_BOOKMARK_SCHEMES = setOf("http", "https")

/**
 * Returns the trimmed URL when [raw] is a safe http(s) bookmark target, or null when it must be
 * rejected. Only `http://`/`https://` URLs with a non-empty host are accepted; dangerous and
 * unknown schemes are rejected and never repaired into something else.
 */
internal fun sanitizeImportedBookmarkUrl(raw: String): String? {
    val trimmed = raw.trim()
    return if (isImportedUrlCandidate(trimmed)) {
        trimmed
    } else {
        null
    }
}

/** Returns whether [url] has an acceptable length, scheme, host and no whitespace or controls. */
private fun isImportedUrlCandidate(url: String): Boolean =
    hasAcceptableLengthAndCharacters(url) && hasAcceptableSchemeAndHost(url)

/** Returns whether [url] is non-empty, bounded and free of whitespace or control characters. */
private fun hasAcceptableLengthAndCharacters(url: String): Boolean {
    val withinLength = url.isNotEmpty() && url.length <= MAX_IMPORTED_URL_CHARS
    val hasNoSpaceOrControl = url.none { it.isWhitespace() || it.isISOControl() }
    return withinLength && hasNoSpaceOrControl
}

/** Returns whether [url] uses http(s) with `//` and a non-empty host. */
private fun hasAcceptableSchemeAndHost(url: String): Boolean {
    val schemeEnd = url.indexOf(':')
    val hasScheme = schemeEnd > 0
    val scheme =
        if (hasScheme) {
            url.substring(0, schemeEnd).lowercase(Locale.ROOT)
        } else {
            ""
        }
    val afterScheme =
        if (hasScheme) {
            url.substring(schemeEnd + 1)
        } else {
            ""
        }
    val supported = scheme in SUPPORTED_BOOKMARK_SCHEMES && afterScheme.startsWith("//")
    return supported && hasImportedHost(extractAuthority(afterScheme))
}

/** Returns the authority part of an URL that starts with `//`, without path, query or fragment. */
private fun extractAuthority(afterScheme: String): String =
    afterScheme
        .substring(2)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')

/** Returns whether the authority carries a non-empty host, with IPv6 and optional port support. */
private fun hasImportedHost(authority: String): Boolean {
    val hostPort = authority.substringAfterLast('@')
    val host =
        if (hostPort.startsWith("[")) {
            val end = hostPort.indexOf(']')
            if (end <= 1) {
                ""
            } else {
                hostPort.substring(0, end + 1)
            }
        } else {
            hostPort.substringBefore(':')
        }
    return host.isNotEmpty() && host.none { it.isWhitespace() || it.isISOControl() }
}
