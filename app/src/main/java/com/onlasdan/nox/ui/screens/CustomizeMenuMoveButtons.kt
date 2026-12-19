package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Returns the tint for a menu move button.
 */
internal fun customizeMenuMoveTint(canMove: Boolean, colors: NoxColors): Color =
    if (canMove) {
        colors.ink
    } else {
        colors.muted.copy(alpha = 0.35f)
    }

/**
 * Displays the menu move up button.
 */
@Composable
internal fun CustomizeMenuMoveUpButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, true) },
        enabled = actualIndex > 0,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowUpward,
            contentDescription = stringResource(R.string.browser_move_up),
            tint = customizeMenuMoveTint(actualIndex > 0, state.colors),
        )
    }
}

/**
 * Displays the menu move down button.
 */
@Composable
internal fun CustomizeMenuMoveDownButton(
    item: String,
    actualIndex: Int,
    state: CustomizeMenuScreenState,
) {
    IconButton(
        onClick = { state.onMoveItem(item, false) },
        enabled = actualIndex in 0 until state.activeItems.lastIndex,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Default.ArrowDownward,
            contentDescription = stringResource(R.string.browser_move_down),
            tint = customizeMenuMoveTint(actualIndex in 0 until state.activeItems.lastIndex, state.colors),
        )
    }
}
