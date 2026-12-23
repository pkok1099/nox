package com.onlasdan.nox.webview

import android.webkit.WebView
import com.onlasdan.nox.data.model.NoxSettings

/** One top-level or redirect navigation that must pass through the HTTPS-only policy. */
internal data class PrivacyLoadRequest(
    /** The WebView receiving the load. */
    val webView: WebView,
    /** The target URL. */
    val url: String,
    /** The settings whose privacy and HTTPS-only fields apply. */
    val settings: NoxSettings,
    /** The pool state holding the ephemeral navigation state. */
    val state: WebViewPoolState,
    /** The tab the navigation belongs to. */
    val tabId: Long,
    /** Whether this request starts a new navigation chain. */
    val clearNavigation: Boolean = true,
    /** The ephemeral origin granted for this one navigation, if any. */
    val onceOrigin: String? = null,
)
