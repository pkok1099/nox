package com.onlasdan.nox.webview

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxPageErrorMapper
import com.onlasdan.nox.ui.error.localized
import com.onlasdan.nox.ui.state.BrowserTab

private const val OPAQUE_ORIGIN = "null"

/**
 * Returns the host of a permission-request [origin], or null when the origin is
 * missing, opaque, or cannot be parsed. Callers must deny the request on null.
 */
internal fun permissionOriginHost(origin: String?): String? {
    val raw = origin?.trim().orEmpty()
    if (raw.isEmpty() || raw.equals(OPAQUE_ORIGIN, ignoreCase = true)) {
        return null
    }
    val host =
        raw
            .toUri()
            .host
            ?.trim()
            .orEmpty()
    return host.takeIf { isUsableHost(it) }
}

/**
 * Returns whether [originHost] and [domain] identify the same site after host
 * normalization. Null, empty, and `"null"` (opaque) hosts never match a site.
 * Both sides use the same normalization because [UrlHelper.extractDomain] drops
 * a leading `www.`, so a `www.*` page still matches its own site config.
 */
internal fun originMatchesDomain(originHost: String?, domain: String?): Boolean {
    if (!isUsableHost(originHost) || !isUsableHost(domain)) {
        return false
    }
    val host = normalizeComparableHost(originHost)
    val configured = normalizeComparableHost(domain)
    if (host.isEmpty() || configured.isEmpty()) {
        return false
    }
    return host == configured
}

/** Reports an upgrade failure for a failed main frame of a tab that loaded over an upgrade. */
internal fun notifyHttpsOnlyUpgradeFailureIfNeeded(
    state: WebViewPoolState,
    callbacks: WebViewCallbacks,
    tabId: Long,
) {
    if (!state.currentSettings.privacy.httpsOnly || !state.upgradedTabs.contains(tabId)) {
        return
    }
    callbacks.onHttpsOnlyUpgradeFailed(tabId, state.upgradeProvenanceFor(tabId)?.originalHttpUrl)
}

/** Returns whether [raw] is a concrete host rather than a missing/opaque value. */
private fun isUsableHost(raw: String?): Boolean {
    val host = raw?.trim().orEmpty()
    return host.isNotEmpty() && !host.equals(OPAQUE_ORIGIN, ignoreCase = true)
}

/** Lowercases a host, drops one trailing dot and one leading `www.`. */
private fun normalizeComparableHost(raw: String?): String {
    val host = raw.orEmpty().trim().lowercase(java.util.Locale.ROOT)
    return host.removeSuffix(".").removePrefix("www.")
}

/** Handles WebView permission prompts for a tab. */
internal class WebViewPermissionHandler(
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    /** Handles a geolocation permission prompt for a tab. */
    internal fun handleGeolocationPrompt(
        tab: BrowserTab,
        origin: String?,
        callback: GeolocationPermissions.Callback?,
    ) {
        if (callback == null) {
            return
        }
        val currentDomain = state.tabDomains[tab.id] ?: tab.domain
        // The requesting origin must be parseable and match the tab's domain; a
        // cross-origin or opaque frame must not inherit the top-level site's
        // location grant, so a missing/opaque origin fails closed.
        val originHost = permissionOriginHost(origin)
        val originAllowed =
            originMatchesDomain(originHost, currentDomain) &&
                HttpsOnlyEnforcement.allowsInsecurePermissionOrigin(origin, state.currentSettings)
        if (!originAllowed) {
            callback.invoke(origin, false, false)
            return
        }
        val siteCfg = state.currentSettings.effectiveSiteConfigFor(currentDomain)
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
    internal fun handlePermissionRequest(tab: BrowserTab, request: PermissionRequest?) {
        if (request == null) {
            return
        }
        val currentDomain = state.tabDomains[tab.id] ?: tab.domain
        // The requesting origin must have a concrete host that matches the tab's
        // domain; a cross-origin or opaque frame must not inherit the top-level
        // site's camera/mic grant, so a missing/opaque host fails closed.
        if (!originMatchesDomain(request.origin?.host, currentDomain) ||
            !HttpsOnlyEnforcement.allowsInsecurePermissionOrigin(request.origin?.toString(), state.currentSettings)
        ) {
            request.deny()
            return
        }
        val siteCfg = state.currentSettings.effectiveSiteConfigFor(currentDomain)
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
}

/** The Chrome client for a tab's WebView. */
internal class NoxWebChromeClient(
    private val tab: BrowserTab,
    private val context: Context,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val permissionHandler: WebViewPermissionHandler,
) : WebChromeClient() {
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
                    ).ifBlank { state.tabDomains[tab.id].orEmpty() }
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
        permissionHandler.handleGeolocationPrompt(tab, origin, callback)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        permissionHandler.handlePermissionRequest(tab, request)
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
    ): Boolean = PopupWindowOpener(tab, context, state, callbacks).handleCreateWindow(view, isUserGesture, resultMsg)
}

