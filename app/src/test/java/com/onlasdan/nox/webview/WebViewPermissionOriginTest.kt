package com.onlasdan.nox.webview

import android.net.Uri
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.state.BrowserTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/** Builds a callback delegate that ignores every WebView callback. */
private fun noOpPermissionCallbacks(): WebViewCallbacks {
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
 * Tests that permission origin checks fail closed for missing, empty, and
 * opaque origins while still allowing a matching same-origin frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class WebViewPermissionOriginTest {
    /** Verifies missing, empty, "null", and opaque hosts never match a domain. */
    @Test
    public fun `originMatchesDomain rejects null empty null string and opaque hosts`() {
        assertFalse(originMatchesDomain(null, "site.example"))
        assertFalse(originMatchesDomain("", "site.example"))
        assertFalse(originMatchesDomain("   ", "site.example"))
        assertFalse(originMatchesDomain("null", "site.example"))
        assertFalse(originMatchesDomain(Uri.parse("null").host, "site.example"))
        assertFalse(originMatchesDomain(Uri.parse("data:text/html,opaque").host, "site.example"))
        assertFalse(originMatchesDomain(Uri.parse("about:blank").host, "site.example"))
    }

    /** Verifies matching hosts pass and lookalike or empty domains do not. */
    @Test
    public fun `originMatchesDomain requires a matching host`() {
        assertTrue(originMatchesDomain("site.example", "site.example"))
        assertTrue(originMatchesDomain("www.site.example", "site.example"))
        assertTrue(originMatchesDomain("SITE.EXAMPLE.", "site.example"))
        assertFalse(originMatchesDomain("evil.example", "site.example"))
        assertFalse(originMatchesDomain("sub.site.example", "site.example"))
        assertFalse(originMatchesDomain("site.example.evil", "site.example"))
        assertFalse(originMatchesDomain("site.example", ""))
        assertFalse(originMatchesDomain("site.example", "null"))
    }

    /** Verifies opaque origins yield no host while concrete origins still parse. */
    @Test
    public fun `permissionOriginHost rejects opaque origins and accepts concrete hosts`() {
        assertNull(permissionOriginHost(null))
        assertNull(permissionOriginHost(""))
        assertNull(permissionOriginHost("   "))
        assertNull(permissionOriginHost("null"))
        assertNull(permissionOriginHost("NULL"))
        assertNull(permissionOriginHost("data:text/html,opaque"))
        assertNull(permissionOriginHost("about:blank"))
        assertNull(permissionOriginHost("https://null"))
        assertEquals("site.example", permissionOriginHost("https://site.example"))
        assertEquals("site.example", permissionOriginHost("https://site.example/path"))
    }

    /** Verifies geolocation prompts deny opaque origins without reading site config. */
    @Test
    public fun `geolocation prompt denies opaque origins instead of using top-level site config`() {
        val state = stateAllowingPermissions()
        val callbacks = RecordingCallbacks()
        val handler = WebViewPermissionHandler(state, callbacks)
        val tab = buildTab()
        state.tabDomains[tab.id] = "site.example"

        for (origin in listOf<String?>(null, "", "null", "data:text/html,opaque")) {
            val callback = RecordingGeolocationCallback()
            handler.handleGeolocationPrompt(tab, origin, callback)
            assertEquals(1, callback.invocations)
            assertEquals(false, callback.allowed)
        }
        assertEquals(0, callbacks.geolocationRequests)

        val valid = RecordingGeolocationCallback()
        handler.handleGeolocationPrompt(tab, "https://www.site.example", valid)
        assertEquals(0, valid.invocations)
        assertEquals(1, callbacks.geolocationRequests)
    }

    /** Verifies permission requests deny opaque origins and allow same-origin frames. */
    @Test
    public fun `permission request denies opaque origins instead of using top-level site config`() {
        val state = stateAllowingPermissions()
        val callbacks = RecordingCallbacks()
        val handler = WebViewPermissionHandler(state, callbacks)
        val tab = buildTab()
        state.tabDomains[tab.id] = "site.example"
        val resources = arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)

        for (origin in listOf<Uri?>(null, Uri.parse(""), Uri.parse("null"), Uri.parse("data:text/html,opaque"))) {
            val request = FakePermissionRequest(origin, resources)
            handler.handlePermissionRequest(tab, request)
            assertTrue(request.denied)
            assertNull(request.granted)
        }
        assertEquals(0, callbacks.webPermissionRequests)

        val mismatch = FakePermissionRequest(Uri.parse("https://evil.example"), resources)
        handler.handlePermissionRequest(tab, mismatch)
        assertTrue(mismatch.denied)
        assertEquals(0, callbacks.webPermissionRequests)

        val valid = FakePermissionRequest(Uri.parse("https://site.example"), resources)
        handler.handlePermissionRequest(tab, valid)
        assertFalse(valid.denied)
        assertNull(valid.granted)
        assertEquals(1, callbacks.webPermissionRequests)
    }

    /** Builds state whose top-level site config allows every web permission. */
    private fun stateAllowingPermissions(httpsOnly: Boolean = false): WebViewPoolState =
        WebViewPoolState().apply {
            currentSettings =
                NoxSettings(
                    siteConfig =
                        SiteConfig(
                            locationAllowed = true,
                            cameraAllowed = true,
                            microphoneAllowed = true,
                        ),
                    privacy =
                        PrivacySettings(
                            httpsOnly = httpsOnly,
                            httpAllowlist =
                                if (httpsOnly) {
                                    listOf("site.example:80")
                                } else {
                                    emptyList()
                                },
                        ),
                )
        }

    /** HTTPS-only denies insecure permission origins even when their HTTP host is allowlisted. */
    @Test
    public fun `https only denies insecure permission origins without auto granting`() {
        val state = stateAllowingPermissions(httpsOnly = true)
        val callbacks = RecordingCallbacks()
        val handler = WebViewPermissionHandler(state, callbacks)
        val tab = buildTab()
        state.tabDomains[tab.id] = "site.example"
        val resources = arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)

        val insecureGeo = RecordingGeolocationCallback()
        handler.handleGeolocationPrompt(tab, "http://site.example", insecureGeo)
        assertEquals(1, insecureGeo.invocations)
        assertEquals(false, insecureGeo.allowed)
        assertEquals(0, callbacks.geolocationRequests)

        val secureGeo = RecordingGeolocationCallback()
        handler.handleGeolocationPrompt(tab, "https://site.example", secureGeo)
        assertEquals(1, callbacks.geolocationRequests)

        val insecure = FakePermissionRequest(Uri.parse("http://site.example"), resources)
        handler.handlePermissionRequest(tab, insecure)
        assertTrue(insecure.denied)
        assertNull(insecure.granted)

        val secure = FakePermissionRequest(Uri.parse("https://site.example"), resources)
        handler.handlePermissionRequest(tab, secure)
        assertFalse(secure.denied)
        assertEquals(1, callbacks.webPermissionRequests)
    }

    /** Builds the tab the permission handler attributes the request to. */
    private fun buildTab(): BrowserTab =
        BrowserTab(
            id = 77L,
            title = "Site",
            url = "https://site.example",
            domain = "site.example",
        )

    /** Records permission callbacks forwarded past the origin check. */
    private class RecordingCallbacks : WebViewCallbacks by noOpPermissionCallbacks() {
        var geolocationRequests: Int = 0
        var webPermissionRequests: Int = 0

        override fun onGeolocationPermissionRequested(
            origin: String,
            isIncognito: Boolean,
            callback: GeolocationPermissions.Callback,
        ) {
            geolocationRequests++
        }

        override fun onWebPermissionRequested(
            request: PermissionRequest,
            requiredAndroidPermissions: List<String>,
            grantedResources: List<String>,
        ) {
            webPermissionRequests++
        }
    }

    /** Records the decision passed to the geolocation permission callback. */
    private class RecordingGeolocationCallback : GeolocationPermissions.Callback {
        var invocations: Int = 0
        var allowed: Boolean? = null

        override fun invoke(
            origin: String?,
            allow: Boolean,
            retain: Boolean,
        ) {
            invocations++
            allowed = allow
        }
    }

    /** Minimal permission request carrying a configurable origin and resources. */
    private class FakePermissionRequest(
        private val requestedOrigin: Uri?,
        private val requestedResources: Array<String>,
    ) : PermissionRequest() {
        var denied: Boolean = false
        var granted: Array<String>? = null

        override fun deny() {
            denied = true
        }

        override fun getOrigin(): Uri? = requestedOrigin

        override fun getResources(): Array<String> = requestedResources

        override fun grant(resources: Array<String>) {
            granted = resources
        }
    }
}
