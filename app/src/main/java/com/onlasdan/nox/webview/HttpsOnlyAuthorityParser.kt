package com.onlasdan.nox.webview

import java.util.Locale

/** A parsed authority: canonical host plus an optional explicit port. */
internal data class ParsedAuthority(
    /** The canonical host without brackets. */
    val host: String,
    /** The explicit port, or null when it was omitted. */
    val port: Int?,
    /** Whether the host is an IPv6 literal. */
    val isIpv6: Boolean,
)

/** Parses the authority component of an HTTP(S) URL. */
internal object HttpsOnlyAuthorityParser {
    /** Returns the parsed authority, or null when it is malformed or contains userinfo. */
    internal fun parse(authority: String): ParsedAuthority? {
        if (authority.contains('@')) {
            return null
        }
        return if (authority.startsWith("[")) {
            parseIpv6(authority)
        } else {
            parseHost(authority)
        }
    }

    private fun parseIpv6(authority: String): ParsedAuthority? {
        val close = authority.indexOf(']')
        return if (close <= 1) {
            null
        } else {
            buildIpv6(authority, close)
        }
    }

    private fun buildIpv6(authority: String, close: Int): ParsedAuthority? {
        val host = authority.substring(1, close)
        val portSpec = parsePortSuffix(authority.substring(close + 1))
        return if (!HttpsOnlyHostRules.isValidIpv6(host) || !portSpec.valid) {
            null
        } else {
            ParsedAuthority(host = host.lowercase(Locale.ROOT), port = portSpec.port, isIpv6 = true)
        }
    }

    private fun parseHost(authority: String): ParsedAuthority? {
        val colon = authority.indexOf(':')
        return if (colon != authority.lastIndexOf(':')) {
            null
        } else {
            parseHostAndPort(authority, colon)
        }
    }

    private fun parseHostAndPort(authority: String, colon: Int): ParsedAuthority? =
        if (colon < 0) {
            HttpsOnlyHostRules.canonicalHost(authority)?.let { host ->
                ParsedAuthority(host = host, port = null, isIpv6 = false)
            }
        } else {
            parseHostWithPort(authority, colon)
        }

    private fun parseHostWithPort(authority: String, colon: Int): ParsedAuthority? {
        val host = HttpsOnlyHostRules.canonicalHost(authority.substring(0, colon)) ?: return null
        val port = parsePort(authority.substring(colon + 1)) ?: return null
        return ParsedAuthority(host = host, port = port, isIpv6 = false)
    }

    private fun parsePortSuffix(rest: String): PortSpec =
        when {
            rest.isEmpty() -> {
                PortSpec(valid = true, port = null)
            }

            !rest.startsWith(":") -> {
                PortSpec(valid = false, port = null)
            }

            else -> {
                parsePort(rest.substring(1))?.let { PortSpec(valid = true, port = it) }
                    ?: PortSpec(valid = false, port = null)
            }
        }

    private fun parsePort(raw: String): Int? {
        val validCharacters = raw.isNotEmpty() && raw.all { it in '0'..'9' }
        return if (validCharacters) {
            raw.toIntOrNull()?.takeIf { HttpsOnlyPortRules.isValidPort(it) }
        } else {
            null
        }
    }
}

/** The result of parsing an optional `:port` suffix. */
internal data class PortSpec(
    /** Whether the suffix is syntactically valid. */
    val valid: Boolean,
    /** The parsed port, or null when omitted. */
    val port: Int?,
)
