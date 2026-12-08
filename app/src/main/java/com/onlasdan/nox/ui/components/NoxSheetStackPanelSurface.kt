package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Surface and content of the displayed sheet.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AnimatedVisibilityScope.SheetStackPanel(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val panelColors = rememberSheetStackPanelColors()
    SheetStackPanelSurface(SheetStackPanelSurfaceArgs(state, callbacks, initialClearSelection, panelColors))
}

/** Colors of the displayed sheet panel. */
private data class SheetStackPanelColors(
    val colors: NoxColors,
    val sheetBaseColor: Color,
)

/** Remembers the colors of the displayed sheet panel. */
@Composable
private fun rememberSheetStackPanelColors(): SheetStackPanelColors {
    val colors = LocalNoxColors.current
    val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
    return SheetStackPanelColors(colors, sheetBaseColor(colors = colors, isTransparan = isTransparan))
}

/** Enter transition of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun sheetStackEnterTransition(): EnterTransition =
    slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 2 }

/** Exit transition of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun sheetStackExitTransition(): ExitTransition =
    slideOutVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) { it / 2 }

/** Border of the displayed sheet panel. */
private fun sheetStackPanelBorder(colors: NoxColors): BorderStroke? =
    if (colors.isNight) {
        BorderStroke(1.dp, NoxPalette.GlassBorder)
    } else {
        null
    }

/** Arguments of [SheetStackPanelSurface]. */
private data class SheetStackPanelSurfaceArgs(
    val state: SheetStackSheetState,
    val callbacks: SheetContentCallbacks,
    val initialClearSelection: ClearDataSelection,
    val panelColors: SheetStackPanelColors,
)

/** Surface of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanelSurface(args: SheetStackPanelSurfaceArgs) {
    val (state, callbacks, initialClearSelection, panelColors) = args
    Surface(
        modifier =
            Modifier
                .animateEnterExit(enter = sheetStackEnterTransition(), exit = sheetStackExitTransition())
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    translationY = state.dragOffsetY.floatValue.coerceAtLeast(0f)
                    clip = true
                }.widthIn(max = 600.dp)
                .fillMaxWidth()
                .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume click inside sheet */ },
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        color = panelColors.sheetBaseColor,
        contentColor = panelColors.colors.ink,
        border = sheetStackPanelBorder(panelColors.colors),
    ) { SheetStackPanelTheme(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection) }
}

/** The expressive theme wrapper of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanelTheme(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MaterialTheme.motionScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        SheetStackSheetBox(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}
