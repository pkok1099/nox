@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * Flags that decide whether the pill backdrop blur is enabled. Resizing and dragging
 * are State objects so the derived state below subscribes to them.
 */
internal data class PillBlurFlags(
    val morphSettled: Boolean,
    val isCollapsing: Boolean,
    val isResizing: State<Boolean>,
    val isActivelyDragging: State<Boolean>,
)

/**
 * Blur-enabled state of the pill surface.
 */
@Composable
internal fun rememberPillBlurEnabled(
    flags: PillBlurFlags,
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
): State<Boolean> =
    remember(flags.morphSettled, flags.isCollapsing) {
        derivedStateOf {
            flags.morphSettled &&
                !flags.isCollapsing &&
                !flags.isResizing.value &&
                !flags.isActivelyDragging.value &&
                !topOffsetAnim.isRunning &&
                !nonMenuDragAnim.isRunning
        }
    }

/**
 * Target size of the pill surface.
 */
internal data class PillResizeTargets(
    val targetWidthPx: Int,
    val targetHeightPx: Int,
)

/**
 * Resizing state of the pill surface. The animated sizes are State objects so the
 * derived state below subscribes to them.
 */
@Composable
internal fun rememberPillIsResizing(
    targets: PillResizeTargets,
    animatedWidthPx: State<Int>,
    animatedHeightPx: State<Int>,
): State<Boolean> =
    remember(targets.targetWidthPx, targets.targetHeightPx) {
        derivedStateOf {
            animatedWidthPx.value != targets.targetWidthPx || animatedHeightPx.value != targets.targetHeightPx
        }
    }

/**
 * Flags of the pill surface that affect its graphics layer.
 */
internal data class PillSurfaceFlags(
    val isCollapsing: Boolean,
    val isImeOpen: Boolean,
)

/**
 * Back-gesture state of the pill surface.
 */
internal data class PillBackState(
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
    val predictiveBackProgressProvider: () -> Float,
)

/**
 * Panel sizes of the pill surface in the Layout phase.
 */
internal data class PillPanelSize(
    val panelWidthPx: Int,
    val collapsedWidthPx: Int,
    val fullScreenWidthPx: Int,
    val animatedWidthPx: Int,
    val animatedHeightPx: Int,
)

/**
 * Everything the pill surface layout phase needs.
 */
internal data class PillSurfaceLayoutInputs(
    val dragState: MenuSheetDragState,
    val pads: PillSheetPads,
    val panelSize: PillPanelSize,
    val isCollapsing: Boolean,
)

/**
 * Layout modifier of the pill surface: exact panel size enforced in the Layout phase.
 */
internal fun pillSurfaceLayoutModifier(inputs: PillSurfaceLayoutInputs): Modifier =
    Modifier.layout { measurable, constraints ->
        val expandFraction = dragExpandFraction(inputs.dragState)
        val widthPx = pillSurfaceWidthPx(inputs = inputs, expandFraction = expandFraction)
        val bottomPadPx = (inputs.pads.defaultBottomPadPx * (1f - expandFraction)).roundToInt()
        val heightPx =
            pillSurfaceHeightPx(inputs = inputs, expandFraction = expandFraction, bottomPadPx = bottomPadPx)
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = widthPx, maxWidth = widthPx, minHeight = heightPx, maxHeight = heightPx),
            )
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }
