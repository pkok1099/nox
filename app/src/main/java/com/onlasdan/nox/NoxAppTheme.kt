package com.onlasdan.nox

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** The settings and derived theme values of the app content. */
internal data class NoxAppThemeSettings(
    /** The raw settings. */
    val settings: NoxSettings,
    /** The settings with the effective night mode and dynamic color applied. */
    val effectiveSettings: NoxSettings,
    /** The effective night mode. */
    val effectiveNightMode: Boolean,
    /** Whether dynamic color is enabled. */
    val dynamicColorEnabled: Boolean,
)

/** Collects the settings and derives the effective night mode and settings. */
@Composable
internal fun rememberNoxAppThemeSettings(viewModel: BrowserViewModel): NoxAppThemeSettings {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.state.dynamicColorEnabled.collectAsStateWithLifecycle()
    val systemInDark = isSystemInDarkTheme()
    val currentSystemInDark by rememberUpdatedState(systemInDark)
    LaunchedEffect(systemInDark) {
        viewModel.appearanceSettingsHandler.syncSystemDarkMode(systemInDark)
    }
    val effectiveNightMode = rememberEffectiveNightMode(settings, currentSystemInDark)
    val effectiveSettings = rememberEffectiveSettings(settings, effectiveNightMode, dynamicColorEnabled)
    return NoxAppThemeSettings(settings, effectiveSettings, effectiveNightMode, dynamicColorEnabled)
}

/** Derives the effective night mode from the settings and the system theme. */
@Composable
internal fun rememberEffectiveNightMode(settings: NoxSettings, currentSystemInDark: Boolean): Boolean {
    val effectiveNightMode by remember(settings, currentSystemInDark) {
        derivedStateOf {
            if (settings.followSystemDarkMode) {
                currentSystemInDark
            } else {
                settings.nightMode
            }
        }
    }
    return effectiveNightMode
}

/** Derives the effective settings with night mode and dynamic color applied. */
@Composable
internal fun rememberEffectiveSettings(
    settings: NoxSettings,
    effectiveNightMode: Boolean,
    dynamicColorEnabled: Boolean,
): NoxSettings {
    val effectiveSettings by remember(settings, effectiveNightMode, dynamicColorEnabled) {
        derivedStateOf {
            settings.copy(
                nightMode = effectiveNightMode,
                dynamicColorEnabled = dynamicColorEnabled,
            )
        }
    }
    return effectiveSettings
}

/**
 * Collects the settings actually applied to the UI: the stored settings with
 * the effective night mode (system or manual) and the dynamic-color flag.
 */
@Composable
internal fun collectEffectiveSettings(viewModel: BrowserViewModel): NoxSettings {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.state.dynamicColorEnabled.collectAsStateWithLifecycle()
    val systemInDark = isSystemInDarkTheme()
    val currentSystemInDark by rememberUpdatedState(systemInDark)
    val effectiveNightMode by remember {
        derivedStateOf {
            if (settings.followSystemDarkMode) {
                currentSystemInDark
            } else {
                settings.nightMode
            }
        }
    }
    return remember {
        derivedStateOf {
            settings.copy(
                nightMode = effectiveNightMode,
                dynamicColorEnabled = dynamicColorEnabled,
            )
        }
    }.value
}
