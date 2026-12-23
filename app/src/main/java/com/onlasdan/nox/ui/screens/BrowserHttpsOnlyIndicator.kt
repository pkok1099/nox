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

/**
 * Computes the indicator state. It never reports HTTPS as safe while
 * `ignoreSslWarnings` is active, and a blocked tab always wins.
 */
internal fun httpsOnlyIndicatorState(tab: BrowserTab, settings: NoxSettings): HttpsOnlyIndicatorState? =
    when {
        tab.httpsOnlyBlock != null -> HttpsOnlyIndicatorState.BLOCKED
        tab.httpsOnlyUpgradeFailed -> HttpsOnlyIndicatorState.UPGRADE_FAILED
        else -> urlIndicatorState(tab.url, settings)
    }

/** Maps a non-blocked URL to its connection indicator. */
private fun urlIndicatorState(url: String, settings: NoxSettings): HttpsOnlyIndicatorState? =
    if (url.startsWith(HTTPS_PREFIX, ignoreCase = true)) {
        httpsState(settings)
    } else if (url.startsWith(HTTP_PREFIX, ignoreCase = true)) {
        httpState(url, settings)
    } else {
        null
    }

private fun httpsState(settings: NoxSettings): HttpsOnlyIndicatorState =
    if (settings.advanced.ignoreSslWarnings) {
        HttpsOnlyIndicatorState.SSL_BYPASS
    } else {
        HttpsOnlyIndicatorState.HTTPS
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
        HttpsOnlyIndicatorState.HTTP_ALLOWLISTED -> Icons.Outlined.LockOpen
        HttpsOnlyIndicatorState.HTTP_INSECURE -> Icons.Outlined.LockOpen
        HttpsOnlyIndicatorState.BLOCKED -> Icons.Outlined.Block
        HttpsOnlyIndicatorState.UPGRADE_FAILED -> Icons.Outlined.Warning
        HttpsOnlyIndicatorState.SSL_BYPASS -> Icons.Outlined.Warning
    }

private fun indicatorDescription(state: HttpsOnlyIndicatorState): Int =
    when (state) {
        HttpsOnlyIndicatorState.HTTPS -> R.string.https_only_indicator_https
        HttpsOnlyIndicatorState.HTTP_ALLOWLISTED -> R.string.https_only_indicator_http_allowlisted
        HttpsOnlyIndicatorState.HTTP_INSECURE -> R.string.https_only_indicator_http_insecure
        HttpsOnlyIndicatorState.BLOCKED -> R.string.https_only_indicator_blocked
        HttpsOnlyIndicatorState.UPGRADE_FAILED -> R.string.https_only_indicator_upgrade_failed
        HttpsOnlyIndicatorState.SSL_BYPASS -> R.string.https_only_indicator_ssl_bypass
    }

private const val HTTP_PREFIX = "http://"
private const val HTTPS_PREFIX = "https://"
