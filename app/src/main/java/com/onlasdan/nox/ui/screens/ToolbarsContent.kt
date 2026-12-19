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
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_toolbar_ui_mode),
        value = localizedValue(settings.toolbarUiMode, SettingsOptionLabels.toolbarUiMode(settings.toolbarUiMode)),
        showChevron = false,
    )
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_auto_hide_toolbars),
        checked = settings.autoHideToolbars,
        onToggle = onToggleAutoHide,
        subtitle = stringResource(R.string.prefs_toolbars_autohide_subtitle),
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
        title = stringResource(R.string.prefs_title_enable_tab_bar),
        checked = settings.enableTabBar,
        onToggle = onToggleTabBar,
        subtitle = tabBarSubtitle(settings.enableTabBar),
    )
    SettingsValueRow(
        title = stringResource(R.string.prefs_title_url_field_content),
        value = stringResource(SettingsDisplayLabels.urlFieldContent(settings.urlFieldContent)),
        onClick = onCycleUrlFieldContent,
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
    }
}
