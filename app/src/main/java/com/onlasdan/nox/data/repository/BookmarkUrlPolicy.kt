package com.onlasdan.nox.data.repository

import java.net.IDN
import java.net.URI
import java.util.Locale

/** Longest imported bookmark URL accepted, in characters. */
internal const val MAX_IMPORTED_URL_CHARS = 8_192

/** Schemes accepted for imported bookmarks. */
private val SUPPORTED_BOOKMARK_SCHEMES = setOf("http", "https")

/** Longest accepted ASCII host, including an optional trailing dot, in characters. */
private const val MAX_HOST_CHARS = 253

/** Longest accepted DNS label, in characters. */
private const val MAX_LABEL_CHARS = 63

/** Highest accepted TCP port number. */
private const val MAX_PORT = 65_535

/** Maximum number of decimal digits accepted in an explicit port. */
private const val MAX_PORT_DIGITS = 5

/** Prefix of an ASCII-compatible (punycode) DNS label. */
private const val PUNYCODE_PREFIX = "xn--"

/**
 * Returns the trimmed URL when [raw] is a safe http(s) bookmark target, or null when it must be
 * rejected. Only `http://`/`https://` URLs with a valid host and optional valid port are accepted;
 * dangerous and unknown schemes are rejected and never repaired into something else. Validation
 * is purely syntactic and never performs DNS or HTTP requests.
 */
internal fun sanitizeImportedBookmarkUrl(raw: String): String? {
    val trimmed = raw.trim()
    return if (hasAcceptableLengthAndCharacters(trimmed) && hasAcceptableSchemeAndHost(trimmed)) {
        trimmed
    } else {
        null
    }
}

/** Returns whether [url] is non-empty, bounded and free of whitespace or control characters. */
private fun hasAcceptableLengthAndCharacters(url: String): Boolean {
    val withinLength = url.isNotEmpty() && url.length <= MAX_IMPORTED_URL_CHARS
    val hasNoSpaceOrControl = url.none { it.isWhitespace() || it.isISOControl() }
    return withinLength && hasNoSpaceOrControl
}

/** Returns whether [url] uses http(s) with `//` and an authority that passes host validation. */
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

/**
 * Returns whether the authority has no userinfo and carries a valid host with an optional valid
 * port. Any `@` in the authority is rejected instead of being stripped from the URL.
 */
private fun hasImportedHost(authority: String): Boolean {
    if (authority.isEmpty() || authority.contains('@')) {
        return false
    }
    return if (authority.startsWith("[")) {
        hasValidBracketedHost(authority)
    } else {
        hasValidPlainHost(authority)
    }
}

/** Returns whether a bracketed IPv6 host and any following port are syntactically valid. */
private fun hasValidBracketedHost(authority: String): Boolean {
    val close = authority.indexOf(']')
    if (close <= 1) {
        return false
    }
    val host = authority.substring(0, close + 1)
    val remainder = authority.substring(close + 1)
    val isIpv6Literal = runCatching { URI("http://$host").host != null }.getOrDefault(false)
    val hasValidPort = remainder.isEmpty() || (remainder.startsWith(':') && isValidPort(remainder.substring(1)))
    return isIpv6Literal && hasValidPort
}

/** Returns whether a plain host and an optional `:port` have valid labels and a valid port. */
private fun hasValidPlainHost(authority: String): Boolean {
    val separator = authority.indexOf(':')
    val host =
        if (separator >= 0) {
            authority.substring(0, separator)
        } else {
            authority
        }
    val port =
        if (separator >= 0) {
            authority.substring(separator + 1)
        } else {
            null
        }
    return hasValidIdnHost(host) && (port == null || isValidPort(port))
}

/**
 * Returns whether an explicit port is only digits, at most five digits long and in the range
 * 1-65535. An empty or non-numeric port is rejected.
 */
private fun isValidPort(port: String): Boolean {
    if (port.isEmpty() || port.length > MAX_PORT_DIGITS) {
        return false
    }
    if (port.any { it !in '0'..'9' }) {
        return false
    }
    val value = port.toIntOrNull() ?: return false
    return value in 1..MAX_PORT
}

/**
 * Returns whether [host] converts to a bounded ASCII host with valid 1-63 character labels using
 * [IDN.toASCII] without any network lookup. The converted host is only used for validation; the
 * original URL string is preserved unchanged.
 */
private fun hasValidIdnHost(host: String): Boolean {
    val ascii = runCatching { IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES) }.getOrNull()
    if (ascii.isNullOrEmpty() || ascii.length > MAX_HOST_CHARS) {
        return false
    }
    val labels = ascii.removeSuffix(".").split('.')
    val hasInvalidLabelLength = labels.any { it.length !in 1..MAX_LABEL_CHARS }
    val hasInvalidPunycode =
        labels.any { it.startsWith(PUNYCODE_PREFIX, ignoreCase = true) && IDN.toUnicode(it) == it }
    return !hasInvalidLabelLength && !hasInvalidPunycode
}
