@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Amplitude of the wavy loading progress: waves only in the middle band.
 */
internal fun addressBarProgressAmplitude(p: Float): Float =
    if (p in AMPLITUDE_RANGE_START..AMPLITUDE_RANGE_END) {
        AMPLITUDE_VALUE
    } else {
        0f
    }

/**
 * Wavy loading progress indicator at the bottom of the address bar pill.
 */
@Composable
internal fun AddressBarProgressIndicator(animatedProgress: Float) {
    val colors = LocalNoxColors.current
    LinearWavyProgressIndicator(
        progress = { animatedProgress },
        color = colors.accent,
        trackColor = Color.White.copy(alpha = 0.14f),
        gapSize = 0.dp,
        stopSize = 0.dp,
        amplitude = ::addressBarProgressAmplitude,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .testTag("address_bar_progress"),
    )
}

/**
 * Loading progress of the address bar pill, shown while the page loads.
 */
@Composable
internal fun BoxScope.BrowserAddressBarProgress(
    state: BrowserScreenState,
    animatedProgress: Float,
    isPageLoading: Boolean,
) {
    val motionScheme = MaterialTheme.motionScheme
    androidx.compose.animation.AnimatedVisibility(
        visible = isPageLoading,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
    ) {
        AddressBarProgressIndicator(animatedProgress)
    }
}
