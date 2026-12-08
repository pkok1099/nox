package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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

/** Border color for a slim tab row. */
internal fun slimTabBorderColor(
    isDragging: Boolean,
    isDropTargetForGroup: Boolean,
    isDropTargetForReorder: Boolean,
    isActive: Boolean,
    groupColorHex: Long?,
    colors: NoxColors,
): Color =
    when {
        isDragging -> colors.accent
        isDropTargetForGroup -> colors.accent
        isDropTargetForReorder -> colors.accentLabel
        isActive -> colors.accent
        groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.5f)
        else -> colors.divider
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

/** Reorder-shift target for a tab row animation. */
private fun slimTabShiftTarget(isDragging: Boolean, reorderShiftY: Float): Float =
    if (isDragging) {
        0f
    } else {
        reorderShiftY
    }

/** Drag scale target for a tab row animation. */
private fun slimTabScaleTarget(isDragging: Boolean, isDropTargetForGroup: Boolean): Float =
    when {
        isDragging -> DRAG_SCALE
        isDropTargetForGroup -> DRAG_SCALE
        else -> 1f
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
internal fun slimTabAnimatedModifier(
    base: Modifier,
    isDragging: Boolean,
    dragOffsetYProvider: () -> Float,
    reorderShiftY: Float,
    isDropTargetForGroup: Boolean,
): Modifier {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val shift =
        animateFloatAsState(
            targetValue = slimTabShiftTarget(isDragging, reorderShiftY),
            animationSpec = fastSpatial,
            label = "tab_reorder_shift",
        )
    val scale =
        animateFloatAsState(
            targetValue = slimTabScaleTarget(isDragging, isDropTargetForGroup),
            animationSpec = fastSpatial,
            label = "tab_drag_scale",
        )
    return base.graphicsLayer {
        slimTabDragTransform(
            isDragging = isDragging,
            offsetY = if (isDragging) {
                dragOffsetYProvider()
            } else {
                shift.value
            },
            scale = scale.value,
        )
    }
}

/** Long-press drag gesture handling for a tab row. */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.slimTabDragPointer(
    tabId: Long,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Boolean) -> Unit,
): Modifier =
    pointerInput(tabId) {
        var totalMoved = 0f
        detectDragGesturesAfterLongPress(
            onDragStart = {
                totalMoved = 0f
                onDragStart()
            },
            onDrag = { change, dragAmount ->
                change.consume()
                totalMoved += abs(dragAmount.y)
                onDragDelta(dragAmount.y)
            },
            onDragEnd = { onDragEnd(totalMoved > DRAG_ACTIVATION_THRESHOLD_PX) },
            onDragCancel = { onDragEnd(false) },
        )
    }
