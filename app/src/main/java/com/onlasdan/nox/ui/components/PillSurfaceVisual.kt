@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Flags that decide the visual state of an expanded pill surface.
 */
internal data class PillSurfaceVisualFlags(
    val isCollapsing: Boolean,
    val morphSettled: Boolean,
    val isImeOpen: Boolean,
)

/**
 * Flags that decide the visual state of an expanded pill surface.
 */
internal fun pillSurfaceVisualFlags(
    isCollapsing: Boolean,
    morphSettled: Boolean,
    isImeOpen: Boolean,
): PillSurfaceVisualFlags =
    PillSurfaceVisualFlags(
        isCollapsing = isCollapsing,
        morphSettled = morphSettled,
        isImeOpen = isImeOpen,
    )

/**
 * Corner radius of an expanded pill sheet in dp, animated between collapsed and expanded.
 */
@Composable
private fun rememberPillPanelCornerRadius(isCollapsing: Boolean): State<Dp> {
    val motionScheme = MaterialTheme.motionScheme
    val panelCornerRadiusState =
        animateDpAsState(
            targetValue =
                if (isCollapsing) {
                    32.dp
                } else {
                    8.dp
                },
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "pill_sheet_corner_radius",
        )
    return remember {
        derivedStateOf {
            (
                ((panelCornerRadiusState.value.value / 2f).roundToInt() * 2).coerceIn(
                    MIN_PANEL_CORNER_RADIUS_DP,
                    MAX_PANEL_CORNER_RADIUS_DP,
                )
            ).dp
        }
    }
}

/**
 * Blur and resizing state of an expanded pill surface.
 */
private data class PillSurfaceBlurState(
    val isResizing: State<Boolean>,
    val blurEnabled: Boolean,
)

/**
 * Blur and resizing state of an expanded pill surface.
 */
@Composable
private fun rememberPillSurfaceBlurState(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
    flags: PillSurfaceVisualFlags,
): PillSurfaceBlurState {
    val isResizingState =
        rememberPillIsResizing(
            targets = PillResizeTargets(animatedSize.targetWidthPx, animatedSize.targetHeightPx),
            animatedWidthPx = animatedSize.animatedWidthPxState,
            animatedHeightPx = animatedSize.animatedHeightPxState,
        )
    val blurEnabled by rememberPillBlurEnabled(
        flags =
            PillBlurFlags(
                morphSettled = flags.morphSettled,
                isCollapsing = flags.isCollapsing,
                isResizing = isResizingState,
                isActivelyDragging = controller.isActivelyDraggingState,
            ),
        topOffsetAnim = controller.dragState.topOffsetAnim,
        nonMenuDragAnim = controller.nonMenuDragAnim,
    )
    return PillSurfaceBlurState(isResizing = isResizingState, blurEnabled = blurEnabled)
}

/**
 * Visual state of an expanded pill surface: corner radius, shadow, blur, and layout inputs.
 */
internal data class PillSurfaceVisualState(
    val panelCornerRadius: State<Dp>,
    val showShadow: Boolean,
    val blurEnabled: Boolean,
    val surfaceFlags: PillSurfaceFlags,
    val layoutInputs: PillSurfaceLayoutInputs,
)

/**
 * Layout inputs of an expanded pill surface.
 */
private fun pillSurfaceLayoutInputs(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
): PillSurfaceLayoutInputs =
    PillSurfaceLayoutInputs(
        dragState = controller.dragState,
        pads = controller.pads,
        panelSize = animatedSize.panelSize,
        isCollapsing = animatedSize.isCollapsing,
    )

/**
 * Visual state of an expanded pill surface.
 */
@Composable
internal fun rememberPillSurfaceVisualState(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
    flags: PillSurfaceVisualFlags,
): PillSurfaceVisualState {
    val panelCornerRadius = rememberPillPanelCornerRadius(flags.isCollapsing)
    val blurState = rememberPillSurfaceBlurState(controller, animatedSize, flags)
    val showShadow = flags.morphSettled && !flags.isCollapsing && !blurState.isResizing.value
    val surfaceFlags = PillSurfaceFlags(flags.isCollapsing, flags.isImeOpen)
    val layoutInputs = pillSurfaceLayoutInputs(controller, animatedSize)
    return PillSurfaceVisualState(
        panelCornerRadius = panelCornerRadius,
        showShadow = showShadow,
        blurEnabled = blurState.blurEnabled,
        surfaceFlags = surfaceFlags,
        layoutInputs = layoutInputs,
    )
}

/**
 * Back-gesture state of an expanded pill surface.
 */
internal fun pillBackState(
    controller: PillFreeDragController,
    predictiveBackProgressProvider: () -> Float,
): PillBackState =
    PillBackState(
        nonMenuDragAnim = controller.nonMenuDragAnim,
        predictiveBackProgressProvider = predictiveBackProgressProvider,
    )
