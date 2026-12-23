package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import java.util.Locale

/** Inputs of the HTTPS-only override decision for one WebView navigation request. */
internal data class HttpsOnlyOverrideArgs(
    /** The tab requesting the navigation. */
    val tab: BrowserTab,
    /** The WebView that will receive a replacement load, if any. */
    val view: WebView?,
    /** The raw navigation request. */
    val request: WebResourceRequest?,
    /** The target URI. */
    val uri: Uri,
    /** The pool state holding ephemeral navigation state. */
    val state: WebViewPoolState,
    /** The callbacks that receive blocked-page events. */
    val callbacks: WebViewCallbacks,
    /** Whether the site config blocks this redirect. */
    val redirectsBlocked: Boolean = false,
)

/** Applies the HTTPS-only policy inside `shouldOverrideUrlLoading`. */
internal object HttpsOnlyUrlOverride {
    /**
     * Returns true when the request was consumed (blocked or replaced by a policy
     * load), false when the WebView may load it, or null when the policy does not
     * apply and the existing scheme/tracking handling should continue.
     */
    internal fun handle(args: HttpsOnlyOverrideArgs, cleanedUri: Uri): Boolean? {
        val settings = args.state.currentSettings
        val scheme = args.uri.scheme?.lowercase(Locale.ROOT)
        return when {
            !settings.privacy.httpsOnly -> null
            !HttpsOnlyUrlParser.isWebScheme(scheme) -> null
            args.request?.isRedirect == true && args.redirectsBlocked -> true
            args.request?.isForMainFrame == true -> handleMainFrame(args, cleanedUri, settings)
            else -> handleSubframe(args, cleanedUri, settings)
        }
    }

    private fun handleMainFrame(
        args: HttpsOnlyOverrideArgs,
        cleanedUri: Uri,
        settings: NoxSettings,
    ): Boolean? {
        val redirect = args.request?.isRedirect == true
        val started =
            if (redirect) {
                // A redirect may move the tab to another resource; only the
                // resource that was actually upgraded keeps its recovery URL.
                if (args.state.upgradeProvenanceFor(args.tab.id)?.matches(args.uri.toString()) == false) {
                    args.state.clearUpgradeProvenance(args.tab.id)
                }
                recordRedirect(args, cleanedUri)
            } else {
                args.state.beginTopLevelNavigation(
                    tabId = args.tab.id,
                    targetUrl = args.uri.toString(),
                )
                true
            }
        return if (started) {
            finishMainFrame(args, cleanedUri, settings)
        } else {
            blocked(args, args.uri.toString(), HttpsOnlyBlockReason.REDIRECT_LOOP)
        }
    }

    private fun finishMainFrame(
        args: HttpsOnlyOverrideArgs,
        cleanedUri: Uri,
        settings: NoxSettings,
    ): Boolean? {
        val context =
            HttpsOnlyContext(
                settings = settings,
                onceOrigins = args.state.onceOriginsFor(args.tab.id),
            )
        val original = HttpsOnlyPolicy.evaluate(args.uri.toString(), context)
        val cleaned =
            if (cleanedUri.toString() != args.uri.toString()) {
                HttpsOnlyPolicy.evaluate(cleanedUri.toString(), context)
            } else {
                original
            }
        return when {
            original is HttpsOnlyDecision.Block -> blocked(args, args.uri.toString(), original.reason)
            cleaned is HttpsOnlyDecision.Block -> blocked(args, cleanedUri.toString(), cleaned.reason)
            else -> loadOrContinue(args, cleaned, cleanedUri)
        }
    }

    private fun loadOrContinue(
        args: HttpsOnlyOverrideArgs,
        decision: HttpsOnlyDecision,
        cleanedUri: Uri,
    ): Boolean? {
        val cleanedUrl = cleanedUri.toString()
        return when (decision) {
            is HttpsOnlyDecision.Block -> {
                blocked(args, cleanedUrl, decision.reason)
            }

            is HttpsOnlyDecision.Allow -> {
                allowNavigation(args, decision, cleanedUrl)
            }

            HttpsOnlyDecision.PassThrough -> {
                args.state.setTopLevelUrl(args.tab.id, cleanedUrl)
                null
            }
        }
    }

    private fun allowNavigation(
        args: HttpsOnlyOverrideArgs,
        decision: HttpsOnlyDecision.Allow,
        cleanedUrl: String,
    ): Boolean? =
        if (decision.url == cleanedUrl) {
            args.state.setTopLevelUrl(args.tab.id, decision.url)
            null
        } else {
            if (args.view != null) {
                args.state.recordUpgradedNavigation(
                    tabId = args.tab.id,
                    originalHttpUrl = args.uri.toString(),
                    upgradedUrl = decision.url,
                )
            }
            postLoad(args, decision.url)
            true
        }

    private fun postLoad(args: HttpsOnlyOverrideArgs, url: String): Boolean {
        val view = args.view ?: return true
        view.post {
            loadUrlWithPrivacyHeaders(
                PrivacyLoadRequest(
                    webView = view,
                    url = url,
                    settings = args.state.currentSettings,
                    state = args.state,
                    tabId = args.tab.id,
                    clearNavigation = false,
                ),
            )
        }
        return true
    }

    private fun handleSubframe(
        args: HttpsOnlyOverrideArgs,
        cleanedUri: Uri,
        settings: NoxSettings,
    ): Boolean? {
        val topLevelUrl = args.state.topLevelUrls[args.tab.id] ?: args.tab.url
        val context =
            HttpsOnlyContext(
                settings = settings,
                onceOrigins = args.state.onceOriginsFor(args.tab.id),
            )
        val original = HttpsOnlyPolicy.evaluateSubresource(args.uri.toString(), topLevelUrl, context)
        val cleaned =
            if (cleanedUri.toString() != args.uri.toString()) {
                HttpsOnlyPolicy.evaluateSubresource(cleanedUri.toString(), topLevelUrl, context)
            } else {
                original
            }
        return when {
            original is HttpsOnlyDecision.Block -> true
            cleaned is HttpsOnlyDecision.Block -> true
            else -> null
        }
    }

    private fun recordRedirect(args: HttpsOnlyOverrideArgs, cleanedUri: Uri): Boolean {
        val key =
            HttpsOnlyOrigins.redirectKey(args.uri.toString())
                ?: HttpsOnlyOrigins.redirectKey(cleanedUri.toString())
        return if (key == null) {
            false
        } else {
            args.state.recordRedirect(args.tab.id, key)
        }
    }

    private fun blocked(
        args: HttpsOnlyOverrideArgs,
        url: String,
        reason: HttpsOnlyBlockReason,
    ): Boolean {
        HttpsOnlyEnforcement.reportBlocked(
            callbacks = args.callbacks,
            tabId = args.tab.id,
            block = HttpsOnlyEnforcement.blockInfo(url, reason),
        )
        return true
    }
}
