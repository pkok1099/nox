@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings

/**
 * Dark mode and dynamic color rows of the theme settings screen.
 */
@Composable
private fun ThemeModeRows(
    settings: NoxSettings,
    onToggleNightMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
) {
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_dark_mode),
        checked = settings.nightMode,
        onToggle = onToggleNightMode,
        icon = Icons.Outlined.DarkMode,
        testTag = "theme_dark_mode_toggle",
    )
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_dynamic_color),
        checked = settings.dynamicColorEnabled,
        onToggle = onToggleDynamicColor,
        icon = Icons.Outlined.Palette,
        testTag = "theme_dynamic_color_toggle",
    )
}

/**
 * Blur effect row of the theme settings screen.
 */
@Composable
private fun ThemeBlurRow(settings: NoxSettings, onToggleBlurEffect: () -> Unit) {
    SettingsToggleRow(
        title = stringResource(R.string.prefs_title_blur_effect),
        checked = settings.customization.backdropStyle == "Blur",
        onToggle = onToggleBlurEffect,
        icon = Icons.Outlined.BlurOn,
        testTag = "theme_blur_effect_toggle",
    )
    Spacer(modifier = Modifier.height(16.dp))
}

/**
 * Displays the theme settings screen.
 */
@Composable
public fun ThemeSettingsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleDynamicColor: () -> Unit = {},
    onToggleBlurEffect: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ThemeSettingsScreenImpl(
        ThemeSettingsScreenArgs(
            settings = settings,
            onBack = onBack,
            onToggleNightMode = onToggleNightMode,
            onToggleDynamicColor = onToggleDynamicColor,
            onToggleBlurEffect = onToggleBlurEffect,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [ThemeSettingsScreen]. */
internal data class ThemeSettingsScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onToggleNightMode: () -> Unit,
    val onToggleDynamicColor: () -> Unit,
    val onToggleBlurEffect: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ThemeSettingsScreen]. */
@Composable
internal fun ThemeSettingsScreenImpl(args: ThemeSettingsScreenArgs) {
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.prefs_title_theme),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item {
            ThemeModeRows(
                settings = args.settings,
                onToggleNightMode = args.onToggleNightMode,
                onToggleDynamicColor = args.onToggleDynamicColor,
            )
        }
        item { ThemeBlurRow(settings = args.settings, onToggleBlurEffect = args.onToggleBlurEffect) }
    }
}
