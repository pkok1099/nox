@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * UI mode and auto-hide rows of the toolbars screen.
 */
@Composable
private fun ToolbarsTopRows(settings: NoxSettings, onToggleAutoHide: () -> Unit) {
    SettingsValueRow(title = "Toolbar UI mode", value = settings.toolbarUiMode, showChevron = false)
    SettingsToggleRow(
        title = "Auto-hide toolbars",
        checked = settings.autoHideToolbars,
        onToggle = onToggleAutoHide,
        subtitle = "Scroll to hide/show",
    )
}

/**
 * Tab bar and URL field rows of the toolbars screen.
 */
@Composable
private fun ToolbarsMiddleRows(
    settings: NoxSettings,
    onToggleTabBar: () -> Unit,
    onCycleUrlFieldContent: () -> Unit,
) {
    SettingsToggleRow(
        title = "Enable tab bar",
        checked = settings.enableTabBar,
        onToggle = onToggleTabBar,
        subtitle = tabBarSubtitle(settings.enableTabBar),
    )
    SettingsValueRow(
        title = "URL field content",
        value = settings.urlFieldContent.label,
        onClick = onCycleUrlFieldContent,
    )
}

/**
 * Color mode row of the toolbars screen.
 */
@Composable
private fun ToolbarsColorModeRow(settings: NoxSettings, onToggleColorMode: () -> Unit) {
    SettingsToggleRow(
        title = "Color mode",
        checked = settings.colorModeAutoAdjust,
        onToggle = onToggleColorMode,
        subtitle = "Auto-adjust warna toolbar",
    )
}

/**
 * Displays the toolbars screen.
 */
@Composable
public fun ToolbarsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleAutoHide: () -> Unit,
    onToggleTabBar: () -> Unit = {},
    onCycleUrlFieldContent: () -> Unit = {},
    onToggleColorMode: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ToolbarsScreenImpl(
        ToolbarsScreenArgs(
            settings = settings,
            onBack = onBack,
            onToggleAutoHide = onToggleAutoHide,
            onToggleTabBar = onToggleTabBar,
            onCycleUrlFieldContent = onCycleUrlFieldContent,
            onToggleColorMode = onToggleColorMode,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [ToolbarsScreen]. */
internal data class ToolbarsScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onToggleAutoHide: () -> Unit,
    val onToggleTabBar: () -> Unit,
    val onCycleUrlFieldContent: () -> Unit,
    val onToggleColorMode: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ToolbarsScreen]. */
@Composable
internal fun ToolbarsScreenImpl(args: ToolbarsScreenArgs) {
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.toolbars_title),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item { ToolbarsTopRows(settings = args.settings, onToggleAutoHide = args.onToggleAutoHide) }
        item {
            ToolbarsMiddleRows(
                settings = args.settings,
                onToggleTabBar = args.onToggleTabBar,
                onCycleUrlFieldContent = args.onCycleUrlFieldContent,
            )
        }
        item { ToolbarsColorModeRow(settings = args.settings, onToggleColorMode = args.onToggleColorMode) }
    }
}
