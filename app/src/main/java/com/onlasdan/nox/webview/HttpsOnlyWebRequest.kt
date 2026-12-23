package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import com.onlasdan.nox.ui.state.BrowserTab

/** Inputs of the complete web-scheme override, including tracking cleanup. */
internal data class HttpsOnlyWebRequest(
    /** The tab requesting the navigation. */
    val tab: BrowserTab,
    /** The WebView that may receive a replacement load. */
    val view: WebView? = null,
    /** The raw navigation request. */
    val request: WebResourceRequest? = null,
    /** The target URI. */
    val uri: Uri? = null,
    /** The lowercased target scheme. */
    val scheme: String? = null,
    /** Whether the site config blocks this redirect. */
    val redirectsBlocked: Boolean = false,
    /** The tracking-cleaned target URI. */
    val cleanedUri: Uri? = null,
    /** The pool state holding ephemeral navigation state. */
    val state: WebViewPoolState,
    /** The callbacks that receive blocked-page events. */
    val callbacks: WebViewCallbacks,
)

/**
 * Handles one web-scheme navigation at `shouldOverrideUrlLoading`: HTTPS-only policy,
 * tracking cleanup, and replacement loads with privacy headers.
 *
 * Returns null when the existing scheme dispatch should continue.
 */
internal fun handleWebUrlLoading(args: HttpsOnlyWebRequest): Boolean? {
    val targetUri = args.cleanedUri ?: args.uri
    val handled = handlePolicyOverride(args, targetUri)
    return if (handled != null) {
        handled
    } else {
        loadCleanedRedirect(args, targetUri)
    }
}

private fun handlePolicyOverride(args: HttpsOnlyWebRequest, targetUri: Uri?): Boolean? {
    val uri = args.uri
    return when {
        !HttpsOnlyUrlParser.isWebScheme(args.scheme) -> {
            null
        }

        uri == null || targetUri == null -> {
            null
        }

        else -> {
            HttpsOnlyUrlOverride.handle(
                args = args.toOverrideArgs(uri),
                cleanedUri = targetUri,
            )
        }
    }
}

private fun HttpsOnlyWebRequest.toOverrideArgs(uri: Uri): HttpsOnlyOverrideArgs =
    HttpsOnlyOverrideArgs(
        tab = tab,
        view = view,
        request = request,
        uri = uri,
        state = state,
        callbacks = callbacks,
        redirectsBlocked = redirectsBlocked,
    )

private fun loadCleanedRedirect(args: HttpsOnlyWebRequest, targetUri: Uri?): Boolean? {
    val cleaned = args.cleanedUri
    val original = args.uri
    return when {
        cleaned == null || original == null -> {
            null
        }

        cleaned.toString() == original.toString() -> {
            null
        }

        else -> {
            postCleanedRedirect(args, targetUri)
            true
        }
    }
}

private fun postCleanedRedirect(args: HttpsOnlyWebRequest, targetUri: Uri?) {
    args.view?.post {
        loadUrlWithPrivacyHeaders(
            PrivacyLoadRequest(
                webView = args.view,
                url = targetUri.toString(),
                settings = args.state.currentSettings,
                state = args.state,
                tabId = args.tab.id,
                clearNavigation = false,
            ),
        )
    }
}
