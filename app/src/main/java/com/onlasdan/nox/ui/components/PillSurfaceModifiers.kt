@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlin.math.roundToInt

/**
 * Background color of the pill surface.
 */
@Composable
internal fun pillSurfaceColor(): Color =
    if (LocalFrostedBackdropState.current?.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.Glass
    }

/**
 * Shadow elevation of the pill surface.
 */
internal fun pillSurfaceShadowElevation(showShadow: Boolean): Dp =
    if (showShadow) {
        16.dp
    } else {
        0.dp
    }

/**
 * Offset modifier of the pill surface: bottom padding shrinks to zero on expand.
 */
internal fun Modifier.pillSurfaceOffsetModifier(dragState: MenuSheetDragState, pads: PillSheetPads): Modifier =
    offset {
        val bottomPadPx = (pads.defaultBottomPadPx * (1f - dragExpandFraction(dragState))).roundToInt()
        IntOffset(0, -bottomPadPx)
    }

/**
 * Target alpha of the pill surface while dragging or collapsing.
 */
private fun pillSurfaceTargetAlpha(dragState: MenuSheetDragState, isCollapsing: Boolean): Float =
    when {
        isCollapsing -> {
            1f
        }

        dragState.isMenuSheet -> {
            (1f - dragDismissFraction(dragState) * MENU_DISMISS_SCALE_FACTOR).coerceIn(MENU_MIN_SCALE, 1f)
        }

        else -> {
            1f
        }
    }

/**
 * Base vertical translation of the pill surface.
 */
private fun pillSurfaceBaseTransY(
    dragState: MenuSheetDragState,
    isImeOpen: Boolean,
    backState: PillBackState,
): Float =
    when {
        isImeOpen -> 0f
        dragState.isMenuSheet -> (dragTopOffsetPx(dragState) - dragState.halfTopOffsetPx).coerceAtLeast(0f)
        else -> backState.nonMenuDragAnim.value.coerceAtLeast(0f)
    }

/**
 * Compositing strategy of the pill surface.
 */
private fun pillSurfaceCompositingStrategy(targetAlpha: Float): CompositingStrategy =
    if (targetAlpha < OPAQUE_ALPHA_THRESHOLD) {
        CompositingStrategy.Offscreen
    } else {
        CompositingStrategy.Auto
    }

/**
 * Graphics-layer modifier of the pill surface: drag alpha, scale and translation.
 */
internal fun Modifier.pillSurfaceGraphicsLayerModifier(
    dragState: MenuSheetDragState,
    flags: PillSurfaceFlags,
    backState: PillBackState,
): Modifier =
    graphicsLayer {
        val targetAlpha = pillSurfaceTargetAlpha(dragState, flags.isCollapsing)
        compositingStrategy = pillSurfaceCompositingStrategy(targetAlpha)
        val backProgress = backState.predictiveBackProgressProvider().coerceIn(0f, 1f)
        val backScale = 1f - (backProgress * BACK_SCALE_FACTOR)
        scaleX = backScale
        scaleY = backScale
        transformOrigin = TransformOrigin(HALF, 1f)
        val baseTransY = pillSurfaceBaseTransY(dragState, flags.isImeOpen, backState)
        translationY = baseTransY + (backProgress * BACK_TRANSLATION_FACTOR)
        alpha = targetAlpha
    }

/**
 * Width of the pill surface in px: the sheetProgress lerp from the collapsed
 * pill width to the panel width (menu sheets widen further toward full
 * screen as they are dragged from half to full).
 */
internal fun pillSurfaceWidthPx(
    inputs: PillSurfaceLayoutInputs,
    expandFraction: Float,
    progress: Float,
): Int =
    morphProgressWidthPx(
        widths = inputs.widths,
        isMenuSheet = inputs.dragState.isMenuSheet,
        expandFraction = expandFraction,
        progress = progress,
    )

/**
 * Open height of the pill surface in px: the drag-derived height for menu
 * sheets, the animated target height otherwise.
 */
private fun pillSurfaceOpenHeightPx(inputs: PillSurfaceLayoutInputs, bottomPadPx: Int): Int =
    if (inputs.dragState.isMenuSheet) {
        (inputs.dragState.availHeightPx - bottomPadPx - dragTopOffsetPx(inputs.dragState))
            .coerceAtLeast(inputs.pads.halfHeightPx)
            .roundToInt()
    } else {
        inputs.openHeightPxState.value
    }

/**
 * Height of the pill surface in px: the sheetProgress lerp from the pill
 * height to the open height.
 */
internal fun pillSurfaceHeightPx(
    inputs: PillSurfaceLayoutInputs,
    bottomPadPx: Int,
    progress: Float,
): Int =
    morphProgressHeightPx(
        pillHeightPx = inputs.pillHeightPx,
        openHeightPx = pillSurfaceOpenHeightPx(inputs, bottomPadPx),
        progress = progress,
    )
