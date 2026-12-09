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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp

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
 * Corner radius of the morphing container in dp: the pill capsule radius when
 * collapsed, the sheet radius when open, interpolated by sheetProgress.
 */
@Composable
private fun rememberPillPanelCornerRadius(sheetProgress: Animatable<Float, AnimationVector1D>): State<Dp> =
    remember(sheetProgress) {
        derivedStateOf { morphProgressCornerRadius(sheetProgress.value.coerceIn(0f, 1f)) }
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
            targetHeightPx = animatedSize.targetHeightPx,
            animatedHeightPx = animatedSize.openHeightPxState,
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
        widths = animatedSize.widths,
        openHeightPxState = animatedSize.openHeightPxState,
        pillHeightPx = animatedSize.pillHeightPx,
        sheetProgress = animatedSize.sheetProgress,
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
    val panelCornerRadius = rememberPillPanelCornerRadius(animatedSize.sheetProgress)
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
