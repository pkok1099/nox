package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.onlasdan.nox.ui.state.BrowserTab

/** Inputs of one HTTPS-only request-interceptor decision. */
internal data class HttpsOnlyRequestArgs(
    /** The tab requesting the resource. */
    val tab: BrowserTab,
    /** The raw resource request. */
    val request: WebResourceRequest,
    /** The parsed target URI. */
    val uri: Uri,
    /** The pool state holding the top-level and once state. */
    val state: WebViewPoolState,
)

/** Applies the HTTPS-only policy to `shouldInterceptRequest` without ad-block side effects. */
internal object HttpsOnlyRequestGate {
    /** Returns whether the request must be replaced with a blocked response. */
    internal fun shouldBlock(args: HttpsOnlyRequestArgs): Boolean {
        val context =
            HttpsOnlyContext(
                settings = args.state.currentSettings,
                onceOrigins = args.state.onceOriginsFor(args.tab.id),
            )
        return if (args.request.isForMainFrame) {
            HttpsOnlyEnforcement.shouldBlockMainFrame(args.uri.toString(), context)
        } else {
            val topLevelUrl = args.state.topLevelUrls[args.tab.id] ?: args.tab.url
            HttpsOnlyEnforcement.shouldBlockSubresource(args.uri.toString(), topLevelUrl, context)
        }
    }

    /** Builds the synthetic blocked response for a request refused by HTTPS-only. */
    internal fun blockedResponse(args: HttpsOnlyRequestArgs): WebResourceResponse {
        val accept =
            args.request.requestHeaders["Accept"]
                .orEmpty()
                .lowercase()
        val resourceType =
            ResourceClassifier.classifyResourceType(
                url = args.uri.toString(),
                accept = accept,
                isMainFrame = args.request.isForMainFrame,
            )
        return AdBlockResponseFactory.buildBlockedResponse(resourceType)
    }
}
