package com.onlasdan.nox.webview

import android.graphics.Bitmap
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

/** WebViewClient of the temporary popup-capture WebView. */
internal class PopupCaptureWebViewClient(
    private val opener: PopupWindowOpener,
    private val state: WebViewPoolState,
    private val isUserGesture: Boolean,
    private val popupsMode: String,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(v: WebView?, request: WebResourceRequest?): Boolean {
        val targetUrl = request?.url?.toString().orEmpty()
        if (opener.shouldDispatchPopupUrl(targetUrl)) {
            opener.resolvePopupUrl(targetUrl)?.let { dispatch(it) }
        }
        return true
    }

    override fun shouldInterceptRequest(v: WebView?, request: WebResourceRequest?): WebResourceResponse? =
        popupBlockedResponse(request = request, topLevelUrl = v?.url, state = state)

    override fun onPageStarted(
        v: WebView?,
        url: String?,
        favicon: Bitmap?,
    ) {
        val targetUrl = url.orEmpty()
        if (opener.shouldDispatchPopupUrl(targetUrl) && targetUrl != ABOUT_BLANK_URL) {
            opener.resolvePopupUrl(targetUrl)?.let { dispatch(it) }
        }
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        opener.destroyTempWebView()
        return true
    }

    private fun dispatch(targetUrl: String) {
        opener.dispatchPopupUrl(targetUrl, isUserGesture, popupsMode)
    }
}

internal fun popupBlockedResponse(
    request: WebResourceRequest?,
    topLevelUrl: String?,
    state: WebViewPoolState,
): WebResourceResponse? {
    val settings = state.currentSettings
    return if (request == null || !settings.privacy.httpsOnly) {
        null
    } else {
        blockedPopupResponse(request = request, topLevelUrl = topLevelUrl, settings = settings)
    }
}

private fun blockedPopupResponse(
    request: WebResourceRequest,
    topLevelUrl: String?,
    settings: com.onlasdan.nox.data.model.NoxSettings,
): WebResourceResponse? {
    val url = request.url?.toString().orEmpty()
    val context = HttpsOnlyContext(settings = settings)
    val blocked =
        if (request.isForMainFrame) {
            HttpsOnlyEnforcement.shouldBlockMainFrame(url, context)
        } else {
            HttpsOnlyEnforcement.shouldBlockSubresource(url, topLevelUrl, context)
        }
    return if (blocked) {
        val accept = request.requestHeaders["Accept"].orEmpty().lowercase()
        AdBlockResponseFactory.buildBlockedResponse(
            ResourceClassifier.classifyResourceType(url, accept, request.isForMainFrame),
        )
    } else {
        null
    }
}
