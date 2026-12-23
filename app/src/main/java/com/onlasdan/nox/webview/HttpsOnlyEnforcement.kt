package com.onlasdan.nox.webview

import com.onlasdan.nox.data.model.NoxSettings

private const val HTTPS_SCHEME = "https"

/** Translates the pure HTTPS-only policy into fail-closed WebView decisions. */
internal object HttpsOnlyEnforcement {
    /**
     * Returns whether a main-frame request must be stopped here because it is blocked
     * or would need an upgrade the request interceptor cannot perform safely.
     */
    internal fun shouldBlockMainFrame(url: String, context: HttpsOnlyContext): Boolean {
        if (!context.settings.privacy.httpsOnly) {
            return false
        }
        return blocksOrNeedsUpgrade(HttpsOnlyPolicy.evaluate(url, context), url)
    }

    /** Returns whether an HTTP subresource must be blocked for the given top-level page. */
    internal fun shouldBlockSubresource(
        url: String,
        topLevelUrl: String?,
        context: HttpsOnlyContext,
    ): Boolean {
        if (!context.settings.privacy.httpsOnly) {
            return false
        }
        return HttpsOnlyPolicy.evaluateSubresource(url, topLevelUrl, context) is HttpsOnlyDecision.Block
    }

    /**
     * Returns whether a service-worker request must be blocked. Service workers cannot
     * be upgraded from here, so an upgrade decision fails closed.
     */
    internal fun shouldBlockServiceWorkerRequest(url: String, settings: NoxSettings): Boolean {
        if (!settings.privacy.httpsOnly) {
            return false
        }
        return blocksOrNeedsUpgrade(
            HttpsOnlyPolicy.evaluate(url, HttpsOnlyContext(settings = settings)),
            url,
        )
    }

    /** Returns whether TLS warnings may be bypassed under the current settings. */
    internal fun allowTlsBypass(settings: NoxSettings): Boolean =
        settings.advanced.ignoreSslWarnings && !settings.privacy.httpsOnly

    /** Returns whether an insecure permission origin may prompt while HTTPS-only is enabled. */
    internal fun allowsInsecurePermissionOrigin(origin: String?, settings: NoxSettings): Boolean {
        if (!settings.privacy.httpsOnly) {
            return true
        }
        return HttpsOnlyUrlParser.scheme(origin.orEmpty()) == HTTPS_SCHEME
    }

    /** Builds the safe blocked-navigation metadata of [url]. */
    internal fun blockInfo(url: String, reason: HttpsOnlyBlockReason): HttpsOnlyBlockedInfo {
        val origin = HttpsOnlyOrigins.httpOrigin(url)
        return HttpsOnlyBlockedInfo(
            code = HttpsOnlyCodes.codeFor(reason),
            url = url,
            host = origin?.host.orEmpty(),
            port = origin?.port ?: 0,
        )
    }

    /** Reports one blocked navigation to the page callbacks with only safe origin fields. */
    internal fun reportBlocked(
        callbacks: WebViewCallbacks,
        tabId: Long,
        block: HttpsOnlyBlockedInfo,
    ) {
        callbacks.onHttpsOnlyBlocked(tabId = tabId, block = block)
    }

    private fun blocksOrNeedsUpgrade(decision: HttpsOnlyDecision, url: String): Boolean =
        when (decision) {
            is HttpsOnlyDecision.Block -> true
            is HttpsOnlyDecision.Allow -> decision.url != url
            HttpsOnlyDecision.PassThrough -> false
        }
}
