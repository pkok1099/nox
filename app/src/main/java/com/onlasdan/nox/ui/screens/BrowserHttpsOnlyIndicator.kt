package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.webview.HttpsOnlyAllowlist
import com.onlasdan.nox.webview.HttpsOnlyEnforcement

/**
 * Computes the indicator state. It never reports HTTPS as safe while
 * `ignoreSslWarnings` is active, and a blocked tab always wins.
 */
internal fun httpsOnlyIndicatorState(tab: BrowserTab, settings: NoxSettings): HttpsOnlyIndicatorState? =
    when {
        settings.privacy.httpsOnly && tab.httpsOnlyBlock != null -> HttpsOnlyIndicatorState.BLOCKED
        settings.privacy.httpsOnly && tab.httpsOnlyUpgradeFailed -> HttpsOnlyIndicatorState.UPGRADE_FAILED
        else -> urlIndicatorState(tab.url, settings)
    }

/**
 * Maps a non-blocked URL to its connection indicator.
 *
 * With HTTPS-only off the new HTTP warning icon must not appear, so the only
 * surviving state is the pre-existing TLS-bypass warning on an HTTPS page.
 */
private fun urlIndicatorState(url: String, settings: NoxSettings): HttpsOnlyIndicatorState? {
    if (!settings.privacy.httpsOnly) {
        return if (settings.advanced.ignoreSslWarnings && url.startsWith(HTTPS_PREFIX, ignoreCase = true)) {
            httpsState(settings)
        } else {
            null
        }
    }
    return when {
        url.startsWith(HTTPS_PREFIX, ignoreCase = true) -> httpsState(settings)
        url.startsWith(HTTP_PREFIX, ignoreCase = true) -> httpState(url, settings)
        else -> null
    }
}

private fun httpsState(settings: NoxSettings): HttpsOnlyIndicatorState =
    when {
        HttpsOnlyEnforcement.allowTlsBypass(settings) -> {
            HttpsOnlyIndicatorState.SSL_BYPASS
        }

        settings.advanced.ignoreSslWarnings && settings.privacy.httpsOnly -> {
            HttpsOnlyIndicatorState.SSL_BYPASS_BLOCKED
        }

        else -> {
            HttpsOnlyIndicatorState.HTTPS
        }
    }

private fun httpState(url: String, settings: NoxSettings): HttpsOnlyIndicatorState =
    if (HttpsOnlyAllowlist.contains(url, settings)) {
        HttpsOnlyIndicatorState.HTTP_ALLOWLISTED
    } else {
        HttpsOnlyIndicatorState.HTTP_INSECURE
    }

/** Draws the connection indicator in the address bar with a truthful description. */
@Composable
internal fun HttpsOnlyIndicatorIcon(activeTab: BrowserTab, settings: NoxSettings) {
    val state = httpsOnlyIndicatorState(activeTab, settings) ?: return
    Icon(
        imageVector = indicatorIcon(state),
        contentDescription = stringResource(indicatorDescription(state)),
        tint = Color.White,
        modifier = Modifier.size(16.dp).testTag("https_only_indicator"),
    )
}

private fun indicatorIcon(state: HttpsOnlyIndicatorState) =
    when (state) {
        HttpsOnlyIndicatorState.HTTPS -> Icons.Outlined.Lock

        HttpsOnlyIndicatorState.HTTP_ALLOWLISTED, HttpsOnlyIndicatorState.HTTP_INSECURE -> Icons.Outlined.LockOpen

        HttpsOnlyIndicatorState.BLOCKED -> Icons.Outlined.Block

        HttpsOnlyIndicatorState.UPGRADE_FAILED,
        HttpsOnlyIndicatorState.SSL_BYPASS,
        HttpsOnlyIndicatorState.SSL_BYPASS_BLOCKED,
        -> Icons.Outlined.Warning
    }

private val INDICATOR_DESCRIPTIONS: Map<HttpsOnlyIndicatorState, Int> =
    mapOf(
        HttpsOnlyIndicatorState.HTTPS to R.string.https_only_indicator_https,
        HttpsOnlyIndicatorState.HTTP_ALLOWLISTED to R.string.https_only_indicator_http_allowlisted,
        HttpsOnlyIndicatorState.HTTP_INSECURE to R.string.https_only_indicator_http_insecure,
        HttpsOnlyIndicatorState.BLOCKED to R.string.https_only_indicator_blocked,
        HttpsOnlyIndicatorState.UPGRADE_FAILED to R.string.https_only_indicator_upgrade_failed,
        HttpsOnlyIndicatorState.SSL_BYPASS to R.string.https_only_indicator_ssl_bypass,
        HttpsOnlyIndicatorState.SSL_BYPASS_BLOCKED to R.string.https_only_indicator_ssl_bypass_blocked,
    )

private fun indicatorDescription(state: HttpsOnlyIndicatorState): Int = INDICATOR_DESCRIPTIONS.getValue(state)

private const val HTTP_PREFIX = "http://"
private const val HTTPS_PREFIX = "https://"
