package com.onlasdan.nox.webview

import android.webkit.WebView

/** Inputs of one policy-checked back/forward navigation. */
internal data class HistoryPolicyNavigationArgs(
    /** The pool state. */
    val state: WebViewPoolState,
    /** The pool callbacks. */
    val callbacks: WebViewCallbacks,
    /** The settings applier used for cache mode. */
    val settingsApplier: WebViewSettingsApplier,
    /** The tab id. */
    val tabId: Long,
    /** Whether the WebView must not reload after the history jump. */
    val withoutReloading: Boolean = true,
    /** Whether to move forward instead of back. */
    val forward: Boolean = false,
    /** Schedules the policy-checked reload after the history jump. */
    val reload: (Long) -> Unit,
)

/** Returns the URL of the history entry [offset] positions from the current one. */
internal fun historyTarget(
    wv: WebView,
    offset: Int,
    canNavigate: Boolean,
): String? {
    if (!canNavigate) {
        return null
    }
    val history = wv.copyBackForwardList()
    return history.getItemAtIndex(history.currentIndex + offset)?.url
}

/** Navigates one history entry after applying the policy and cache mode. */
internal fun navigateHistory(args: HistoryNavigateArgs) {
    args.webView.settings.cacheMode =
        if (args.withoutReloading && !args.isIncognito) {
            android.webkit.WebSettings.LOAD_CACHE_ELSE_NETWORK
        } else {
            args.settingsApplier.resolveCacheMode(args.webView.context, args.isIncognito)
        }
    if (args.forward) {
        args.webView.goForward()
    } else {
        args.webView.goBack()
    }
    if (!args.withoutReloading) {
        args.webView.postDelayed({ args.reload(args.tabId) }, RELOAD_DELAY_MS)
    } else {
        args.webView.postDelayed({
            args.webView.settings.cacheMode =
                args.settingsApplier.resolveCacheMode(args.webView.context, args.isIncognito)
        }, CACHE_MODE_RESTORE_DELAY_MS)
    }
}

/** Evaluates and performs one back/forward navigation, failing closed when blocked. */
internal fun navigateHistoryWithPolicy(args: HistoryPolicyNavigationArgs): Boolean {
    val wv = args.state.views[args.tabId] ?: return false
    val canNavigate =
        if (args.forward) {
            wv.canGoForward()
        } else {
            wv.canGoBack()
        }
    val offset =
        if (args.forward) {
            1
        } else {
            -1
        }
    val target = historyTarget(wv = wv, offset = offset, canNavigate = canNavigate)
    val base = policyBaseForHistory(args, wv)
    val allowed = target == null || WebViewHttpsOnlyNavigation.history(base, target)
    return if (canNavigate && allowed) {
        navigateHistory(historyNavigateArgs(args, wv))
        true
    } else {
        false
    }
}
