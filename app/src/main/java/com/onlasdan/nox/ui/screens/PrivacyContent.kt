@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Callbacks of the HTTPS-only rows on the privacy screen.
 */
public data class PrivacyHttpsOnlyActions(
    /** Toggles the opt-in flag. Turning it off is confirmed before this is called. */
    public val onToggle: () -> Unit = {},
    /** Adds one exact HTTP host input after validation. */
    public val onAddAllowlist: (String) -> Unit = { _ -> },
    /** Removes one exact HTTP host entry. */
    public val onRemoveAllowlist: (String) -> Unit = { _ -> },
)

/**
 * Displays the privacy screen.
 */
@Composable
public fun PrivacyScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleDnt: () -> Unit,
    onToggleWebRtc: () -> Unit = {},
    onToggleDoNotSell: () -> Unit = {},
    httpsOnlyActions: PrivacyHttpsOnlyActions = PrivacyHttpsOnlyActions(),
    nextLaunchCleanup: NextLaunchCleanupUiState = NextLaunchCleanupUiState(),
    nextLaunchCleanupActions: NextLaunchCleanupUiActions = NextLaunchCleanupUiActions(),
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    PrivacyScreenImpl(
        PrivacyScreenArgs(
            settings = settings,
            onBack = onBack,
            onToggleDnt = onToggleDnt,
            onToggleWebRtc = onToggleWebRtc,
            onToggleDoNotSell = onToggleDoNotSell,
            httpsOnlyActions = httpsOnlyActions,
            nextLaunchCleanup = nextLaunchCleanup,
            nextLaunchCleanupActions = nextLaunchCleanupActions,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [PrivacyScreen]. */
internal data class PrivacyScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onToggleDnt: () -> Unit,
    val onToggleWebRtc: () -> Unit,
    val onToggleDoNotSell: () -> Unit,
    val httpsOnlyActions: PrivacyHttpsOnlyActions = PrivacyHttpsOnlyActions(),
    val nextLaunchCleanup: NextLaunchCleanupUiState = NextLaunchCleanupUiState(),
    val nextLaunchCleanupActions: NextLaunchCleanupUiActions = NextLaunchCleanupUiActions(),
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [PrivacyScreen]. */
@Composable
internal fun PrivacyScreenImpl(args: PrivacyScreenArgs) {
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.privacy_title),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item { PrivacyToggleRows(args) }
        item { HttpsOnlySettingsRows(args) }
        item { NextLaunchCleanupRows(args) }
    }
}

/** The toggle rows of the privacy screen. */
@Composable
private fun PrivacyToggleRows(args: PrivacyScreenArgs) {
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_do_not_track),
        checked = args.settings.privacy.doNotTrack,
        onToggle = args.onToggleDnt,
    )
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_disable_webrtc),
        checked = args.settings.privacy.disableWebRtc,
        onToggle = args.onToggleWebRtc,
    )
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_do_not_sell),
        checked = args.settings.privacy.doNotSellOrShareData,
        onToggle = args.onToggleDoNotSell,
        subtitle = stringResource(R.string.prefs_privacy_gpc_subtitle),
    )
    HttpsOnlyToggleRow(args)
}

/** The HTTPS-only toggle plus its explicit confirmation before turning it off. */
@Composable
private fun HttpsOnlyToggleRow(args: PrivacyScreenArgs) {
    var confirmDisable by remember { mutableStateOf(false) }
    SettingsToggleRow(
        title = stringResource(R.string.https_only_title),
        checked = args.settings.privacy.httpsOnly,
        onToggle = {
            confirmDisable = args.settings.privacy.httpsOnly
            if (!args.settings.privacy.httpsOnly) {
                args.httpsOnlyActions.onToggle()
            }
        },
        subtitle = stringResource(R.string.https_only_subtitle),
        testTag = "https_only_toggle",
    )
    if (confirmDisable) {
        HttpsOnlyDisableDialog(
            onConfirm = {
                confirmDisable = false
                args.httpsOnlyActions.onToggle()
            },
            onDismiss = { confirmDisable = false },
        )
    }
}
