package com.onlasdan.nox.webview

import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab

/** Shared inputs of one policy-checked navigation of a tab WebView. */
internal data class PolicyNavigationBase(
    /** The destination WebView. */
    val webView: WebView,
    /** The tab owning the WebView. */
    val tabId: Long,
    /** The effective settings. */
    val settings: NoxSettings,
    /** The pool state holding ephemeral navigation state. */
    val state: WebViewPoolState,
    /** The callbacks that receive blocked-page events. */
    val callbacks: WebViewCallbacks,
)

/** Inputs of one top-level policy-checked load. */
internal data class PolicyLoadArgs(
    /** The shared navigation inputs. */
    val base: PolicyNavigationBase,
    /** The target URL. */
    val url: String,
    /** Whether the load starts a new navigation chain. */
    val clearNavigation: Boolean = true,
    /** The ephemeral origin allowed for this one load, if any. */
    val onceOrigin: String? = null,
)

/** Inputs of the internal about:blank page clear before a new top-level load. */
internal data class PageClearArgs(
    /** The destination WebView. */
    val webView: WebView,
    /** The tab owning the WebView. */
    val tabId: Long,
    /** The URL that will be loaded next. */
    val url: String,
    /** The effective settings. */
    val settings: NoxSettings,
    /** The pool state holding ephemeral navigation state. */
    val state: WebViewPoolState,
)

/** Controller wiring passed to top-level navigation helpers. */
internal data class NavigationDeps(
    /** The pool state. */
    val state: WebViewPoolState,
    /** The callbacks of the pool. */
    val callbacks: WebViewCallbacks,
    /** The settings applier used for cache mode. */
    val settingsApplier: WebViewSettingsApplier,
    /** The tab lifecycle surface. */
    val tabs: WebViewPoolTabs,
)

/** Inputs of one controller-level load through the HTTPS-only policy. */
internal data class TabLoadArgs(
    /** The controller wiring. */
    val deps: NavigationDeps,
    /** The tab receiving the load. */
    val tab: BrowserTab,
    /** The target URL. */
    val url: String,
    /** The effective settings. */
    val settings: NoxSettings,
    /** The ephemeral origin allowed for this one load, if any. */
    val onceOrigin: String? = null,
)

/** Inputs of one back/forward navigation. */
internal data class HistoryNavigateArgs(
    /** The tab id. */
    val tabId: Long,
    /** The WebView performing the navigation. */
    val webView: WebView,
    /** Whether the tab is incognito. */
    val isIncognito: Boolean = false,
    /** Whether the WebView must not reload after the history jump. */
    val withoutReloading: Boolean = true,
    /** Whether to move forward instead of back. */
    val forward: Boolean = false,
    /** The settings applier used for cache mode. */
    val settingsApplier: WebViewSettingsApplier,
    /** Schedules the policy-checked reload after the history jump. */
    val reload: (Long) -> Unit,
)

/** Policy-checked navigation helpers shared by the navigation controller. */
internal object WebViewHttpsOnlyNavigation {
    /** Loads one top-level URL through the policy, reporting a block. Returns false when blocked. */
    internal fun load(args: PolicyLoadArgs): Boolean {
        val decision =
            loadUrlWithPrivacyHeaders(
                PrivacyLoadRequest(
                    webView = args.base.webView,
                    url = args.url,
                    settings = args.base.settings,
                    state = args.base.state,
                    tabId = args.base.tabId,
                    clearNavigation = args.clearNavigation,
                    onceOrigin = args.onceOrigin,
                ),
            )
        return if (decision is HttpsOnlyDecision.Block) {
            args.base.reportBlocked(args.url, decision.reason)
            false
        } else {
            true
        }
    }

    /** Loads a new tab through the same controller path, including its first URL. */
    internal fun loadTab(args: TabLoadArgs) {
        val wv = args.deps.tabs.getOrCreateWebView(args.tab, args.settings)
        val base = policyBaseForLoad(args, wv)
        wv.onResume()
        wv.settings.cacheMode = args.deps.settingsApplier.resolveCacheMode(wv.context, args.tab.isIncognito)
        clearPreviousPageIfNeeded(clearArgsForLoad(args, wv))
        load(
            PolicyLoadArgs(
                base = base,
                url = args.url,
                clearNavigation = true,
                onceOrigin = args.onceOrigin,
            ),
        )
    }

