package com.onlasdan.nox.webview

import java.net.URI
import java.util.Locale

private const val HTTP_SCHEME = "http"
private const val HTTPS_SCHEME = "https"

private val DANGEROUS_SCHEMES = setOf("javascript", "data", "blob", "content", "vbscript")

/** A validated HTTP(S) URL with a canonical host and effective port. */
internal data class ParsedWebUrl(
    /** The lowercased scheme (`http` or `https`). */
    val scheme: String,
    /** The canonical host without brackets (punycode, lowercase, no trailing dot). */
    val host: String,
    /** The effective TCP port, filling in the scheme default when omitted. */
    val port: Int,
    /** Whether the port was written explicitly in the URL. */
    val explicitPort: Boolean,
    /** Whether the host is a bracketed IPv6 literal. */
    val isIpv6: Boolean,
    /** The raw path, preserving percent-encoding. */
    val rawPath: String,
    /** The raw query, or null when absent. */
    val rawQuery: String?,
    /** The raw fragment, or null when absent. */
    val rawFragment: String?,
)

/** Parses and validates HTTP(S) URLs for the HTTPS-only policy. */
internal object HttpsOnlyUrlParser {
    /** Returns the parsed URL, or null when it is not a valid http(s) URL without userinfo. */
    internal fun parse(raw: String): ParsedWebUrl? {
        val uri = parseUri(raw)
        val scheme = uri?.scheme?.lowercase(Locale.ROOT)
        return if (uri == null || !isWebScheme(scheme)) {
            null
        } else {
            buildWebUrl(uri, scheme.orEmpty())
        }
    }

    /** Returns whether [raw] is a web URL that carries userinfo. */
    internal fun isUserInfo(raw: String): Boolean {
        val uri = parseUri(raw)
        val scheme = uri?.scheme?.lowercase(Locale.ROOT)
        return uri != null && isWebScheme(scheme) && uri.rawUserInfo != null
    }

    /** Returns the lowercased scheme of [raw], or null when it cannot be parsed. */
    internal fun scheme(raw: String): String? = parseUri(raw)?.scheme?.lowercase(Locale.ROOT)

    /** Returns whether [scheme] is one that the WebView must never load. */
    internal fun isDangerousScheme(scheme: String?): Boolean = scheme != null && scheme in DANGEROUS_SCHEMES

    /** Returns whether [scheme] is the HTTP or HTTPS scheme. */
    internal fun isWebScheme(scheme: String?): Boolean = scheme == HTTP_SCHEME || scheme == HTTPS_SCHEME

    private fun parseUri(raw: String): URI? =
        if (raw.isBlank()) {
            null
        } else {
            runCatching { URI(raw) }.getOrNull()
        }

    private fun buildWebUrl(uri: URI, scheme: String): ParsedWebUrl? {
        val authority = authorityOf(uri)
        return if (authority == null) {
            null
        } else {
            HttpsOnlyAuthorityParser.parse(authority)?.let { parseWebUrl(uri, scheme, it) }
        }
    }

    private fun parseWebUrl(
        uri: URI,
        scheme: String,
        authority: ParsedAuthority,
    ): ParsedWebUrl? {
        val port = authority.port ?: HttpsOnlyPortRules.defaultPort(scheme)
        return if (!HttpsOnlyPortRules.isValidPort(port)) {
            null
        } else {
            ParsedWebUrl(
                scheme = scheme,
                host = authority.host,
                port = port,
                explicitPort = authority.port != null,
                isIpv6 = authority.isIpv6,
                rawPath = uri.rawPath.orEmpty(),
                rawQuery = uri.rawQuery,
                rawFragment = uri.rawFragment,
            )
        }
    }

    private fun authorityOf(uri: URI): String? =
        if (uri.isOpaque || uri.rawUserInfo != null) {
            null
        } else {
            uri.rawAuthority
        }
}
