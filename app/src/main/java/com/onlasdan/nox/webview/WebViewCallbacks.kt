package com.onlasdan.nox.webview

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.WebContextMenuTarget

/**
 * Page lifecycle callbacks of a WebView.
 */
public interface WebViewPageCallbacks {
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
        canGoBack: Boolean = false,
        canGoForward: Boolean = false,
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
     * @param message the friendly, already-localized error message.
     * @param detail the raw technical detail, or null when unavailable.
     */
    public fun onPageError(
        tabId: Long,
        message: String,
        detail: String? = null,
    )

    /**
     * Called when HTTPS-only blocked a navigation.
     * @param tabId the tab id.
     * @param block the safe blocked-navigation metadata.
     */
    public fun onHttpsOnlyBlocked(tabId: Long, block: HttpsOnlyBlockedInfo) {
    }

    /**
     * Called when a main-frame navigation that started as an HTTP upgrade failed under HTTPS-only.
     * @param tabId the tab id.
     * @param originalHttpUrl the original HTTP URL, kept only in memory for explicit recovery.
     */
    public fun onHttpsOnlyUpgradeFailed(tabId: Long, originalHttpUrl: String? = null) {
    }
}

/**
 * Content callbacks of a WebView: downloads, find, and network activity.
 */
public interface WebViewContentCallbacks {
    /**
     * Called when download requested.
     */
    public fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String = "",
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
        resourceType: String = "",
        blocked: Boolean = false,
    )

    /**
     * Called when resource sniffed.
     */
    public fun onResourceSniffed(
        tabId: Long,
        url: String,
        title: String = "",
        category: SniffedCategory,
        mimeHint: String = "",
    )
}

/**
 * Page interaction callbacks of a WebView.
 */
public interface WebViewInteractionCallbacks {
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
        password: String = "",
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
}

/**
 * Window and permission callbacks of a WebView.
 */
public interface WebViewWindowCallbacks {
    /**
     * Called when create window requested.
     */
    public fun onCreateWindowRequested(
        sourceTabId: Long,
        isIncognito: Boolean,
        url: String,
        isUserGesture: Boolean = false,
        popupsMode: String = "",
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
 * Defines the contract for web view callbacks.
 */
public interface WebViewCallbacks :
    WebViewPageCallbacks,
    WebViewContentCallbacks,
    WebViewInteractionCallbacks,
    WebViewWindowCallbacks
