@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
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
 * Resizing state of the pill surface: true while the open height is still
 * animating toward its target (sheet switch). The width needs no such check:
 * it is the sheetProgress lerp, and the morph itself is covered by
 * morphSettled.
 */
@Composable
internal fun rememberPillIsResizing(
    targetHeightPx: Int,
    animatedHeightPx: State<Int>,
): State<Boolean> =
    remember(targetHeightPx) {
        derivedStateOf { animatedHeightPx.value != targetHeightPx }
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
 * Everything the pill surface layout phase needs. The size is driven by
 * sheetProgress (read inside the layout lambda, Layout phase): width lerps
 * collapsed to panel, height lerps pill to the open height.
 */
internal data class PillSurfaceLayoutInputs(
    val dragState: MenuSheetDragState,
    val pads: PillSheetPads,
    val widths: PillPanelWidths,
    val openHeightPxState: State<Int>,
    val pillHeightPx: Int,
    val sheetProgress: Animatable<Float, AnimationVector1D>,
    val isCollapsing: Boolean,
)

/**
 * Layout modifier of the pill surface: exact panel size enforced in the Layout
 * phase, interpolated by sheetProgress.
 */
internal fun Modifier.pillSurfaceLayoutModifier(inputs: PillSurfaceLayoutInputs): Modifier =
    layout { measurable, constraints ->
        val progress = inputs.sheetProgress.value.coerceIn(0f, 1f)
        val expandFraction = dragExpandFraction(inputs.dragState)
        val widthPx = pillSurfaceWidthPx(inputs = inputs, expandFraction = expandFraction, progress = progress)
        val bottomPadPx = (inputs.pads.defaultBottomPadPx * (1f - expandFraction)).roundToInt()
        val heightPx = pillSurfaceHeightPx(inputs = inputs, bottomPadPx = bottomPadPx, progress = progress)
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = widthPx, maxWidth = widthPx, minHeight = heightPx, maxHeight = heightPx),
            )
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }
