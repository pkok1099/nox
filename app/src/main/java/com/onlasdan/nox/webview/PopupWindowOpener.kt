package com.onlasdan.nox.webview

import android.annotation.SuppressLint
import android.content.Context
import android.os.Message
import android.webkit.WebSettings
import android.webkit.WebView
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.ui.state.BrowserTab

/** Opens popup windows for a tab, either directly or through a temporary WebView. */
internal class PopupWindowOpener(
    private val tab: BrowserTab,
    private val context: Context,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    private var dispatched = false
    private var tempWebView: WebView? = null
    private var cleanupRunnable: Runnable? = null

    /** Handles a new-window request, returning true when it was consumed. */
    internal fun handleCreateWindow(
        view: WebView?,
        isUserGesture: Boolean,
        resultMsg: Message?,
    ): Boolean {
        val currentDomain = state.tabDomains[tab.id] ?: tab.domain
        val siteCfg = state.currentSettings.effectiveSiteConfigFor(currentDomain)
        val hitUrl = extractPopupHitUrl(view)
        val transport = resultMsg?.obj as? WebView.WebViewTransport
        return when {
            siteCfg.popupsMode == PERMISSION_LABEL_BLOCKED -> {
                requestPopupWindow("", isUserGesture, siteCfg.popupsMode)
                false
            }

            hitUrl != null && isUserGesture -> {
                requestPopupWindow(hitUrl, true, siteCfg.popupsMode)
                false
            }

            transport == null -> {
                false
            }

            else -> {
                transport.webView = createPopupWebView(isUserGesture, siteCfg)
                resultMsg.sendToTarget()
                true
            }
        }
    }

    /** Returns the tapped link URL of a new-window request, or null. */
    private fun extractPopupHitUrl(view: WebView?): String? =
        view?.hitTestResult?.extra?.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        }

    /** Forwards a popup request to the UI callbacks after applying the HTTPS-only policy. */
    private fun requestPopupWindow(
        url: String,
        isUserGesture: Boolean,
        popupsMode: String,
    ) {
        val resolvedUrl = resolvePopupUrl(url) ?: return
        callbacks.onCreateWindowRequested(
            sourceTabId = tab.id,
            isIncognito = tab.isIncognito,
            url = resolvedUrl,
            isUserGesture = isUserGesture,
            popupsMode = popupsMode,
        )
    }

    /** Returns the policy-approved popup URL, or null when HTTPS-only blocked it. */
    internal fun resolvePopupUrl(url: String): String? {
        val settings = state.currentSettings
        if (url.isBlank() || !settings.privacy.httpsOnly) {
            return url
        }
        return when (val decision = HttpsOnlyPolicy.evaluate(url, HttpsOnlyContext(settings = settings))) {
            is HttpsOnlyDecision.Block -> {
                HttpsOnlyEnforcement.reportBlocked(
                    callbacks = callbacks,
                    tabId = tab.id,
                    block = HttpsOnlyEnforcement.blockInfo(url, decision.reason),
                )
                null
            }

            is HttpsOnlyDecision.Allow -> {
                decision.url
            }

            HttpsOnlyDecision.PassThrough -> {
                url
            }
        }
    }

    /** Creates the temporary WebView that captures a popup's target URL. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun createPopupWebView(isUserGesture: Boolean, siteCfg: SiteConfig): WebView {
        val temp = WebView(context)
        tempWebView = temp
        temp.settings.javaScriptEnabled = siteCfg.javascriptAllowed
        if (state.currentSettings.privacy.httpsOnly) {
            temp.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        val cleanup =
            Runnable {
                if (!dispatched) {
                    dispatched = true
                    destroyTempWebView()
                }
            }
        scheduleCleanup(cleanup)
        temp.webViewClient =
            PopupCaptureWebViewClient(
                opener = this,
                state = state,
                isUserGesture = isUserGesture,
                popupsMode = siteCfg.popupsMode,
            )
        return temp
    }

    private fun scheduleCleanup(cleanup: Runnable) {
        cleanupRunnable = cleanup
        state.mainHandler.postDelayed(cleanup, CLEANUP_DELAY_MS)
    }

    /** Returns whether a popup URL has not been dispatched yet and is usable. */
    internal fun shouldDispatchPopupUrl(targetUrl: String): Boolean = !dispatched && targetUrl.isNotBlank()

    /** Reports a popup URL once and destroys the temporary WebView. */
    internal fun dispatchPopupUrl(
        targetUrl: String,
        isUserGesture: Boolean,
        popupsMode: String,
    ) {
        dispatched = true
        cleanupRunnable?.let { state.mainHandler.removeCallbacks(it) }
        requestPopupWindow(targetUrl, isUserGesture, popupsMode)
        destroyTempWebView()
    }

    /** Stops and destroys the temporary popup WebView, if any. */
    internal fun destroyTempWebView() {
        try {
            tempWebView?.stopLoading()
            tempWebView?.destroy()
        } catch (_: Throwable) {
        }
    }
}
