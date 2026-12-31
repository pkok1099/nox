package com.onlasdan.nox.webview

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.viewmodel.NextLaunchCleanupWebViewGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * Tests that [WebViewPool] creation pairs the gate callbacks once on success and
 * still finishes when the start callback throws, leaving manual cache clears unblocked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class WebViewPoolCreationCallbackTest {
    /** Builds a [WebViewCallbacks] that ignores every callback. */
    private fun noOpCallbacks(): WebViewCallbacks {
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

    /** Builds the homepage tab whose creation skips the initial URL load. */
    private fun homepageTab(): BrowserTab =
        BrowserTab(
            id = 1L,
            title = "Home",
            url = "about:blank",
            domain = "",
            isHomepage = true,
        )

    /** A successful creation invokes the start and finish callbacks exactly once. */
    @Test
    public fun `creation pairs callbacks once`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var started = 0
        var finished = 0
        val pool =
            WebViewPool(
                context,
                noOpCallbacks(),
                onWebViewCreated = { started++ },
                onWebViewCreationFinished = { finished++ },
            )

        pool.getOrCreateWebView(homepageTab(), NoxSettings())

        assertEquals(1, started)
        assertEquals(1, finished)
    }

    /** A throwing start callback still finishes and leaves no view or blocked gate behind. */
    @Test
    public fun `start callback failure finishes and unblocks manual clear`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gate = NextLaunchCleanupWebViewGate()
        val pool =
            WebViewPool(
                context,
                noOpCallbacks(),
                onWebViewCreated = {
                    gate.markWebViewStart()
                    error("start callback failed")
                },
                onWebViewCreationFinished = { gate.markWebViewStartFinished() },
            )

        assertThrows(IllegalStateException::class.java) {
            pool.getOrCreateWebView(homepageTab(), NoxSettings())
        }

        assertEquals(0, gate.startingCount())
        assertNotNull(gate.claimIfNoStartSince(gate.startSequence()) { true })
        assertFalse(pool.hasActiveViews())
    }
}
