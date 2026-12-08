package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.webview.WebViewCallbacks
import com.onlasdan.nox.webview.WebViewContentCallbacks
import com.onlasdan.nox.webview.WebViewInteractionCallbacks
import com.onlasdan.nox.webview.WebViewPageCallbacks
import com.onlasdan.nox.webview.WebViewWindowCallbacks

/**
 * Combines the four WebView callback groups into one WebViewCallbacks.
 */
internal class BrowserCallbacks(
    page: WebViewPageCallbacks,
    content: WebViewContentCallbacks,
    interaction: WebViewInteractionCallbacks,
    window: WebViewWindowCallbacks,
) : WebViewCallbacks,
    WebViewPageCallbacks by page,
    WebViewContentCallbacks by content,
    WebViewInteractionCallbacks by interaction,
    WebViewWindowCallbacks by window
