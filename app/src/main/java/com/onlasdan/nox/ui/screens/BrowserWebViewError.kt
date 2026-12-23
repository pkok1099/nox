package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.HttpsOnlyPageBlock
import com.onlasdan.nox.ui.state.httpsOnlyRecoveryBlock
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Callbacks of the recovery actions offered for an HTTPS-only blocked page.
 */
internal data class BrowserWebViewErrorHttpsOnlyActions(
    /** Opens the blocked URL once in memory. */
    val onOpenOnce: () -> Unit = {},
    /** Adds the blocked HTTP host to the allowlist after explicit action. */
    val onAllowHttpHost: () -> Unit = {},
    /** Turns HTTPS-only off after the confirmation dialog. */
    val onDisable: () -> Unit = {},
)

/**
 * Arguments of the page load error card content.
 */
internal data class BrowserWebViewErrorArgs(
    /** The localized friendly error message. */
    val errorMessage: String,
    /** Reloads the current page. */
    val onReload: () -> Unit,
    /** The redacted technical detail, if available. */
    val errorDetail: String? = null,
    /** The HTTPS-only block or failed-upgrade recovery target, when the error came from that policy. */
    val httpsOnlyBlock: HttpsOnlyPageBlock? = null,
    /** Whether an HTTP to HTTPS upgrade of the tab failed. */
    val httpsOnlyUpgradeFailed: Boolean = false,
    /** The HTTPS-only recovery callbacks. */
    val httpsOnlyActions: BrowserWebViewErrorHttpsOnlyActions = BrowserWebViewErrorHttpsOnlyActions(),
)

/**
 * Retry button of the page load error card.
 */
@Composable
internal fun BrowserWebViewErrorRetryButton(onReload: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onReload,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.height(48.dp),
    ) {
        Text(stringResource(R.string.action_reload))
    }
}

/**
 * Content of the page load error card: title, message and actions.
 */
@Composable
internal fun BrowserWebViewErrorContent(args: BrowserWebViewErrorArgs) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrowserWebViewErrorHeading(args)
        Text(
            text = args.errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
        BrowserWebViewErrorHost(args.httpsOnlyBlock)
        NoxTechnicalDetails(detail = args.errorDetail.orEmpty())
        BrowserWebViewErrorActions(args)
    }
}

/** Card title, which names the HTTPS-only policy when that was the cause. */
@Composable
private fun BrowserWebViewErrorHeading(args: BrowserWebViewErrorArgs) {
    Text(
        text = stringResource(httpsOnlyErrorHeadingRes(args)),
        style = MaterialTheme.typography.titleMedium,
        color = LocalNoxColors.current.ink,
    )
}

/** Host line of a blocked navigation, omitted when no host is known. */
@Composable
private fun BrowserWebViewErrorHost(block: HttpsOnlyPageBlock?) {
    val host = block?.host?.takeIf { it.isNotBlank() } ?: return
    Text(
        text = stringResource(R.string.https_only_blocked_host, host),
        style = MaterialTheme.typography.bodySmall,
        color = LocalNoxColors.current.muted,
    )
}

/**
 * Modifier of the page load error card box: absorbs touches so they do not
 * reach the WebView beneath it.
 */
@Composable
internal fun Modifier.errorCardBoxModifier(): Modifier {
    val colors = LocalNoxColors.current
    return fillMaxSize()
        .background(colors.background)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb clicks so touches don't hit WebView beneath error card */ }
        .padding(16.dp)
}

/**
 * Page load error card shown above the WebView, absorbing touches so they do
 * not reach the WebView beneath it.
 */
@Composable
internal fun BrowserWebViewErrorCard(scope: BrowserWebViewScope, actions: BrowserScreenActions) {
    val colors = LocalNoxColors.current
    val errorMessage = scope.activeTab.errorMessage ?: return
    Box(
        modifier = Modifier.errorCardBoxModifier(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = colors.softSurface,
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            BrowserWebViewErrorContent(errorArgs(scope, actions))
        }
    }
}

/** Builds the error-card arguments from the active tab and screen actions. */
private fun errorArgs(scope: BrowserWebViewScope, actions: BrowserScreenActions): BrowserWebViewErrorArgs =
    buildBrowserWebViewErrorArgs(scope.activeTab, actions)

/**
 * Builds the error-card arguments for [tab].
 *
 * A blocked or failed-upgrade error keeps generic Reload wired to the recovery
 * URL through the HTTPS-only handler instead of reloading the stale previous URL.
 */
internal fun buildBrowserWebViewErrorArgs(tab: BrowserTab, actions: BrowserScreenActions): BrowserWebViewErrorArgs {
    val recovery = tab.httpsOnlyRecoveryBlock()
    return BrowserWebViewErrorArgs(
        errorMessage = tab.errorMessage.orEmpty(),
        onReload =
            if (recovery != null) {
                actions.onRetryBlockedHttpsOnly
            } else {
                actions.onReload
            },
        errorDetail = tab.errorDetail,
        httpsOnlyBlock = recovery,
        httpsOnlyUpgradeFailed = tab.httpsOnlyUpgradeFailed,
        httpsOnlyActions =
            BrowserWebViewErrorHttpsOnlyActions(
                onOpenOnce = actions.onOpenBlockedOnce,
                onAllowHttpHost = actions.onAllowBlockedHttpHost,
                onDisable = actions.onDisableHttpsOnly,
            ),
    )
}
