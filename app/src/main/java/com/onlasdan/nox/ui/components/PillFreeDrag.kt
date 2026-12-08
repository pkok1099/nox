@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Drag geometry of an expanded pill sheet in px.
 */
internal data class PillDragGeometry(
    val availHeightPx: Float,
    val defaultBottomPadPx: Float,
    val halfHeightPx: Float,
    val halfTopOffsetPx: Float,
)

/**
 * Drag geometry of an expanded pill sheet from its Dp sizes.
 */
@Composable
internal fun pillDragGeometry(availHeight: Dp, targetHeight: Dp): PillDragGeometry {
    val density = LocalDensity.current
    val defaultBottomPad = 16.dp
    val availHeightPx = with(density) { availHeight.toPx() }.coerceAtLeast(MIN_AVAIL_HEIGHT_PX)
    val defaultBottomPadPx = with(density) { defaultBottomPad.toPx() }
    val halfHeightPx =
        with(density) { targetHeight.toPx() }
            .coerceIn(MIN_HALF_HEIGHT_PX, (availHeightPx - defaultBottomPadPx).coerceAtLeast(MIN_HALF_HEIGHT_PX))
    val halfTopOffsetPx = (availHeightPx - defaultBottomPadPx - halfHeightPx).coerceAtLeast(1f)
    return PillDragGeometry(
        availHeightPx = availHeightPx,
        defaultBottomPadPx = defaultBottomPadPx,
        halfHeightPx = halfHeightPx,
        halfTopOffsetPx = halfTopOffsetPx,
    )
}

/**
 * Mutable drag state of an expanded pill sheet: animations, sheet identity, and drag flags.
 */
internal data class PillFreeDragController(
    val dragState: MenuSheetDragState,
    val pads: PillSheetPads,
    val dragScope: CoroutineScope,
    val expandSpring: AnimationSpec<Float>,
    val isMenuSheet: Boolean,
    val sheetKey: String,
    val slideDismissedFiredState: MutableState<Boolean>,
    val isActivelyDraggingState: MutableState<Boolean>,
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
)

/**
 * Drag state of a menu sheet from its animation and geometry.
 */
private fun pillMenuDragState(
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    isMenuSheet: Boolean,
    geometry: PillDragGeometry,
): MenuSheetDragState =
    MenuSheetDragState(
        topOffsetAnim = topOffsetAnim,
        isMenuSheet = isMenuSheet,
        halfTopOffsetPx = geometry.halfTopOffsetPx,
        availHeightPx = geometry.availHeightPx,
    )

/**
 * Mutable drag state of an expanded pill sheet.
 */
@Composable
internal fun rememberPillFreeDragController(
    geometry: PillDragGeometry,
    isMenuSheet: Boolean,
    sheetKey: String,
): PillFreeDragController {
    val motionScheme = MaterialTheme.motionScheme
    val dragScope = rememberCoroutineScope()
    val topOffsetAnim = remember { Animatable(geometry.halfTopOffsetPx) }
    val slideDismissedFiredState = remember(isMenuSheet, sheetKey) { mutableStateOf(false) }
    val isActivelyDraggingState = remember(sheetKey) { mutableStateOf(false) }
    val nonMenuDragAnim = remember(sheetKey) { Animatable(0f) }
    val expandSpring = remember(motionScheme) { motionScheme.fastSpatialSpec<Float>() }
    val dragState = pillMenuDragState(topOffsetAnim, isMenuSheet, geometry)
    val pads = PillSheetPads(geometry.defaultBottomPadPx, geometry.halfHeightPx)
    return PillFreeDragController(
        dragState = dragState,
        pads = pads,
        dragScope = dragScope,
        expandSpring = expandSpring,
        isMenuSheet = isMenuSheet,
        sheetKey = sheetKey,
        slideDismissedFiredState = slideDismissedFiredState,
        isActivelyDraggingState = isActivelyDraggingState,
        nonMenuDragAnim = nonMenuDragAnim,
    )
}

/**
 * Dismiss distance of a free-dragged menu sheet in px.
 */
private fun pillDismissThresholdPx(dragState: MenuSheetDragState): Float =
    ((dragState.availHeightPx - dragState.halfTopOffsetPx) * DISMISS_FRACTION).coerceAtLeast(
        MIN_DISMISS_THRESHOLD_PX,
    )

/**
 * Applies a free-drag delta to a menu sheet and returns the consumed distance in px.
 */
internal fun applyFreeDragDelta(controller: PillFreeDragController, deltaY: Float): Float {
    controller.isActivelyDraggingState.value = true
    val current = controller.dragState.topOffsetAnim.value
    val next = (current + deltaY).coerceIn(0f, controller.dragState.availHeightPx)
    val consumed = next - current
    if (consumed != 0f) {
        controller.dragScope.launch { controller.dragState.topOffsetAnim.snapTo(next) }
    }
    return consumed
}

/**
 * Whether a free-drag release should dismiss the menu sheet.
 */
internal fun shouldDismissFreeDrag(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean =
    current > controller.dragState.halfTopOffsetPx + pillDismissThresholdPx(controller.dragState) ||
        (current > controller.dragState.halfTopOffsetPx + DRAG_NUDGE_PX && velocityY > FLING_DISMISS_VELOCITY)

/**
 * Whether a free-drag release should snap the menu sheet back to half height.
 */
internal fun shouldSnapFreeDragToHalf(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean = velocityY > FLING_COLLAPSE_VELOCITY && current < controller.dragState.halfTopOffsetPx
