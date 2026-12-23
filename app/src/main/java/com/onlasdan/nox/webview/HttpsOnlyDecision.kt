package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.NoxSettings

/** Settings plus the ephemeral once-only origins of one policy evaluation. */
internal data class HttpsOnlyContext(
    /** The effective settings whose HTTPS-only and allowlist fields apply. */
    val settings: NoxSettings,
    /** The ephemeral once-only origins of the current tab. */
    val onceOrigins: Set<String> = emptySet(),
)

/** Inputs of one HTTP subresource decision. */
internal data class HttpsOnlySubresourceInput(
    /** The requested subresource URL. */
    val url: String,
    /** The validated subresource target. */
    val target: ParsedWebUrl,
    /** The validated HTTP origin of the top-level page. */
    val top: HttpsOnlyOrigin,
)

/** How an allowed main-frame navigation is actually transported. */
internal enum class HttpsOnlyTransport {
    /** The URL is loaded over HTTPS. */
    HTTPS,

    /** Plain HTTP is allowed because the exact origin is allowlisted. */
    HTTP_ALLOWLISTED,

    /** Plain HTTP is allowed once by an ephemeral user action. */
    HTTP_ONCE,
}

/** Why the HTTPS-only policy refused a navigation. */
internal enum class HttpsOnlyBlockReason {
    /** A plain HTTP navigation is not allowlisted and cannot be upgraded safely. */
    HTTP_BLOCKED,

    /** The URL carries userinfo that would be sent or persisted. */
    USERINFO,

    /** The URL is not a valid HTTP(S) address. */
    MALFORMED,

    /** The scheme is one that the WebView must never load. */
    DANGEROUS_SCHEME,

    /** A redirect chain looped or exceeded its hop budget. */
    REDIRECT_LOOP,
}

/** Result of evaluating one URL under the HTTPS-only policy. */
internal sealed interface HttpsOnlyDecision {
    /** The navigation may continue with [url] over [transport]. */
    data class Allow(
        val url: String,
        val transport: HttpsOnlyTransport,
    ) : HttpsOnlyDecision

    /** The navigation must stop for [reason]. */
    data class Block(val reason: HttpsOnlyBlockReason) : HttpsOnlyDecision

    /** The policy does not apply (disabled, or a non-web scheme that is allowed as before). */
    data object PassThrough : HttpsOnlyDecision
}
