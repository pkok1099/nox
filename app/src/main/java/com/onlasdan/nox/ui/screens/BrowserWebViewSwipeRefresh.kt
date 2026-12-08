package com.onlasdan.nox.ui.screens

import android.content.Context
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

/**
 * Reports whether the swipe-refresh layout should let the WebView consume a
 * scroll-up gesture instead of starting a pull-to-refresh.
 */
internal fun isSwipeRefreshChildScrolledUp(layout: NoxTopOffsetSwipeRefreshLayout, webView: WebView): Boolean =
    webView.scrollY > 0 ||
        webView.canScrollVertically(-1) ||
        layout.currentTopOffsetPx > layout.minTopOffsetPx + SCROLL_OFFSET_EPSILON

/**
 * Top-offset bounds for the swipe refresh layout, derived from the
 * WebView scope: zero minimum, the computed maximum, the fullscreen flag
 * and the current WebView scroll position.
 */
internal fun topOffsetBounds(scope: BrowserWebViewScope): TopOffsetBounds =
    TopOffsetBounds(
        minOffsetPx = 0f,
        maxOffsetPx = maxTopOffsetPx(scope),
        fullScreen = scope.state.isFullScreen,
        webScrollY = scope.webView.scrollY,
    )

/**
 * Moves the WebView into the swipe-refresh layout, detaching it from any
 * previous parent first.
 */
internal fun attachWebViewToSwipeRefresh(swipeRefresh: NoxTopOffsetSwipeRefreshLayout, scope: BrowserWebViewScope) {
    if (scope.webView.parent !== swipeRefresh) {
        swipeRefresh.removeAllViews()
        (scope.webView.parent as? ViewGroup)?.removeView(scope.webView)
        swipeRefresh.addView(
            scope.webView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
    }
}

/**
 * Creates the swipe-refresh layout that hosts the WebView, translating it
 * 1:1 with the finger for the top floating address-bar clearance.
 */
internal fun createNoxSwipeRefreshLayout(
    context: Context,
    scope: BrowserWebViewScope,
    onRefresh: () -> Unit,
): NoxTopOffsetSwipeRefreshLayout =
    NoxTopOffsetSwipeRefreshLayout(context).apply {
        layoutParams =
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        targetWebView = scope.webView
        syncTopOffsetBounds(topOffsetBounds(scope))
        setColorSchemeColors(scope.refreshIndicatorArgb)
        setProgressBackgroundColorSchemeColor(scope.refreshBgArgb)
        setOnChildScrollUpCallback { _, _ -> isSwipeRefreshChildScrolledUp(this, scope.webView) }
        setOnRefreshListener { onRefresh() }
        attachWebViewToSwipeRefresh(this, scope)
    }

/**
 * Re-syncs the swipe-refresh layout on every recomposition: re-parents the
 * WebView if needed, refreshes the top-offset bounds and the refresh state.
 */
internal fun updateNoxSwipeRefreshLayout(
    swipeRefresh: NoxTopOffsetSwipeRefreshLayout,
    scope: BrowserWebViewScope,
    isPullRefreshing: Boolean,
) {
    attachWebViewToSwipeRefresh(swipeRefresh, scope)
    swipeRefresh.targetWebView = scope.webView
    swipeRefresh.syncTopOffsetBounds(topOffsetBounds(scope))
    scope.webView.setBackgroundColor(scope.webViewBgArgb)
    swipeRefresh.setColorSchemeColors(scope.refreshIndicatorArgb)
    swipeRefresh.setProgressBackgroundColorSchemeColor(scope.refreshBgArgb)
    swipeRefresh.setOnChildScrollUpCallback { _, _ -> isSwipeRefreshChildScrolledUp(swipeRefresh, scope.webView) }
    swipeRefresh.isEnabled = isPullRefreshEnabled(scope.state)
    if (swipeRefresh.isRefreshing != isPullRefreshing) {
        swipeRefresh.isRefreshing = isPullRefreshing
    }
}

/**
 * Sizes the swipe-refresh layout fullscreen, or inset below the status bar
 * with clipped bounds when the top chrome is shown.
 */
internal fun Modifier.webViewSwipeRefreshModifier(isFullScreen: Boolean): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (isFullScreen) {
                Modifier
            } else {
                Modifier.statusBarsPadding().clipToBounds()
            },
        ).testTag("webview_swipe_refresh")

/**
 * Factory of the AndroidView hosting the WebView: creates the swipe-refresh
 * layout and wires pull-to-refresh to reload.
 */
internal fun createWebViewFactory(
    scope: BrowserWebViewScope,
    onReloadState: State<() -> Unit>,
    onRefreshStart: () -> Unit,
): (Context) -> NoxTopOffsetSwipeRefreshLayout =
    { context ->
        createNoxSwipeRefreshLayout(
            context = context,
            scope = scope,
            onRefresh = {
                onRefreshStart()
                onReloadState.value()
            },
        )
    }

/**
 * AndroidView hosting the WebView inside the swipe-refresh layout, with the
 * pull-to-refresh state.
 */
@Composable
internal fun BrowserWebViewAndroidView(scope: BrowserWebViewScope, actions: BrowserScreenActions) {
    val activeTab = scope.activeTab
    var isPullRefreshing by remember(activeTab.id) { mutableStateOf(false) }
    val onReloadState = rememberUpdatedState(actions.onReload)
    LaunchedEffect(activeTab.isLoading, isPullRefreshing) {
        if (isPullRefreshing && !activeTab.isLoading) {
            delay(PULL_REFRESH_DELAY_MS)
            isPullRefreshing = false
        }
    }
    AndroidView(
        factory = createWebViewFactory(scope, onReloadState) { isPullRefreshing = true },
        update = { swipeRefresh -> updateNoxSwipeRefreshLayout(swipeRefresh, scope, isPullRefreshing) },
        onRelease = ::releaseNoxSwipeRefreshLayout,
        modifier = Modifier.webViewSwipeRefreshModifier(scope.state.isFullScreen),
    )
}

/**
 * Releases a swipe-refresh layout: stops the refresh indicator and detaches
 * the WebView.
 */
internal fun releaseNoxSwipeRefreshLayout(swipeRefresh: NoxTopOffsetSwipeRefreshLayout) {
    swipeRefresh.isRefreshing = false
    swipeRefresh.removeAllViews()
}
