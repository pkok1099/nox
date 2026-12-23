package com.onlasdan.nox.webview

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowWebView

/**
 * Regression tests for the remaining HTTPS-only load doors: the URL-loading
 * handler, popup capture/opener and the service-worker client.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class HttpsOnlyLoadDoorsTest {
    /** The URL-loading handler upgrades an HTTP main frame and records provenance. */
    @Test
    public fun `url loading handler is policy aware`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings())
        val handler = WebViewUrlLoadingHandler(context(), state, callbacks)
        val view = ImmediatePostWebView(context())
        val tab = tab()

        val handled =
            handler.overrideUrlLoading(
                tab,
                view,
                fakeHttpsOnlyRequest("http://example.com/page?x=1", mainFrame = true),
            )

        assertTrue(handled)
        ShadowLooper.idleMainLooper()
        val shadow: ShadowWebView = Shadows.shadowOf(view)
        assertEquals("https://example.com/page?x=1", shadow.lastLoadedUrl)
        assertTrue(state.upgradedTabs.contains(tab.id))
        assertEquals("http://example.com/page?x=1", state.upgradeProvenanceFor(tab.id)?.originalHttpUrl)
    }

    /** Popup capture blocks main-frame HTTP and third-party HTTP subresources. */
    @Test
    public fun `popup capture blocks http targets`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings(allowlist = listOf("intranet.example:80")))
        val opener = PopupWindowOpener(tab(), context(), state, callbacks)
        val client = PopupCaptureWebViewClient(opener, state, isUserGesture = true, popupsMode = "Allowed")

        assertNotNull(
            client.shouldInterceptRequest(null, fakeHttpsOnlyRequest("http://example.com/", mainFrame = true)),
        )
        assertNotNull(
            client.shouldInterceptRequest(
                null,
                fakeHttpsOnlyRequest("http://cdn.example/script.js", mainFrame = false),
            ),
        )
        assertNull(client.shouldInterceptRequest(null, fakeHttpsOnlyRequest("https://cdn.example/script.js")))
        assertTrue(callbacks.blocked.isEmpty())
    }

    /** The popup opener applies upgrade, allowlist and block decisions to popup URLs. */
    @Test
    public fun `popup opener resolves upgrades allowlist and blocks`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings(allowlist = listOf("intranet.example:80")))
        val opener = PopupWindowOpener(tab(), context(), state, callbacks)

        assertEquals("https://example.com/popup?x=1", opener.resolvePopupUrl("http://example.com/popup?x=1"))
        assertEquals("http://intranet.example/popup", opener.resolvePopupUrl("http://intranet.example/popup"))
        assertNull(opener.resolvePopupUrl("http://localhost/popup"))

        assertEquals(1, callbacks.blocked.size)
        assertEquals(HttpsOnlyCodes.HTTP_BLOCKED, callbacks.blocked.single().code)
    }

    /** With the policy off every load door passes the original URL and reports nothing. */
    @Test
    public fun `load doors pass through when https only is off`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings(httpsOnly = false))
        val handler = WebViewUrlLoadingHandler(context(), state, callbacks)
        val view = ImmediatePostWebView(context())
        val opener = PopupWindowOpener(tab(), context(), state, callbacks)
        val capture = PopupCaptureWebViewClient(opener, state, isUserGesture = true, popupsMode = "Allowed")

        assertEquals(
            false,
            handler.overrideUrlLoading(
                tab(),
                view,
                fakeHttpsOnlyRequest("http://example.com/page", mainFrame = true),
            ),
        )
        assertNull(Shadows.shadowOf(view).lastLoadedUrl)
        assertNull(capture.shouldInterceptRequest(null, fakeHttpsOnlyRequest("http://example.com/", mainFrame = true)))
        assertEquals("http://example.com/popup", opener.resolvePopupUrl("http://example.com/popup"))
        assertNull(
            HttpsOnlyServiceWorkerClient(state).shouldInterceptRequest(fakeHttpsOnlyRequest("http://example.com/w.js")),
        )
        assertTrue(callbacks.blocked.isEmpty())
        assertTrue(state.upgradedTabs.isEmpty())
    }

    /** The service-worker client fails closed for plaintext and allows only allowlisted origins. */
    @Test
    public fun `service worker client blocks plaintext requests`() {
        val state = state(httpsOnlyTestSettings(allowlist = listOf("intranet.example:80")))
        val client = HttpsOnlyServiceWorkerClient(state)

        assertNotNull(client.shouldInterceptRequest(fakeHttpsOnlyRequest("http://example.com/worker.js")))
        assertNull(client.shouldInterceptRequest(fakeHttpsOnlyRequest("http://intranet.example/worker.js")))
        assertNull(client.shouldInterceptRequest(fakeHttpsOnlyRequest("https://example.com/worker.js")))
    }

    private fun state(settings: NoxSettings): WebViewPoolState =
        WebViewPoolState().apply {
            currentSettings = settings.copy(adBlockingEnabled = false)
        }

    private fun tab(): BrowserTab =
        BrowserTab(id = 81L, title = "Site", url = "https://site.example/", domain = "site.example", isHomepage = false)

    private fun context(): Context = ApplicationProvider.getApplicationContext()
}
