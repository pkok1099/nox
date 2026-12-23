package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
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
        assertEquals(R.string.https_only_upgrade_failed_title, httpsOnlyErrorHeadingRes(args))
    }

    /** A normal page error keeps the generic heading and no HTTPS-only actions. */
    @Test
    public fun `normal page error hides d5 actions`() {
        val args = BrowserWebViewErrorArgs(errorMessage = "failed", onReload = {})

        assertFalse(httpsOnlyErrorShowsRecoveryActions(args))
        assertEquals(R.string.error_page_failed_title, httpsOnlyErrorHeadingRes(args))
    }

    private fun tab(): BrowserTab =
        BrowserTab(id = 1L, title = "Site", url = "https://site.example/", domain = "site.example", isHomepage = false)
}
