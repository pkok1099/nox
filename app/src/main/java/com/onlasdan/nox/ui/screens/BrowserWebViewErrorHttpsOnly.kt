package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.webview.HttpsOnlyCodes

/** Reload button plus the HTTPS-only recovery actions and their confirmation. */
@Composable
internal fun BrowserWebViewErrorActions(args: BrowserWebViewErrorArgs) {
    var confirmDisable by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BrowserWebViewErrorRetryButton(args.onReload)
        if (args.httpsOnlyBlock != null) {
            BrowserWebViewErrorBlockActions(args, onDisableRequest = { confirmDisable = true })
        }
    }
    if (confirmDisable) {
        HttpsOnlyDisableDialog(
            onConfirm = {
                confirmDisable = false
                args.httpsOnlyActions.onDisable()
            },
            onDismiss = { confirmDisable = false },
        )
    }
}

/** Recovery buttons specific to a blocked HTTP navigation. */
@Composable
private fun BrowserWebViewErrorBlockActions(args: BrowserWebViewErrorArgs, onDisableRequest: () -> Unit) {
    val block = args.httpsOnlyBlock ?: return
    if (block.code == HttpsOnlyCodes.HTTP_BLOCKED && block.host.isNotBlank()) {
        BrowserWebViewErrorActionButton(
            label = stringResource(R.string.https_only_action_open_once),
            onClick = args.httpsOnlyActions.onOpenOnce,
            tag = "https_only_open_once",
        )
        BrowserWebViewErrorActionButton(
            label = stringResource(R.string.https_only_action_allow_host),
            onClick = args.httpsOnlyActions.onAllowHttpHost,
            tag = "https_only_allow_host",
        )
    }
    BrowserWebViewErrorActionButton(
        label = stringResource(R.string.https_only_action_disable),
        onClick = onDisableRequest,
        tag = "https_only_disable_button",
    )
}

/** One text action of the error card. */
@Composable
private fun BrowserWebViewErrorActionButton(
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.height(48.dp).testTag(tag),
    ) {
        Text(text = label)
    }
}