/** The WebView client for a tab's WebView. */
internal class NoxWebViewClient(
    private val tab: BrowserTab,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
    private val clientHandlers: WebViewClientHandlers,
    private val context: Context,
) : WebViewClient() {
    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? =
        clientHandlers.interceptor.interceptRequest(tab, request)

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
        clientHandlers.urlLoadingHandler.overrideUrlLoading(tab, view, request)

    override fun onPageStarted(
        view: WebView?,
        url: String?,
        favicon: Bitmap?,
    ) {
        state.rotatePageBridgeToken(tab.id)
        val safeUrl = url ?: return
        if (safeUrl == ABOUT_BLANK_URL) {
            return
        }
        val dom = UrlHelper.extractDomain(safeUrl)
        state.setTopLevelUrl(tab.id, safeUrl)
        if (dom.isNotBlank()) {
            state.tabDomains[tab.id] = dom
            clientHandlers.pageFinishedHandler.injectCosmeticAdRules(view, dom)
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
        val dom = UrlHelper.extractDomain(safeUrl).ifBlank { state.tabDomains[tab.id].orEmpty() }
        if (dom.isNotBlank()) {
            clientHandlers.pageFinishedHandler.injectCosmeticAdRules(view, dom)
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
        clientHandlers.pageFinishedHandler.handlePageFinished(tab, view, url)
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
    ) {
        if (request?.isForMainFrame == true) {
            notifyHttpsOnlyUpgradeFailureIfNeeded(state, callbacks, tab.id)
            val spec = NoxPageErrorMapper.mapWebViewError(error?.errorCode ?: 0, error?.description?.toString())
            NoxErrorDiagnostics.record(area = NoxErrorArea.PAGE_LOAD, spec = spec)
            callbacks.onPageError(
                tabId = tab.id,
                message = spec.localized(context = context, language = state.currentSettings.language),
                detail = spec.technicalDetail,
            )
        }
    }

    @SuppressLint("WebViewClientOnReceivedSslError")
    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?,
    ) {
        if (HttpsOnlyEnforcement.allowTlsBypass(state.currentSettings)) {
            handler?.proceed()
        } else {
            handler?.cancel()
            notifyHttpsOnlyUpgradeFailureIfNeeded(state, callbacks, tab.id)
            val spec = NoxPageErrorMapper.mapSslError(error?.primaryError, error?.url)
            NoxErrorDiagnostics.record(area = NoxErrorArea.PAGE_SSL, spec = spec)
            callbacks.onPageError(
                tabId = tab.id,
                message = spec.localized(context = context, language = state.currentSettings.language),
                detail = spec.technicalDetail,
            )
        }
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        if (state.views[tab.id] === view) {
            state.views.remove(tab.id)
        }
        state.pageBridgeTokens.remove(tab.id)
        state.clearNavigationState(tab.id)
        (view?.parent as? ViewGroup)?.removeView(view)
        try {
            view?.destroy()
        } catch (_: Throwable) {
        }
        callbacks.onRenderProcessGone(tab.id, detail?.didCrash() == true)
        return true
    }
}

/** Collaborators shared by a tab's WebView client. */
internal class WebViewClientHandlers(
    internal val interceptor: WebViewRequestInterceptor,
    internal val urlLoadingHandler: WebViewUrlLoadingHandler,
    internal val pageFinishedHandler: WebViewPageFinishedHandler,
)
