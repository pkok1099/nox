package com.onlasdan.nox

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.rememberFrostedBackdropState
import com.onlasdan.nox.ui.theme.NoxTheme

/** The inputs of the app theme and layout shell. */
internal data class NoxAppShellInputs(
    /** The effective settings. */
    val effectiveSettings: NoxSettings,
    /** The effective night mode. */
    val effectiveNightMode: Boolean,
    /** Whether dynamic color is enabled. */
    val dynamicColorEnabled: Boolean,
    /** The extended features bundle. */
    val extendedBundle: com.onlasdan.nox.ui.state.ExtendedFeaturesBundle,
)

/** The theme and layout shell of the app content. */
@Composable
internal fun NoxAppShell(inputs: NoxAppShellInputs, content: @Composable () -> Unit) {
    val sharedBackdropState = rememberFrostedBackdropState()
    sharedBackdropState.backdropStyle = inputs.effectiveSettings.customization.backdropStyle
    androidx.compose.runtime.CompositionLocalProvider(
        com.onlasdan.nox.ui.state.LocalExtendedFeatures provides inputs.extendedBundle,
        LocalFrostedBackdropState provides sharedBackdropState,
    ) {
        NoxTheme(
            nightMode = inputs.effectiveNightMode,
            dynamicColor = inputs.dynamicColorEnabled,
            fontChoice = inputs.effectiveSettings.fontChoice,
            uiFontScalePercent = inputs.effectiveSettings.uiFontScalePercent,
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0),
            ) { innerPadding ->
                NoxAppShellBox(innerPadding, content)
            }
        }
    }
}

/** The padded content box of the app shell. */
@Composable
internal fun NoxAppShellBox(innerPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
    ) {
        content()
    }
}
