package com.onlasdan.nox.webview

/**
 * Stable diagnostic codes of HTTPS-only decisions.
 *
 * These codes never contain a URL, query, userinfo, header or exception. They
 * are safe to keep in local diagnostics and error details.
 */
public object HttpsOnlyCodes {
    /** A plain HTTP navigation was blocked by the opt-in policy. */
    public const val HTTP_BLOCKED: String = "https_only_http_blocked"

    /** The URL carried userinfo, which is rejected instead of repaired. */
    public const val USERINFO: String = "https_only_userinfo"

    /** The URL could not be validated, so it was not loaded. */
    public const val MALFORMED: String = "https_only_malformed"

    /** A scheme that must never be loaded in the WebView was rejected. */
    public const val DANGEROUS_SCHEME: String = "https_only_dangerous_scheme"

    /** A redirect chain exceeded its hop budget or revisited a URL. */
    public const val REDIRECT_LOOP: String = "https_only_redirect_loop"

    /** Returns the stable code of a [HttpsOnlyBlockReason]. */
    internal fun codeFor(reason: HttpsOnlyBlockReason): String =
        when (reason) {
            HttpsOnlyBlockReason.HTTP_BLOCKED -> HTTP_BLOCKED
            HttpsOnlyBlockReason.USERINFO -> USERINFO
            HttpsOnlyBlockReason.MALFORMED -> MALFORMED
            HttpsOnlyBlockReason.DANGEROUS_SCHEME -> DANGEROUS_SCHEME
            HttpsOnlyBlockReason.REDIRECT_LOOP -> REDIRECT_LOOP
        }
}
