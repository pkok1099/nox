package com.onlasdan.nox.webview

import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings

internal fun loadUrlWithPrivacyHeaders(
    webView: WebView,
    url: String,
    settings: NoxSettings,
) {
    if (url.startsWith("file://")) {
        webView.loadUrl(url)
        return
    }
    val headers = privacyHeaders(settings)
    if (headers.isEmpty()) {
        webView.loadUrl(url)
    } else {
        webView.loadUrl(url, headers)
    }
}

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
