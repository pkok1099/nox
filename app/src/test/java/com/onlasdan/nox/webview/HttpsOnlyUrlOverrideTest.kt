package com.onlasdan.nox.webview

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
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
 * Regression tests for `shouldOverrideUrlLoading`: canonical upgrades record
 * provenance, redirect queries are not mistaken for loops and mixed content
 * subframes stay blocked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class HttpsOnlyUrlOverrideTest {
    /** An HTTP main-frame navigation is replaced by HTTPS and records its HTTP source. */
    @Test
    public fun `main frame override upgrades and records provenance`() {
        val scenario = OverrideScenario()
        val handled = scenario.handle("http://example.com/path?q=1")

        assertTrue(handled ?: false)
        ShadowLooper.idleMainLooper()
        val shadow: ShadowWebView = Shadows.shadowOf(scenario.view)
        assertEquals("https://example.com/path?q=1", shadow.lastLoadedUrl)
        assertTrue(scenario.state.upgradedTabs.contains(TAB_ID))
        assertEquals("http://example.com/path?q=1", scenario.state.upgradeProvenanceFor(TAB_ID)?.originalHttpUrl)
    }

    /** A server redirect to HTTP is upgraded with provenance instead of downgraded. */
    @Test
    public fun `redirect to http is upgraded with provenance`() {
        val scenario = OverrideScenario()
        val handled = scenario.handle("http://example.com/next", redirect = true)

        assertTrue(handled ?: false)
        ShadowLooper.idleMainLooper()
        val shadow: ShadowWebView = Shadows.shadowOf(scenario.view)
        assertEquals("https://example.com/next", shadow.lastLoadedUrl)
        assertTrue(scenario.state.upgradedTabs.contains(TAB_ID))
        assertEquals("http://example.com/next", scenario.state.upgradeProvenanceFor(TAB_ID)?.originalHttpUrl)
        assertTrue(scenario.callbacks.blocked.isEmpty())
    }

    /** Same-path redirects with different queries are allowed; revisiting a target is a loop. */
    @Test
    public fun `redirect query changes are not a loop but a real revisit is blocked`() {
        val scenario = OverrideScenario()

        assertNull(scenario.handle("https://example.com/path?x=1", redirect = true))
        assertNull(scenario.handle("https://example.com/path?x=2", redirect = true))
        assertTrue(scenario.handle("https://example.com/path?x=1", redirect = true) ?: false)

        assertEquals(1, scenario.callbacks.blocked.size)
        assertEquals(
            HttpsOnlyCodes.REDIRECT_LOOP,
            scenario.callbacks.blocked
                .single()
                .code,
        )
    }

    /** A mixed HTTP subframe on an HTTPS page is consumed and never loaded. */
    @Test
    public fun `mixed http subframe is blocked`() {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings())
        state.topLevelUrls[TAB_ID] = "https://site.example/"
        val uri = Uri.parse("http://cdn.example/script.js")

        val handled =
            HttpsOnlyUrlOverride.handle(
                HttpsOnlyOverrideArgs(
                    tab = tab(domain = "site.example"),
                    view = null,
                    request = fakeHttpsOnlyRequest(uri.toString(), mainFrame = false),
                    uri = uri,
                    state = state,
                    callbacks = callbacks,
                ),
                cleanedUri = uri,
            )

        assertTrue(handled ?: false)
    }

    private inner class OverrideScenario {
        val callbacks = RecordingHttpsOnlyCallbacks()
        val state = state(httpsOnlyTestSettings())
        val view = ImmediatePostWebView(context())

        fun handle(url: String, redirect: Boolean = false): Boolean? {
            val uri = Uri.parse(url)
            return HttpsOnlyUrlOverride.handle(
                HttpsOnlyOverrideArgs(
                    tab = tab(),
                    view = view,
                    request = fakeHttpsOnlyRequest(url, mainFrame = true, redirect = redirect),
                    uri = uri,
                    state = state,
                    callbacks = callbacks,
                ),
                cleanedUri = uri,
            )
        }
    }

    private fun state(settings: com.onlasdan.nox.data.model.NoxSettings): WebViewPoolState =
        WebViewPoolState().apply { currentSettings = settings }

    private fun tab(domain: String = "example.com"): BrowserTab =
        BrowserTab(id = TAB_ID, title = "Site", url = "https://$domain/", domain = domain, isHomepage = false)

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private companion object {
        const val TAB_ID = 71L
    }
}
