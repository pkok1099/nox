package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.model.AdvancedSettings
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.PrivacySettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import com.onlasdan.nox.ui.state.httpsOnlyRecoveryBlock
import com.onlasdan.nox.ui.state.withoutHttpsOnlyRecovery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests the truthful address-bar/PageInfo indicator states. */
public class HttpsOnlyIndicatorTest {
    /** Normal HTTPS and allowlisted/plain HTTP pages map to distinct states while the policy is on. */
    @Test
    public fun `indicator distinguishes https allowlisted and plain http`() {
        val allowlist = enabled(PrivacySettings(httpsOnly = true, httpAllowlist = listOf("site.example:80")))
        assertEquals(
            HttpsOnlyIndicatorState.HTTPS,
            httpsOnlyIndicatorState(tab("https://site.example/"), enabled()),
        )
        assertEquals(
            HttpsOnlyIndicatorState.HTTP_ALLOWLISTED,
            httpsOnlyIndicatorState(tab("http://site.example/"), allowlist),
        )
        assertEquals(
            HttpsOnlyIndicatorState.HTTP_INSECURE,
            httpsOnlyIndicatorState(tab("http://site.example/"), enabled()),
        )
    }

    /** A blocked tab wins over every URL-based state while the policy is on. */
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
        assertEquals(HttpsOnlyIndicatorState.BLOCKED, httpsOnlyIndicatorState(blocked, enabled()))
    }

    /** A failed HTTP to HTTPS upgrade is called out as its own state while the policy is on. */
    @Test
    public fun `upgrade failure is distinct`() {
        assertEquals(
            HttpsOnlyIndicatorState.UPGRADE_FAILED,
            httpsOnlyIndicatorState(
                tab("https://site.example/").copy(httpsOnlyUpgradeFailed = true),
                enabled(),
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

    /** HTTPS-only overrides the global TLS bypass, so the indicator must not call it active. */
    @Test
    public fun `tls bypass disabled by https only is called out honestly`() {
        val settings =
            enabled(
                PrivacySettings(httpsOnly = true),
                AdvancedSettings(ignoreSslWarnings = true),
            )
        assertEquals(
            HttpsOnlyIndicatorState.SSL_BYPASS_BLOCKED,
            httpsOnlyIndicatorState(tab("https://site.example/"), settings),
        )
    }

    /** The default-off user sees no new HTTPS-only icon for HTTP or HTTPS. */
    @Test
    public fun `default off user keeps the legacy chrome without an indicator`() {
        val settings =
            NoxSettings(
                privacy = PrivacySettings(httpsOnly = false, httpAllowlist = listOf("site.example:80")),
            )
        assertNull(httpsOnlyIndicatorState(tab("http://site.example/"), settings))
        assertNull(httpsOnlyIndicatorState(tab("https://site.example/"), settings))
        val blocked = tab("https://site.example/").copy(httpsOnlyBlock = block())
        val failed = tab("https://site.example/").copy(httpsOnlyUpgradeFailed = true)
        assertNull(httpsOnlyIndicatorState(blocked, settings))
        assertNull(httpsOnlyIndicatorState(failed, settings))
    }

    /** A default-off user with TLS warnings ignored sees only the relevant TLS warning, never HTTP states. */
    @Test
    public fun `default off tls bypass warning does not add http states`() {
        val settings =
            NoxSettings(
                privacy = PrivacySettings(httpsOnly = false),
                advanced = AdvancedSettings(ignoreSslWarnings = true),
            )
        assertEquals(
            HttpsOnlyIndicatorState.SSL_BYPASS,
            httpsOnlyIndicatorState(tab("https://site.example/"), settings),
        )
        assertNull(httpsOnlyIndicatorState(tab("http://site.example/"), settings))
    }

    /** A failed upgrade exposes its original HTTP target for the D5 recovery actions. */
    @Test
    public fun `failed upgrade exposes the original http recovery target`() {
        val failed =
            tab("https://site.example/").copy(
                httpsOnlyUpgradeFailed = true,
                httpsOnlyUpgradeFailedUrl = "http://site.example/path?q=1",
            )

        val recovery = failed.httpsOnlyRecoveryBlock()

        assertNotNull(recovery)
        assertEquals("http://site.example/path?q=1", recovery?.url)
        assertEquals("site.example", recovery?.host)
        assertEquals(80, recovery?.port)
        assertEquals(HttpsOnlyIndicatorState.UPGRADE_FAILED, httpsOnlyIndicatorState(failed, enabled()))
    }

    /** Turning HTTPS-only off clears a blocked tab card and its recovery target. */
    @Test
    public fun `turning off clears blocked tab state`() {
        val blocked =
            tab("https://site.example/").copy(
                errorMessage = "blocked",
                errorDetail = "https_only_http_blocked",
                httpsOnlyBlock = block(),
            )

        val cleared = blocked.withoutHttpsOnlyRecovery()

        assertNull(cleared.errorMessage)
        assertNull(cleared.errorDetail)
        assertNull(cleared.httpsOnlyBlock)
    }

    /** Turning HTTPS-only off clears a failed-upgrade card but keeps unrelated page errors. */
    @Test
    public fun `turning off clears upgrade failure but not generic errors`() {
        val failed =
            tab("https://site.example/").copy(
                errorMessage = "failed",
                errorDetail = "ssl_0",
                httpsOnlyUpgradeFailed = true,
                httpsOnlyUpgradeFailedUrl = "http://site.example/",
            )
        val generic = tab("https://site.example/").copy(errorMessage = "boom", errorDetail = "unknown")

        val cleared = failed.withoutHttpsOnlyRecovery()

        assertNull(cleared.errorMessage)
        assertNull(cleared.errorDetail)
        assertFalse(cleared.httpsOnlyUpgradeFailed)
        assertEquals("boom", generic.withoutHttpsOnlyRecovery().errorMessage)
    }

    /** Non-web pages do not claim a connection state even when the policy is on. */
    @Test
    public fun `non web urls have no indicator`() {
        assertNull(httpsOnlyIndicatorState(tab("about:blank"), enabled()))
        assertNull(httpsOnlyIndicatorState(tab("file:///tmp/page.html"), enabled()))
        assertNull(httpsOnlyIndicatorState(tab(""), enabled()))
    }

    private fun tab(url: String): BrowserTab =
        BrowserTab(id = 1L, title = "Site", url = url, domain = "site.example", isHomepage = false)

    private fun block(): HttpsOnlyPageBlock =
        HttpsOnlyPageBlock(
            code = "https_only_http_blocked",
            url = "http://site.example/",
            host = "site.example",
            port = 80,
        )

    private fun enabled(
        privacy: PrivacySettings = PrivacySettings(httpsOnly = true),
        advanced: AdvancedSettings = AdvancedSettings(),
    ): NoxSettings = NoxSettings(privacy = privacy, advanced = advanced)
}
