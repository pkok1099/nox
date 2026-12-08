@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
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
 * Animated size of an expanded pill sheet.
 */
internal data class PillAnimatedSize(
    val animatedWidthPxState: State<Int>,
    val animatedHeightPxState: State<Int>,
    val animatedWidthPx: Int,
    val animatedHeightPx: Int,
    val targetWidthPx: Int,
    val targetHeightPx: Int,
    val panelSize: PillPanelSize,
    val isCollapsing: Boolean,
)

/**
 * Animated width of an expanded pill sheet in px.
 */
@Composable
private fun rememberPillAnimatedWidthPx(widths: PillPanelWidths, isCollapsing: Boolean): State<Int> {
    val motionScheme = MaterialTheme.motionScheme
    return animateIntAsState(
        targetValue =
            if (isCollapsing) {
                widths.collapsedWidthPx
            } else {
                widths.panelWidthPx
            },
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_width",
    )
}

/**
 * Animated height of an expanded pill sheet in px.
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
 * Target width of an expanded pill sheet in px: collapsed width while collapsing.
 */
private fun pillTargetWidthPx(widths: PillPanelWidths, isCollapsing: Boolean): Int =
    if (isCollapsing) {
        widths.collapsedWidthPx
    } else {
        widths.panelWidthPx
    }

/**
 * Animated size of an expanded pill sheet.
 */
@Composable
internal fun rememberPillAnimatedSize(
    widths: PillPanelWidths,
    targetHeight: Dp,
    isCollapsing: Boolean,
): PillAnimatedSize {
    val widthState = rememberPillAnimatedWidthPx(widths, isCollapsing)
    val targetHeightPx = with(LocalDensity.current) { targetHeight.toPx().roundToInt() }
    val heightState = rememberPillAnimatedHeightPx(targetHeightPx)
    val panelSize =
        PillPanelSize(
            panelWidthPx = widths.panelWidthPx,
            collapsedWidthPx = widths.collapsedWidthPx,
            fullScreenWidthPx = widths.fullScreenWidthPx,
            animatedWidthPx = widthState.value,
            animatedHeightPx = heightState.value,
        )
    return PillAnimatedSize(
        animatedWidthPxState = widthState,
        animatedHeightPxState = heightState,
        animatedWidthPx = widthState.value,
        animatedHeightPx = heightState.value,
        targetWidthPx = pillTargetWidthPx(widths, isCollapsing),
        targetHeightPx = targetHeightPx,
        panelSize = panelSize,
        isCollapsing = isCollapsing,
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
