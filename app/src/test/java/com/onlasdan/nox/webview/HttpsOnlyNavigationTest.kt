package com.onlasdan.nox.webview

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowWebView

/**
 * Regression tests for the shared navigation helpers: upgrade provenance across
 * retry/reload/history, ephemeral once grants and every controller load door.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class HttpsOnlyNavigationTest {
    /** A first HTTP load upgrades, records provenance and survives a reload. */
    @Test
    public fun `initial upgrade and reload retain http provenance and report failure`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 41L)

        wiring.navigation.loadUrl(tab, "http://example.com/path?q=1", settings)
        val view = wiring.state.views.getValue(41L)
        val shadow: ShadowWebView = Shadows.shadowOf(view)
        assertEquals("https://example.com/path?q=1", shadow.lastLoadedUrl)
        assertTrue(wiring.state.upgradedTabs.contains(41L))
        assertEquals("http://example.com/path?q=1", wiring.state.upgradeProvenanceFor(41L)?.originalHttpUrl)

        wiring.navigation.reload(41L)
        assertEquals(1, shadow.reloadInvocations)
        assertTrue(wiring.state.upgradedTabs.contains(41L))
        assertEquals("http://example.com/path?q=1", wiring.state.upgradeProvenanceFor(41L)?.originalHttpUrl)

        val client = NoxWebViewClient(tab, wiring.state, callbacks, wiring.clientHandlers, context())
        client.onReceivedError(
            view,
            fakeHttpsOnlyRequest("https://example.com/path?q=1", mainFrame = true),
            null,
        )
        assertEquals(listOf(41L to "http://example.com/path?q=1"), callbacks.upgradeFailures)
    }

    /** History navigation stays in the same chain and keeps the tab's upgrade provenance. */
    @Test
    public fun `history keeps upgrade provenance`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 42L)
        wiring.navigation.loadUrl(tab, "http://example.com/first", settings)
        val view = wiring.state.views.getValue(42L)
        val base =
            PolicyNavigationBase(
                webView = view,
                tabId = 42L,
                settings = settings,
                state = wiring.state,
                callbacks = callbacks,
            )

        assertTrue(WebViewHttpsOnlyNavigation.history(base, "https://example.com/second"))
        assertTrue(wiring.state.upgradedTabs.contains(42L))
        assertEquals("http://example.com/first", wiring.state.upgradeProvenanceFor(42L)?.originalHttpUrl)
    }

    /** A one-time grant allows exactly one HTTP load and is cleared by the next top-level load. */
    @Test
    public fun `load once grant is ephemeral and later loads fail closed`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 43L)
        val url = "http://localhost:8080/private"

        wiring.navigation.loadUrlOnce(tab, url, settings)
        val view = wiring.state.views.getValue(43L)
        val shadow: ShadowWebView = Shadows.shadowOf(view)
        assertEquals(url, shadow.lastLoadedUrl)
        assertEquals(setOf("localhost:8080"), wiring.state.onceOriginsFor(43L))
        assertFalse(wiring.state.upgradedTabs.contains(43L))

        wiring.navigation.loadUrl(tab, url, settings)
        assertEquals(url, shadow.lastLoadedUrl)
        assertTrue(wiring.state.onceOriginsFor(43L).isEmpty())
        assertEquals(listOf(HttpsOnlyCodes.HTTP_BLOCKED), callbacks.blocked.map { it.code })

        wiring.navigation.loadUrlOnce(tab, url, settings)
        assertEquals(url, shadow.lastLoadedUrl)
        assertEquals(setOf("localhost:8080"), wiring.state.onceOriginsFor(43L))
    }

    /** Initial tab URLs are loaded through the same policy and record provenance. */
    @Test
    public fun `initial tab url is policy checked`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val tab = tab(id = 44L, url = "http://example.com/start", homepage = false)

        val view = wiring.tabs.getOrCreateWebView(tab, httpsOnlyTestSettings())

        assertEquals("https://example.com/start", Shadows.shadowOf(view).lastLoadedUrl)
        assertTrue(wiring.state.upgradedTabs.contains(44L))
        assertEquals("http://example.com/start", wiring.state.upgradeProvenanceFor(44L)?.originalHttpUrl)
    }

    /** A blocked top-level controller load reports the block and never loads the URL. */
    @Test
    public fun `controller load door blocks plain localhost http`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val tab = tab(id = 45L)

        wiring.navigation.loadUrl(tab, "http://localhost/private", httpsOnlyTestSettings())

        val shadow: ShadowWebView = Shadows.shadowOf(wiring.state.views.getValue(45L))
        assertNull(shadow.lastLoadedUrl)
        assertEquals(1, callbacks.blocked.size)
        assertEquals(HttpsOnlyCodes.HTTP_BLOCKED, callbacks.blocked.single().code)
    }

    /** A new top-level navigation to another host clears the old upgrade provenance. */
    @Test
    public fun `new top level load to another host clears provenance`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val tab = tab(id = 46L)
        val settings = httpsOnlyTestSettings()
        wiring.navigation.loadUrl(tab, "http://example.com/a", settings)
        assertTrue(wiring.state.upgradedTabs.contains(46L))

        wiring.navigation.loadUrl(tab, "https://other.example/b", settings)

        assertFalse(wiring.state.upgradedTabs.contains(46L))
        assertNull(wiring.state.upgradeProvenanceFor(46L))
    }

    /** Destroying every tab clears stale upgrade provenance for later tab ids. */
    @Test
    public fun `destroy all clears upgrade provenance`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val tab = tab(id = 47L)
        wiring.navigation.loadUrl(tab, "http://example.com/a", httpsOnlyTestSettings())
        assertTrue(wiring.state.upgradedTabs.contains(47L))

        wiring.tabs.destroyAll()

        assertFalse(wiring.state.upgradedTabs.contains(47L))
        assertNull(wiring.state.upgradeProvenanceFor(47L))
        assertTrue(wiring.state.views.isEmpty())
    }

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun tab(
        id: Long,
        url: String = "",
        homepage: Boolean = true,
    ): BrowserTab =
        BrowserTab(
            id = id,
            title = "Site",
            url = url,
            domain = "example.com",
            isHomepage = homepage,
        )
}
