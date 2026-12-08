@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme

/** Renders the menu icon grid with its motion specs and status flags. */
@Composable
internal fun ColumnScope.MenuPanelGrid(state: MenuPanelState, status: MenuGridStatus) {
    NoxStandardMotionTheme {
        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

        @OptIn(ExperimentalMaterial3ExpressiveApi::class)
        val fastTileSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val hasMoreBelow by remember { derivedStateOf { state.dependencies.gridState.canScrollForward } }
        val bottomFadeAlphaState =
            animateFloatAsState(
                targetValue = 1f.takeIf { hasMoreBelow } ?: 0f,
                animationSpec = fastEffects,
                label = "menu_grid_bottom_fade",
            )
        MenuGridLazyGrid(state, status, MenuTileMotion(fastEffects, fastTileSpatial, bottomFadeAlphaState))
    }
}

/** Renders the menu icon grid and its drag tooltip. */
@Composable
private fun ColumnScope.MenuGridLazyGrid(
    state: MenuPanelState,
    status: MenuGridStatus,
    motion: MenuTileMotion,
) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyVerticalGrid(
            state = state.dependencies.gridState,
            columns = GridCells.Fixed(MENU_GRID_COLUMNS),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.menuGridModifier(state, motion.bottomFadeAlphaState),
        ) {
            items(items = state.displayedItems, key = { it }, contentType = { menuTileContentType(it) }) { label ->
                MenuGridTileItem(MenuTileInput(state, status, label, motion))
            }
        }
        MenuGridTooltip(state)
    }
}

/** Builds the modifier of the menu icon grid. */
private fun Modifier.menuGridModifier(state: MenuPanelState, bottomFadeAlphaState: State<Float>): Modifier =
    Modifier
        .fillMaxSize()
        .testTag("menu_icon_grid")
        .then(Modifier.menuGridDragModifier(state))
        .then(Modifier.menuGridFadeModifier(bottomFadeAlphaState))

/** Builds the drag-gesture modifier of the menu grid. */
private fun Modifier.menuGridDragModifier(state: MenuPanelState): Modifier =
    Modifier.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { state.onDragStart(it) },
            onDrag = { change, dragAmount ->
                state.onDrag(MenuDragInput(change, dragAmount, size.height.toFloat(), this))
            },
            onDragEnd = { state.onDragEnd() },
            onDragCancel = { state.onDragCancel() },
        )
    }

/** Builds the bottom-fade brush of the menu grid, or null when there is no fade. */
private fun menuFadeBrush(fadeHeightPx: Float, containerHeight: Float): Brush? =
    if (fadeHeightPx > 0f) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black),
            startY = containerHeight - fadeHeightPx,
            endY = containerHeight,
        )
    } else {
        null
    }

/** Builds the bottom-fade modifier of the menu grid. */
private fun Modifier.menuGridFadeModifier(bottomFadeAlphaState: State<Float>): Modifier =
    Modifier
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithCache {
            val fadeHeightPx = 24.dp.toPx().coerceAtMost(size.height)
            val fadeBrush = menuFadeBrush(fadeHeightPx, size.height)
            onDrawWithContent {
                drawContent()
                val fadeAlpha = bottomFadeAlphaState.value
                if (fadeBrush != null && fadeAlpha > FADE_ALPHA_EPSILON) {
                    drawRect(
                        brush = fadeBrush,
                        topLeft = Offset(0f, size.height - fadeHeightPx),
                        size = Size(size.width, fadeHeightPx),
                        alpha = fadeAlpha,
                        blendMode = BlendMode.DstOut,
                    )
                }
            }
        }

/** Returns the grid content type of a menu tile. */
private fun menuTileContentType(label: String): String =
    if (isToggleMenuItem(label)) {
        "menu_tile_toggle"
    } else {
        "menu_tile"
    }
