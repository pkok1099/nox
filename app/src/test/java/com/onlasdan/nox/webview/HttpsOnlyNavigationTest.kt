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

    /** Reloading a tab that still holds a plain HTTP URL upgrades it and records the recovery source. */
    @Test
    public fun `reload of a plain http url upgrades and records provenance`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val view = wiring.tabs.getOrCreateWebView(tab(id = 48L, homepage = true), settings)
        val shadow: ShadowWebView = Shadows.shadowOf(view)
        view.loadUrl("http://example.com/reload?q=1")

        wiring.navigation.reload(48L)

        assertEquals("https://example.com/reload?q=1", shadow.lastLoadedUrl)
        assertTrue(wiring.state.upgradedTabs.contains(48L))
        assertEquals("http://example.com/reload?q=1", wiring.state.upgradeProvenanceFor(48L)?.originalHttpUrl)
    }

    /** A history entry that is plain HTTP is upgraded and becomes the tab's recovery source. */
    @Test
    public fun `history to a plain http entry upgrades and records provenance`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 49L, homepage = true)
        val view = wiring.tabs.getOrCreateWebView(tab, settings)
        val base =
            PolicyNavigationBase(
                webView = view,
                tabId = 49L,
                settings = settings,
                state = wiring.state,
                callbacks = callbacks,
            )

        val navigate = WebViewHttpsOnlyNavigation.history(base, "http://example.com/old?x=1")

        assertFalse(navigate)
        assertTrue(wiring.state.upgradedTabs.contains(49L))
        assertEquals("http://example.com/old?x=1", wiring.state.upgradeProvenanceFor(49L)?.originalHttpUrl)
        assertEquals(
            "https://example.com/old?x=1",
            Shadows.shadowOf(view).lastLoadedUrl,
        )
    }

    /** A failed TLS handshake after an upgrade reports the original HTTP URL for recovery. */
    @Test
    public fun `ssl error after upgrade reports upgrade failure`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 50L)
        wiring.navigation.loadUrl(tab, "http://example.com/ssl", settings)
        val view = wiring.state.views.getValue(50L)
        val client = NoxWebViewClient(tab, wiring.state, callbacks, wiring.clientHandlers, context())

        client.onReceivedSslError(view, null, null)

        assertEquals(listOf(50L to "http://example.com/ssl"), callbacks.upgradeFailures)
    }

    /** An SSL error after the user turned HTTPS-only off must not resurrect an upgrade failure. */
    @Test
    public fun `ssl error after disabling https only does not report upgrade failure`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val tab = tab(id = 51L)
        wiring.navigation.loadUrl(tab, "http://example.com/ssl", httpsOnlyTestSettings())
        val view = wiring.state.views.getValue(51L)
        val client = NoxWebViewClient(tab, wiring.state, callbacks, wiring.clientHandlers, context())
        wiring.state.currentSettings = httpsOnlyTestSettings(httpsOnly = false)

        client.onReceivedSslError(view, null, null)

        assertTrue(callbacks.upgradeFailures.isEmpty())
    }

    /** Closing a tab clears its once grant, redirect guard, top-level URL and upgrade provenance. */
    @Test
    public fun `destroy tab clears all https only navigation state`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val tab = tab(id = 52L)
        wiring.navigation.loadUrl(tab, "http://example.com/a", httpsOnlyTestSettings())
        wiring.state.onceOrigins[52L] = mutableSetOf("localhost:8080")
        wiring.state.recordRedirect(52L, "https://example.com/b")
        assertTrue(wiring.state.onceOriginsFor(52L).isNotEmpty())
        assertTrue(wiring.state.redirectGuards.containsKey(52L))

        wiring.tabs.destroyTab(52L)

        assertTrue(wiring.state.onceOriginsFor(52L).isEmpty())
        assertFalse(wiring.state.redirectGuards.containsKey(52L))
        assertFalse(wiring.state.topLevelUrls.containsKey(52L))
        assertFalse(wiring.state.upgradedTabs.contains(52L))
        assertNull(wiring.state.upgradeProvenanceFor(52L))
    }

    /** A new top-level navigation drops the redirect guard of the previous chain. */
    @Test
    public fun `new top level navigation clears redirect guard`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val tab = tab(id = 53L)
        wiring.state.recordRedirect(53L, "https://example.com/a")

        wiring.navigation.loadUrl(tab, "https://example.com/next", httpsOnlyTestSettings())

        assertFalse(wiring.state.redirectGuards.containsKey(53L))
    }

    /** History navigation to the same upgraded target keeps the tab's upgrade provenance. */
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

        assertTrue(WebViewHttpsOnlyNavigation.history(base, "https://example.com/first"))
        assertTrue(wiring.state.upgradedTabs.contains(42L))
        assertEquals("http://example.com/first", wiring.state.upgradeProvenanceFor(42L)?.originalHttpUrl)
    }

    /** History to another host, path or port drops the tab's recovery URL. */
    @Test
    public fun `history to another resource clears provenance`() {
        val targets =
            listOf(
                "https://other.example/first",
                "https://example.com/other",
                "https://example.com:8443/first",
            )
        targets.forEachIndexed { index, target ->
            val callbacks = RecordingHttpsOnlyCallbacks()
            val wiring = WebViewPoolWiring(context(), callbacks)
            val settings = httpsOnlyTestSettings()
            val tabId = 60L + index
            wiring.navigation.loadUrl(tab(id = tabId), "http://example.com/first", settings)

            assertTrue(WebViewHttpsOnlyNavigation.history(baseFor(wiring, tabId, callbacks), target))
            assertFalse(wiring.state.upgradedTabs.contains(tabId))
            assertNull(wiring.state.upgradeProvenanceFor(tabId))
        }
    }

    /** A cleared history target is not reported as the previous upgrade failure. */
    @Test
    public fun `cleared history provenance reports no upgrade failure`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val wiring = WebViewPoolWiring(context(), callbacks)
        val settings = httpsOnlyTestSettings()
        val tab = tab(id = 70L)
        wiring.navigation.loadUrl(tab, "http://example.com/first", settings)
        val base = baseFor(wiring, 70L, callbacks)

        assertTrue(WebViewHttpsOnlyNavigation.history(base, "https://other.example/first"))
        val client = NoxWebViewClient(tab, wiring.state, callbacks, wiring.clientHandlers, context())
        client.onReceivedError(
            base.webView,
            fakeHttpsOnlyRequest("https://other.example/first", mainFrame = true),
            null,
        )
        assertTrue(callbacks.upgradeFailures.isEmpty())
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

    /** Destroying every tab clears stale upgrade provenance, once grants and redirect guards. */
    @Test
    public fun `destroy all clears upgrade provenance`() {
        val wiring = WebViewPoolWiring(context(), RecordingHttpsOnlyCallbacks())
        val upgraded = tab(id = 47L)
        val once = tab(id = 57L)
        wiring.navigation.loadUrl(upgraded, "http://example.com/a", httpsOnlyTestSettings())
        wiring.navigation.loadUrlOnce(once, "http://localhost:8080/private", httpsOnlyTestSettings())
        wiring.state.recordRedirect(47L, "https://example.com/a")
        assertTrue(wiring.state.upgradedTabs.contains(47L))
        assertTrue(wiring.state.onceOriginsFor(57L).isNotEmpty())

        wiring.tabs.destroyAll()

        assertFalse(wiring.state.upgradedTabs.contains(47L))
        assertNull(wiring.state.upgradeProvenanceFor(47L))
        assertTrue(wiring.state.onceOriginsFor(57L).isEmpty())
        assertFalse(wiring.state.redirectGuards.containsKey(47L))
        assertTrue(wiring.state.views.isEmpty())
    }

    private fun baseFor(
        wiring: WebViewPoolWiring,
        tabId: Long,
        callbacks: RecordingHttpsOnlyCallbacks,
    ): PolicyNavigationBase =
        PolicyNavigationBase(
            webView = wiring.state.views.getValue(tabId),
            tabId = tabId,
            settings = wiring.state.currentSettings,
            state = wiring.state,
            callbacks = callbacks,
        )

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
