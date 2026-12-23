package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.WebResourceRequest
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/** Builds a callback delegate that ignores every WebView callback. */
private fun noOpHttpsOnlyCallbacks(): WebViewCallbacks {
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

/** Minimal WebResourceRequest for the interceptor tests. */
private class FakeRequest(
    private val url: String,
    private val mainFrame: Boolean,
    private val accept: String,
) : WebResourceRequest {
    override fun getUrl(): Uri = Uri.parse(url)

    override fun isForMainFrame(): Boolean = mainFrame

    override fun isRedirect(): Boolean = false

    override fun hasGesture(): Boolean = false

    override fun getMethod(): String = "GET"

    override fun getRequestHeaders(): Map<String, String> = mapOf("Accept" to accept)
}

/** Builds a fake WebResourceRequest for the interceptor tests. */
private fun fakeRequest(
    url: String,
    mainFrame: Boolean = false,
    accept: String = "",
): WebResourceRequest = FakeRequest(url = url, mainFrame = mainFrame, accept = accept)

/** Records network callbacks so ad-counter changes can be asserted. */
private class HttpsOnlyRecordingCallbacks : WebViewCallbacks by noOpHttpsOnlyCallbacks() {
    var networkRequests: Int = 0

    override fun onNetworkRequest(
        tabId: Long,
        method: String,
        url: String,
        resourceType: String,
        blocked: Boolean,
    ) {
        networkRequests++
    }
}

/**
 * Tests that the request interceptor blocks mixed/third-party HTTP under
 * HTTPS-only without incrementing the ad-block counter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class HttpsOnlyRequestInterceptorTest {
    /** Mixed content is blocked and the block is not reported as an ad-block event. */
    @Test
    public fun `http subresource under https is blocked without adblock counter`() {
        val state = interceptorState(settings = NoxSettings(privacy = PrivacySettings(httpsOnly = true)))
        state.topLevelUrls[1L] = "https://site.example/"
        val callbacks = HttpsOnlyRecordingCallbacks()
        val interceptor = WebViewRequestInterceptor(state, callbacks)

        assertNotNull(interceptor.interceptRequest(TAB, fakeRequest("http://cdn.example/x.js")))
        assertEquals(0, callbacks.networkRequests)
        assertNull(interceptor.interceptRequest(TAB, fakeRequest("https://cdn.example/x.js")))
    }

    /** An allowed HTTP page only allows its own HTTP origin, not third-party allowlisted hosts. */
    @Test
    public fun `allowed http page permits same origin only`() {
        val state =
            interceptorState(
                settings =
                    NoxSettings(
                        privacy =
                            PrivacySettings(
                                httpsOnly = true,
                                httpAllowlist = listOf("site.example:80", "cdn.example:80"),
                            ),
                    ),
            )
        state.topLevelUrls[1L] = "http://site.example/page"
        val callbacks = HttpsOnlyRecordingCallbacks()
        val interceptor = WebViewRequestInterceptor(state, callbacks)

        assertNotNull(interceptor.interceptRequest(TAB, fakeRequest("http://cdn.example/x.js")))
        assertEquals(0, callbacks.networkRequests)
        assertNull(interceptor.interceptRequest(TAB, fakeRequest("http://site.example/x.js")))
        assertNull(interceptor.interceptRequest(TAB, fakeRequest("https://cdn.example/x.js")))
    }

    /** A main-frame HTTP URL that needs an upgrade fails closed in the interceptor. */
    @Test
    public fun `main frame upgrade decision fails closed`() {
        val state =
            interceptorState(
                settings =
                    NoxSettings(
                        privacy =
                            PrivacySettings(
                                httpsOnly = true,
                                httpAllowlist = listOf("intranet.example:80"),
                            ),
                    ),
            )
        val callbacks = HttpsOnlyRecordingCallbacks()
        val interceptor = WebViewRequestInterceptor(state, callbacks)

        assertNotNull(interceptor.interceptRequest(TAB, fakeRequest("http://example.com/x", mainFrame = true)))
        assertEquals(0, callbacks.networkRequests)
        assertNull(interceptor.interceptRequest(TAB, fakeRequest("http://intranet.example/x", mainFrame = true)))
        assertNull(interceptor.interceptRequest(TAB, fakeRequest("https://example.com/x", mainFrame = true)))
    }

    private fun interceptorState(settings: NoxSettings): WebViewPoolState =
        WebViewPoolState().apply {
            currentSettings = settings.copy(adBlockingEnabled = false)
        }

    private companion object {
        val TAB = BrowserTab(id = 1L, title = "Site", url = "https://site.example", domain = "site.example")
    }
}
