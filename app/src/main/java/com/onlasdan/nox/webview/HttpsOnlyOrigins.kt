package com.onlasdan.nox.webview

/** Canonical origin strings and upgrade rules for the HTTPS-only policy. */
internal object HttpsOnlyOrigins {
    /** Returns the canonical `host:port` origin entry for [parsed], bracketing IPv6. */
    internal fun originEntry(parsed: ParsedWebUrl): String = "${hostForUrl(parsed)}:${parsed.port}"

    /** Returns the canonical `host:port` entry for an HTTP URL, or null when it is not HTTP. */
    internal fun httpOriginEntry(url: String): String? {
        val parsed = HttpsOnlyUrlParser.parse(url) ?: return null
        return if (parsed.scheme == "http") {
            originEntry(parsed)
        } else {
            null
        }
    }

    /** Returns the canonical host and HTTP port of [url], or null when it is not a valid HTTP URL. */
    internal fun httpOrigin(url: String): HttpsOnlyOrigin? {
        val parsed = HttpsOnlyUrlParser.parse(url) ?: return null
        return if (parsed.scheme == "http") {
            HttpsOnlyOrigin(host = hostForUrl(parsed), port = parsed.port)
        } else {
            null
        }
    }

    /** Returns whether [parsed] can be upgraded to HTTPS without changing the implicit port. */
    internal fun isUpgradeSafe(parsed: ParsedWebUrl): Boolean = isPublicHostShape(parsed) && parsed.port == HTTP_PORT

    /** Builds the HTTPS URL for [parsed], keeping the host, path, query and fragment. */
    internal fun upgradeUrl(parsed: ParsedWebUrl): String {
        val authority = hostForUrl(parsed)
        val query = parsed.rawQuery?.let { "?$it" }.orEmpty()
        val fragment = parsed.rawFragment?.let { "#$it" }.orEmpty()
        return "https://$authority${parsed.rawPath}$query$fragment"
    }

    /** Returns a redirect-loop key with the canonical origin, path, query and fragment. */
    internal fun redirectKey(url: String): String? {
        val parsed = HttpsOnlyUrlParser.parse(url) ?: return null
        val query = parsed.rawQuery?.let { "?$it" }.orEmpty()
        val fragment = parsed.rawFragment?.let { "#$it" }.orEmpty()
        return "${parsed.scheme}://${hostForUrl(parsed)}:${parsed.port}${parsed.rawPath}$query$fragment"
    }

    private fun hostForUrl(parsed: ParsedWebUrl): String =
        if (parsed.isIpv6) {
            "[${parsed.host}]"
        } else {
            parsed.host
        }

    private fun isPublicHostShape(parsed: ParsedWebUrl): Boolean =
        parsed.host.contains('.') && !isLiteralAddress(parsed)

    private fun isLiteralAddress(parsed: ParsedWebUrl): Boolean =
        parsed.isIpv6 || HttpsOnlyHostRules.isLiteralOrLocalHost(parsed.host)

    private const val HTTP_PORT = 80
}

/** A canonical host and port pair used by the allowlist and blocked-page actions. */
internal data class HttpsOnlyOrigin(
    /** The canonical host, bracketed for IPv6. */
    val host: String,
    /** The effective TCP port. */
    val port: Int,
)
