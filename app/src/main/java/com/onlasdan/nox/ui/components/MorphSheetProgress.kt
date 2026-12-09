@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlin.math.roundToInt

/**
 * Height of the collapsed pill and of the dock row pinned at the bottom of an
 * expanded sheet, in dp. Both rows are 64dp, so the container grows from this
 * height to the sheet height as [sheetProgress] goes 0 to 1.
 */
internal const val MORPH_PILL_HEIGHT_DP = 64

/**
 * Gain applied to the sheet content alpha: the content is fully opaque once
 * the container is 80% open, instead of waiting for the morph to finish.
 */
internal const val SHEET_CONTENT_ALPHA_GAIN = 1.25f

/**
 * Single source of truth of the pill-to-sheet morph: 0 is the collapsed pill,
 * 1 is the fully open sheet. Mirrors the reference UnifiedMorphingDock: one
 * container grows, driven by this Animatable, instead of two branches
 * crossfading through a shared element.
 */
@Composable
internal fun rememberMorphSheetProgress(
    isExpanded: Boolean,
    motionScheme: MotionScheme,
): Animatable<Float, AnimationVector1D> {
    val sheetProgress = remember { Animatable(0f) }
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            sheetProgress.animateTo(1f, motionScheme.fastSpatialSpec())
        } else {
            sheetProgress.animateTo(0f, motionScheme.fastSpatialSpec())
        }
    }
    return sheetProgress
}

/**
 * Width of the morphing container in px: the collapsed pill width at progress
 * 0, the sheet panel width at progress 1. Menu sheets widen further toward
 * full screen as they are dragged from half to full.
 */
internal fun morphProgressWidthPx(
    widths: PillPanelWidths,
    isMenuSheet: Boolean,
    expandFraction: Float,
    progress: Float,
): Int {
    val baseWidthPx =
        widths.collapsedWidthPx + ((widths.panelWidthPx - widths.collapsedWidthPx) * progress).roundToInt()
    return if (isMenuSheet) {
        (baseWidthPx + (widths.fullScreenWidthPx - baseWidthPx) * expandFraction).roundToInt()
    } else {
        baseWidthPx
    }
}

/**
 * Height of the morphing container in px: the pill height at progress 0, the
 * open sheet height at progress 1.
 */
internal fun morphProgressHeightPx(pillHeightPx: Int, openHeightPx: Int, progress: Float): Int =
    pillHeightPx + ((openHeightPx - pillHeightPx) * progress).roundToInt()

/**
 * Corner radius of the morphing container: the pill capsule radius when
 * collapsed, the sheet radius when open.
 */
internal fun morphProgressCornerRadius(progress: Float): Dp =
    lerp(MAX_PANEL_CORNER_RADIUS_DP.dp, MIN_PANEL_CORNER_RADIUS_DP.dp, progress)

/**
 * Reveal modifier of the sheet content area: the content is measured at full
 * height, then only the top `sheetProgress` fraction is laid out and shown,
 * with its alpha following the same progress. Mirrors the reference layout
 * modifier: the container grows and the content is revealed from the top
 * while the dock row stays pinned at the bottom. Reads sheetProgress in the
 * Layout/Draw phase, never in composition.
 */
internal fun Modifier.morphSheetContentReveal(sheetProgress: Animatable<Float, AnimationVector1D>): Modifier =
    layout { measurable, constraints ->
        val progress = sheetProgress.value.coerceIn(0f, 1f)
        val placeable = measurable.measure(constraints)
        val revealedHeight = (placeable.height * progress).roundToInt().coerceAtLeast(0)
        layout(placeable.width, revealedHeight) {
            placeable.placeRelative(0, 0)
        }
    }.graphicsLayer {
        alpha = (sheetProgress.value * SHEET_CONTENT_ALPHA_GAIN).coerceIn(0f, 1f)
    }.clipToBounds()

/**
 * Height modifier of the bottom row: 64dp while the sheet shows a dock bar,
 * shrinking to zero as a sub-sheet (no dock bar) morphs open, so the sheet
 * content takes the freed space instead of leaving a gap.
 */
internal fun Modifier.morphBottomRowHeight(
    sheetProgress: Animatable<Float, AnimationVector1D>,
    showDockBar: Boolean,
    rowHeightPx: Int,
): Modifier =
    layout { measurable, constraints ->
        val progress = sheetProgress.value.coerceIn(0f, 1f)
        val fraction = if (showDockBar) 1f else 1f - progress
        val heightPx = (rowHeightPx * fraction).roundToInt().coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minHeight = heightPx, maxHeight = heightPx))
        layout(placeable.width, heightPx) {
            placeable.placeRelative(0, 0)
        }
    }
