package com.onlasdan.nox.webview

import android.webkit.WebView

/** Inputs of the shared policy-navigation base. */
internal data class PolicyBaseArgs(
    /** The pool state. */
    val state: WebViewPoolState,
    /** The pool callbacks. */
    val callbacks: WebViewCallbacks,
    /** The tab id. */
    val tabId: Long,
    /** The destination WebView. */
    val webView: WebView,
)

/** Reports a blocked navigation of this base to its callbacks. */
internal fun PolicyNavigationBase.reportBlocked(url: String, reason: HttpsOnlyBlockReason) {
    HttpsOnlyEnforcement.reportBlocked(callbacks, tabId, HttpsOnlyEnforcement.blockInfo(url, reason))
}

/** Builds the shared policy-navigation base from the controller wiring. */
internal fun policyBase(args: PolicyBaseArgs): PolicyNavigationBase =
    PolicyNavigationBase(
        webView = args.webView,
        tabId = args.tabId,
        settings = args.state.currentSettings,
        state = args.state,
        callbacks = args.callbacks,
    )

/** Builds the policy base for a controller-level tab load. */
internal fun policyBaseForLoad(args: TabLoadArgs, webView: WebView): PolicyNavigationBase =
    policyBase(
        PolicyBaseArgs(
            state = args.deps.state,
            callbacks = args.deps.callbacks,
            tabId = args.tab.id,
            webView = webView,
        ),
    )

/** Builds the page-clear inputs for a controller-level tab load. */
internal fun clearArgsForLoad(args: TabLoadArgs, webView: WebView): PageClearArgs =
    PageClearArgs(
        webView = webView,
        tabId = args.tab.id,
        url = args.url,
        settings = args.settings,
        state = args.deps.state,
    )

/** Builds the policy base for a history navigation. */
internal fun policyBaseForHistory(args: HistoryPolicyNavigationArgs, webView: WebView): PolicyNavigationBase =
    policyBase(
        PolicyBaseArgs(
            state = args.state,
            callbacks = args.callbacks,
            tabId = args.tabId,
            webView = webView,
        ),
    )

/** Builds the populated history-navigation inputs. */
internal fun historyNavigateArgs(args: HistoryPolicyNavigationArgs, webView: WebView): HistoryNavigateArgs =
    HistoryNavigateArgs(
        tabId = args.tabId,
        webView = webView,
        isIncognito = !webView.settings.domStorageEnabled,
        withoutReloading = args.withoutReloading,
        forward = args.forward,
        settingsApplier = args.settingsApplier,
        reload = args.reload,
    )
