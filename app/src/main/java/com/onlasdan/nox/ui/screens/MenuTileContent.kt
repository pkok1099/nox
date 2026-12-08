@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Builds the modifier of a menu grid tile. */
internal fun LazyGridItemScope.menuTileModifier(
    tileState: MenuTileState,
    state: MenuPanelState,
    label: String,
): Modifier =
    Modifier
        .fillMaxWidth()
        .zIndex(1f.takeIf { tileState.isDragging } ?: 0f)
        .then(Modifier.animateItem().takeIf { !tileState.isDragging } ?: Modifier)
        .graphicsLayer {
            if (tileState.isDragging) {
                applyTileDragOffset(state, label)
            }
            scaleX = tileState.animation.dragScaleState.value
            scaleY = tileState.animation.dragScaleState.value
            alpha = tileState.animation.tileAlphaState.value
        }

/** Applies the drag offset of a dragged menu tile to the graphics layer. */
private fun GraphicsLayerScope.applyTileDragOffset(state: MenuPanelState, label: String) {
    val currentItemInfo =
        state.dependencies.gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == label }
    if (currentItemInfo != null) {
        val offset =
            (state.fingerPosition - state.fingerOffsetInItem) -
                Offset(currentItemInfo.offset.x.toFloat(), currentItemInfo.offset.y.toFloat())
        translationX = offset.x
        translationY = offset.y
    }
}

/** Renders a toggle menu tile with its status dot. */
@Composable
internal fun MenuToggleTileContent(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    MenuTileBox(label, state) {
        MenuTileStatusDot(tileState.isStatusActive)
        MenuTileIconLabel(label, tileState)
    }
}

/** Renders a plain menu tile. */
@Composable
internal fun MenuPlainTileContent(
    label: String,
    tileState: MenuTileState,
    state: MenuPanelState,
) {
    MenuTileBox(label, state) {
        MenuTileIconLabel(label, tileState, PaddingValues(horizontal = 4.dp, vertical = 8.dp))
    }
}

/** Renders the clickable tile box of a menu grid tile. */
@Composable
private fun MenuTileBox(
    label: String,
    state: MenuPanelState,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(74.dp)
                .testTag("menu_item_${label.lowercase().replace(" ", "_")}")
                .clickable(enabled = state.draggedItemKey == null && state.longPressedItemKey == null) {
                    val canClick =
                        state.draggedItemKey == null &&
                            state.longPressedItemKey == null &&
                            SystemClock.uptimeMillis() > state.longPressBlockUntilMs[0]
                    if (canClick) {
                        state.dependencies.focusManager.clearFocus()
                        state.latest.onMenuItemClick.value(label)
                    }
                },
    ) {
        content()
    }
}

/** Renders the status dot of a toggle menu tile. */
@Composable
private fun BoxScope.MenuTileStatusDot(isStatusActive: Boolean) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.accent.takeIf { isStatusActive } ?: Color.White.copy(alpha = 0.26f)),
    )
}

/** Renders the icon and label of a menu grid tile. */
@Composable
private fun MenuTileIconLabel(
    label: String,
    tileState: MenuTileState,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = iconForMenuItem(label),
            contentDescription = label,
            tint = colors.accent.takeIf { tileState.isStatusActive || tileState.isSearchMatch } ?: Color.White,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        MenuTileLabelText(label)
    }
}
