@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.MorphSheet

internal fun computeMorphSheetHeight(
    sheet: MorphSheet?,
    availHeight: Dp,
    activeMenuCount: Int,
): Dp {
    val maxBound = (availHeight - 24.dp).coerceAtLeast(180.dp)
    val raw =
        when (sheet) {
            null -> 60.dp
            MorphSheet.Tabs -> (availHeight * TABS_SHEET_HEIGHT_FRACTION).coerceIn(300.dp, 580.dp)
            MorphSheet.Menu -> menuSheetHeight(availHeight = availHeight, activeMenuCount = activeMenuCount)
            is MorphSheet.Picker -> pickerSheetHeight(sheet = sheet.sheet, availHeight = availHeight)
            else -> morphSheetHeightFor(sheet = sheet, availHeight = availHeight)
        }
    return raw.coerceAtMost(maxBound)
}

/**
 * Back, forward, and home buttons of the collapsed navbar pill row.
 */
@Composable
private fun CollapsedNavbarNavButtons(navActions: CollapsedNavActions, enabled: Boolean) {
    PillNavButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = "Kembali",
        onClick = navActions.onBack,
        enabled = enabled,
        testTag = "toolbar_back_button",
    )
    PillNavButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Maju",
        onClick = navActions.onForward,
        enabled = enabled,
        testTag = "toolbar_forward_button",
    )
    PillNavButton(
        icon = Icons.Default.Home,
        contentDescription = "Beranda",
        onClick = navActions.onHome,
        enabled = enabled,
        testTag = "toolbar_home_button",
    )
}

/**
 * Menu button of the collapsed navbar pill row.
 */
@Composable
private fun CollapsedNavbarMenuButton(onMenuClick: () -> Unit, enabled: Boolean) {
    PillNavButton(
        icon = Icons.Default.Menu,
        contentDescription = "Menu",
        onClick = onMenuClick,
        enabled = enabled,
        testTag = "toolbar_menu_button",
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollapsedNavbarPillRow(
    tabCount: Int,
    navActions: CollapsedNavActions,
    tabsActions: TabsButtonActions,
    modifier: Modifier = Modifier,
    bottomIsHistory: Boolean = false,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        CollapsedNavbarNavButtons(navActions = navActions, enabled = enabled)
        CollapsedTabsButton(
            tabCount = tabCount,
            bottomIsHistory = bottomIsHistory,
            actions = tabsActions,
            enabled = enabled,
        )
        CollapsedNavbarMenuButton(onMenuClick = navActions.onMenuClick, enabled = enabled)
    }
}
