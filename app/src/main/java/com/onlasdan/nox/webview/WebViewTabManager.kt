package com.onlasdan.nox.webview

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.core.graphics.createBitmap
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.markExternalLaunch
import com.onlasdan.nox.ui.state.BrowserTab

/** Owns the lifecycle of a tab's WebView: creation, parking, and destruction. */
internal class WebViewTabManager(
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val factory: WebViewFactory,
    private val settingsApplier: WebViewSettingsApplier,
) : WebViewPoolTabs {
    /**
     * Returns the or create web view.
     * @param tab the tab.
     * @param settings the settings.
     * @return the or create web view.
     */
    override fun getOrCreateWebView(tab: BrowserTab, settings: NoxSettings): WebView {
        state.views[tab.id]?.let { existing ->
            settingsApplier.applySettings(existing, tab, settings)
            return existing
        }
        return withWebViewCreationTracking(
            onCreated = state.onWebViewCreated,
            onFinished = state.onWebViewCreationFinished,
        ) {
            val webView = factory.createWebView(tab)
            settingsApplier.applySettings(webView, tab, settings)
            state.views[tab.id] = webView
            loadInitialTabUrlIfNeeded(
                InitialTabUrlArgs(
                    webView = webView,
                    tab = tab,
                    settings = settings,
                    state = state,
                    callbacks = callbacks,
                ),
            )
            webView
        }
    }

    /**
     * Returns whether has web view.
     * @param tabId the tab id.
     * @return the web view.
     */
    override fun hasWebView(tabId: Long): Boolean = state.views.containsKey(tabId)

    /**
     * Performs the park at homepage operation.
     * @param tabId the tab id.
     */
    override fun parkAtHomepage(tabId: Long) {
        state.scrollObservers.remove(tabId)
        destroyTab(tabId)
    }

    /**
     * Performs the destroy tab operation.
     */
    override fun destroyTab(
        tabId: Long,
        clearPrivacyData: Boolean,
        clearSharedStorageAndCookies: Boolean,
    ) {
        callbacks.onHideCustomView(tabId)
        state.tabDomains.remove(tabId)
        state.pageBridgeTokens.remove(tabId)
        state.clearNavigationState(tabId)
        state.views.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            if (clearPrivacyData) {
                clearWebViewPrivacyData(wv)
            }
            wv.destroy()
        }
        if (clearPrivacyData) {
            state.dohResolver.clearCache()
            clearSharedPrivacyData(clearSharedStorageAndCookies)
        }
    }

    /**
     * Performs the destroy all operation.
     */
    override fun destroyAll() {
        state.dohProxyServer.shutdown()
        state.tabDomains.clear()
        state.pageBridgeTokens.clear()
        state.topLevelUrls.clear()
        state.onceOrigins.clear()
        state.redirectGuards.clear()
        state.upgradedTabs.clear()
        state.upgradeProvenance.clear()
        state.views.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        state.views.clear()
    }

    /**
     * Returns whether has active views.
     * @return the active views.
     */
    override fun hasActiveViews(): Boolean = state.views.isNotEmpty()

    /**
     * Returns the print page.
     * @param tabId the tab id.
     * @param activity the activity.
     * @return the page.
     */
    override fun printPage(tabId: Long, activity: Activity): Boolean {
        val wv = state.views[tabId] ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = (wv.title?.takeIf { it.isNotBlank() } ?: "Nox Page")
        val adapter = wv.createPrintDocumentAdapter(jobName)
        markExternalLaunch(activity)
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        return true
    }

    /**
     * Returns the capture tab thumbnail.
     * @param tabId the tab id.
     * @return the tab thumbnail, or null if not found.
     */
    override fun captureTabThumbnail(tabId: Long): Bitmap? {
        val wv = state.views[tabId] ?: return null
        val w = wv.width
        val h = wv.height
        if (w <= 0 || h <= 0) {
            return null
        }
        val scale = THUMBNAIL_SCALE
        val bmpW = (w * scale).toInt().coerceIn(MIN_THUMBNAIL_DIMENSION_PX, MAX_THUMBNAIL_WIDTH_PX)
        val bmpH = (h * scale).toInt().coerceIn(MIN_THUMBNAIL_DIMENSION_PX, MAX_THUMBNAIL_HEIGHT_PX)
        return runCatching {
            val bmp = createBitmap(bmpW, bmpH, Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            canvas.translate(-wv.scrollX.toFloat(), -wv.scrollY.toFloat())
            wv.draw(canvas)
            bmp
        }.getOrNull()
    }

    /**
     * Updates the web archive.
     */
    override fun saveWebArchive(
        tabId: Long,
        filePath: String,
        onDone: (String?) -> Unit,
    ) {
        val wv = state.views[tabId]
        if (wv == null) {
            onDone(null)
            return
        }
        wv.saveWebArchive(filePath, false) { savedPath ->
            onDone(savedPath)
        }
    }
}

