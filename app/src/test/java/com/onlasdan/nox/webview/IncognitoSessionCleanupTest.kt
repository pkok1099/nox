package com.onlasdan.nox.webview

import android.content.Context
import android.net.Uri
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IncognitoSessionCleanupTest {
    private class RecordingCallbacks : WebViewCallbacks {
        var hideCustomViewCalls = 0

        override fun onPageStarted(tabId: Long, url: String) = Unit

        override fun onPageFinished(
            tabId: Long,
            url: String,
            title: String,
            canGoBack: Boolean,
            canGoForward: Boolean,
        ) = Unit

        override fun onProgressChanged(tabId: Long, progress: Int) = Unit

        override fun onTitleChanged(tabId: Long, title: String) = Unit

        override fun onPageError(tabId: Long, description: String) = Unit

        override fun onDownloadRequested(
            url: String,
            userAgent: String,
            contentDisposition: String,
            mimeType: String,
        ) = Unit

        override fun onFindResult(
            tabId: Long,
            activeIndex: Int,
            totalMatches: Int,
        ) = Unit

        override fun onScrollDirectionChanged(scrollingDown: Boolean) = Unit

        override fun onNetworkRequest(
            tabId: Long,
            method: String,
            url: String,
            resourceType: String,
            blocked: Boolean,
        ) = Unit

        override fun onResourceSniffed(
            tabId: Long,
            url: String,
            title: String,
            category: SniffedCategory,
            mimeHint: String,
        ) = Unit

        override fun onAdElementMarked(domain: String, cssSelector: String) = Unit

        override fun onPasswordFormSubmitted(
            domain: String,
            url: String,
            username: String,
            password: String,
        ) = Unit

        override fun onWebLongPress(tabId: Long, target: WebContextMenuTarget) = Unit

        override fun onShowFileChooser(
            filePathCallback: ValueCallback<Array<Uri>>,
            fileChooserParams: WebChromeClient.FileChooserParams?,
        ): Boolean = false

        override fun onShowCustomView(
            tabId: Long,
            view: View,
            callback: WebChromeClient.CustomViewCallback,
        ) = Unit

        override fun onHideCustomView(tabId: Long) {
            hideCustomViewCalls++
        }

        override fun onCreateWindowRequested(
            sourceTabId: Long,
            isIncognito: Boolean,
            url: String,
            isUserGesture: Boolean,
            popupsMode: String,
        ) = Unit

        override fun onGeolocationPermissionRequested(
            origin: String,
            isIncognito: Boolean,
            callback: GeolocationPermissions.Callback,
        ) = Unit

        override fun onWebPermissionRequested(
            request: PermissionRequest,
            requiredAndroidPermissions: List<String>,
            grantedResources: List<String>,
        ) = Unit

        override fun onOpenExternalAppRequested(tabId: Long, url: String) = Unit

        override fun onRenderProcessGone(tabId: Long, didCrash: Boolean) = Unit
    }

    /** Builds the incognito tab used by the incognito tests. */
    private fun buildIncognitoTab(): BrowserTab =
        BrowserTab(
            id = 101L,
            title = "Tab Incognito",
            url = "https://example.com",
            domain = "example.com",
            isHomepage = false,
            isIncognito = true,
        )

    @Test
    fun `incognito tab disables persistent storage and uses no-cache mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callbacks = RecordingCallbacks()
        val pool = WebViewPool(context, callbacks)

        val incognitoTab = buildIncognitoTab()

        val webView = pool.getOrCreateWebView(incognitoTab, NoxSettings())
        assertFalse(webView.settings.domStorageEnabled)
        assertFalse(webView.settings.databaseEnabled)
        assertEquals(WebSettings.LOAD_NO_CACHE, webView.settings.cacheMode)
        assertTrue(pool.hasActiveViews())

        pool.destroyTab(
            tabId = incognitoTab.id,
            clearPrivacyData = true,
            clearSharedStorageAndCookies = true,
        )

        assertFalse(pool.hasActiveViews())
        assertEquals(1, callbacks.hideCustomViewCalls)
    }

    @Test
    fun `normal tab enables DOM storage and cleans up cleanly on destroyAll`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callbacks = RecordingCallbacks()
        val pool = WebViewPool(context, callbacks)

        val normalTab =
            BrowserTab(
                id = 202L,
                title = "Normal Tab",
                url = "https://example.org",
                domain = "example.org",
                isHomepage = false,
                isIncognito = false,
            )

        val webView = pool.getOrCreateWebView(normalTab, NoxSettings())
        assertTrue(webView.settings.domStorageEnabled)
        assertTrue(webView.settings.databaseEnabled)
        assertTrue(pool.hasActiveViews())

        pool.destroyAll()
        assertFalse(pool.hasActiveViews())
    }
}
