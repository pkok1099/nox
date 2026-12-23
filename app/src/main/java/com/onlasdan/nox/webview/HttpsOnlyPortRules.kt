package com.onlasdan.nox.webview

private const val HTTP_PORT = 80
private const val HTTPS_PORT = 443
private const val MAX_PORT = 65_535
private val NUMERIC_ONLY_REGEX = Regex("^[0-9.]+$")

/** Port rules that are independent from hostname normalization. */
internal object HttpsOnlyPortRules {
    /** Returns the default port of [scheme]. */
    internal fun defaultPort(scheme: String): Int =
        if (scheme == "http") {
            HTTP_PORT
        } else {
            HTTPS_PORT
        }

    /** Returns whether [port] is inside the TCP port range. */
    internal fun isValidPort(port: Int): Boolean = port in 1..MAX_PORT

    /** Returns whether [host] contains only digits and dots but is not a valid IPv4 literal. */
    internal fun isInvalidNumericHost(host: String): Boolean =
        NUMERIC_ONLY_REGEX.matches(host) && !HttpsOnlyHostRules.isIpv4(host)
}
