package com.onlasdan.nox.webview

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.ServiceWorkerController
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebView.HitTestResult
import android.webkit.WebViewClient
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.network.DnsOverHttpsResolver
import com.onlasdan.nox.network.LocalDohProxyServer
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

/** Duplicated string literals extracted as constants. */
private const val PERMISSION_LABEL_BLOCKED = "Blocked"
private const val RESOURCE_TYPE_IMAGE_LABEL = "Image"
private const val NOX_TOKEN_PLACEHOLDER = "__NOX_TOKEN__"
private const val ABOUT_BLANK_URL = "about:blank"
private const val HTTPS_SCHEME_PREFIX = "https://"
private const val MIME_TYPE_IMAGE_GIF = "image/gif"
private const val MIME_TYPE_TEXT_CSS = "text/css"
private const val CHARSET_UTF_8_LOWER = "utf-8"

/**
 * Defines the contract for web view callbacks.
 */
public interface WebViewCallbacks {
    /**
     * Called when page started.
     * @param tabId the tab id.
     * @param url the url.
     */
    public fun onPageStarted(tabId: Long, url: String)

    /**
     * Called when page finished.
     */
    public fun onPageFinished(
        tabId: Long,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
    )

    /**
     * Called when progress changed.
     * @param tabId the tab id.
     * @param progress the progress.
     */
    public fun onProgressChanged(tabId: Long, progress: Int)

    /**
     * Called when title changed.
     * @param tabId the tab id.
     * @param title the title.
     */
    public fun onTitleChanged(tabId: Long, title: String)

    /**
     * Called when favicon received.
     */
    public fun onFaviconReceived(
        tabId: Long,
        domain: String,
        icon: Bitmap,
    )

    /**
     * Called when page error.
     * @param tabId the tab id.
     * @param description the description.
     */
    public fun onPageError(tabId: Long, description: String)

    /**
     * Called when download requested.
     */
    public fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
    )

    /**
     * Called when find result.
     */
    public fun onFindResult(
        tabId: Long,
        activeIndex: Int,
        totalMatches: Int,
    )

    /**
     * Called when scroll direction changed.
     * @param scrollingDown the scrolling down.
     */
    public fun onScrollDirectionChanged(scrollingDown: Boolean)

    /**
     * Called when network request.
     */
    public fun onNetworkRequest(
        tabId: Long,
        method: String,
        url: String,
        resourceType: String,
        blocked: Boolean,
    )

    /**
     * Called when resource sniffed.
     */
    public fun onResourceSniffed(
        tabId: Long,
        url: String,
        title: String,
        category: SniffedCategory,
        mimeHint: String,
    )

    /**
     * Called when ad element marked.
     * @param domain the domain.
     * @param cssSelector the css selector.
     */
    public fun onAdElementMarked(domain: String, cssSelector: String)

    /**
     * Called when password form submitted.
     */
    public fun onPasswordFormSubmitted(
        domain: String,
        url: String,
        username: String,
        password: String,
    )

    /**
     * Called when web long press.
     * @param tabId the tab id.
     * @param target the target.
     */
    public fun onWebLongPress(tabId: Long, target: WebContextMenuTarget)

    /**
     * Called when show file chooser.
     */
    public fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams?,
    ): Boolean

    /**
     * Called when show custom view.
     */
    public fun onShowCustomView(
        tabId: Long,
        view: View,
        callback: WebChromeClient.CustomViewCallback,
    )

    /**
     * Called when hide custom view.
     * @param tabId the tab id.
     */
    public fun onHideCustomView(tabId: Long)

    /**
     * Called when create window requested.
     */
    public fun onCreateWindowRequested(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
        isUserGesture: Boolean,
        popupsMode: String,
    )

    /**
     * Called when geolocation permission requested.
     */
    public fun onGeolocationPermissionRequested(
        origin: String,
        isIncognito: Boolean,
        callback: GeolocationPermissions.Callback,
    )

    /**
     * Called when web permission requested.
     */
    public fun onWebPermissionRequested(
        request: PermissionRequest,
        requiredAndroidPermissions: List<String>,
        grantedResources: List<String>,
    )

    /**
     * Called when open external app requested.
     * @param tabId the tab id.
     * @param url the url.
     */
    public fun onOpenExternalAppRequested(tabId: Long, url: String)

    /**
     * Called when render process gone.
     * @param tabId the tab id.
     * @param didCrash the did crash.
     */
    public fun onRenderProcessGone(tabId: Long, didCrash: Boolean)
}

/**
 * The web view pool.
 */
