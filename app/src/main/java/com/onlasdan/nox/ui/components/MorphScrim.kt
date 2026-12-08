@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.onlasdan.nox.ui.state.MorphSheet
import kotlinx.coroutines.delay

/**
 * Dismiss progress provider of the morphing pill: a settable lambda provider.
 */
internal class MorphDismissProgress(private val state: MutableState<() -> Float>) {
    /** Current dismiss progress. */
    operator fun invoke(): Float = state.value()

    /** Replaces the dismiss progress provider. */
    fun update(provider: () -> Float) {
        state.value = provider
    }
}

/**
 * Scrim state of the morphing navbar pill overlay.
 */
internal data class MorphScrimState(
    val scrimAlphaAnim: Animatable<Float, AnimationVector1D>,
    val dismissProgress: MorphDismissProgress,
    val scrimAcceptsInput: State<Boolean>,
    val onDismissProgressProviderChanged: (() -> Float) -> Unit,
)

/**
 * Effect that fades the scrim in and out with the expanded state.
 */
@Composable
private fun MorphScrimAlphaEffect(
    isExpanded: Boolean,
    scrimAlphaAnim: Animatable<Float, AnimationVector1D>,
    dismissProgress: MorphDismissProgress,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAlphaAnim.animateTo(SCRIM_ALPHA, effectsSpec)
        } else {
            // Capture current effective scrim alpha (accounting for drag-to-dismiss fade)
            // before resetting dismissProgressProvider so closing never flashes black.
            val currentEffective = (scrimAlphaAnim.value * (1f - dismissProgress())).coerceIn(0f, SCRIM_ALPHA)
            scrimAlphaAnim.snapTo(currentEffective)
            dismissProgress.update { 0f }
            if (currentEffective > SCRIM_ALPHA_EPSILON) {
                scrimAlphaAnim.animateTo(0f, effectsSpec)
            } else {
                scrimAlphaAnim.snapTo(0f)
            }
        }
    }
}

/**
 * Input-accepting state of the scrim: input is ignored during the fade-in.
 */
@Composable
private fun rememberMorphScrimInputState(isExpanded: Boolean): State<Boolean> {
    val scrimAcceptsInputState = remember { mutableStateOf(false) }
    var scrimAcceptsInput by scrimAcceptsInputState
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAcceptsInput = false
            delay(SCRIM_INPUT_DELAY_MS)
            scrimAcceptsInput = true
        } else {
            scrimAcceptsInput = false
        }
    }
    return scrimAcceptsInputState
}

/**
 * Scrim state of the morphing navbar pill overlay.
 */
@Composable
internal fun rememberMorphScrimState(isExpanded: Boolean): MorphScrimState {
    val dismissProgressState = remember { mutableStateOf<() -> Float>({ 0f }) }
    val dismissProgress = remember { MorphDismissProgress(dismissProgressState) }
    val scrimAlphaAnim = remember { Animatable(0f) }
    MorphScrimAlphaEffect(isExpanded = isExpanded, scrimAlphaAnim = scrimAlphaAnim, dismissProgress = dismissProgress)
    val scrimAcceptsInput = rememberMorphScrimInputState(isExpanded = isExpanded)
    return MorphScrimState(
        scrimAlphaAnim = scrimAlphaAnim,
        dismissProgress = dismissProgress,
        scrimAcceptsInput = scrimAcceptsInput,
        onDismissProgressProviderChanged = { dismissProgress.update(it) },
    )
}

/**
 * Current alpha of the scrim.
 */
private fun morphScrimAlpha(scrimState: MorphScrimState): Float =
    (scrimState.scrimAlphaAnim.value * (1f - scrimState.dismissProgress())).coerceIn(0f, 1f)

/**
 * State of the scrim box behind the morphed pill stack.
 */
internal data class MorphScrimBoxState(
    val scrimState: MorphScrimState,
    val isExpanded: Boolean,
    val currentTop: MorphSheet?,
)

/**
 * Actions of the scrim box behind the morphed pill stack.
 */
internal data class MorphScrimBoxActions(
    val onCollapseAll: () -> Unit = {},
    val onPopMorph: () -> Unit = {},
)

/**
 * Clickable modifier of the scrim: collapse the menu sheet, pop any other sheet.
 */
@Composable
private fun Modifier.morphScrimClickable(state: MorphScrimBoxState, actions: MorphScrimBoxActions): Modifier =
    clickable(
        enabled = state.scrimState.scrimAcceptsInput.value,
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {
            if (state.currentTop == MorphSheet.Menu) {
                actions.onCollapseAll()
            } else {
                actions.onPopMorph()
            }
        },
    )

/**
 * Scrim behind the morphed pill stack.
 */
@Composable
internal fun MorphScrimBox(state: MorphScrimBoxState, actions: MorphScrimBoxActions) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = morphScrimAlpha(state.scrimState) }
                .background(Color.Black)
                .then(
                    if (state.isExpanded) {
                        Modifier.morphScrimClickable(state, actions)
                    } else {
                        Modifier
                    },
                ),
    )
}
