package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.model.AdvancedSettings
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests the truthful address-bar/PageInfo indicator states. */
public class HttpsOnlyIndicatorTest {
    /** Normal HTTPS and allowlisted/plain HTTP pages map to distinct states. */
    @Test
    public fun `indicator distinguishes https allowlisted and plain http`() {
        val allowlist = NoxSettings(privacy = PrivacySettings(httpAllowlist = listOf("site.example:80")))
        assertEquals(
            HttpsOnlyIndicatorState.HTTPS,
            httpsOnlyIndicatorState(tab("https://site.example/"), NoxSettings()),
        )
        assertEquals(
            HttpsOnlyIndicatorState.HTTP_ALLOWLISTED,
            httpsOnlyIndicatorState(tab("http://site.example/"), allowlist),
        )
        assertEquals(
            HttpsOnlyIndicatorState.HTTP_INSECURE,
            httpsOnlyIndicatorState(tab("http://site.example/"), NoxSettings()),
        )
    }

    /** A blocked tab wins over every URL-based state. */
    @Test
    public fun `blocked state wins`() {
        val blocked =
            tab("https://site.example/").copy(
                httpsOnlyBlock =
                    HttpsOnlyPageBlock(
                        code = "https_only_http_blocked",
                        url = "http://site.example/",
                        host = "site.example",
                        port = 80,
                    ),
            )
        assertEquals(HttpsOnlyIndicatorState.BLOCKED, httpsOnlyIndicatorState(blocked, NoxSettings()))
    }

    /** A failed HTTP to HTTPS upgrade is called out as its own state. */
    @Test
    public fun `upgrade failure is distinct`() {
        assertEquals(
            HttpsOnlyIndicatorState.UPGRADE_FAILED,
            httpsOnlyIndicatorState(
                tab("https://site.example/").copy(httpsOnlyUpgradeFailed = true),
                NoxSettings(),
            ),
        )
    }

    /** Ignoring TLS warnings is never shown as normal HTTPS. */
    @Test
    public fun `ssl bypass is never labelled secure`() {
        val settings = NoxSettings(advanced = AdvancedSettings(ignoreSslWarnings = true))
        assertEquals(
            HttpsOnlyIndicatorState.SSL_BYPASS,
            httpsOnlyIndicatorState(tab("https://site.example/"), settings),
        )
    }

    /** Non-web pages do not claim a connection state. */
    @Test
    public fun `non web urls have no indicator`() {
        assertNull(httpsOnlyIndicatorState(tab("about:blank"), NoxSettings()))
        assertNull(httpsOnlyIndicatorState(tab("file:///tmp/page.html"), NoxSettings()))
        assertNull(httpsOnlyIndicatorState(tab(""), NoxSettings()))
    }

    private fun tab(url: String): BrowserTab =
        BrowserTab(id = 1L, title = "Site", url = url, domain = "site.example", isHomepage = false)
}
