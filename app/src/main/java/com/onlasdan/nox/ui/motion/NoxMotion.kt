@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember

/**
 * Duration of the layer that leaves when the pill steps from one sheet to another.
 *
 * The exit is always shorter than the enter (Material motion guidance: leaving content must
 * not be readable while the arriving content is), and it is short enough to stay out of the
 * way of a spring that runs on the spatial tokens.
 */
internal const val NOX_STEP_EXIT_MS: Int = 80

/**
 * Duration of the layer that arrives when the pill steps from one sheet to another.
 *
 * The fade starts only once [NOX_STEP_EXIT_MS] has fully emptied the leaving layer, so the two
 * sheets are never readable at the same time; overlapping crossfades are what made the pill
 * step look doubled.
 */
internal const val NOX_STEP_ENTER_MS: Int = 140

/**
 * Duration of a colour or opacity change of a small control (switch, icon tint, hint).
 */
internal const val NOX_EFFECTS_FAST_MS: Int = 100

/**
 * Duration of a colour or opacity change of a partial-surface element (row, card).
 */
internal const val NOX_EFFECTS_DEFAULT_MS: Int = 160

/**
 * Duration of a colour or opacity change of a full-surface element (pill surface, scrim).
 */
internal const val NOX_EFFECTS_SLOW_MS: Int = 240

/**
 * Scale of the layer that arrives in a top-level (fade through) step.
 */
internal const val NOX_FADE_THROUGH_SCALE: Float = 0.92f

/**
 * Motion source of the navbar: the only place that knows about animation specs.
 *
 * Spatial motion (position, size, scale, corner radius) comes from the theme's [MotionScheme],
 * so a spring may overshoot. Effects motion (colour, opacity) never comes from a spring and
 * never overshoots, and it is short: a long fade on a large surface is one of the things that
 * makes a transition feel slow.
 */
@Immutable
internal class NoxMotion(
    private val scheme: MotionScheme,
) {
    /** Spatial spec of a small control (switch knob, press feedback). */
    fun <T> spatialFast(): FiniteAnimationSpec<T> = scheme.fastSpatialSpec()

    /** Spatial spec of a partial-surface element (pill panel, stacked sheet card). */
    fun <T> spatialDefault(): FiniteAnimationSpec<T> = scheme.defaultSpatialSpec()

    /** Effects spec of a small control. */
    fun <T> effectsFast(): FiniteAnimationSpec<T> = tween(durationMillis = NOX_EFFECTS_FAST_MS)

    /** Effects spec of a partial-surface element. */
    fun <T> effectsDefault(): FiniteAnimationSpec<T> = tween(durationMillis = NOX_EFFECTS_DEFAULT_MS)

    /** Effects spec of a full-surface element. */
    fun <T> effectsSlow(): FiniteAnimationSpec<T> = tween(durationMillis = NOX_EFFECTS_SLOW_MS)

    /**
     * Spec of the stacked sheet fraction. It is the spatial token of the pill panel height, so the
     * sheet below, the card and the panel edge move on one clock.
     */
    fun <T> stackFraction(): FiniteAnimationSpec<T> = spatialFast()
}

/**
 * Motion source of the navbar overlay. Provided once by the pill overlay so the whole navbar
 * shares one instance; a null value means the caller is outside it and has to remember its own.
 */
internal val LocalNoxMotion = compositionLocalOf<NoxMotion?> { null }

/**
 * Remembers the motion source of the current composition.
 */
@Composable
internal fun rememberNoxMotion(): NoxMotion {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme) { NoxMotion(scheme = scheme) }
}

/**
 * Motion source of the navbar: the one provided by the pill overlay, or a locally remembered one
 * when this composable runs outside that overlay (previews, tests).
 */
@Composable
internal fun noxMotion(): NoxMotion = LocalNoxMotion.current ?: rememberNoxMotion()
