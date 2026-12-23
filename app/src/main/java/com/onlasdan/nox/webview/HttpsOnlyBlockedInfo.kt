package com.onlasdan.nox.webview

/**
 * Safe metadata of a navigation blocked by HTTPS-only.
 *
 * [code] is a stable diagnostic code and [url] is kept only in memory for an
 * explicit user retry. Neither is written to settings, backup or diagnostics.
 */
public data class HttpsOnlyBlockedInfo(
    /** The stable diagnostic code of the block. */
    public val code: String,
    /** The blocked URL, kept only for an explicit user retry. */
    public val url: String,
    /** The canonical blocked host, or empty when unavailable. */
    public val host: String,
    /** The blocked port, or zero when unavailable. */
    public val port: Int,
)
