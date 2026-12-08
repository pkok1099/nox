package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxColors
import kotlin.math.abs

private const val DRAWER_SHADOW_ELEVATION_DP = 12f

private const val DRAG_SCALE = 1.03f

/** Arguments for resolving a slim tab row border color. */
internal data class SlimTabBorderArgs(
    val isDragging: Boolean,
    val isDropTargetForGroup: Boolean,
    val isDropTargetForReorder: Boolean,
    val isActive: Boolean,
    val groupColorHex: Long?,
    val colors: NoxColors,
)

/** Arguments for the drag scale and reorder-shift animation of a tab row. */
internal data class SlimTabAnimatedArgs(
    val base: Modifier,
    val isDragging: Boolean,
    val dragOffsetYProvider: () -> Float,
    val reorderShiftY: Float,
    val isDropTargetForGroup: Boolean,
)

/** Arguments for the long-press drag gesture handling of a tab row. */
internal data class SlimTabDragPointerArgs(
    val tabId: Long,
    val onDragStart: () -> Unit,
    val onDragDelta: (Float) -> Unit,
    val onDragEnd: (Boolean) -> Unit,
)

/** Border color for a slim tab row. */
internal fun slimTabBorderColor(args: SlimTabBorderArgs): Color =
    when {
        args.isDragging -> args.colors.accent
        args.isDropTargetForGroup -> args.colors.accent
        args.isDropTargetForReorder -> args.colors.accentLabel
        args.isActive -> args.colors.accent
        args.groupColorHex != null -> Color(args.groupColorHex).copy(alpha = 0.5f)
        else -> args.colors.divider
    }

/** Background color for a slim tab row. */
internal fun slimTabBackgroundColor(
    isDropTargetForGroup: Boolean,
    isActive: Boolean,
    colors: NoxColors,
): Color =
    when {
        isDropTargetForGroup -> colors.accentSoft
        isActive -> colors.accentSoft
        else -> colors.surface
    }

/** Border width for a slim tab row. */
internal fun slimTabBorderWidth(
    isDropTargetForGroup: Boolean,
    isActive: Boolean,
    isDragging: Boolean,
): Dp =
    when {
        isDropTargetForGroup -> 2.dp
        isActive || isDragging -> 1.5.dp
        else -> 1.dp
    }

/** Reports row bounds on placement. */
internal fun Modifier.slimTabBoundsReporter(onBoundsChanged: (Float, Float) -> Unit): Modifier =
    onPlaced { coords ->
        val top = coords.positionInParent().y
        onBoundsChanged(top, top + coords.size.height.toFloat())
    }

/** Shift and scale targets for a tab row animation. */
private fun slimTabAnimatedTargets(
    isDragging: Boolean,
    reorderShiftY: Float,
    isDropTargetForGroup: Boolean,
): Pair<Float, Float> {
    val shift =
        if (isDragging) {
            0f
        } else {
            reorderShiftY
        }
    val scale =
        when {
            isDragging -> DRAG_SCALE
            isDropTargetForGroup -> DRAG_SCALE
            else -> 1f
        }
    return shift to scale
}

/** Animated transform applied to a dragging or shifting tab row. */
private fun GraphicsLayerScope.slimTabDragTransform(
    isDragging: Boolean,
    offsetY: Float,
    scale: Float,
) {
    translationY = offsetY
    scaleX = scale
    scaleY = scale
    if (isDragging) {
        shadowElevation = DRAWER_SHADOW_ELEVATION_DP
    }
}

/** Applies drag scale and reorder-shift animation to a tab row. */
@Composable
internal fun Modifier.slimTabAnimatedModifier(args: SlimTabAnimatedArgs): Modifier {
    val (shiftTarget, scaleTarget) =
        slimTabAnimatedTargets(args.isDragging, args.reorderShiftY, args.isDropTargetForGroup)
    val shift = slimTabAnimatedFloat(targetValue = shiftTarget, label = "tab_reorder_shift")
    val scale = slimTabAnimatedFloat(targetValue = scaleTarget, label = "tab_drag_scale")
    return args.base.graphicsLayer {
        slimTabDragTransform(
            isDragging = args.isDragging,
            offsetY =
                if (args.isDragging) {
                    args.dragOffsetYProvider()
                } else {
                    shift.value
                },
            scale = scale.value,
        )
    }
}

/** Single animated float driven by the fast spatial spring. */
@Composable
private fun slimTabAnimatedFloat(targetValue: Float, label: String): State<Float> {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    return animateFloatAsState(
        targetValue = targetValue,
        animationSpec = fastSpatial,
        label = label,
    )
}

/** Long-press drag gesture handling for a tab row. */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.slimTabDragPointer(args: SlimTabDragPointerArgs): Modifier =
    pointerInput(args.tabId) {
        var totalMoved = 0f
        detectDragGesturesAfterLongPress(
            onDragStart = {
                totalMoved = 0f
                args.onDragStart()
            },
            onDrag = { change, dragAmount ->
                change.consume()
                totalMoved += abs(dragAmount.y)
                args.onDragDelta(dragAmount.y)
            },
            onDragEnd = { args.onDragEnd(totalMoved > DRAG_ACTIVATION_THRESHOLD_PX) },
            onDragCancel = { args.onDragEnd(false) },
        )
    }
