package com.onlasdan.nox.ui.screens

import android.webkit.WebView
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.FrostedBackdropState
import com.onlasdan.nox.ui.components.captureWebViewPixelCopy
import com.onlasdan.nox.ui.components.captureWebViewSnapshot
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Reports whether the WebView is currently exposed (no overlay, drawer or
 * fullscreen hides it), used to decide if backdrop snapshots may be taken.
 */
internal fun isWebViewExposed(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean =
    !state.morphStack.isNotEmpty() &&
        !state.isEditingAddress &&
        !chrome.leftDrawerOpen.value &&
        !chrome.rightExt.state.isRightSidebarOpen &&
        !state.isFullScreen &&
        state.viewSourceHtml == null &&
        state.readerContent == null

/**
 * Values computed once per WebView tab by [rememberBrowserWebViewScope] and
 * shared by the WebView section helpers, so they take a single parameter.
 */
internal data class BrowserWebViewScope(
    val state: BrowserScreenState,
    val chrome: BrowserScreenChrome,
    val activeTab: BrowserTab,
    val webView: WebView,
    val stripHeightPx: Int,
    val statusBarTopPx: Float,
    val currentWebViewExposed: State<Boolean>,
    val webViewScrollYPx: MutableIntState,
    val refreshIndicatorArgb: Int,
    val refreshBgArgb: Int,
    val webViewBgArgb: Int,
)

/**
 * Creates the per-tab WebView scope: the pooled WebView, the strip and status
 * bar metrics, the exposed-state tracker and the refresh colors.
 */
@Composable
internal fun rememberBrowserWebViewScope(
    state: BrowserScreenState,
    chrome: BrowserScreenChrome,
    activeTab: BrowserTab,
): BrowserWebViewScope {
    val webView = remember(activeTab.id) { state.webViewPool.getOrCreateWebView(activeTab, state.settings) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stripHeightPx = remember(density) { with(density) { 128.dp.roundToPx() } }
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val currentWebViewExposed = rememberUpdatedState(isWebViewExposed(state, chrome))
    val webViewScrollYPx = remember(activeTab.id) { mutableIntStateOf(0) }
    val colors = LocalNoxColors.current
    return BrowserWebViewScope(
        state = state,
        chrome = chrome,
        activeTab = activeTab,
        webView = webView,
        stripHeightPx = stripHeightPx,
        statusBarTopPx = statusBarTopPx,
        currentWebViewExposed = currentWebViewExposed,
        webViewScrollYPx = webViewScrollYPx,
        refreshIndicatorArgb = colors.accent.toArgb(),
        refreshBgArgb = colors.surface.toArgb(),
        webViewBgArgb = colors.background.toArgb(),
    )
}

/**
 * WebView section of [BrowserScreen]: snapshot and scroll effects, the
 * swipe-refresh layout hosting the WebView, and the page load error card.
 */
@Composable
internal fun BrowserWebViewSection(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val activeTab = state.activeTab ?: return
    val scope = rememberBrowserWebViewScope(state, chrome, activeTab)
    BrowserWebViewSnapshotEffect(scope)
    BrowserWebViewRefreshEffect(scope)
    BrowserWebViewScrollEffect(scope)
    key(activeTab.id) {
        BrowserWebViewAndroidView(scope, actions)
    }
    if (activeTab.errorMessage != null) {
        BrowserWebViewErrorCard(scope, actions)
    }
}

/**
 * Takes a software snapshot of the WebView as a blur fallback when a bottom
 * sheet opens before PixelCopy has populated the backdrop.
 */
@Composable
internal fun BrowserWebViewSnapshotEffect(scope: BrowserWebViewScope) {
    val isPillExpanded = scope.state.morphStack.isNotEmpty()
    val backdropState = scope.chrome.backdropState
    // Fallback software snapshot when a bottom sheet opens if PixelCopy hasn't populated yet.
    // Deferred so the expand starts first: the snapshot draws the WebView synchronously on the
    // main thread and would otherwise starve the expand's first frames; the bitmap is re-checked
    // after the delay so a PixelCopy result skips the draw entirely.
    LaunchedEffect(isPillExpanded, scope.activeTab.id, backdropState.isBlurEnabled) {
        val needsFallbackSnapshot =
            isPillExpanded && backdropState.isBlurEnabled && backdropState.webViewViewportBitmap == null
        if (needsFallbackSnapshot) {
            kotlinx.coroutines.delay(SNAPSHOT_DEFERRAL_DELAY_MS)
            if (backdropState.webViewViewportBitmap == null) {
                captureWebViewSnapshot(
                    scope.webView,
                    backdropState,
                    scope.chrome.rootWindowTopY[0],
                    bottomStripOnlyPx = null,
                )
            }
        }
    }
}

/**
 * Captures the backdrop snapshot after a refresh: PixelCopy when the WebView
 * is exposed, otherwise a software snapshot when none exists yet.
 */
internal fun refreshWebViewSnapshot(scope: BrowserWebViewScope, backdropState: FrostedBackdropState) {
    if (scope.currentWebViewExposed.value) {
        captureWebViewPixelCopy(scope.webView, backdropState, scope.chrome.rootWindowTopY[0])
    } else if (backdropState.webViewViewportBitmap == null) {
        captureWebViewSnapshot(
            webView = scope.webView,
            state = backdropState,
            rootTopY = scope.chrome.rootWindowTopY[0],
            bottomStripOnlyPx = null,
        )
    }
}

/**
 * Refreshes the backdrop snapshot once after page load finishes, or when the
 * theme or tab changes (never per progress tick).
 */
@Composable
internal fun BrowserWebViewRefreshEffect(scope: BrowserWebViewScope) {
    val activeTab = scope.activeTab
    val backdropState = scope.chrome.backdropState
    LaunchedEffect(
        activeTab.id,
        activeTab.url,
        activeTab.isLoading,
        scope.state.settings.nightMode,
        backdropState.isBlurEnabled,
    ) {
        if (backdropState.isBlurEnabled && !activeTab.isLoading) {
            kotlinx.coroutines.delay(BACKDROP_CAPTURE_DELAY_MS)
            refreshWebViewSnapshot(scope, backdropState)
        }
    }
}

/**
 * Tracks WebView scroll positions and debounces backdrop snapshot refreshes
 * until scrolling settles, so active scrolling stays at 60fps.
 */
internal class WebViewScrollObserver(
    private val scope: BrowserWebViewScope,
    private val refreshScope: CoroutineScope,
) {
    private var pendingJob: Job? = null
    private var lastScrollX: Int = 0
    private var lastScrollY: Int = 0

    /**
     * Resets the tracked position to the WebView's current scroll offset.
     */
    fun reset() {
        scope.webViewScrollYPx.intValue = scope.webView.scrollY.coerceAtLeast(0)
        lastScrollX = scope.webView.scrollX
        lastScrollY = scope.webView.scrollY
    }

    /**
     * Records a scroll change and schedules a backdrop snapshot refresh once
     * scrolling settles.
     */
    fun onScroll(sx: Int, sy: Int) {
        if (sx != lastScrollX || sy != lastScrollY) {
            lastScrollX = sx
            lastScrollY = sy
            scope.webViewScrollYPx.intValue = sy.coerceAtLeast(0)
            if (scope.chrome.backdropState.isBlurEnabled && scope.currentWebViewExposed.value) {
                pendingJob?.cancel()
                pendingJob =
                    refreshScope.launch {
                        kotlinx.coroutines.delay(SCROLL_REFRESH_DELAY_MS)
                        if (scope.currentWebViewExposed.value) {
                            captureWebViewPixelCopy(
                                scope.webView,
                                scope.chrome.backdropState,
                                scope.chrome.rootWindowTopY[0],
                            )
                        }
                    }
            }
        }
    }

    /**
     * Cancels any pending refresh and unregisters the scroll observer.
     */
    fun dispose() {
        pendingJob?.cancel()
        scope.state.webViewPool.setScrollObserver(scope.activeTab.id, null)
    }
}

/**
 * Observes WebView scroll changes directly from the WebView and debounces
 * backdrop snapshots until scrolling settles.
 */
@Composable
internal fun BrowserWebViewScrollEffect(scope: BrowserWebViewScope) {
    val scrollRefreshScope = rememberCoroutineScope()
    // Track WebView scrollY directly from WebView.setOnScrollChangeListener;
    // debounce PixelCopy until 220ms after scroll settles so active scrolling stays 60fps.
    DisposableEffect(
        scope.webView,
        scope.activeTab.id,
        scope.chrome.backdropState,
        scope.stripHeightPx,
        scope.chrome.backdropState.isBlurEnabled,
    ) {
        val observer = WebViewScrollObserver(scope, scrollRefreshScope)
        observer.reset()
        scope.state.webViewPool.setScrollObserver(scope.activeTab.id, observer::onScroll)
        onDispose { observer.dispose() }
    }
}

/**
 * Reports whether pull-to-refresh is available: disabled while fullscreen,
 * editing, finding or while a sheet or overlay is open.
 */
internal fun isPullRefreshEnabled(state: BrowserScreenState): Boolean =
    !state.isFullScreen &&
        !state.isEditingAddress &&
        !state.isFindOpen &&
        state.morphStack.isEmpty() &&
        state.viewSourceHtml == null &&
        state.readerContent == null

/**
 * Computes the maximum top offset of the WebView: the floating zone height
 * minus the status bar, or zero in fullscreen. The height is passed in so
 * the caller reads the measured top-zone height in composition scope and
 * re-syncs the offset once the address bar is measured (instead of the
 * initial 0, which leaves the address bar covering the page).
 */
internal fun maxTopOffsetPx(scope: BrowserWebViewScope, topFloatingZoneHeightPx: Int): Float {
    if (scope.state.isFullScreen) {
        return 0f
    }
    return (
        topFloatingZoneHeightPx
            .toFloat() -
            scope.statusBarTopPx
    ).coerceAtLeast(0f)
}
