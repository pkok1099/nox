package com.onlasdan.nox.ui.components

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxSheet
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests the PageInfo connection title for default-off and HTTPS-only states. */
public class NoxPageInfoHttpsOnlyTest {
    /** Default-off pages keep the legacy HTTPS/HTTP connection title even with stale HTTPS-only flags. */
    @Test
    public fun `default off page info keeps legacy title`() {
        assertEquals(
            R.string.browser_connection_https,
            pageInfoConnectionTitleRes(
                sheet(
                    isHttps = true,
                    httpAllowlisted = true,
                    blocked = true,
                    upgradeFailed = true,
                    sslBypassBlocked = true,
                ),
            ),
        )
        assertEquals(
            R.string.browser_connection_http,
            pageInfoConnectionTitleRes(sheet(isHttps = false, httpAllowlisted = true, blocked = true)),
        )
    }

    /** The TLS bypass warning survives when the policy is off, since it is its own truthful state. */
    @Test
    public fun `default off tls bypass warning is kept`() {
        assertEquals(
            R.string.https_only_indicator_ssl_bypass,
            pageInfoConnectionTitleRes(sheet(isHttps = true, sslBypass = true)),
        )
    }

    /** With the policy on a normal or allowlisted page keeps its honest title. */
    @Test
    public fun `enabled page info maps connection states`() {
        assertEquals(
            R.string.browser_connection_https,
            pageInfoConnectionTitleRes(sheet(isHttps = true, httpsOnlyEnabled = true)),
        )
        assertEquals(
            R.string.https_only_indicator_http_allowlisted,
            pageInfoConnectionTitleRes(sheet(isHttps = false, httpsOnlyEnabled = true, httpAllowlisted = true)),
        )
        assertEquals(
            R.string.browser_connection_http,
            pageInfoConnectionTitleRes(sheet(isHttps = false, httpsOnlyEnabled = true)),
        )
    }

    /** With the policy on blocked, failed-upgrade and TLS-blocked states map distinctly. */
    @Test
    public fun `enabled page info maps failure states`() {
        assertEquals(
            R.string.https_only_indicator_blocked,
            pageInfoConnectionTitleRes(sheet(isHttps = true, httpsOnlyEnabled = true, blocked = true)),
        )
        assertEquals(
            R.string.https_only_indicator_upgrade_failed,
            pageInfoConnectionTitleRes(sheet(isHttps = true, httpsOnlyEnabled = true, upgradeFailed = true)),
        )
        assertEquals(
            R.string.https_only_indicator_ssl_bypass_blocked,
            pageInfoConnectionTitleRes(sheet(isHttps = true, httpsOnlyEnabled = true, sslBypassBlocked = true)),
        )
    }

    private fun sheet(
        isHttps: Boolean,
        httpsOnlyEnabled: Boolean = false,
        httpAllowlisted: Boolean = false,
        sslBypass: Boolean = false,
        sslBypassBlocked: Boolean = false,
        blocked: Boolean = false,
        upgradeFailed: Boolean = false,
    ): NoxSheet.PageInfoSheet =
        NoxSheet.PageInfoSheet(
            pageTitle = "Site",
            url = "https://site.example/",
            domain = "site.example",
            isHttps = isHttps,
            blockedCount = 0,
            httpsOnlyEnabled = httpsOnlyEnabled,
            httpAllowlisted = httpAllowlisted,
            sslBypass = sslBypass,
            sslBypassBlocked = sslBypassBlocked,
            blocked = blocked,
            upgradeFailed = upgradeFailed,
        )
}