    /** Reloads the current URL after re-evaluating it under the policy. */
    internal fun reload(args: PolicyNavigationBase): Boolean {
        val currentUrl = args.webView.url
        val decision = evaluateNow(args, currentUrl.orEmpty())
        return applyReload(args, currentUrl, decision)
    }

    /**
     * Evaluates a back/forward history target. Returns true when the WebView may
     * navigate to the history entry; a safe upgrade is loaded instead and returns false.
     */
    internal fun history(args: PolicyNavigationBase, targetUrl: String): Boolean {
        val decision = evaluateNow(args, targetUrl)
        return applyHistory(args, targetUrl, decision)
    }

    /** Clears the previous page with about:blank through the same policy-aware loader. */
    internal fun clearPreviousPageIfNeeded(args: PageClearArgs) {
        val currentUrl = args.webView.url
        if (currentUrl.isNullOrBlank()) {
            return
        }
        if (currentUrl == ABOUT_BLANK_URL || currentUrl == args.url) {
            return
        }
        loadUrlWithPrivacyHeaders(
            PrivacyLoadRequest(
                webView = args.webView,
                url = ABOUT_BLANK_URL,
                settings = args.settings,
                state = args.state,
                tabId = args.tabId,
                clearNavigation = false,
            ),
        )
    }

    /** Performs an already-evaluated reload decision. */
    internal fun applyReload(
        args: PolicyNavigationBase,
        currentUrl: String?,
        decision: HttpsOnlyDecision,
    ): Boolean =
        when (decision) {
            is HttpsOnlyDecision.Block -> {
                if (currentUrl != null) {
                    args.reportBlocked(currentUrl, decision.reason)
                }
                false
            }

            is HttpsOnlyDecision.Allow -> {
                if (decision.url == currentUrl) {
                    args.webView.reload()
                } else {
                    recordUpgradeIfNeeded(args, currentUrl, decision.url)
                    load(PolicyLoadArgs(base = args, url = decision.url, clearNavigation = false))
                }
                true
            }

            HttpsOnlyDecision.PassThrough -> {
                args.webView.reload()
                true
            }
        }

    /** Performs an already-evaluated back/forward decision. */
    internal fun applyHistory(
        args: PolicyNavigationBase,
        targetUrl: String,
        decision: HttpsOnlyDecision,
    ): Boolean =
        when (decision) {
            is HttpsOnlyDecision.Block -> {
                args.reportBlocked(targetUrl, decision.reason)
                false
            }

            is HttpsOnlyDecision.Allow -> {
                recordUpgradeIfNeeded(args, targetUrl, decision.url)
                args.state.setTopLevelUrl(args.tabId, decision.url)
                if (decision.url == targetUrl) {
                    true
                } else {
                    load(PolicyLoadArgs(base = args, url = decision.url, clearNavigation = false))
                    false
                }
            }

            HttpsOnlyDecision.PassThrough -> {
                args.state.setTopLevelUrl(args.tabId, targetUrl)
                true
            }
        }

    /** Keeps the original HTTP URL as the recovery source when reload or history upgrades it. */
    private fun recordUpgradeIfNeeded(
        args: PolicyNavigationBase,
        originalUrl: String?,
        upgradedUrl: String,
    ) {
        if (originalUrl != null && originalUrl != upgradedUrl) {
            args.state.recordUpgradedNavigation(
                tabId = args.tabId,
                originalHttpUrl = originalUrl,
                upgradedUrl = upgradedUrl,
            )
        }
    }

    private fun evaluateNow(args: PolicyNavigationBase, url: String): HttpsOnlyDecision {
        // Reload and history keep an earlier upgrade only when the target still
        // points at the same resource. A different host, port, path or query
        // clears the recovery URL and is evaluated as a new navigation.
        args.state.beginTopLevelNavigation(
            tabId = args.tabId,
            targetUrl = url,
        )
        val context =
            HttpsOnlyContext(
                settings = args.settings,
                onceOrigins = args.state.onceOriginsFor(args.tabId),
            )
        return HttpsOnlyPolicy.evaluate(url, context)
    }
}
