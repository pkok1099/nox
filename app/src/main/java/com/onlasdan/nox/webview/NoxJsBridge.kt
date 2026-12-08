package com.onlasdan.nox.webview

import android.webkit.JavascriptInterface
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.SniffedCategory
import org.json.JSONArray
import org.json.JSONObject

/** JavaScript bridge installed on a tab's WebView. */
internal class NoxJsBridge(
    private val tabId: Long,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    @JavascriptInterface
    fun onMarkAdSelector(
        token: String,
        domain: String,
        selector: String,
    ) {
        if (!state.isValidBridgeToken(tabId, token)) {
            return
        }
        if (domain.isNotBlank() && selector.isNotBlank()) {
            state.mainHandler.post {
                callbacks.onAdElementMarked(domain.lowercase(), selector.trim())
            }
        }
    }

    @JavascriptInterface
    fun onFormCredentials(
        token: String,
        url: String,
        username: String,
        password: String = "",
    ) {
        if (!state.isValidBridgeToken(tabId, token)) {
            return
        }
        if (password.isBlank()) {
            return
        }
        val dom = UrlHelper.extractDomain(url).lowercase()
        if (dom.isBlank()) {
            return
        }
        state.mainHandler.post {
            callbacks.onPasswordFormSubmitted(dom, url, username.trim(), password)
        }
    }

    @JavascriptInterface
    fun onDomMediaBatch(token: String, jsonArrayStr: String) {
        if (!state.isValidBridgeToken(tabId, token)) {
            return
        }
        try {
            val arr = JSONArray(jsonArrayStr)
            for (i in 0 until arr.length()) {
                reportDomMediaItem(arr.getJSONObject(i))
            }
        } catch (_: Throwable) {
        }
    }

    /** Reports one scanned DOM media item to the UI callbacks. */
    private fun reportDomMediaItem(obj: JSONObject) {
        val url = obj.optString("url")
        val kind = obj.optString("kind")
        val title = obj.optString("title").ifBlank { url.substringAfterLast('/').substringBefore('?') }
        val isHttpUrl = url.startsWith("http://") || url.startsWith(HTTPS_SCHEME_PREFIX)
        if (!isHttpUrl) {
            return
        }
        val cat =
            when (kind) {
                "video" -> SniffedCategory.VIDEO
                "audio" -> SniffedCategory.AUDIO
                "image" -> SniffedCategory.IMAGE
                else -> SniffedCategory.OTHER
            }
        state.mainHandler.post {
            callbacks.onResourceSniffed(tabId, url, title, cat, kind)
        }
    }
}
