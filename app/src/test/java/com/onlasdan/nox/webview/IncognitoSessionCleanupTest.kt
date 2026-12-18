package com.onlasdan.nox.webview

import android.content.Context
import android.webkit.WebSettings
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * Builds a [WebViewCallbacks] that ignores every callback. It is the
 * delegate of [RecordingCallbacks], so only the callbacks the tests actually
 * observe need an explicit override.
 */
private fun noOpWebViewCallbacks(): WebViewCallbacks {
    val handler =
        InvocationHandler { _, method, _ ->
            if (method.returnType == Boolean::class.javaPrimitiveType) {
                false
            } else {
                null
            }
        }
    return Proxy.newProxyInstance(
        WebViewCallbacks::class.java.classLoader,
        arrayOf(WebViewCallbacks::class.java),
        handler,
    ) as WebViewCallbacks
}

/**
 * Tests that [WebViewPool] applies incognito storage and cache settings to
 * incognito tabs, enables DOM storage for normal tabs, and removes
 * every view on destroy so no incognito state survives the session.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class IncognitoSessionCleanupTest {
    /**
     * Records only the custom-view callbacks the cleanup tests assert on
     * and ignores the rest via [noOpWebViewCallbacks].
     */
    private class RecordingCallbacks : WebViewCallbacks by noOpWebViewCallbacks() {
        var hideCustomViewCalls = 0

        public override fun onHideCustomView(tabId: Long) {
            hideCustomViewCalls++
        }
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

    /**
     * Verifies an incognito tab gets DOM storage disabled (database storage is
     * never enabled) and no-cache mode, and that destroying it removes its view
     * and hides its custom view.
     */
    @Test
    @Suppress("DEPRECATION")
    public fun `incognito tab disables persistent storage and uses no-cache mode`() {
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

    /**
     * Verifies a normal tab gets DOM storage enabled while database storage
     * stays disabled, and that destroying all views leaves no active view behind.
     */
    @Test
    @Suppress("DEPRECATION")
    public fun `normal tab enables DOM storage and cleans up cleanly on destroyAll`() {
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
        // Web SQL/databaseEnabled stays disabled on purpose: it is legacy and
        // deprecated, and commit 79a4635 removed the assignment that enabled it.
        // Modern web storage relies on domStorageEnabled above.
        assertFalse(webView.settings.databaseEnabled)
        assertTrue(pool.hasActiveViews())

        pool.destroyAll()
        assertFalse(pool.hasActiveViews())
    }
}
