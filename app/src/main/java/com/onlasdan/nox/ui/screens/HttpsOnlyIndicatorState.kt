package com.onlasdan.nox.ui.screens

/** The honest connection state shown in the address bar and page info. */
internal enum class HttpsOnlyIndicatorState {
    /** A normal HTTPS page with no TLS bypass. */
    HTTPS,

    /** An HTTP page whose exact origin is on the allowlist. */
    HTTP_ALLOWLISTED,

    /** An HTTP page that is not allowlisted (including a one-time grant). */
    HTTP_INSECURE,

    /** The current tab was blocked by HTTPS-only. */
    BLOCKED,

    /** An HTTP to HTTPS upgrade failed its TLS check. */
    UPGRADE_FAILED,

    /** An HTTPS page whose TLS warnings are being ignored. */
    SSL_BYPASS,

    /** An HTTPS page whose TLS bypass is disabled because HTTPS-only is on. */
    SSL_BYPASS_BLOCKED,
}
