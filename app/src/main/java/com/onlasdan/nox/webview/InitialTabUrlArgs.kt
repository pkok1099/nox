package com.onlasdan.nox.webview

import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab

/** Inputs of the first URL load of a newly created tab WebView. */
internal data class InitialTabUrlArgs(
    /** The destination WebView. */
    val webView: WebView,
    /** The tab owning the WebView. */
    val tab: BrowserTab,
    /** The effective settings. */
    val settings: NoxSettings,
    /** The pool state. */
    val state: WebViewPoolState,
    /** The callbacks that receive blocked-page events. */
    val callbacks: WebViewCallbacks,
)

/** Loads the initial tab URL through the HTTPS-only policy when the tab needs one. */
internal fun loadInitialTabUrlIfNeeded(args: InitialTabUrlArgs) {
    val shouldLoad = !args.tab.isHomepage && args.tab.url.isNotBlank() && args.tab.url != ABOUT_BLANK_URL
    if (!shouldLoad) {
        return
    }
    val decision =
        loadUrlWithPrivacyHeaders(
            PrivacyLoadRequest(
                webView = args.webView,
                url = args.tab.url,
                settings = args.settings,
                state = args.state,
                tabId = args.tab.id,
                clearNavigation = true,
            ),
        )
    if (decision is HttpsOnlyDecision.Block) {
        HttpsOnlyEnforcement.reportBlocked(
            callbacks = args.callbacks,
            tabId = args.tab.id,
            block = HttpsOnlyEnforcement.blockInfo(args.tab.url, decision.reason),
        )
    }
}
