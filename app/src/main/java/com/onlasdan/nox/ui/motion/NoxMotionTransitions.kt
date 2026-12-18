package com.onlasdan.nox.ui.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

/**
 * Content transform of a step inside the pill, resolved from its [NoxMotionPattern].
 *
 * The two layers never overlap in time: the leaving layer fades out completely before the
 * arriving layer starts, because a crossfade of two sheets is exactly what reads as "doubled"
 * rows in the pill. A container transform is driven by the sheet progress animatable and the
 * panel geometry, so it only borrows the hierarchy shape as a fallback.
 *
 * @param push true when the step goes one level deeper, false when it goes back.
 */
internal fun NoxMotion.contentTransform(pattern: NoxMotionPattern, push: Boolean): ContentTransform =
    when (pattern) {
        NoxMotionPattern.FADE_THROUGH -> {
            fadeThroughTransform()
        }

        NoxMotionPattern.FORWARD_BACKWARD -> {
            if (push) {
                risingStepTransform()
            } else {
                fallingStepTransform()
            }
        }

        NoxMotionPattern.CONTAINER_TRANSFORM -> {
            risingStepTransform()
        }
    }

/**
 * Fade of the layer that leaves: short, and on the exit duration.
 */
private fun NoxMotion.leaveFade(): ExitTransition = fadeOut(animationSpec = tween(durationMillis = NOX_STEP_EXIT_MS))

/**
 * Fade of the layer that arrives: it starts only once [leaveFade] has emptied the layer below.
 */
private fun NoxMotion.arriveFade(): EnterTransition =
    fadeIn(animationSpec = tween(durationMillis = NOX_STEP_ENTER_MS, delayMillis = NOX_STEP_EXIT_MS))

/**
 * A hierarchy push: the arriving sheet travels up from the bottom edge of the panel and covers
 * the sheet it was opened from, which is already gone before the arriving sheet is readable.
 *
 * This is the modal-sheet model the reporter asked for (the reference stack for this pattern
 * moves the new sheet in with a translation, not with a scale), so the step reads as "a sheet
 * came up over the old one" rather than "the content grew in place".
 */
private fun NoxMotion.risingStepTransform(): ContentTransform {
    val arrive =
        arriveFade() +
            slideInVertically(animationSpec = spatialDefault()) { height -> height }
    return arrive togetherWith leaveFade()
}

/**
 * A hierarchy pop: the exact reverse of [risingStepTransform] - the closing sheet falls away
 * from under the panel edge while the sheet below fades back in.
 */
private fun NoxMotion.fallingStepTransform(): ContentTransform {
    val leave =
        leaveFade() +
            slideOutVertically(animationSpec = spatialFast()) { height -> height }
    return arriveFade() togetherWith leave
}

/**
 * A top-level step (the root tabs, Menu <-> Settings). The destinations are peers and are not
 * related spatially, so the leaving one is simply gone before the arriving one scales up.
 */
private fun NoxMotion.fadeThroughTransform(): ContentTransform {
    val arrive = arriveFade() + scaleIn(initialScale = NOX_FADE_THROUGH_SCALE, animationSpec = spatialDefault())
    return arrive togetherWith leaveFade()
}