/**
 * Runs one WebView creation attempt while pairing the start and finish callbacks.
 *
 * The finish callback always runs, including when the start callback or [block]
 * throws; the failure still propagates. That keeps the gate's in-progress start
 * count balanced so a later manual cache clear is not blocked until restart.
 */
internal fun <T> withWebViewCreationTracking(
    onCreated: () -> Unit,
    onFinished: () -> Unit,
    block: () -> T,
): T {
    try {
        onCreated()
        return block()
    } finally {
        onFinished()
    }
}

/** Creates and wires a new WebView for a tab. */
internal class WebViewFactory(
    private val context: Context,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val permissionHandler: WebViewPermissionHandler,
    private val clientHandlers: WebViewClientHandlers,
) {
    /** Creates and wires a new WebView for a tab. */
    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    internal fun createWebView(tab: BrowserTab): WebView {
        val lastTouch = FloatArray(2)
        return WebView(context).apply {
            layoutParams =
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addJavascriptInterface(NoxJsBridge(tab.id, state, callbacks), "NoxBridge")
            isLongClickable = true
            isHapticFeedbackEnabled = true
            wireWebViewListeners(this, tab, lastTouch)
            webChromeClient = NoxWebChromeClient(tab, context, state, callbacks, permissionHandler)
            webViewClient = NoxWebViewClient(tab, state, callbacks, clientHandlers, context)
        }
    }

    /**
     * Wires the listeners of a newly created WebView.
     *
     * ClickableViewAccessibility is a false positive for the setOnTouchListener
     * below: it only observes touch coordinates for drag/long-press tracking and
     * returns false (see trackTouch); it implements no click behaviour, so there
     * is nothing for performClick() to trigger. WebView is a system class, so it
     * cannot be made to override performClick().
     */
    @Suppress("ClickableViewAccessibility")
    private fun wireWebViewListeners(
        wv: WebView,
        tab: BrowserTab,
        lastTouch: FloatArray,
    ) {
        wv.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            callbacks.onFindResult(tab.id, activeMatchOrdinal, numberOfMatches)
        }
        wv.setOnScrollChangeListener { _, scrollX, scrollY, _, oldScrollY ->
            notifyScrollDirection(scrollY - oldScrollY, scrollY)
            state.scrollObservers[tab.id]?.invoke(scrollX, scrollY)
        }
        wv.setOnTouchListener { _, event ->
            trackTouch(event, lastTouch)
        }
        wv.setOnLongClickListener(LongPressHandler(tab, lastTouch, state, callbacks).createListener())
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimeType)
        }
    }

    /** Tracks the last touch point for long-press element inspection. */
    private fun trackTouch(event: MotionEvent, lastTouch: FloatArray): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                lastTouch[0] = event.x
                lastTouch[1] = event.y
            }
        }
        return false
    }

    /** Notifies scroll-direction changes from a scroll delta. */
    private fun notifyScrollDirection(dy: Int, scrollY: Int) {
        if (dy > SCROLL_DIRECTION_THRESHOLD_PX) {
            callbacks.onScrollDirectionChanged(true)
        } else if (dy < -SCROLL_DIRECTION_THRESHOLD_PX || scrollY <= 0) {
            callbacks.onScrollDirectionChanged(false)
        }
    }
}

/** Clears a WebView's private browsing data. */
internal fun clearWebViewPrivacyData(wv: WebView) {
    try {
        wv.clearMatches()
        wv.clearHistory()
        wv.clearCache(true)
        wv.clearFormData()
        wv.clearSslPreferences()
    } catch (_: Throwable) {
    }
}

/**
 * Clears the shared WebView profile when an incognito tab is destroyed.
 *
 * A WebView profile is process-wide, so a private tab cannot own a separate cookie jar. When the
 * private session ends, its web storage is always dropped; persistent cookies are only wiped when
 * the user has no normal tab left, because removing them would sign out the normal session too.
 */
internal fun clearSharedPrivacyData(clearSharedStorageAndCookies: Boolean) {
    try {
        val cm = CookieManager.getInstance()
        cm.removeSessionCookies(null)
        WebStorage.getInstance().deleteAllData()
        if (clearSharedStorageAndCookies) {
            cm.removeAllCookies(null)
        }
        cm.flush()
    } catch (_: Throwable) {
    }
}
