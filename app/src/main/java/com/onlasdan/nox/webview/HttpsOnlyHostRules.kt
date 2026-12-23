package com.onlasdan.nox.webview

import java.net.IDN
import java.net.Inet6Address
import java.net.InetAddress
import java.util.Locale

private const val MAX_HOST_LENGTH = 253
private const val ASCII_MAX = 127

private val LABEL_REGEX = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
private val IPV4_REGEX =
    Regex("^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$")
private val LOCAL_HOST_REGEX = Regex("^(localhost|.*\\.localhost|.*\\.local)$")
private val BAD_SHAPE_REGEX = Regex("^\\.|\\.$|\\.\\.")
private val FORBIDDEN_HOST_REGEX = Regex("[\\s/\\\\@*:%\\[\\]_]")

/** Canonical host rules shared by the HTTPS-only policy and its callers. */
internal object HttpsOnlyHostRules {
    /** Returns the canonical host (lowercase, punycode, no trailing dot), or null when invalid. */
    internal fun canonicalHost(rawHost: String): String? {
        val host = rawHost.lowercase(Locale.ROOT).removeSuffix(".")
        return if (hasBadHost(host)) {
            null
        } else {
            normalizeIdnHost(host)
        }
    }

    /** Returns whether [host] is a syntactically valid IPv4 literal. */
    internal fun isIpv4(host: String): Boolean = IPV4_REGEX.matches(host)

    /** Returns whether [host] is localhost, a localhost subdomain, or a `.local` name. */
    internal fun isLocalhost(host: String): Boolean = LOCAL_HOST_REGEX.matches(host)

    /** Returns whether [host] is a valid IPv6 literal (without brackets). */
    internal fun isValidIpv6(host: String): Boolean =
        host.contains(':') && runCatching { InetAddress.getByName(host) }.getOrNull() is Inet6Address

    /** Returns whether [host] is a valid lowercase DNS name. */
    internal fun isValidDnsName(host: String): Boolean =
        host.length <= MAX_HOST_LENGTH && host.split('.').all { label -> LABEL_REGEX.matches(label) }

    /** Returns whether [host] is an IP literal or a local hostname. */
    internal fun isLiteralOrLocalHost(host: String): Boolean = isIpv4(host) || isLocalhost(host)

    private fun hasBadHost(host: String): Boolean =
        host.isEmpty() || BAD_SHAPE_REGEX.containsMatchIn(host) || FORBIDDEN_HOST_REGEX.containsMatchIn(host)

    private fun normalizeIdnHost(host: String): String? {
        val ascii =
            if (host.any { it.code > ASCII_MAX }) {
                runCatching { IDN.toASCII(host) }.getOrDefault("")
            } else {
                host
            }
        val lower = ascii.lowercase(Locale.ROOT)
        return if (lower.isBlank()) {
            null
        } else {
            validateAsciiHost(lower)
        }
    }

    private fun validateAsciiHost(host: String): String? =
        when {
            isIpv4(host) -> host
            HttpsOnlyPortRules.isInvalidNumericHost(host) -> null
            isValidDnsName(host) -> host
            else -> null
        }
}
