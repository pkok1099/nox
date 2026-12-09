@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Panel widths of an expanded pill sheet in px.
 */
internal data class PillPanelWidths(
    val panelWidthPx: Int,
    val collapsedWidthPx: Int,
    val fullScreenWidthPx: Int,
)

/**
 * Panel widths of an expanded pill sheet from their Dp sizes.
 */
@Composable
internal fun pillPanelWidths(
    panelWidth: Dp,
    collapsedWidth: Dp,
    fullScreenWidth: Dp,
): PillPanelWidths {
    val density = LocalDensity.current
    return PillPanelWidths(
        panelWidthPx = with(density) { panelWidth.toPx().roundToInt() },
        collapsedWidthPx = with(density) { collapsedWidth.toPx().roundToInt() },
        fullScreenWidthPx = with(density) { fullScreenWidth.toPx().roundToInt() },
    )
}

/**
 * Animated size of the morphing pill sheet, driven by sheetProgress.
 *
 * The open height still animates with animateIntAsState so switching sheets
 * (different target heights) glides instead of snapping; the pill-to-sheet
 * morph itself is the sheetProgress lerp between the pill height and that
 * open height, not a second size animation. The width has no animateIntAsState
 * anymore: it is the sheetProgress lerp between collapsed and panel width.
 */
internal data class PillAnimatedSize(
    val widths: PillPanelWidths,
    val openHeightPxState: State<Int>,
    val targetHeightPx: Int,
    val pillHeightPx: Int,
    val sheetProgress: Animatable<Float, AnimationVector1D>,
    val isCollapsing: Boolean,
)

/**
 * Animated height of the open sheet in px: glides when the target height
 * changes (sheet switch), so the container does not snap between sheets.
 */
@Composable
private fun rememberPillAnimatedHeightPx(targetHeightPx: Int): State<Int> {
    val motionScheme = MaterialTheme.motionScheme
    return animateIntAsState(
        targetValue = targetHeightPx,
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_height",
    )
}

/**
 * Animated size of the morphing pill sheet from its widths, target height,
 * and sheetProgress.
 */
@Composable
internal fun rememberPillAnimatedSize(
    widths: PillPanelWidths,
    targetHeight: Dp,
    sheetProgress: Animatable<Float, AnimationVector1D>,
): PillAnimatedSize {
    val density = LocalDensity.current
    val targetHeightPx = with(density) { targetHeight.toPx().roundToInt() }
    val pillHeightPx = with(density) { MORPH_PILL_HEIGHT_DP.dp.toPx().roundToInt() }
    val openHeightPxState = rememberPillAnimatedHeightPx(targetHeightPx)
    return PillAnimatedSize(
        widths = widths,
        openHeightPxState = openHeightPxState,
        targetHeightPx = targetHeightPx,
        pillHeightPx = pillHeightPx,
        sheetProgress = sheetProgress,
        isCollapsing = sheetProgress.value < 1f,
    )
}

/**
 * Dismiss progress of an expanded pill sheet, reported to the parent for the scrim.
 */
@Composable
internal fun PillDismissProviderEffect(
    dragState: MenuSheetDragState,
    onDismissProgressProviderChanged: (() -> Float) -> Unit,
) {
    // K-07: expose the dismiss fraction as a lambda provider. The parent scrim reads
    // it inside graphicsLayer (Draw phase). The provider instance only changes when
    // its keys change (sheet/anchors), so handing it over in SideEffect writes the
    // parent exactly once per sheet — zero coroutines and zero parent writes per
    // drag pixel. (The old LaunchedEffect(dismissFraction) restarted per pixel.)
    val dismissProgressProvider: () -> Float =
        remember(dragState.topOffsetAnim, dragState.isMenuSheet, dragState.availHeightPx, dragState.halfTopOffsetPx) {
            {
                if (dragState.isMenuSheet) {
                    dragDismissFraction(dragState)
                } else {
                    0f
                }
            }
        }
    SideEffect {
        onDismissProgressProviderChanged(dismissProgressProvider)
    }
}
