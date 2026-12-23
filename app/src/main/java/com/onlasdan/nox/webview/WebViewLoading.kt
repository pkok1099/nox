package com.onlasdan.nox.webview

import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Loads [PrivacyLoadRequest.url] after applying the HTTPS-only policy and privacy headers.
 *
 * This is the only production sink for WebView main-frame loads that are not
 * already validated history/reload operations. It never fetches or repairs a URL.
 */
internal fun loadUrlWithPrivacyHeaders(request: PrivacyLoadRequest): HttpsOnlyDecision {
    if (request.clearNavigation) {
        request.state.beginTopLevelNavigation(request.tabId, request.onceOrigin)
    }
    val context =
        HttpsOnlyContext(
            settings = request.settings,
            onceOrigins = request.state.onceOriginsFor(request.tabId),
        )
    return applyDecision(request = request, decision = HttpsOnlyPolicy.evaluate(request.url, context))
}

/** Applies one evaluated policy decision to the WebView and its navigation state. */
private fun applyDecision(request: PrivacyLoadRequest, decision: HttpsOnlyDecision): HttpsOnlyDecision =
    when (decision) {
        is HttpsOnlyDecision.Block -> {
            decision
        }

        is HttpsOnlyDecision.Allow -> {
            if (decision.url != request.url) {
                request.state.recordUpgradedNavigation(
                    tabId = request.tabId,
                    originalHttpUrl = request.url,
                    upgradedUrl = decision.url,
                )
            }
            loadAllowed(request.webView, decision.url, request.settings)
            request.state.setTopLevelUrl(request.tabId, decision.url)
            decision
        }

        HttpsOnlyDecision.PassThrough -> {
            loadAllowed(request.webView, request.url, request.settings)
            request.state.setTopLevelUrl(request.tabId, request.url)
            decision
        }
    }

/** Loads an allowed URL, omitting privacy headers for local file/about loads. */
private fun loadAllowed(
    webView: WebView,
    url: String,
    settings: NoxSettings,
) {
    val headers = privacyHeaders(settings)
    if (isHeaderlessLocalUrl(url)) {
        webView.loadUrl(url)
    } else if (headers.isEmpty()) {
        webView.loadUrl(url)
    } else {
        webView.loadUrl(url, headers)
    }
}

/** Returns whether [url] is a local file/about URL that must not receive network headers. */
private fun isHeaderlessLocalUrl(url: String): Boolean = url.startsWith("file://") || url.startsWith("about:")

/** Builds the privacy headers for a URL load. */
internal fun privacyHeaders(settings: NoxSettings): Map<String, String> {
    val headers = mutableMapOf<String, String>()
    if (settings.privacy.doNotTrack) {
        headers["DNT"] = "1"
    }
    if (settings.privacy.doNotSellOrShareData) {
        headers["Sec-GPC"] = "1"
    }
    if (settings.advanced.saveData) {
        headers["Save-Data"] = "on"
    }
    return headers
}

internal fun syncNightModeCss(view: WebView?, enable: Boolean) {
    if (view == null) {
        return
    }
    val script =
        if (!enable) {
            NIGHT_MODE_OFF_JS
        } else {
            NIGHT_MODE_ON_JS
        }
    view.evaluateJavascript(script, null)
}
