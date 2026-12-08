@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Navigation actions of the collapsed navbar pill row.
 */
internal data class CollapsedNavActions(
    val onBack: () -> Unit = {},
    val onForward: () -> Unit = {},
    val onHome: () -> Unit = {},
    val onMenuClick: () -> Unit = {},
)

/**
 * Tabs actions of the collapsed navbar pill row.
 */
internal data class TabsButtonActions(
    val onTabsClick: () -> Unit = {},
    val onTabsLongClick: () -> Unit = {},
)

/**
 * One navigation button of the collapsed navbar pill row.
 */
@Composable
internal fun PillNavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(48.dp)
                .then(
                    if (testTag != null) {
                        Modifier.testTag(testTag)
                    } else {
                        Modifier
                    },
                ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
        )
    }
}

/**
 * Icon of the collapsed tabs button: history icon or tab count glyph.
 */
@Composable
private fun CollapsedTabsButtonIcon(tabCount: Int, bottomIsHistory: Boolean) {
    if (bottomIsHistory) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = "History",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    } else {
        TabCountGlyphIcon(
            tabCount = tabCount,
            tint = Color.White,
        )
    }
}

/**
 * Tabs button of the collapsed navbar pill row: history icon or tab count glyph.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollapsedTabsButton(
    tabCount: Int,
    bottomIsHistory: Boolean,
    actions: TabsButtonActions,
    enabled: Boolean = true,
) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = actions.onTabsClick,
                    onLongClick = actions.onTabsLongClick,
                ).testTag("toolbar_tabs_button"),
        contentAlignment = Alignment.Center,
    ) {
        CollapsedTabsButtonIcon(tabCount = tabCount, bottomIsHistory = bottomIsHistory)
    }
}
