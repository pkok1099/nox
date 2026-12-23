package com.onlasdan.nox.webview

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/** Builds a [WebViewCallbacks] delegate that ignores every callback. */
internal fun noOpHttpsOnlyNavigationCallbacks(): WebViewCallbacks {
    val handler =
        InvocationHandler { _, method, _ ->
            if (method.returnType == Boolean::class.javaPrimitiveType) {
                false
            } else {
                null
            }
        }
    return Proxy.newProxyInstance(
        WebViewCallbacks::class.java.classLoader,
        arrayOf(WebViewCallbacks::class.java),
        handler,
    ) as WebViewCallbacks
}

/** Records only the HTTPS-only callbacks asserted by the navigation regression tests. */
internal class RecordingHttpsOnlyCallbacks : WebViewCallbacks by noOpHttpsOnlyNavigationCallbacks() {
    val blocked: MutableList<HttpsOnlyBlockedInfo> = mutableListOf()
    val upgradeFailures: MutableList<Pair<Long, String?>> = mutableListOf()

    override fun onHttpsOnlyBlocked(tabId: Long, block: HttpsOnlyBlockedInfo) {
        blocked.add(block)
    }

    override fun onHttpsOnlyUpgradeFailed(tabId: Long, originalHttpUrl: String?) {
        upgradeFailures.add(tabId to originalHttpUrl)
    }
}

/** Minimal [WebResourceRequest] with configurable frame/redirect flags for policy tests. */
internal class FakeHttpsOnlyRequest(
    private val url: String,
    private val mainFrame: Boolean,
    private val redirect: Boolean = false,
    private val accept: String = "",
) : WebResourceRequest {
    override fun getUrl(): Uri = Uri.parse(url)

    override fun isForMainFrame(): Boolean = mainFrame

    override fun isRedirect(): Boolean = redirect

    override fun hasGesture(): Boolean = false

    override fun getMethod(): String = "GET"

    override fun getRequestHeaders(): Map<String, String> = mapOf("Accept" to accept)
}

/** Builds a fake request for main-frame, redirect and subresource policy tests. */
internal fun fakeHttpsOnlyRequest(
    url: String,
    mainFrame: Boolean = false,
    redirect: Boolean = false,
    accept: String = "",
): WebResourceRequest = FakeHttpsOnlyRequest(url = url, mainFrame = mainFrame, redirect = redirect, accept = accept)

/** Runs posted policy replacement loads immediately instead of waiting for view attachment. */
internal class ImmediatePostWebView(context: Context) : WebView(context) {
    override fun post(action: Runnable): Boolean {
        action.run()
        return true
    }
}
