package com.onlasdan.nox.webview

/**
 * The HTTP origin that was upgraded to HTTPS for one tab navigation.
 *
 * The original URL is kept only in memory for an explicit user recovery
 * action. It never enters settings, backup or diagnostics.
 */
internal data class UpgradeProvenance(
    /** The original plain HTTP URL that triggered the upgrade. */
    val originalHttpUrl: String,
    /** The HTTPS URL that was actually loaded. */
    val upgradedUrl: String,
)

/**
 * Returns whether [url] is the same upgraded target as this provenance.
 *
 * The recovery URL is only valid for the exact resource that was upgraded, so
 * the check compares the canonical host, the effective port for the candidate
 * scheme, the path and the query. An empty path and `/` are equivalent. Both
 * the original HTTP form and the upgraded HTTPS form of that resource match;
 * another host, port, path or query does not, even on the same site.
 */
internal fun UpgradeProvenance.matches(url: String): Boolean {
    val candidate = HttpsOnlyUrlParser.parse(url) ?: return false
    val expected = expectedTargetFor(candidate.scheme) ?: return false
    return candidate.sameResourceAs(expected)
}

/** Returns the original HTTP or upgraded HTTPS form matching [scheme], or null. */
private fun UpgradeProvenance.expectedTargetFor(scheme: String): ParsedWebUrl? {
    val original = HttpsOnlyUrlParser.parse(originalHttpUrl) ?: return null
    val upgraded = HttpsOnlyUrlParser.parse(upgradedUrl) ?: return null
    if (!isHttpToHttps(original, upgraded)) {
        return null
    }
    return when (scheme) {
        HTTP_SCHEME -> original
        HTTPS_SCHEME -> upgraded
        else -> null
    }
}

/** Returns whether the stored provenance is exactly one HTTP-to-HTTPS upgrade. */
private fun isHttpToHttps(original: ParsedWebUrl, upgraded: ParsedWebUrl): Boolean =
    original.scheme == HTTP_SCHEME && upgraded.scheme == HTTPS_SCHEME

/** Returns whether this parsed URL points at the same host, port, path and query as [other]. */
private fun ParsedWebUrl.sameResourceAs(other: ParsedWebUrl): Boolean =
    host == other.host &&
        port == other.port &&
        rawPath.normalizedPath() == other.rawPath.normalizedPath() &&
        rawQuery == other.rawQuery

private const val HTTP_SCHEME = "http"
private const val HTTPS_SCHEME = "https"

private fun String.normalizedPath(): String = ifEmpty { "/" }
