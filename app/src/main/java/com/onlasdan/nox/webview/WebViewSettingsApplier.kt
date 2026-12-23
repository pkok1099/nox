package com.onlasdan.nox.webview

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ServiceWorkerController
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.core.graphics.toColorInt
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.effectiveSiteConfigFor
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.runQuietly
import com.onlasdan.nox.ui.state.BrowserTab

/** Applies WebSettings, cookies, dark mode, and cache policy to a WebView. */
internal class WebViewSettingsApplier(private val state: WebViewPoolState) {
    /**
     * Applies the settings.
     */
    @SuppressLint("SetJavaScriptEnabled")
    internal fun applySettings(
        webView: WebView,
        tab: BrowserTab,
        settings: NoxSettings,
    ) {
        state.currentSettings = settings
        if (tab.domain.isNotBlank()) {
            state.tabDomains[tab.id] = tab.domain
        }
        val ws = webView.settings
        val site = settings.effectiveSiteConfigFor(tab.domain)
        val resolvedCacheMode = resolveCacheMode(webView.context, tab.isIncognito)
        configureWebSettings(webView, tab, settings)
        configureServiceWorkerCache(tab, resolvedCacheMode)
        applyHttpsOnlyServiceWorkerClient(state)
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
                "#17191C".toColorInt()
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
        // DOM storage for normal tabs; the offline-aware ServiceWorker cache mode is
        // configured separately. Web SQL/IndexedDB database storage (databaseEnabled)
        // is intentionally not enabled: it is legacy and deprecated. The legacy
        // WebSettings.setAppCacheEnabled API was removed in API 33.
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
        if (settings.privacy.httpsOnly) {
            // Never loosen mixed content while HTTPS-only is on. When the setting is later
            // turned off the stricter value is intentionally kept: turning it off must not
            // relax a WebView that was already tightened. A WebView that was never tightened
            // keeps its previous value.
            ws.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
    }

    /** Applies the service-worker cache mode for a non-incognito tab. */
    private fun configureServiceWorkerCache(tab: BrowserTab, resolvedCacheMode: Int) {
        if (!tab.isIncognito) {
            runQuietly {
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

    /**
     * Applies algorithmic darkening on Android 13+ when supported, falling back to the
     * legacy force-dark API. Only [UnsupportedOperationException] is caught: some
     * WebViewCompat implementations report a feature as supported while rejecting the
     * call, and other failures must not be silently swallowed.
     */
    private fun configureDarkMode(ws: WebSettings, shouldForceDark: Boolean) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)
        ) {
            try {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(ws, shouldForceDark)
                return
            } catch (_: UnsupportedOperationException) {
                // Feature reported as supported yet rejected; try the FORCE_DARK fallback.
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            try {
                @Suppress("DEPRECATION")
                WebSettingsCompat.setForceDark(ws, legacyForceDark(shouldForceDark))
            } catch (_: UnsupportedOperationException) {
                // The fallback may also be unsupported by the WebView implementation; ignore.
            }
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

    internal fun resolveCacheMode(context: Context, isIncognito: Boolean): Int =
        when {
            isIncognito -> WebSettings.LOAD_NO_CACHE
            !isNetworkAvailable(context) -> WebSettings.LOAD_CACHE_ELSE_NETWORK
            else -> WebSettings.LOAD_DEFAULT
        }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/** Resolves the legacy FORCE_DARK constant for the requested dark-mode state. */
@Suppress("DEPRECATION")
internal fun legacyForceDark(shouldForceDark: Boolean): Int =
    if (shouldForceDark) {
        WebSettingsCompat.FORCE_DARK_ON
    } else {
        WebSettingsCompat.FORCE_DARK_OFF
    }
