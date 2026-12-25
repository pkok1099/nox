package com.onlasdan.nox.data.repository

import java.util.Locale

/** Longest accepted history title, in characters. */
internal const val MAX_HISTORY_TITLE_CHARS = 1_024

/** Longest accepted search-history query, in characters. */
internal const val MAX_HISTORY_QUERY_CHARS = 1_024

/** Longest accepted history domain, in characters. */
internal const val MAX_HISTORY_DOMAIN_CHARS = 253

/**
 * Largest accepted history timestamp in epoch milliseconds (9999-12-31T23:59:59.999Z), matching
 * the bookmark `ADD_DATE` cap. Timestamps are also rejected when negative.
 */
internal const val MAX_HISTORY_TIMESTAMP_MILLIS = 253_402_300_799_000L

/** Characters that make a spreadsheet evaluate a cell as a formula. */
private const val CSV_FORMULA_DANGEROUS_CHARS = "=+-@\t\r"

/** Prefix added to a formula-looking CSV cell by the history exporter. */
private const val CSV_FORMULA_GUARD = '\''

/** Separator between a URL scheme and its authority. */
private const val SCHEME_AUTHORITY_SEPARATOR = "://"

/** Prefix removed from a derived history domain. */
private const val WWW_PREFIX = "www."

/** Opening bracket of an IPv6 host literal. */
private const val IPV6_HOST_OPEN = "["

/** Closing bracket of an IPv6 host literal. */
private const val IPV6_HOST_CLOSE = ']'

/**
 * Reverses Nox history CSV formula protection: one leading apostrophe is removed only when it is
 * immediately followed by a formula-dangerous character (`=`, `+`, `-`, `@`, tab or CR), matching
 * the exporter's guard. Any other apostrophe stays literal. Limitation: third-party data that
 * literally starts with `'` followed by one of those characters loses that apostrophe.
 */
internal fun unescapeHistoryCsvFormula(value: String): String {
    if (value.length < 2) {
        return value
    }
    val isGuarded = value[0] == CSV_FORMULA_GUARD && value[1] in CSV_FORMULA_DANGEROUS_CHARS
    return if (isGuarded) {
        value.substring(1)
    } else {
        value
    }
}

/**
 * Replaces ISO control characters with spaces, trims the result and truncates it to [maxChars]
 * characters. Line breaks, tabs and other control characters cannot smuggle terminal or layout
 * behavior into stored titles and queries.
 */
internal fun sanitizeHistoryText(raw: String, maxChars: Int): String {
    val builder = StringBuilder(raw.length)
    for (ch in raw) {
        if (ch.isISOControl()) {
            builder.append(' ')
        } else {
            builder.append(ch)
        }
    }
    val cleaned = builder.toString().trim()
    return if (cleaned.length > maxChars) {
        cleaned.substring(0, maxChars)
    } else {
        cleaned
    }
}

/** Returns whether [timestamp] is a non-negative epoch-millisecond history timestamp within the cap. */
internal fun isValidHistoryTimestamp(timestamp: Long): Boolean = timestamp in 0L..MAX_HISTORY_TIMESTAMP_MILLIS

/**
 * Derives the stored domain from a validated http(s) URL: the host part of the authority,
 * lowercased, with one leading `www.` removed and any port dropped. The exported domain value is
 * never trusted because it can disagree with the URL. Returns null when the host is missing or
 * longer than [MAX_HISTORY_DOMAIN_CHARS].
 */
internal fun deriveHistoryDomain(url: String): String? {
    val schemeEnd = url.indexOf(SCHEME_AUTHORITY_SEPARATOR)
    val afterScheme =
        if (schemeEnd < 0) {
            ""
        } else {
            url.substring(schemeEnd + SCHEME_AUTHORITY_SEPARATOR.length)
        }
    val host = extractAuthorityHost(extractUrlAuthority(afterScheme))
    val lowerHost = host.lowercase(Locale.ROOT)
    val domain = lowerHost.removePrefix(WWW_PREFIX).ifEmpty { lowerHost }
    return domain.takeIf { host.isNotEmpty() && it.length <= MAX_HISTORY_DOMAIN_CHARS }
}

/** Returns the authority substring between `//` and the path, query or fragment. */
private fun extractUrlAuthority(afterScheme: String): String =
    afterScheme
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')

/** Returns the host part of a validated authority, including brackets for IPv6 literals. */
private fun extractAuthorityHost(authority: String): String =
    if (authority.startsWith(IPV6_HOST_OPEN)) {
        val close = authority.indexOf(IPV6_HOST_CLOSE)
        if (close < 0) {
            authority
        } else {
            authority.substring(0, close + 1)
        }
    } else {
        authority.substringBefore(':')
    }

/**
 * Validates and normalizes one exported history entry. Returns null when the URL is not a safe
 * http(s) URL, the timestamp is out of range or the derived domain is unusable. The title is
 * sanitized, truncated and falls back to the derived domain when blank; the exported domain is
 * replaced by the host derived from [ExportedHistoryEntry.url].
 */
internal fun validateHistoryEntry(entry: ExportedHistoryEntry): ExportedHistoryEntry? {
    val cleanUrl = sanitizeImportedBookmarkUrl(entry.url)
    val domain = cleanUrl?.let { deriveHistoryDomain(it) }
    if (cleanUrl == null || domain == null) {
        return null
    }
    return if (isValidHistoryTimestamp(entry.visitedAt)) {
        val resolvedTitle = sanitizeHistoryText(entry.title, MAX_HISTORY_TITLE_CHARS).ifBlank { domain }
        ExportedHistoryEntry(
            title = resolvedTitle,
            url = cleanUrl,
            domain = domain,
            visitedAt = entry.visitedAt,
        )
    } else {
        null
    }
}

/** Validates and normalizes one exported search-history entry, or null when it is unusable. */
internal fun validateSearchHistoryEntry(entry: ExportedSearchHistory): ExportedSearchHistory? {
    val query = sanitizeHistoryText(entry.query, MAX_HISTORY_QUERY_CHARS)
    val isValid = query.isNotEmpty() && isValidHistoryTimestamp(entry.searchedAt)
    return if (isValid) {
        ExportedSearchHistory(query = query, searchedAt = entry.searchedAt)
    } else {
        null
    }
}

/** Parses a non-negative decimal CSV history timestamp, or null when malformed or out of range. */
internal fun parseHistoryTimestamp(raw: String): Long? {
    val trimmed = raw.trim()
    val isDecimal = trimmed.isNotEmpty() && trimmed.all { it in '0'..'9' }
    val value =
        if (isDecimal) {
            trimmed.toLongOrNull()
        } else {
            null
        }
    return value?.takeIf { isValidHistoryTimestamp(it) }
}
