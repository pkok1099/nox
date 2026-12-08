@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * State of the expanded pill dock bar.
 */
internal data class PillDockBarState(
    val activeRootTab: MorphSheet? = null,
    val tabCount: Int = 0,
    val bottomDockIsHistory: Boolean = false,
)

/**
 * Actions of the expanded pill dock bar.
 */
internal data class PillDockBarActions(
    val onSelectMorphRoot: (MorphSheet) -> Unit = {},
    val onCollapsePill: () -> Unit = {},
)

/**
 * Label of the tabs dock chip.
 */
internal fun pillDockTabsLabel(tabCount: Int, bottomDockIsHistory: Boolean): String =
    if (bottomDockIsHistory) {
        "History"
    } else {
        "Tab ($tabCount)"
    }

/**
 * Icon of the tabs dock chip.
 */
internal fun pillDockTabsIcon(bottomDockIsHistory: Boolean): ImageVector =
    if (bottomDockIsHistory) {
        Icons.Outlined.History
    } else {
        Icons.Outlined.Layers
    }

/** The tabs dock chip click actions. */
internal data class DockTabsClickActions(
    /** The collapse pill callback. */
    val onCollapsePill: () -> Unit,
    /** The open right sidebar history callback. */
    val onOpenRightSidebarHistory: () -> Unit,
    /** The open right sidebar callback. */
    val onOpenRightSidebar: (Boolean) -> Unit,
)

/**
 * Click action of the tabs dock chip: collapse, then open the right sidebar.
 */
internal fun onDockTabsClick(bottomDockIsHistory: Boolean, actions: DockTabsClickActions) {
    actions.onCollapsePill()
    if (bottomDockIsHistory) {
        actions.onOpenRightSidebarHistory()
    } else {
        actions.onOpenRightSidebar(true)
    }
}

/**
 * Collapse button of the expanded pill dock bar.
 */
@Composable
internal fun PillDockCollapseButton(onCollapsePill: () -> Unit) {
    IconButton(
        onClick = onCollapsePill,
        modifier = Modifier.size(48.dp).testTag("pill_dock_collapse"),
    ) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Tutup panel",
            tint = Color.White,
        )
    }
}
