package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import com.onlasdan.nox.ui.state.httpsOnlyRecoveryBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the pure visibility and heading rules of the HTTPS-only error card. */
public class BrowserWebViewErrorHttpsOnlyTest {
    /** A failed upgrade shows the D5 actions and its own honest heading. */
    @Test
    public fun `failed upgrade shows d5 actions and heading`() {
        val failed =
            tab().copy(
                httpsOnlyUpgradeFailed = true,
                httpsOnlyUpgradeFailedUrl = "http://site.example/path",
            )
        val args =
            BrowserWebViewErrorArgs(
                errorMessage = "failed",
                onReload = {},
                httpsOnlyBlock = failed.httpsOnlyRecoveryBlock(),
                httpsOnlyUpgradeFailed = true,
            )

        assertTrue(httpsOnlyErrorShowsRecoveryActions(args))
        assertEquals(R.string.https_only_indicator_upgrade_failed, httpsOnlyErrorHeadingRes(args))
    }

    /** A normal page error keeps the generic heading and no HTTPS-only actions. */
    @Test
    public fun `normal page error hides d5 actions`() {
        val args = BrowserWebViewErrorArgs(errorMessage = "failed", onReload = {})

        assertFalse(httpsOnlyErrorShowsRecoveryActions(args))
        assertEquals(R.string.error_page_failed_title, httpsOnlyErrorHeadingRes(args))
    }

    /** A blocked error card routes Reload through the blocked URL instead of the stale page. */
    @Test
    public fun `blocked error reload uses the recovery url action`() {
        val probe = ReloadProbe()
        val block =
            HttpsOnlyPageBlock(
                code = "https_only_http_blocked",
                url = "http://site.example/blocked",
                host = "site.example",
                port = 80,
            )
        val tab =
            tab().copy(
                errorMessage = "blocked",
                errorDetail = "https_only_http_blocked",
                httpsOnlyBlock = block,
            )

        val args = buildBrowserWebViewErrorArgs(tab, probe.actions)
        args.onReload()

        assertEquals(block, args.httpsOnlyBlock)
        assertEquals(0, probe.genericReloads)
        assertEquals(1, probe.recoveryReloads)
    }

    /** An upgrade failure without a prior block also retries its original HTTP URL. */
    @Test
    public fun `upgrade failure error reload uses the recovery url action`() {
        val probe = ReloadProbe()
        val tab =
            tab().copy(
                errorMessage = "failed",
                errorDetail = "ssl_0",
                httpsOnlyUpgradeFailed = true,
                httpsOnlyUpgradeFailedUrl = "http://site.example/retry",
            )

        val args = buildBrowserWebViewErrorArgs(tab, probe.actions)
        args.onReload()

        assertEquals("http://site.example/retry", args.httpsOnlyBlock?.url)
        assertEquals(0, probe.genericReloads)
        assertEquals(1, probe.recoveryReloads)
    }

    /** A normal load error keeps reloading the WebView through the generic action. */
    @Test
    public fun `normal error reload keeps the generic action`() {
        val probe = ReloadProbe()

        val args = buildBrowserWebViewErrorArgs(tab().copy(errorMessage = "boom"), probe.actions)
        args.onReload()

        assertFalse(httpsOnlyErrorShowsRecoveryActions(args))
        assertEquals(0, probe.recoveryReloads)
        assertEquals(1, probe.genericReloads)
    }

    private fun tab(): BrowserTab =
        BrowserTab(id = 1L, title = "Site", url = "https://site.example/", domain = "site.example", isHomepage = false)

    /** Counts which reload callback the error card invokes. */
    private class ReloadProbe {
        var genericReloads: Int = 0
        var recoveryReloads: Int = 0
        val actions: BrowserScreenActions =
            BrowserScreenActions(
                onReload = { genericReloads += 1 },
                onRetryBlockedHttpsOnly = { recoveryReloads += 1 },
            )
    }
}
