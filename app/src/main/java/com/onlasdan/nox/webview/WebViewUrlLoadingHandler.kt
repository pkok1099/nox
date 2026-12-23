package com.onlasdan.nox.webview

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.runQuietly
import com.onlasdan.nox.ui.state.BrowserTab

/** Decides whether a URL loading should be overridden by the browser. */
internal class WebViewUrlLoadingHandler(
    private val context: Context,
    private val state: WebViewPoolState,
    private val callbacks: WebViewCallbacks,
) {
    /** Decides whether a URL loading should be overridden by the browser. */
    internal fun overrideUrlLoading(
        tab: BrowserTab,
        view: WebView?,
        request: WebResourceRequest?,
    ): Boolean {
        val scheme = request?.url?.scheme?.lowercase()
        val siteCfg = state.currentSettings.effectiveSiteConfigFor(state.tabDomains[tab.id] ?: tab.domain)
        val cleanedUri = cleanedTrackingUri(request?.url, scheme, siteCfg)
        val handled =
            handleWebUrlLoading(
                HttpsOnlyWebRequest(
                    tab = tab,
                    view = view,
                    request = request,
                    uri = request?.url,
                    scheme = scheme,
                    redirectsBlocked = isRedirectBlocked(siteCfg, request),
                    cleanedUri = cleanedUri,
                    state = state,
                    callbacks = callbacks,
                ),
            )
        return if (handled != null) {
            handled
        } else {
            dispatchUrlLoading(UrlLoadingDecisionInputs(tab, request, request?.url, scheme, siteCfg))
        }
    }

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
        val effectiveBlock = siteCfg.adBlocking || state.currentSettings.adBlockingEnabled
        return if (isWebScheme && uri != null) {
            state.adBlocker.stripTrackingParams(uri, effectiveBlock)
        } else {
            null
        }
    }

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
            "Allowed" -> {
                runQuietly {
                    val intent =
                        Intent(Intent.ACTION_VIEW, uri).apply {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    context.startActivity(intent)
                }
            }

            PERMISSION_LABEL_BLOCKED -> {
                // Blocked: do not open the external app.
            }

            else -> {
                callbacks.onOpenExternalAppRequested(tab.id, uri.toString())
            }
        }
    }
}

/** The inputs needed to decide whether a URL loading should be overridden. */
internal data class UrlLoadingDecisionInputs(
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
