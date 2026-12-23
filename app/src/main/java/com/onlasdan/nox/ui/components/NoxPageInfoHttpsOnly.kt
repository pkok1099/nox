package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxSheet

/** Honest HTTPS-only scope note shown on page info when the policy is enabled. */
@Composable
internal fun PageInfoHttpsOnlyScopeRow(sheet: NoxSheet.PageInfoSheet) {
    if (!sheet.httpsOnlyEnabled) {
        return
    }
    NoxRowItem(
        title = stringResource(R.string.https_only_title),
        value = stringResource(R.string.https_only_page_info_scope),
        showChevron = false,
    )
}

/**
 * Resolves the connection row title.
 *
 * When HTTPS-only is off every new HTTPS-only state is ignored and the legacy
 * HTTPS/HTTP title is kept, except the pre-existing TLS-bypass warning on an
 * HTTPS page, which remains truthful.
 */
internal fun pageInfoConnectionTitleRes(sheet: NoxSheet.PageInfoSheet): Int {
    if (sheet.httpsOnlyEnabled) {
        val states =
            listOf(
                sheet.blocked to R.string.https_only_indicator_blocked,
                sheet.upgradeFailed to R.string.https_only_indicator_upgrade_failed,
                sheet.sslBypass to R.string.https_only_indicator_ssl_bypass,
                sheet.sslBypassBlocked to R.string.https_only_indicator_ssl_bypass_blocked,
                sheet.isHttps to R.string.browser_connection_https,
                sheet.httpAllowlisted to R.string.https_only_indicator_http_allowlisted,
            )
        return states.firstOrNull { it.first }?.second ?: R.string.browser_connection_http
    }
    if (sheet.sslBypass && sheet.isHttps) {
        return R.string.https_only_indicator_ssl_bypass
    }
    return if (sheet.isHttps) {
        R.string.browser_connection_https
    } else {
        R.string.browser_connection_http
    }
}
