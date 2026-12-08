@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Checks whether a point lies inside a visible grid item. */
internal fun isInsideCenter(center: Offset, info: LazyGridItemInfo): Boolean =
    center.x >= info.offset.x &&
        center.x <= info.offset.x + info.size.width &&
        center.y >= info.offset.y &&
        center.y <= info.offset.y + info.size.height

/** Finds the visible grid item containing the given offset, if any. */
internal fun LazyGridState.hitItemAt(offset: Offset): LazyGridItemInfo? =
    layoutInfo.visibleItemsInfo.firstOrNull { info ->
        offset.x >= info.offset.x &&
            offset.x <= info.offset.x + info.size.width &&
            offset.y >= info.offset.y &&
            offset.y <= info.offset.y + info.size.height
    }

/** Computes the grid auto-scroll velocity for the finger height. */
internal fun computeAutoScrollVelocity(
    fingerY: Float,
    viewportHeight: Float,
    density: Density,
): Float =
    with(density) {
        val edgeThresholdPx = 52.dp.toPx()
        val maxSpeed = 12.dp.toPx()
        when {
            fingerY < edgeThresholdPx -> {
                -maxSpeed * edgeScrollFactor(edgeThresholdPx - fingerY, edgeThresholdPx)
            }

            fingerY > viewportHeight - edgeThresholdPx -> {
                maxSpeed * edgeScrollFactor(fingerY - (viewportHeight - edgeThresholdPx), edgeThresholdPx)
            }

            else -> {
                0f
            }
        }
    }

/** Normalizes an edge overflow into a 0..1 scroll factor. */
private fun edgeScrollFactor(overflow: Float, edgeThresholdPx: Float): Float =
    (overflow / edgeThresholdPx).coerceIn(0f, 1f)

/** Creates and remembers the platform dependencies of the menu panel state. */
@Composable
internal fun rememberMenuPanelDependencies(): MenuPanelDependencies =
    MenuPanelDependencies(
        gridState = rememberLazyGridState(),
        coroutineScope = rememberCoroutineScope(),
        haptics = LocalHapticFeedback.current,
        focusManager = LocalFocusManager.current,
        touchSlopPx = LocalViewConfiguration.current.touchSlop,
    )