public class WebViewPool(
    private val context: Context,
    private val callbacks: WebViewCallbacks,
) {
    private val views = mutableMapOf<Long, WebView>()
    private val tabDomains = ConcurrentHashMap<Long, String>()
    private val pageBridgeTokens = ConcurrentHashMap<Long, String>()
    private val bridgeTokenRandom = SecureRandom()
    private val scrollObservers = ConcurrentHashMap<Long, (Int, Int) -> Unit>()

    @Volatile
    private var currentSettings: NoxSettings = NoxSettings()

    @Volatile
    private var activeScripts: List<UserScriptEntity> = emptyList()
    private val adBlocker = AdBlockerEngine()
    private val dohResolver = DnsOverHttpsResolver()
    private val dohProxyServer = LocalDohProxyServer(dohResolver)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { command -> mainHandler.post(command) }

    /**
     * Updates the ad blocker.
     */
    public fun updateAdBlocker(
        enabled: Boolean,
        includeBuiltin: Boolean,
        customFilters: List<String>,
        customCosmeticByDomain: Map<String, List<String>>,
        subscriptionRulesTexts: List<String>,
    ) {
        adBlocker.rebuild(
            enabled = enabled,
            includeBuiltin = includeBuiltin,
            customFilters = customFilters,
            customCosmeticByDomain = customCosmeticByDomain,
            subscriptionRulesTexts = subscriptionRulesTexts,
        )
    }

    /**
     * Returns the total ad rules.
     * @return the ad rules.
     */
    public fun totalAdRules(): Int = adBlocker.totalActiveRules()

    private var allowNextNativeLongPress: Boolean = false

    /**
     * Performs the enable next native text selection operation.
     */
    public fun enableNextNativeTextSelection() {
        allowNextNativeLongPress = true
    }

    /**
     * Sets the scroll observer.
     * @param tabId the tab id.
     * @param observer the observer.
     * @param scrollY the scroll y.
     */
    public fun setScrollObserver(tabId: Long, observer: ((scrollX: Int, scrollY: Int) -> Unit)?) {
        if (observer == null) {
            scrollObservers.remove(tabId)
        } else {
            scrollObservers[tabId] = observer
        }
    }

    /**
     * Updates the user scripts.
     * @param scripts the scripts.
     */
    public fun updateUserScripts(scripts: List<UserScriptEntity>) {
        activeScripts = scripts.filter { it.enabled }
    }

    private fun generateBridgeToken(): String {
        val bytes = ByteArray(BRIDGE_TOKEN_LENGTH)
        bridgeTokenRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }

    private fun rotatePageBridgeToken(tabId: Long): String {
        val token = generateBridgeToken()
        pageBridgeTokens[tabId] = token
        return token
    }

    private fun getOrCreatePageBridgeToken(tabId: Long): String =
        pageBridgeTokens.computeIfAbsent(tabId) {
            generateBridgeToken()
        }

    private fun isValidBridgeToken(tabId: Long, token: String?): Boolean {
        if (token.isNullOrEmpty()) {
            return false
        }
        val expected = pageBridgeTokens[tabId] ?: return false
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            token.toByteArray(Charsets.UTF_8),
        )
    }

    private inner class NoxJsBridge(private val tabId: Long) {
        @JavascriptInterface
        fun onMarkAdSelector(
            token: String,
            domain: String,
            selector: String,
        ) {
            if (!isValidBridgeToken(tabId, token)) {
                return
            }
            if (domain.isNotBlank() && selector.isNotBlank()) {
                mainHandler.post {
                    callbacks.onAdElementMarked(domain.lowercase(), selector.trim())
                }
            }
        }

        @JavascriptInterface
        fun onFormCredentials(
            token: String,
            url: String,
            username: String,
            password: String,
        ) {
            if (!isValidBridgeToken(tabId, token)) {
                return
            }
            if (password.isBlank()) {
                return
            }
            val dom = UrlHelper.extractDomain(url).lowercase()
            if (dom.isBlank()) {
                return
            }
            mainHandler.post {
                callbacks.onPasswordFormSubmitted(dom, url, username.trim(), password)
            }
        }

        @JavascriptInterface
        fun onDomMediaBatch(token: String, jsonArrayStr: String) {
            if (!isValidBridgeToken(tabId, token)) {
                return
            }
            runCatching {
                val arr = JSONArray(jsonArrayStr)
                for (i in 0 until arr.length()) {
                    reportDomMediaItem(arr.getJSONObject(i))
                }
            }
        }

        /** Reports one scanned DOM media item to the UI callbacks. */
        private fun reportDomMediaItem(obj: JSONObject) {
            val url = obj.optString("url")
            val kind = obj.optString("kind")
            val title = obj.optString("title").ifBlank { url.substringAfterLast('/').substringBefore('?') }
            val isHttpUrl = url.startsWith("http://") || url.startsWith(HTTPS_SCHEME_PREFIX)
            if (!isHttpUrl) {
                return
            }
            val cat =
                when (kind) {
                    "video" -> SniffedCategory.VIDEO
                    "audio" -> SniffedCategory.AUDIO
                    "image" -> SniffedCategory.IMAGE
                    else -> SniffedCategory.OTHER
                }
            mainHandler.post {
                callbacks.onResourceSniffed(tabId, url, title, cat, kind)
            }
        }
    }

    /**
     * Returns the or create web view.
     * @param tab the tab.
     * @param settings the settings.
     * @return the or create web view.
     */
    public fun getOrCreateWebView(tab: BrowserTab, settings: NoxSettings): WebView {
        currentSettings = settings
        val existing = views[tab.id]
        if (existing != null) {
            applySettings(existing, tab, settings)
            return existing
        }
        val webView = createWebView(tab)
        applySettings(webView, tab, settings)
        views[tab.id] = webView
        val shouldLoadInitialUrl = !tab.isHomepage && tab.url.isNotBlank() && tab.url != ABOUT_BLANK_URL
        if (shouldLoadInitialUrl) {
            loadUrlWithPrivacyHeaders(webView, tab.url, settings)
        }
        return webView
    }

    /** Creates and wires a new WebView for a tab. */
    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private fun createWebView(tab: BrowserTab): WebView {
        val lastTouch = FloatArray(2)
        return WebView(context).apply {
            layoutParams =
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addJavascriptInterface(NoxJsBridge(tab.id), "NoxBridge")
            isLongClickable = true
            isHapticFeedbackEnabled = true
            wireWebViewListeners(this, tab, lastTouch)
            webChromeClient = NoxWebChromeClient(tab)
            webViewClient = NoxWebViewClient(tab)
        }
    }

    /** Wires the listeners of a newly created WebView. */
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
            scrollObservers[tab.id]?.invoke(scrollX, scrollY)
        }
        wv.setOnTouchListener { _, event -> trackTouch(event, lastTouch) }
        wv.setOnLongClickListener(LongPressHandler(tab, lastTouch).createListener())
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

    /**
     * Handles long-press gestures on a tab's WebView, resolving the pressed element.
     */
    private inner class LongPressHandler(
        private val tab: BrowserTab,
        private val lastTouch: FloatArray,
    ) {
        /** Creates the long-click listener for the tab's WebView. */
        fun createListener(): View.OnLongClickListener =
            View.OnLongClickListener { view ->
                val wv = view as? WebView
                if (wv == null) {
                    false
                } else if (allowNextNativeLongPress) {
                    allowNextNativeLongPress = false
                    false
                } else if (wv.hitTestResult.type == WebView.HitTestResult.EDIT_TEXT_TYPE) {
                    false
                } else {
                    wv.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    val baseTarget = buildLongPressTarget(wv.hitTestResult, wv.url, wv.title)
                    if (isContactHitType(wv.hitTestResult.type)) {
                        callbacks.onWebLongPress(tab.id, baseTarget)
                        true
                    } else {
                        dispatchLongPressInspection(wv, baseTarget, wv.hitTestResult.type)
                        true
                    }
                }
            }

        /** Builds the context-menu target for a long-pressed element. */
        private fun buildLongPressTarget(
            hit: WebView.HitTestResult,
            pageUrl: String?,
            pageTitle: String?,
        ): WebContextMenuTarget {
            val extra = hit.extra?.takeIf { it.isNotBlank() }
            val cleanPageUrl = pageUrl?.takeIf { it.isNotBlank() }
            val cleanPageTitle = pageTitle?.takeIf { it.isNotBlank() }
            if (isContactHitType(hit.type)) {
                val (link, label) = contactLinkAndLabel(hit.type, extra)
                return contextMenuTarget(label, cleanPageUrl, cleanPageTitle, linkUrl = link, extraText = extra)
            }
            val (label, linkUrl, imageUrl) = simpleLongPressTargetParts(hit.type, extra)
            return contextMenuTarget(label, cleanPageUrl, cleanPageTitle, linkUrl = linkUrl, imageUrl = imageUrl)
        }

        /** Returns the label, link, and image of a simple (non-contact) long-press target. */
        private fun simpleLongPressTargetParts(hitType: Int, extra: String?): Triple<String, String?, String?> =
            when (hitType) {
                HitTestResult.SRC_ANCHOR_TYPE -> Triple("Tautan", extra, null)
                HitTestResult.IMAGE_TYPE -> Triple("Gambar", null, extra)
                HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> Triple("Gambar & Tautan", null, extra)
                else -> Triple("Halaman", null, null)
            }

        /** Builds a long-press context-menu target from its parts. */
        private fun contextMenuTarget(
            hitTypeLabel: String,
            pageUrl: String?,
            pageTitle: String?,
            linkUrl: String? = null,
            imageUrl: String? = null,
            extraText: String? = null,
        ): WebContextMenuTarget =
            WebContextMenuTarget(
                linkUrl = linkUrl,
                imageUrl = imageUrl,
                extraText = extraText,
                hitTypeLabel = hitTypeLabel,
                pageUrl = pageUrl,
                pageTitle = pageTitle,
            )

        /** Returns the link and label of a contact long-press target. */
        private fun contactLinkAndLabel(hitType: Int, extra: String?): Pair<String?, String> =
            when (hitType) {
                WebView.HitTestResult.EMAIL_TYPE -> prefixedLink(extra, "mailto") to "Email"
                WebView.HitTestResult.PHONE_TYPE -> prefixedLink(extra, "tel") to "Telepon"
                else -> geoLink(extra) to "Lokasi"
            }

        /** Prepends a URI scheme to a link target that lacks it. */
        private fun prefixedLink(extra: String?, scheme: String): String? =
            extra?.let {
                if (it.startsWith("$scheme:", ignoreCase = true)) {
                    it
                } else {
                    "$scheme:$it"
                }
            }

        /** Builds a geo URI for a long-pressed location target. */
        private fun geoLink(extra: String?): String? =
            extra?.let {
                if (it.startsWith("geo:", ignoreCase = true)) {
                    it
                } else {
                    "geo:0,0?q=${Uri.encode(it)}"
                }
            }

        /** Returns whether a hit-test type is a contact target (email, phone, or location). */
        private fun isContactHitType(hitType: Int): Boolean =
            hitType == WebView.HitTestResult.EMAIL_TYPE ||
                hitType == WebView.HitTestResult.PHONE_TYPE ||
                hitType == WebView.HitTestResult.GEO_TYPE

        /** Inspects the pressed element with JavaScript, or falls back to the hit-test target. */
        private fun dispatchLongPressInspection(
            wv: WebView,
            baseTarget: WebContextMenuTarget,
            hitType: Int,
        ) {
            val density =
                wv.resources.displayMetrics.density
                    .coerceAtLeast(1f)
            val cssX = lastTouch[0] / density
            val cssY = lastTouch[1] / density
            if (wv.settings.javaScriptEnabled) {
                wv.evaluateJavascript(longPressInspectJs(cssX, cssY)) { rawResult ->
                    handleLongPressInspectionResult(baseTarget, rawResult)
                }
            } else if (hitType == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                requestFocusNodeHref(wv, baseTarget)
            } else {
                callbacks.onWebLongPress(tab.id, baseTarget)
            }
        }

        /** Returns the element-inspection script for the given CSS point. */
        private fun longPressInspectJs(cssX: Float, cssY: Float): String =
            LONG_PRESS_INSPECT_JS
                .replace("__NOX_CSS_X__", cssX.toString())
                .replace("__NOX_CSS_Y__", cssY.toString())

        /** Resolves the long-press target from the element-inspection result. */
        private fun handleLongPressInspectionResult(baseTarget: WebContextMenuTarget, rawResult: String?) {
            val parsed = parseLongPressJson(rawResult)
            callbacks.onWebLongPress(tab.id, resolveLongPressTarget(baseTarget, parsed))
        }

        /** Resolves a long-press target from its base target and parsed inspection JSON. */
        private fun resolveLongPressTarget(
            baseTarget: WebContextMenuTarget,
            parsed: JSONObject?,
        ): WebContextMenuTarget {
            val resolvedLink =
                baseTarget.linkUrl
                    ?: parsed?.optString("href")?.takeIf { it.isNotBlank() }
                    ?: parsed?.optString("media")?.takeIf { it.isNotBlank() }
            val resolvedImg = baseTarget.imageUrl ?: parsed?.optString("img")?.takeIf { it.isNotBlank() }
            val resolvedText = parsed?.optString("text")?.takeIf { it.isNotBlank() } ?: baseTarget.extraText
            val hasMedia =
                !parsed?.optString("media").isNullOrBlank() &&
                    baseTarget.linkUrl == null &&
                    parsed?.optString("href").isNullOrBlank()
            val label = longPressLabel(resolvedLink, resolvedImg, hasMedia)
            return baseTarget.copy(
                linkUrl = resolvedLink,
                imageUrl = resolvedImg,
                extraText = resolvedText,
                hitTypeLabel = label,
            )
        }

        /** Resolves the label of a long-press target from its resolved link and image. */
        private fun longPressLabel(
            resolvedLink: String?,
            resolvedImg: String?,
            hasMedia: Boolean,
        ): String =
            when {
                !resolvedLink.isNullOrBlank() && !resolvedImg.isNullOrBlank() -> "Gambar & Tautan"
                hasMedia -> "Media"
                !resolvedImg.isNullOrBlank() -> "Gambar"
                !resolvedLink.isNullOrBlank() -> "Tautan"
                else -> "Halaman"
            }

        /** Requests the focused node href for an image link without JavaScript. */
        private fun requestFocusNodeHref(wv: WebView, baseTarget: WebContextMenuTarget) {
            val hrefHandler =
                Handler(Looper.getMainLooper()) { msg ->
                    val href = msg.data?.getString("url")?.takeIf { it.isNotBlank() }
                    val title = msg.data?.getString("title")?.takeIf { it.isNotBlank() }
                    callbacks.onWebLongPress(
                        tab.id,
                        baseTarget.copy(linkUrl = href, extraText = title),
                    )
                    true
                }
            wv.requestFocusNodeHref(hrefHandler.obtainMessage())
        }
    }

    /**
     * The Chrome client for a tab's WebView.
     */
    private inner class NoxWebChromeClient(private val tab: BrowserTab) : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            callbacks.onProgressChanged(tab.id, newProgress)
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            if (!title.isNullOrBlank()) {
                callbacks.onTitleChanged(tab.id, title)
            }
        }

        override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
            super.onReceivedIcon(view, icon)
            if (icon != null && !icon.isRecycled) {
                val dom =
                    UrlHelper
                        .extractDomain(
                            view?.url.orEmpty(),
                        ).ifBlank { tabDomains[tab.id].orEmpty() }
                if (dom.isNotBlank()) {
                    callbacks.onFaviconReceived(tab.id, dom, icon)
                }
            }
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?,
        ): Boolean {
            if (filePathCallback == null) {
                return false
            }
            return callbacks.onShowFileChooser(filePathCallback, fileChooserParams)
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view == null || callback == null) {
                return
            }
            callbacks.onShowCustomView(tab.id, view, callback)
        }

        override fun onHideCustomView() {
            callbacks.onHideCustomView(tab.id)
        }

        override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
            handleGeolocationPrompt(tab, origin, callback)
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            handlePermissionRequest(tab, request)
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?,
        ): Boolean = PopupWindowOpener(tab).handleCreateWindow(view, isUserGesture, resultMsg)
    }

    /** Handles a geolocation permission prompt for a tab. */
    private fun handleGeolocationPrompt(
        tab: BrowserTab,
        origin: String?,
        callback: GeolocationPermissions.Callback?,
    ) {
        if (callback == null) {
            return
        }
        val currentDomain = tabDomains[tab.id] ?: tab.domain
        val siteCfg = currentSettings.effectiveSiteConfigFor(currentDomain)
        if (!siteCfg.locationAllowed) {
            callback.invoke(origin, false, false)
            return
        }
        callbacks.onGeolocationPermissionRequested(
            origin = origin.orEmpty(),
            isIncognito = tab.isIncognito,
            callback = callback,
        )
    }

    /** Handles a WebView permission request for a tab. */
    private fun handlePermissionRequest(tab: BrowserTab, request: PermissionRequest?) {
        if (request == null) {
            return
        }
        val currentDomain = tabDomains[tab.id] ?: tab.domain
        val siteCfg = currentSettings.effectiveSiteConfigFor(currentDomain)
        val (allowedResources, neededPerms) = collectPermissionResources(request, siteCfg)
        if (allowedResources.isEmpty()) {
            request.deny()
            return
        }
        callbacks.onWebPermissionRequested(
            request = request,
            requiredAndroidPermissions = neededPerms.distinct(),
            grantedResources = allowedResources,
        )
    }

    /** Collects the granted resources and required Android permissions for a request. */
    private fun collectPermissionResources(
        request: PermissionRequest,
        siteCfg: SiteConfig,
    ): Pair<List<String>, List<String>> {
        val allowedResources = mutableListOf<String>()
        val neededPerms = mutableListOf<String>()
        for (res in request.resources) {
            val collected = collectPermissionResource(res, siteCfg) ?: continue
            allowedResources.add(collected.first)
            collected.second?.let { neededPerms.add(it) }
        }
        return allowedResources to neededPerms
    }

    /** Returns the granted resource and its required Android permission, or null. */
    private fun collectPermissionResource(res: String, siteCfg: SiteConfig): Pair<String, String?>? =
        when (res) {
            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> {
                if (siteCfg.cameraAllowed) {
                    res to Manifest.permission.CAMERA
                } else {
                    null
                }
            }

            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                if (siteCfg.microphoneAllowed) {
                    res to Manifest.permission.RECORD_AUDIO
                } else {
                    null
                }
            }

            PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> {
                res to null
            }

            else -> {
                null
            }
        }

    /**
     * Opens popup windows for a tab, either directly or through a temporary WebView.
     */
    private inner class PopupWindowOpener(private val tab: BrowserTab) {
        private var dispatched = false
        private var tempWebView: WebView? = null
        private var cleanupRunnable: Runnable? = null

        /** Handles a new-window request, returning true when it was consumed. */
        fun handleCreateWindow(
            view: WebView?,
            isUserGesture: Boolean,
            resultMsg: Message?,
        ): Boolean {
            val currentDomain = tabDomains[tab.id] ?: tab.domain
            val siteCfg = currentSettings.effectiveSiteConfigFor(currentDomain)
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
                    resultMsg?.sendToTarget()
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

        /** Forwards a popup request to the UI callbacks. */
        private fun requestPopupWindow(
            url: String,
            isUserGesture: Boolean,
            popupsMode: String,
        ) {
            callbacks.onCreateWindowRequested(
                sourceTabId = tab.id,
                isIncognito = tab.isIncognito,
                url = url,
                isUserGesture = isUserGesture,
                popupsMode = popupsMode,
            )
        }

        /** Creates the temporary WebView that captures a popup's target URL. */
        @SuppressLint("SetJavaScriptEnabled")
        private fun createPopupWebView(isUserGesture: Boolean, siteCfg: SiteConfig): WebView {
            val temp = WebView(context)
            tempWebView = temp
            temp.settings.javaScriptEnabled = siteCfg.javascriptAllowed
            val cleanup =
                Runnable {
                    if (!dispatched) {
                        dispatched = true
                        destroyTempWebView()
                    }
                }
            cleanupRunnable = cleanup
            mainHandler.postDelayed(cleanup, CLEANUP_DELAY_MS)
            temp.webViewClient = createPopupWebViewClient(isUserGesture, siteCfg.popupsMode)
            return temp
        }

        /** Creates the client that reports the popup's target URL exactly once. */
        private fun createPopupWebViewClient(isUserGesture: Boolean, popupsMode: String): WebViewClient =
            object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView?, request: WebResourceRequest?): Boolean {
                    val targetUrl = request?.url?.toString().orEmpty()
                    if (shouldDispatchPopupUrl(targetUrl)) {
                        dispatchPopupUrl(targetUrl, isUserGesture, popupsMode)
                    }
                    return true
                }

                override fun onPageStarted(
                    v: WebView?,
                    url: String?,
                    favicon: Bitmap?,
                ) {
                    val targetUrl = url.orEmpty()
                    if (shouldDispatchPopupUrl(targetUrl) && targetUrl != ABOUT_BLANK_URL) {
                        dispatchPopupUrl(targetUrl, isUserGesture, popupsMode)
                    }
                }
            }

        /** Returns whether a popup URL has not been dispatched yet and is usable. */
        private fun shouldDispatchPopupUrl(targetUrl: String): Boolean = !dispatched && targetUrl.isNotBlank()

        /** Reports a popup URL once and destroys the temporary WebView. */
        private fun dispatchPopupUrl(
            targetUrl: String,
            isUserGesture: Boolean,
            popupsMode: String,
        ) {
            dispatched = true
            cleanupRunnable?.let { mainHandler.removeCallbacks(it) }
            requestPopupWindow(targetUrl, isUserGesture, popupsMode)
            destroyTempWebView()
        }

        /** Stops and destroys the temporary popup WebView, if any. */
        private fun destroyTempWebView() {
            runCatching {
                tempWebView?.stopLoading()
                tempWebView?.destroy()
            }
        }
    }

    /**
     * The WebView client for a tab's WebView.
     */
    private inner class NoxWebViewClient(private val tab: BrowserTab) : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? =
            interceptRequest(tab, request)

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
            overrideUrlLoading(tab, view, request)

        override fun onPageStarted(
            view: WebView?,
            url: String?,
            favicon: Bitmap?,
        ) {
            rotatePageBridgeToken(tab.id)
            val safeUrl = url ?: return
            if (safeUrl == ABOUT_BLANK_URL) {
                return
            }
            val dom = UrlHelper.extractDomain(safeUrl)
            if (dom.isNotBlank()) {
                tabDomains[tab.id] = dom
                injectCosmeticAdRules(view, dom)
                if (favicon != null && !favicon.isRecycled) {
                    callbacks.onFaviconReceived(tab.id, dom, favicon)
                }
            }
            callbacks.onPageStarted(tab.id, safeUrl)
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            val safeUrl = url ?: view?.url.orEmpty()
            if (safeUrl == ABOUT_BLANK_URL) {
                return
            }
            val dom = UrlHelper.extractDomain(safeUrl).ifBlank { tabDomains[tab.id].orEmpty() }
            if (dom.isNotBlank()) {
                injectCosmeticAdRules(view, dom)
            }
        }

        override fun doUpdateVisitedHistory(
            view: WebView?,
            url: String?,
            isReload: Boolean,
        ) {
            super.doUpdateVisitedHistory(view, url, isReload)
            val safeUrl = url ?: view?.url.orEmpty()
            if (safeUrl == ABOUT_BLANK_URL) {
                return
            }
            val safeTitle = view?.title?.takeIf { it.isNotBlank() } ?: UrlHelper.extractDomain(safeUrl)
            callbacks.onPageFinished(
                tabId = tab.id,
                url = safeUrl,
                title = safeTitle,
                canGoBack = view?.canGoBack() == true,
                canGoForward = view?.canGoForward() == true,
            )
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            handlePageFinished(tab, view, url)
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
        ) {
            if (request?.isForMainFrame == true) {
                callbacks.onPageError(
                    tab.id,
                    error?.description?.toString() ?: "Gagal memuat halaman.",
                )
            }
        }

        @SuppressLint("WebViewClientOnReceivedSslError")
        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?,
        ) {
            if (currentSettings.advanced.ignoreSslWarnings) {
                handler?.proceed()
            } else {
                handler?.cancel()
                callbacks.onPageError(tab.id, "Koneksi tidak aman (SSL Error).")
            }
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            if (views[tab.id] === view) {
                views.remove(tab.id)
            }
            pageBridgeTokens.remove(tab.id)
            (view?.parent as? ViewGroup)?.removeView(view)
            runCatching { view?.destroy() }
            callbacks.onRenderProcessGone(tab.id, detail?.didCrash() == true)
            return true
        }
    }

    /** Intercepts a resource request, returning a replacement response when it is blocked. */
    private fun interceptRequest(tab: BrowserTab, request: WebResourceRequest?): WebResourceResponse? {
        val reqUri = request?.url ?: return null
        val scheme = reqUri.scheme?.lowercase()
        if (!isHttpScheme(scheme)) {
            return null
        }
        val decision = decideIntercept(tab, request, reqUri)
        callbacks.onNetworkRequest(
            tabId = tab.id,
            method = request.method ?: "GET",
            url = decision.reqUrl,
            resourceType = decision.resourceType,
            blocked = decision.blocked,
        )
        return if (decision.blocked) {
            blockedResponseFor(reqUri, decision.effectiveBlock, decision.resourceType)
        } else {
            sniffInterceptedMedia(tab, decision.reqUrl, decision.accept)
            null
        }
    }

    /** The ad-blocking decision for an intercepted request. */
    private data class InterceptDecision(
        val reqUrl: String,
        val accept: String,
        val resourceType: String,
        val pageDomain: String,
        val effectiveBlock: Boolean,
        val blocked: Boolean,
    )

    /** Classifies an intercepted request and evaluates whether it is blocked. */
    private fun decideIntercept(
        tab: BrowserTab,
        request: WebResourceRequest,
        reqUri: Uri,
    ): InterceptDecision {
        val reqUrl = reqUri.toString()
        val accept = request.requestHeaders["Accept"].orEmpty().lowercase()
        val resourceType = classifyResourceType(reqUrl, accept, request.isForMainFrame)
        val pageDomain = tabDomains[tab.id] ?: tab.domain
        val effectiveBlock = effectiveAdBlocking(pageDomain)
        val blocked = adBlocker.shouldBlockUri(reqUri, request.isForMainFrame, pageDomain, effectiveBlock)
        return InterceptDecision(reqUrl, accept, resourceType, pageDomain, effectiveBlock, blocked)
    }

    /** Builds the redirect or blocked response for a blocked request. */
    private fun blockedResponseFor(
        reqUri: Uri,
        effectiveBlock: Boolean,
        resourceType: String,
    ): WebResourceResponse {
        val redirectTarget = adBlocker.resolveRedirectTarget(reqUri, effectiveBlock)
        return if (redirectTarget != null) {
            buildRedirectResponse(redirectTarget, resourceType)
        } else {
            buildBlockedResponse(resourceType)
        }
    }

    /** Returns whether a URL scheme is plain or secure HTTP. */
    private fun isHttpScheme(scheme: String?): Boolean = scheme == "http" || scheme == "https"

    /** Returns the effective ad-blocking flag for a page domain. */
    private fun effectiveAdBlocking(pageDomain: String): Boolean {
        val cfg = currentSettings
        return cfg.siteConfigOverrides[pageDomain.lowercase()]?.adBlocking
            ?: (cfg.adBlockingEnabled || cfg.siteConfig.adBlocking)
    }

    /** Reports a sniffable media resource found in an intercepted request. */
    private fun sniffInterceptedMedia(
        tab: BrowserTab,
        reqUrl: String,
        accept: String,
    ) {
        detectSniffableMedia(reqUrl, accept)?.let { (cat, hint) ->
            val name = reqUrl.substringAfterLast('/').substringBefore('?').ifBlank { cat.label }
            callbacks.onResourceSniffed(tab.id, reqUrl, name, cat, hint)
        }
    }

    /** Decides whether a URL loading should be overridden by the browser. */
    private fun overrideUrlLoading(
        tab: BrowserTab,
        view: WebView?,
        request: WebResourceRequest?,
    ): Boolean {
        val uri = request?.url
        val scheme = uri?.scheme?.lowercase()
        val currentDomain = tabDomains[tab.id] ?: tab.domain
        val siteCfg = currentSettings.effectiveSiteConfigFor(currentDomain)
        val cleanedUri = cleanedTrackingUri(uri, scheme, siteCfg)
        val isRedirected = isCleanedRedirect(cleanedUri, uri)
        if (isRedirected) {
            view?.post { view.loadUrl(cleanedUri.toString()) }
            return true
        }
        return dispatchUrlLoading(UrlLoadingDecisionInputs(tab, request, uri, scheme, siteCfg))
    }

    /** The inputs needed to decide whether a URL loading should be overridden. */
    private data class UrlLoadingDecisionInputs(
        /** The tab requesting the navigation. */
        val tab: BrowserTab,
        /** The raw resource request, or null when unavailable. */
        val request: WebResourceRequest?,
        /** The target URI, or null when unavailable. */
        val uri: Uri?,
        /** The lowercased target scheme, or null when unavailable. */
        val scheme: String?,
        /** The effective site configuration for the current domain. */
        val siteCfg: SiteConfig,
    )

    /** Dispatches a non-redirect URL loading to its scheme handler. */
    private fun dispatchUrlLoading(inputs: UrlLoadingDecisionInputs): Boolean {
        val uri = inputs.uri
        val scheme = inputs.scheme
        return when {
            uri == null || scheme == null -> {
                false
            }

            isLocalScheme(scheme) -> {
                isRedirectBlocked(inputs.siteCfg, inputs.request)
            }

            isBlockedScheme(scheme) -> {
                true
            }

            else -> {
                handleExternalScheme(inputs.tab, uri, inputs.siteCfg)
                true
            }
        }
    }

    /** Returns the tracking-stripped URI for a web URL, or null when unchanged. */
    private fun cleanedTrackingUri(
        uri: Uri?,
        scheme: String?,
        siteCfg: SiteConfig,
    ): Uri? {
        val isWebScheme = isHttpScheme(scheme)
        val effectiveBlock = siteCfg.adBlocking || currentSettings.adBlockingEnabled
        return if (isWebScheme && uri != null) {
            adBlocker.stripTrackingParams(uri, effectiveBlock)
        } else {
            null
        }
    }

    /** Returns whether a cleaned URI differs from the original and must be reloaded. */
    private fun isCleanedRedirect(cleanedUri: Uri?, uri: Uri?): Boolean =
        cleanedUri != null && uri != null && cleanedUri.toString() != uri.toString()

    /** Returns whether a scheme is served by the browser itself. */
    private fun isLocalScheme(scheme: String?): Boolean =
        scheme == "http" || scheme == "https" || scheme == "about" || scheme == "file"

    /** Returns whether a scheme must never be loaded in the WebView. */
    private fun isBlockedScheme(scheme: String?): Boolean =
        scheme in setOf("javascript", "data", "blob", "content", "vbscript")

    /** Returns whether a redirect is blocked for this site configuration. */
    private fun isRedirectBlocked(siteCfg: SiteConfig, request: WebResourceRequest?): Boolean =
        siteCfg.pageRedirectionMode == PERMISSION_LABEL_BLOCKED && request?.isRedirect == true

    /** Handles a non-web URL scheme according to the site's external-app mode. */
    private fun handleExternalScheme(
        tab: BrowserTab,
        uri: Uri,
        siteCfg: SiteConfig,
    ) {
        when (siteCfg.openAppMode) {
            PERMISSION_LABEL_BLOCKED -> {
                Unit
            }

            "Allowed" -> {
                runCatching {
                    val intent =
                        Intent(Intent.ACTION_VIEW, uri).apply {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    context.startActivity(intent)
                }
            }

            else -> {
                callbacks.onOpenExternalAppRequested(tab.id, uri.toString())
            }
        }
    }

    /** Handles a finished page load for a tab. */
    private fun handlePageFinished(
        tab: BrowserTab,
        view: WebView?,
        url: String?,
    ) {
        val safeUrl = url ?: view?.url.orEmpty()
        if (safeUrl == ABOUT_BLANK_URL) {
            return
        }
        val (safeTitle, pageDomain) = pageFinishedInfo(view, safeUrl)
        if (pageDomain.isNotBlank()) {
            tabDomains[tab.id] = pageDomain
        }
        callbacks.onPageFinished(
            tabId = tab.id,
            url = safeUrl,
            title = safeTitle,
            canGoBack = view?.canGoBack() == true,
            canGoForward = view?.canGoForward() == true,
        )
        applyPageFinishedEnhancements(view, safeUrl, pageDomain)
        runPageFinishedExtras(tab, view, safeUrl)
    }

    /** Returns the title and domain of a finished page load. */
    private fun pageFinishedInfo(view: WebView?, safeUrl: String): Pair<String, String> {
        val safeTitle = view?.title?.takeIf { it.isNotBlank() } ?: UrlHelper.extractDomain(safeUrl)
        val pageDomain = UrlHelper.extractDomain(safeUrl)
        return safeTitle to pageDomain
    }

    /** Runs the post-load extras of a finished page (password hook and media scan). */
    private fun runPageFinishedExtras(
        tab: BrowserTab,
        view: WebView?,
        safeUrl: String,
    ) {
        val pageDomain = UrlHelper.extractDomain(safeUrl)
        if (shouldOfferPasswordSave(tab, safeUrl, pageDomain)) {
            injectPasswordCaptureHook(tab.id, view)
        }
        if (safeUrl.startsWith("http")) {
            scanDomMedia(tab.id, view)
        }
    }

    /** Applies the per-page enhancements of a finished load. */
    private fun applyPageFinishedEnhancements(
        view: WebView?,
        safeUrl: String,
        pageDomain: String,
    ) {
        val shouldForceDark = currentSettings.nightMode && currentSettings.forceDarkWeb
        syncNightModeCss(view, shouldForceDark)
        if (currentSettings.privacy.disableWebRtc) {
            view?.evaluateJavascript(
                "try{Object.defineProperty(window,'RTCPeerConnection'," +
                    "{value:undefined});Object.defineProperty(window," +
                    "'webkitRTCPeerConnection',{value:undefined});}catch(e){}",
                null,
            )
        }
        injectCosmeticAdRules(view, pageDomain)
        val siteAdBlock = effectiveAdBlocking(pageDomain)
        if (siteAdBlock && isYouTubeDomain(pageDomain)) {
            injectYouTubeAdSkipper(view)
        }
        if (currentSettings.scriptsEnabled) {
            injectMatchingUserScripts(view, safeUrl)
        }
    }

    /** Returns whether the password-save hook should be offered for this page. */
    private fun shouldOfferPasswordSave(
        tab: BrowserTab,
        safeUrl: String,
        pageDomain: String,
    ): Boolean {
        val isSavableDomain =
            pageDomain.lowercase() !in currentSettings.neverSavePasswordDomains.map { it.lowercase() }
        return currentSettings.offerToSavePasswords &&
            !tab.isIncognito &&
            safeUrl.startsWith("http") &&
            isSavableDomain
    }

    private fun injectCosmeticAdRules(view: WebView?, domain: String) {
        if (view == null || domain.isBlank()) {
            return
        }
        val selectors = adBlocker.cosmeticSelectorsForDomain(domain)
        if (selectors.isEmpty()) {
            return
        }
        val css = selectors.joinToString(", ") + " { display: none !important; visibility: hidden !important; }"
        val escapedCss = JSONObject.quote(css)
        val escapedCombinedSelector = JSONObject.quote(selectors.take(MAX_COSMETIC_SELECTORS).joinToString(", "))
        val js =
            COSMETIC_AD_RULES_JS
                .replace("__NOX_CSS__", escapedCss)
                .replace("__NOX_COMBINED_SELECTOR__", escapedCombinedSelector)
        view.evaluateJavascript(js, null)
    }

    private fun isYouTubeDomain(domain: String): Boolean {
        val d = domain.lowercase().removePrefix("www.")
        return d == "youtube.com" || d.endsWith(".youtube.com") || d == "youtu.be"
    }

    /**
     * Best-effort YouTube video ad skipper.
     * Note: Full YouTube ad blocking is not achievable with request interception alone because
     * video ads are served from the same domains (youtube.com / googlevideo.com) as normal
     * video content. This script only acts when the player marks an active ad (.ad-showing)
     * so normal video playback is unaffected.
     */
    private fun injectYouTubeAdSkipper(view: WebView?) {
        if (view == null) {
            return
        }
        view.evaluateJavascript(YOUTUBE_AD_SKIPPER_JS, null)
    }

    private fun injectMatchingUserScripts(view: WebView?, url: String) {
        if (view == null || !url.startsWith("http")) {
            return
        }
        val list = activeScripts
        if (list.isEmpty()) {
            return
        }
        list.forEach { script ->
            if (matchesPattern(url, script.matchPattern) && script.code.isNotBlank()) {
                val wrapped =
                    "try { (function(){\n${script.code}\n})(); } " +
                        "catch(e) { console.warn('Nox script error:', e); }"
                view.evaluateJavascript(wrapped, null)
            }
        }
    }

    private fun matchesPattern(url: String, pattern: String): Boolean {
        val clean = pattern.trim()
        val isMatchAllPattern =
            clean.isEmpty() || clean == "*" || clean == "*://*/*" || clean == "<all_urls>"
        if (isMatchAllPattern) {
            return true
        }
        return clean.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }.any { p ->
            runCatching { Regex(patternToRegexStr(p), RegexOption.IGNORE_CASE).containsMatchIn(url) }
                .getOrElse { url.contains(p.replace("*", ""), ignoreCase = true) }
        }
    }

    /** Converts a match-pattern glob into an anchored regex string. */
    private fun patternToRegexStr(pattern: String): String =
        buildString {
            append("^")
            pattern.forEach { ch ->
                when (ch) {
                    '*' -> append(".*")
                    '.', '?', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> append("\\$ch")
                    else -> append(ch)
                }
            }
            append("$")
        }

    private fun injectPasswordCaptureHook(tabId: Long, view: WebView?) {
        if (view == null) {
            return
        }
        val token = getOrCreatePageBridgeToken(tabId)
        val js = PASSWORD_CAPTURE_HOOK_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        view.evaluateJavascript(js, null)
    }

    private fun scanDomMedia(tabId: Long, view: WebView?) {
        if (view == null) {
            return
        }
        val token = getOrCreatePageBridgeToken(tabId)
        val js = DOM_MEDIA_SCAN_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        view.evaluateJavascript(js, null)
    }

    /**
     * Performs the scan dom media for tab operation.
     * @param tabId the tab id.
     */
    public fun scanDomMediaForTab(tabId: Long) {
        scanDomMedia(tabId, views[tabId])
    }

    /**
     * Starts the mark as ad picker.
     * @param tabId the tab id.
     * @return the mark as ad picker.
     */
    public fun startMarkAsAdPicker(tabId: Long): Boolean {
        val wv = views[tabId] ?: return false
        val token = getOrCreatePageBridgeToken(tabId)
        val js = MARK_AS_AD_PICKER_JS.replace(NOX_TOKEN_PLACEHOLDER, token)
        wv.evaluateJavascript(js, null)
        return true
    }

    /**
     * Updates the web archive.
     */
    public fun saveWebArchive(
        tabId: Long,
        filePath: String,
        onDone: (String?) -> Unit,
    ) {
        val wv = views[tabId]
        if (wv == null) {
            onDone(null)
            return
        }
        wv.saveWebArchive(filePath, false) { savedPath ->
            onDone(savedPath)
        }
    }

    private fun classifyResourceType(
        url: String,
        accept: String,
        isMainFrame: Boolean,
    ): String {
        if (isMainFrame) {
            return "Document"
        }
        val clean = url.substringBefore('?').lowercase()
        return classifyByExtension(clean, accept)
            ?: classifyByAcceptHeader(accept, clean)
            ?: "Other"
    }

    /** Classifies a resource from its URL extension or accept header, or null. */
    private fun classifyByExtension(clean: String, accept: String): String? =
        classifyScriptOrStyle(clean, accept)
            ?: classifyMediaType(clean)
            ?: classifyImageOrFont(clean)

    /** Classifies a script or stylesheet resource, or null. */
    private fun classifyScriptOrStyle(clean: String, accept: String): String? =
        when {
            clean.endsWith(".js") || clean.endsWith(".mjs") || accept.contains("javascript") -> "Script"
            clean.endsWith(".css") || accept.contains(MIME_TYPE_TEXT_CSS) -> "Stylesheet"
            else -> null
        }

    /** Classifies a video or audio resource, or null. */
    private fun classifyMediaType(clean: String): String? =
        when {
            VIDEO_EXTENSIONS.any { clean.endsWith(it) } -> "Video"
            AUDIO_EXTENSIONS.any { clean.endsWith(it) } -> "Audio"
            else -> null
        }

    /** Classifies an image or font resource, or null. */
    private fun classifyImageOrFont(clean: String): String? =
        when {
            IMAGE_EXTENSIONS.any { clean.endsWith(it) } -> RESOURCE_TYPE_IMAGE_LABEL
            FONT_EXTENSIONS.any { clean.endsWith(it) } -> "Font"
            else -> null
        }

    /** Classifies a resource from its accept header, or null. */
    private fun classifyByAcceptHeader(accept: String, clean: String): String? =
        when {
            accept.contains("application/json") || clean.contains("/api/") -> "XHR/API"
            accept.contains("image/") -> RESOURCE_TYPE_IMAGE_LABEL
            accept.contains("video/") -> "Video"
            accept.contains("audio/") -> "Audio"
            else -> null
        }

    private fun buildRedirectResponse(target: String, resourceType: String): WebResourceResponse {
        val lower = target.lowercase()
        val spec = redirectScriptOrStyleSpec(lower) ?: redirectMediaOrFrameSpec(lower)
        return if (spec != null) {
            responseFromSpec(spec)
        } else {
            buildBlockedResponse(resourceType)
        }
    }

    /** Returns the replacement response for a script or stylesheet redirect, or null. */
    private fun redirectScriptOrStyleSpec(lower: String): ResponseSpec? =
        when {
            lower.contains("js") || lower == "noopjs" -> {
                ResponseSpec(
                    "application/javascript",
                    CHARSET_UTF_8_LOWER,
                    HTTP_OK,
                    "OK",
                    "/* no-op */".toByteArray(Charsets.UTF_8),
                )
            }

            lower.contains("css") || lower == "noopcss" -> {
                ResponseSpec(MIME_TYPE_TEXT_CSS, CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            }

            else -> {
                null
            }
        }

    /** Returns the replacement response for an image or frame redirect, or null. */
    private fun redirectMediaOrFrameSpec(lower: String): ResponseSpec? =
        when {
            lower.contains("gif") || lower.contains("png") || lower.contains("1x1") -> {
                ResponseSpec(MIME_TYPE_IMAGE_GIF, null, HTTP_OK, "OK", TRANSPARENT_GIF_BYTES)
            }

            lower.contains("html") || lower == "noopframe" -> {
                ResponseSpec("text/html", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            }

            else -> {
                null
            }
        }

    private fun buildBlockedResponse(resourceType: String): WebResourceResponse =
        responseFromSpec(blockedResponseSpec(resourceType))

    /** Returns the response specification for a blocked resource type. */
    private fun blockedResponseSpec(resourceType: String): ResponseSpec =
        when (resourceType) {
            "Script" -> ResponseSpec("application/javascript", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", BLOCKED_JS_BYTES)
            "Stylesheet" -> ResponseSpec(MIME_TYPE_TEXT_CSS, CHARSET_UTF_8_LOWER, HTTP_OK, "OK", EMPTY_BYTES)
            "XHR/API" -> ResponseSpec("application/json", CHARSET_UTF_8_LOWER, HTTP_OK, "OK", BLOCKED_JSON_BYTES)
            RESOURCE_TYPE_IMAGE_LABEL -> ResponseSpec(MIME_TYPE_IMAGE_GIF, null, HTTP_OK, "OK", TRANSPARENT_GIF_BYTES)
            else -> ResponseSpec("text/plain", CHARSET_UTF_8_LOWER, HTTP_NO_CONTENT, "Blocked by Nox", EMPTY_BYTES)
        }

    /** Builds a WebResourceResponse from a response specification. */
    private fun responseFromSpec(spec: ResponseSpec): WebResourceResponse =
        WebResourceResponse(
            spec.mimeType,
            spec.encoding,
            spec.statusCode,
            spec.reasonPhrase,
            BLOCKED_RESPONSE_HEADERS,
            ByteArrayInputStream(spec.body),
        )

    /** The specification of a synthetic WebResourceResponse. */
    private data class ResponseSpec(
        val mimeType: String,
        val encoding: String?,
        val statusCode: Int,
        val reasonPhrase: String,
        val body: ByteArray,
    )

    private fun detectSniffableMedia(url: String, accept: String): Pair<SniffedCategory, String>? {
        val clean = url.substringBefore('?').lowercase()
        return detectVideoMedia(clean)
            ?: detectAudioMedia(clean)
            ?: detectDocumentMedia(clean)
            ?: detectImageMedia(clean)
            ?: detectMediaByAccept(accept)
    }

    /** Detects a sniffable video from a URL, or null. */
    private fun detectVideoMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".mp4") -> SniffedCategory.VIDEO to "video/mp4"
            clean.endsWith(".m3u8") -> SniffedCategory.VIDEO to "application/x-mpegURL"
            clean.endsWith(".webm") -> SniffedCategory.VIDEO to "video/webm"
            clean.endsWith(".mpd") -> SniffedCategory.VIDEO to "application/dash+xml"
            clean.endsWith(".mkv") -> SniffedCategory.VIDEO to "video/x-matroska"
            else -> null
        }

    /** Detects a sniffable audio file from a URL, or null. */
    private fun detectAudioMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".mp3") -> SniffedCategory.AUDIO to "audio/mpeg"
            clean.endsWith(".m4a") -> SniffedCategory.AUDIO to "audio/mp4"
            clean.endsWith(".ogg") -> SniffedCategory.AUDIO to "audio/ogg"
            clean.endsWith(".wav") -> SniffedCategory.AUDIO to "audio/wav"
            clean.endsWith(".flac") -> SniffedCategory.AUDIO to "audio/flac"
            else -> null
        }

    /** Detects a sniffable document or archive from a URL, or null. */
    private fun detectDocumentMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".pdf") -> SniffedCategory.OTHER to "application/pdf"
            clean.endsWith(".zip") || clean.endsWith(".apk") -> SniffedCategory.OTHER to "application/octet-stream"
            else -> null
        }

    /** Detects a sniffable image from a URL, or null. */
    private fun detectImageMedia(clean: String): Pair<SniffedCategory, String>? =
        when {
            clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> SniffedCategory.IMAGE to "image/jpeg"
            clean.endsWith(".png") -> SniffedCategory.IMAGE to "image/png"
            clean.endsWith(".webp") -> SniffedCategory.IMAGE to "image/webp"
            clean.endsWith(".gif") -> SniffedCategory.IMAGE to MIME_TYPE_IMAGE_GIF
            else -> null
        }

    /** Detects a sniffable media type from an accept header, or null. */
    private fun detectMediaByAccept(accept: String): Pair<SniffedCategory, String>? =
        when {
            accept.startsWith("video/") -> SniffedCategory.VIDEO to "video/*"
            accept.startsWith("audio/") -> SniffedCategory.AUDIO to "audio/*"
            else -> null
        }

    /**
     * Applies the settings.
     */
    @SuppressLint("SetJavaScriptEnabled")
    public fun applySettings(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    ) {
        currentSettings = settings
        if (tab.domain.isNotBlank()) {
            tabDomains[tab.id] = tab.domain
        }
        val ws = webView.settings
        val site = settings.effectiveSiteConfigFor(tab.domain)
        val resolvedCacheMode = resolveCacheMode(webView.context, tab.isIncognito)
        configureWebSettings(webView, tab, settings)
        configureServiceWorkerCache(tab, resolvedCacheMode)
        configureUserAgent(webView, tab, settings)
        configureSafeBrowsingAndBackground(webView, settings)

        val shouldForceDark = settings.nightMode && settings.forceDarkWeb
        configureDarkMode(ws, shouldForceDark)
        syncNightModeCss(webView, shouldForceDark)

        WebView.setWebContentsDebuggingEnabled(settings.advanced.enableWebpageDebugging)
        applyCookieSettings(webView, tab, site)
    }

    /** Applies the safe-browsing flag and background color of a WebView. */
    private fun configureSafeBrowsingAndBackground(webView: WebView, settings: NoxSettings) {
        val ws = webView.settings
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(ws, !settings.advanced.disableSafeBrowsing)
        }
        webView.setBackgroundColor(
            if (settings.nightMode) {
                android.graphics.Color.parseColor("#17191C")
            } else {
                android.graphics.Color.WHITE
            },
        )
    }

    /** Applies the core WebSettings for a tab. */
    private fun configureWebSettings(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    ) {
        val ws = webView.settings
        val site = settings.effectiveSiteConfigFor(tab.domain)
        ws.javaScriptEnabled = site.javascriptAllowed
        // DOM storage, Web SQL/IndexedDB database storage, and offline-aware HTTP/ServiceWorker
        // caching for offline reading (note: legacy WebSettings.setAppCacheEnabled was removed in API 33).
        ws.domStorageEnabled = !tab.isIncognito
        ws.loadsImagesAutomatically = settings.showImages && site.imagesAllowed
        ws.blockNetworkImage = !(settings.showImages && site.imagesAllowed)
        ws.textZoom = site.textSizePercent
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.useWideViewPort = tab.isDesktopSite || site.desktopSite
        ws.loadWithOverviewMode = true
        ws.mediaPlaybackRequiresUserGesture = true
        ws.allowFileAccess = true
        ws.allowContentAccess = true
        ws.setSupportMultipleWindows(true)
        ws.javaScriptCanOpenWindowsAutomatically = site.popupsMode != PERMISSION_LABEL_BLOCKED
        ws.cacheMode = resolveCacheMode(webView.context, tab.isIncognito)
    }

    /** Applies the service-worker cache mode for a non-incognito tab. */
    private fun configureServiceWorkerCache(tab: BrowserTab, resolvedCacheMode: Int) {
        if (!tab.isIncognito) {
            runCatching {
                ServiceWorkerController.getInstance().serviceWorkerWebSettings.apply {
                    cacheMode = resolvedCacheMode
                    allowContentAccess = true
                    allowFileAccess = true
                }
            }
        }
    }

    /** Applies the user-agent string for a tab. */
    private fun configureUserAgent(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    ) {
        val site = settings.effectiveSiteConfigFor(tab.domain)
        val customUa =
            UrlHelper.resolveUserAgentString(
                settings = settings,
                desktopSite = tab.isDesktopSite || site.desktopSite,
            )
        webView.settings.userAgentString = customUa
            ?: WebSettings.getDefaultUserAgent(webView.context).replace("; wv)", ")")
    }

    /** Applies algorithmic darkening or legacy force-dark for a tab. */
    private fun configureDarkMode(ws: WebSettings, shouldForceDark: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)
        ) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(ws, shouldForceDark)
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            @Suppress("DEPRECATION")
            WebSettingsCompat.setForceDark(
                ws,
                if (shouldForceDark) {
                    WebSettingsCompat.FORCE_DARK_ON
                } else {
                    WebSettingsCompat.FORCE_DARK_OFF
                },
            )
        }
    }

    /** Applies the cookie policy for a tab. */
    private fun applyCookieSettings(
        webView: WebView,
        tab: BrowserTab,
        site: SiteConfig,
    ) {
        val cookieManager = CookieManager.getInstance()
        when (site.cookiesMode) {
            PERMISSION_LABEL_BLOCKED -> {
                cookieManager.setAcceptCookie(false)
                cookieManager.setAcceptThirdPartyCookies(webView, false)
            }

            "Allowed" -> {
                cookieManager.setAcceptCookie(!tab.isIncognito)
                cookieManager.setAcceptThirdPartyCookies(webView, !tab.isIncognito)
            }

            else -> {
                cookieManager.setAcceptCookie(!tab.isIncognito)
                cookieManager.setAcceptThirdPartyCookies(webView, false)
            }
        }
    }

    /**
     * Updates the all tabs settings.
     * @param tabs the tabs.
     * @param settings the settings.
     */
    public fun updateAllTabsSettings(tabs: List<BrowserTab>, settings: NoxSettings) {
        currentSettings = settings
        tabs.forEach { tab ->
            views[tab.id]?.let { wv -> applySettings(wv, tab, settings) }
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun resolveCacheMode(context: Context, isIncognito: Boolean): Int =
        when {
            isIncognito -> WebSettings.LOAD_NO_CACHE
            !isNetworkAvailable(context) -> WebSettings.LOAD_CACHE_ELSE_NETWORK
            else -> WebSettings.LOAD_DEFAULT
        }

    /**
     * Returns whether has web view.
     * @param tabId the tab id.
     * @return the web view.
     */
    public fun hasWebView(tabId: Long): Boolean = views.containsKey(tabId)

    /**
     * Performs the park at homepage operation.
     * @param tabId the tab id.
     */
    public fun parkAtHomepage(tabId: Long) {
        scrollObservers.remove(tabId)
        destroyTab(tabId)
    }

    /**
     * Returns the url.
     */
    public fun loadUrl(
        tab: BrowserTab,
        url: String,
        settings: NoxSettings,
    ) {
        val wv = getOrCreateWebView(tab, settings)
        wv.onResume()
        wv.settings.cacheMode = resolveCacheMode(wv.context, tab.isIncognito)
        loadUrlWithPrivacyHeaders(wv, url, settings)
    }

    private fun loadUrlWithPrivacyHeaders(
        webView: WebView,
        url: String,
        settings: NoxSettings,
    ) {
        if (url.startsWith("file://")) {
            webView.loadUrl(url)
            return
        }
        val headers = privacyHeaders(settings)
        if (headers.isEmpty()) {
            webView.loadUrl(url)
        } else {
            webView.loadUrl(url, headers)
        }
    }

    /** Builds the privacy headers for a URL load. */
    private fun privacyHeaders(settings: NoxSettings): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        if (settings.privacy.doNotTrack) {
            headers["DNT"] = "1"
        }
        if (settings.privacy.doNotSellOrShareData) {
            headers["Sec-GPC"] = "1"
        }
        if (settings.advanced.saveData) {
            headers["Save-Data"] = "on"
        }
        return headers
    }

    /**
     * Performs the reload operation.
     * @param tabId the tab id.
     */
    public fun reload(tabId: Long) {
        views[tabId]?.let { wv ->
            val isIncognito = !wv.settings.domStorageEnabled
            wv.settings.cacheMode = resolveCacheMode(wv.context, isIncognito)
            wv.reload()
        }
    }

    /**
     * Returns whether can go back.
     * @param tabId the tab id.
     * @return the go back.
     */
    public fun canGoBack(tabId: Long): Boolean = views[tabId]?.canGoBack() == true

    /**
     * Returns the go back.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the back.
     */
    public fun goBack(tabId: Long, withoutReloading: Boolean = true): Boolean {
        val wv = views[tabId] ?: return false
        val isIncognito = !wv.settings.domStorageEnabled
        return if (wv.canGoBack()) {
            wv.settings.cacheMode =
                if (withoutReloading && !isIncognito) {
                    WebSettings.LOAD_CACHE_ELSE_NETWORK
                } else {
                    resolveCacheMode(wv.context, isIncognito)
                }
            wv.goBack()
            if (!withoutReloading) {
                wv.postDelayed({ wv.reload() }, RELOAD_DELAY_MS)
            } else {
                wv.postDelayed({
                    wv.settings.cacheMode = resolveCacheMode(wv.context, isIncognito)
                }, CACHE_MODE_RESTORE_DELAY_MS)
            }
            true
        } else {
            false
        }
    }

    /**
     * Returns the go forward.
     * @param tabId the tab id.
     * @param withoutReloading the without reloading.
     * @return the forward.
     */
    public fun goForward(tabId: Long, withoutReloading: Boolean = true): Boolean {
        val wv = views[tabId] ?: return false
        val isIncognito = !wv.settings.domStorageEnabled
        return if (wv.canGoForward()) {
            wv.settings.cacheMode =
                if (withoutReloading && !isIncognito) {
                    WebSettings.LOAD_CACHE_ELSE_NETWORK
                } else {
                    resolveCacheMode(wv.context, isIncognito)
                }
            wv.goForward()
            if (!withoutReloading) {
                wv.postDelayed({ wv.reload() }, RELOAD_DELAY_MS)
            } else {
                wv.postDelayed({
                    wv.settings.cacheMode = resolveCacheMode(wv.context, isIncognito)
                }, CACHE_MODE_RESTORE_DELAY_MS)
            }
            true
        } else {
            false
        }
    }

    /**
     * Returns the in page.
     * @param tabId the tab id.
     * @param query the query.
     */
    public fun findInPage(tabId: Long, query: String) {
        val wv = views[tabId] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            callbacks.onFindResult(tabId, 0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    /**
     * Returns the next.
     * @param tabId the tab id.
     * @param forward the forward.
     */
    public fun findNext(tabId: Long, forward: Boolean) {
        views[tabId]?.findNext(forward)
    }

    /**
     * Deletes the find.
     * @param tabId the tab id.
     */
    public fun clearFind(tabId: Long) {
        views[tabId]?.clearMatches()
    }

    /**
     * Performs the extract source operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    public fun extractSource(tabId: Long, onResult: (String) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onResult("<!-- Tidak ada halaman aktif -->")
            return
        }
        wv.evaluateJavascript("document.documentElement.outerHTML") { raw ->
            val unescaped =
                runCatching {
                    JSONObject("{\"v\":$raw}").getString("v")
                }.getOrElse { raw ?: "<!-- Sumber kosong -->" }
            onResult(unescaped)
        }
    }

    /**
     * Performs the extract reader content operation.
     * @param tabId the tab id.
     * @param onResult the on result.
     */
    public fun extractReaderContent(tabId: Long, onResult: (ReaderContent) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onResult(
                ReaderContent(
                    title = "Reader mode",
                    byline = "",
                    paragraphs = listOf("Tidak ada konten untuk dibaca."),
                    isArticleExtracted = false,
                ),
            )
            return
        }
        wv.evaluateJavascript(ReaderExtractor.extractionScript) { raw ->
            onResult(
                ReaderExtractor.parseResult(
                    rawEvalResult = raw,
                    fallbackTitle = wv.title,
                    fallbackUrl = wv.url,
                ),
            )
        }
    }

    private fun syncNightModeCss(view: WebView?, enable: Boolean) {
        if (view == null) {
            return
        }
        val script =
            if (!enable) {
                NIGHT_MODE_OFF_JS
            } else {
                NIGHT_MODE_ON_JS
            }
        view.evaluateJavascript(script, null)
    }

    /**
     * Applies the network settings.
     * @param settings the settings.
     */
    public fun applyNetworkSettings(settings: NoxSettings) {
        currentSettings = settings
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            dohProxyServer.stop()
            return
        }
        val isManualProxy =
            settings.proxyEnabled && settings.proxyHost.isNotBlank() && settings.proxyPort in 1..MAX_PROXY_PORT
        if (isManualProxy) {
            applyManualProxy(settings)
        } else {
            applyDohOrClearProxy(settings)
        }
    }

    /** Applies a manual HTTP proxy override. */
    private fun applyManualProxy(settings: NoxSettings) {
        dohProxyServer.stop()
        val config =
            ProxyConfig
                .Builder()
                .addProxyRule("${settings.proxyHost}:${settings.proxyPort}")
                .addDirect()
                .build()
        ProxyController.getInstance().setProxyOverride(config, mainExecutor) {}
    }

    /** Applies the DNS-over-HTTPS proxy, or clears the proxy override. */
    private fun applyDohOrClearProxy(settings: NoxSettings) {
        val dohEndpoint = settings.dnsProvider.resolveEndpoint(settings.customDohUrl)
        val useDoh =
            settings.dnsProvider != DnsProviderMode.SYSTEM &&
                dohEndpoint.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        if (useDoh) {
            dohProxyServer.startOrUpdate(dohEndpoint) { localPort ->
                mainHandler.post {
                    setLocalProxyOverride(localPort)
                }
            }
        } else {
            dohProxyServer.stop()
            ProxyController.getInstance().clearProxyOverride(mainExecutor) {}
        }
    }

    /** Overrides the proxy with the local DNS-over-HTTPS proxy on the given port. */
    private fun setLocalProxyOverride(localPort: Int) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            return
        }
        val config =
            ProxyConfig
                .Builder()
                .addProxyRule("127.0.0.1:$localPort")
                .addDirect()
                .build()
        ProxyController.getInstance().setProxyOverride(config, mainExecutor) {}
    }

    /**
     * Applies the proxy.
     */
    public fun applyProxy(
        enabled: Boolean,
        host: String,
        port: Int,
    ) {
        applyNetworkSettings(
            currentSettings.copy(proxyEnabled = enabled, proxyHost = host, proxyPort = port),
        )
    }

    /**
     * Deletes the web data.
     */
    public fun clearWebData(
        cache: Boolean,
        formData: Boolean,
        webStorage: Boolean,
        cookies: Boolean,
    ) {
        if (cache) {
            dohResolver.clearCache()
            views.values.forEach { it.clearCache(true) }
        }
        if (formData) {
            views.values.forEach { it.clearFormData() }
        }
        if (webStorage) {
            WebStorage.getInstance().deleteAllData()
        }
        if (cookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    /**
     * Returns whether has active views.
     * @return the active views.
     */
    public fun hasActiveViews(): Boolean = views.isNotEmpty()

    /**
     * Returns the print page.
     * @param tabId the tab id.
     * @param activity the activity.
     * @return the page.
     */
    public fun printPage(tabId: Long, activity: Activity): Boolean {
        val wv = views[tabId] ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = (wv.title?.takeIf { it.isNotBlank() } ?: "Nox Page")
        val adapter = wv.createPrintDocumentAdapter(jobName)
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        return true
    }

    /**
     * Returns the capture tab thumbnail.
     * @param tabId the tab id.
     * @return the tab thumbnail, or null if not found.
     */
    public fun captureTabThumbnail(tabId: Long): Bitmap? {
        val wv = views[tabId] ?: return null
        val w = wv.width
        val h = wv.height
        if (w <= 0 || h <= 0) {
            return null
        }
        val scale = THUMBNAIL_SCALE
        val bmpW = (w * scale).toInt().coerceIn(MIN_THUMBNAIL_DIMENSION_PX, MAX_THUMBNAIL_WIDTH_PX)
        val bmpH = (h * scale).toInt().coerceIn(MIN_THUMBNAIL_DIMENSION_PX, MAX_THUMBNAIL_HEIGHT_PX)
        return runCatching {
            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            canvas.translate(-wv.scrollX.toFloat(), -wv.scrollY.toFloat())
            wv.draw(canvas)
            bmp
        }.getOrNull()
    }

    /**
     * Performs the destroy tab operation.
     */
    public fun destroyTab(
        tabId: Long,
        clearPrivacyData: Boolean = false,
        clearSharedStorageAndCookies: Boolean = false,
    ) {
        callbacks.onHideCustomView(tabId)
        tabDomains.remove(tabId)
        pageBridgeTokens.remove(tabId)
        views.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            if (clearPrivacyData) {
                clearWebViewPrivacyData(wv)
            }
            wv.destroy()
        }
        if (clearPrivacyData) {
            dohResolver.clearCache()
            clearSharedPrivacyData(clearSharedStorageAndCookies)
        }
    }

    /** Clears a WebView's private browsing data. */
    private fun clearWebViewPrivacyData(wv: WebView) {
        runCatching {
            wv.clearMatches()
            wv.clearHistory()
            wv.clearCache(true)
            wv.clearFormData()
            wv.clearSslPreferences()
        }
    }

    /** Clears shared cookies and storage when destroying a tab. */
    private fun clearSharedPrivacyData(clearSharedStorageAndCookies: Boolean) {
        runCatching {
            val cm = CookieManager.getInstance()
            if (clearSharedStorageAndCookies) {
                cm.removeAllCookies(null)
                WebStorage.getInstance().deleteAllData()
            } else {
                cm.removeSessionCookies(null)
            }
            cm.flush()
        }
    }

    /**
     * Performs the destroy all operation.
     */
    public fun destroyAll() {
        dohProxyServer.shutdown()
        tabDomains.clear()
        pageBridgeTokens.clear()
        views.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        views.clear()
    }

    private fun parseLongPressJson(rawResult: String?): JSONObject? {
        val trimmed = rawResult?.trim() ?: return null
        if (trimmed.isEmpty() || trimmed == "null") {
            return null
        }
        return runCatching { unwrapLongPressJsonValue(trimmed) }.getOrNull()
    }

    /** Unwraps a long-press inspection result, which may be double-encoded JSON. */
    private fun unwrapLongPressJsonValue(trimmed: String): JSONObject? =
        when (val unwrapped = org.json.JSONTokener(trimmed).nextValue()) {
            is JSONObject -> {
                unwrapped
            }

            is String -> {
                if (unwrapped.isBlank() || unwrapped == "null") {
                    null
                } else {
                    JSONObject(unwrapped)
                }
            }

            else -> {
                null
            }
        }

    /**
     * The companion object.
     */
    public companion object {
        private const val HTTP_OK = 200
        private const val HTTP_NO_CONTENT = 204
        private const val BRIDGE_TOKEN_LENGTH = 16
        private const val SCROLL_DIRECTION_THRESHOLD_PX = 16
        private const val CLEANUP_DELAY_MS = 2500L
        private const val MAX_COSMETIC_SELECTORS = 250
        private const val RELOAD_DELAY_MS = 180L
        private const val CACHE_MODE_RESTORE_DELAY_MS = 400L
        private const val MAX_PROXY_PORT = 65_535
        private const val THUMBNAIL_SCALE = 0.25f
        private const val MIN_THUMBNAIL_DIMENSION_PX = 48
        private const val MAX_THUMBNAIL_WIDTH_PX = 360
        private const val MAX_THUMBNAIL_HEIGHT_PX = 480
        private val EMPTY_BYTES = ByteArray(0)
        private val TRANSPARENT_GIF_BYTES =
            byteArrayOf(
                0x47,
                0x49,
                0x46,
                0x38,
                0x39,
                0x61,
                0x01,
                0x00,
                0x01,
                0x00,
                0x80.toByte(),
                0x00,
                0x00,
                0x00,
                0x00,
                0x00,
                0xFF.toByte(),
                0xFF.toByte(),
                0xFF.toByte(),
                0x21,
                0xF9.toByte(),
                0x04,
                0x01,
                0x00,
                0x00,
                0x00,
                0x00,
                0x2C,
                0x00,
                0x00,
                0x00,
                0x00,
                0x01,
                0x00,
                0x01,
                0x00,
                0x00,
                0x02,
                0x01,
                0x44,
                0x00,
                0x3B,
            )
        private val BLOCKED_JS_BYTES = "/* blocked by Nox */".toByteArray(Charsets.UTF_8)
        private val BLOCKED_JSON_BYTES = "{}".toByteArray(Charsets.UTF_8)
        private val VIDEO_EXTENSIONS = listOf(".mp4", ".m3u8", ".webm", ".mpd")
        private val AUDIO_EXTENSIONS = listOf(".mp3", ".m4a", ".ogg", ".wav")
        private val IMAGE_EXTENSIONS = listOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg", ".ico")
        private val FONT_EXTENSIONS = listOf(".woff", ".woff2", ".ttf")
        private val LONG_PRESS_INSPECT_JS =
            """
            (function() {
              try {
                var el = document.elementFromPoint(__NOX_CSS_X__, __NOX_CSS_Y__);
                if (!el) return null;
                var a = el.closest ? el.closest('a[href]') : null;
                var img = (el.tagName === 'IMG') ? el : (el.closest ? el.closest('img') : null);
                var media = (el.tagName === 'VIDEO' || el.tagName === 'AUDIO') ? el : (el.closest ? el.closest('video,audio') : null);
                var href = a ? (a.href || a.getAttribute('href') || '') : '';
                var imgSrc = img ? (img.currentSrc || img.src || '') : '';
                var mediaSrc = media ? (media.currentSrc || media.src || '') : '';
                var txt = '';
                if (a && a.innerText) {
                  txt = a.innerText.trim();
                } else if (img && (img.alt || img.title)) {
                  txt = (img.alt || img.title || '').trim();
                } else if (el.innerText && el.tagName !== 'BODY' && el.tagName !== 'HTML') {
                  txt = el.innerText.trim();
                }
                if (txt.length > 220) txt = txt.substring(0, 220);
                return JSON.stringify({
                  href: href,
                  img: imgSrc,
                  media: mediaSrc,
                  text: txt
                });
              } catch (e) {
                return null;
              }
            })();
            """.trimIndent()
        private val COSMETIC_AD_RULES_JS =
            """
            (function(){
              var cssText = __NOX_CSS__;
              function ensureStyle() {
                var root = document.head || document.documentElement;
                if (!root) return false;
                var styleEl = document.getElementById('nox-adblock-css');
                if (!styleEl) {
                  styleEl = document.createElement('style');
                  styleEl.id = 'nox-adblock-css';
                  root.appendChild(styleEl);
                }
                if (styleEl.textContent !== cssText) {
                  styleEl.textContent = cssText;
                }
                return true;
              }
              ensureStyle();
              if (!window.__noxCosmeticObserverInstalled && document.documentElement) {
                window.__noxCosmeticObserverInstalled = true;
                var combined = __NOX_COMBINED_SELECTOR__;
                var scheduled = false;
                function hideDynamic() {
                  scheduled = false;
                  ensureStyle();
                  if (!combined) return;
                  try {
                    var nodes = document.querySelectorAll(combined);
                    for (var i = 0; i < nodes.length; i++) {
                      nodes[i].style.setProperty('display', 'none', 'important');
                      nodes[i].style.setProperty('visibility', 'hidden', 'important');
                    }
                  } catch (e) {}
                }
                var observer = new MutationObserver(function() {
                  if (!scheduled) {
                    scheduled = true;
                    (window.requestAnimationFrame || setTimeout)(hideDynamic, 16);
                  }
                });
                observer.observe(document.documentElement, { childList: true, subtree: true });
              }
            })();
            """.trimIndent()
        private val YOUTUBE_AD_SKIPPER_JS =
            """
            (function(){
              if (window.__noxYtAdSkipperInstalled) return;
              window.__noxYtAdSkipperInstalled = true;
              var wasMutedBeforeAd = null;
              function trySkipYouTubeAd() {
                var player = document.querySelector('#movie_player, .html5-video-player');
                var video = player ? player.querySelector('video') : document.querySelector('video');
                var isAd = player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting'));
                if (!isAd) {
                  if (wasMutedBeforeAd !== null && video) {
                    video.muted = wasMutedBeforeAd;
                    if (video.playbackRate > 2) video.playbackRate = 1;
                    wasMutedBeforeAd = null;
                  }
                  return;
                }
                var skipSelectors = [
                  '.ytp-skip-ad-button',
                  '.ytp-ad-skip-button',
                  '.ytp-ad-skip-button-modern',
                  '.ytp-ad-skip-button-slot button'
                ];
                for (var i = 0; i < skipSelectors.length; i++) {
                  var btn = document.querySelector(skipSelectors[i]);
                  if (btn && btn.offsetParent !== null) {
                    btn.click();
                    return;
                  }
                }
                if (video) {
                  if (wasMutedBeforeAd === null) {
                    wasMutedBeforeAd = video.muted;
                  }
                  video.muted = true;
                  if (isFinite(video.duration) && video.duration > 0 && video.currentTime < video.duration - 0.15) {
                    video.currentTime = video.duration - 0.05;
                  } else {
                    video.playbackRate = 16;
                  }
                }
              }
              var root = document.body || document.documentElement;
              if (root) {
                var obs = new MutationObserver(function() { trySkipYouTubeAd(); });
                obs.observe(root, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
              }
              setInterval(trySkipYouTubeAd, 500);
              trySkipYouTubeAd();
            })();
            """.trimIndent()
        private val PASSWORD_CAPTURE_HOOK_JS =
            """
            (function(){
              if (window.__noxPwHooked) return;
              window.__noxPwHooked = true;
              var noxToken = '__NOX_TOKEN__';
              document.addEventListener('submit', function(ev){
                try {
                  var form = ev.target;
                  if (!form || !form.querySelector) return;
                  var pwInput = form.querySelector('input[type="password"]');
                  if (!pwInput || !pwInput.value) return;
                  var userInput = form.querySelector('input[type="email"], input[type="text"], input[name*="user" i], input[name*="mail" i], input[name*="login" i]');
                  var username = userInput ? (userInput.value || '') : '';
                  if (window.NoxBridge && window.NoxBridge.onFormCredentials) {
                    window.NoxBridge.onFormCredentials(noxToken, location.href, username, pwInput.value);
                  }
                } catch(e){}
              }, true);
            })();
            """.trimIndent()
        private val DOM_MEDIA_SCAN_JS =
            """
            (function(){
              try {
                var noxToken = '__NOX_TOKEN__';
                var items = [];
                var seen = {};
                function push(url, kind, title){
                  if (!url || !/^https?:\/\//i.test(url) || seen[url]) return;
                  seen[url] = true;
                  items.push({url: url, kind: kind, title: (title || '').slice(0, 80)});
                }
                document.querySelectorAll('video, video source').forEach(function(el){
                  push(el.currentSrc || el.src, 'video', document.title);
                });
                document.querySelectorAll('audio, audio source').forEach(function(el){
                  push(el.currentSrc || el.src, 'audio', document.title);
                });
                Array.from(document.querySelectorAll('img')).slice(0, 40).forEach(function(el){
                  if ((el.naturalWidth || el.width || 0) >= 120) {
                    push(el.currentSrc || el.src, 'image', el.alt || '');
                  }
                });
                if (items.length && window.NoxBridge && window.NoxBridge.onDomMediaBatch) {
                  window.NoxBridge.onDomMediaBatch(noxToken, JSON.stringify(items));
                }
              } catch(e){}
            })();
            """.trimIndent()
        private val MARK_AS_AD_PICKER_JS =
            """
            (function(){
              if (window.__noxAdPickerCleanup) { window.__noxAdPickerCleanup(); return; }
              var noxToken = '__NOX_TOKEN__';
              var banner = document.createElement('div');
              banner.id = 'nox-adpicker-banner';
              banner.textContent = 'Ketuk elemen iklan untuk diblokir · Ketuk sini untuk batal';
              banner.style.cssText = 'position:fixed;top:12px;left:12px;right:12px;z-index:2147483647;background:#111315;color:#fff;padding:12px 16px;border-radius:12px;font:600 13px sans-serif;text-align:center;box-shadow:0 8px 24px rgba(0,0,0,.45);border:1px solid #3B82F6;';
              document.documentElement.appendChild(banner);
              function buildSelector(el){
                if (el.id) return '#' + CSS.escape(el.id);
                var cls = Array.from(el.classList || []).filter(function(c){ return c && c.length < 40; }).slice(0, 2);
                if (cls.length) return el.tagName.toLowerCase() + '.' + cls.map(CSS.escape).join('.');
                return el.tagName.toLowerCase();
              }
              function onClick(ev){
                if (ev.target === banner) { cleanup(); ev.preventDefault(); ev.stopPropagation(); return; }
                ev.preventDefault();
                ev.stopPropagation();
                var el = ev.target;
                if (el && el !== document.body && el !== document.documentElement) {
                  var sel = buildSelector(el);
                  el.style.setProperty('display', 'none', 'important');
                  if (window.NoxBridge && window.NoxBridge.onMarkAdSelector) {
                    window.NoxBridge.onMarkAdSelector(noxToken, location.hostname, sel);
                  }
                }
                cleanup();
              }
              function cleanup(){
                document.removeEventListener('click', onClick, true);
                if (banner && banner.parentNode) banner.parentNode.removeChild(banner);
                window.__noxAdPickerCleanup = null;
              }
              window.__noxAdPickerCleanup = cleanup;
              document.addEventListener('click', onClick, true);
            })();
            """.trimIndent()
        private val NIGHT_MODE_OFF_JS =
            """
            (function(){
              var old = document.getElementById('nox-night-style');
              if (old) old.remove();
              var root = document.documentElement;
              if (root) {
                root.style.colorScheme = '';
              }
            })();
            """.trimIndent()

        // Do NOT set `root.style.colorScheme = 'dark'` or inject `filter: invert(...)`:
        // forcing `colorScheme = 'dark'` tricks WebView ALGORITHMIC_DARKENING into
        // thinking light-only pages (like Google reCAPTCHA / unusual traffic) already
        // handle dark mode, leaving dark-gray text on a dark background.
        // Let native ALGORITHMIC_DARKENING / FORCE_DARK darken pages cleanly.
        private val NIGHT_MODE_ON_JS =
            """
            (function(){
              var old = document.getElementById('nox-night-style');
              if (old) old.remove();
              var root = document.documentElement;
              if (root && root.style.colorScheme === 'dark') {
                root.style.colorScheme = '';
              }
            })();
            """.trimIndent()
        private val BLOCKED_RESPONSE_HEADERS =
            mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "max-age=300",
            )
    }
}
