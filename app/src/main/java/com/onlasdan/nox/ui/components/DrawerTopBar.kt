package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Actions for the drawer top bar. */
internal data class DrawerTopBarActions(
    val onNewTab: () -> Unit,
    val onNewGroup: () -> Unit,
    val onToggleTabDisplayForm: () -> Unit,
    val onToggleIncognitoMode: () -> Unit,
    val onCloseDrawer: () -> Unit,
)

/** Trailing action buttons of the drawer top bar. */
@Composable
private fun DrawerTopBarTrailingButtons(
    tabDisplayForm: String,
    isIncognitoMode: Boolean,
    actions: DrawerTopBarActions,
    colors: NoxColors = LocalNoxColors.current,
) {
    if (!isIncognitoMode) {
        DrawerNewGroupButton(onNewGroup = actions.onNewGroup, colors = colors)
    }
    DrawerDisplayFormToggleButton(
        isGrid = tabDisplayForm == "Grid",
        onToggle = actions.onToggleTabDisplayForm,
        colors = colors,
    )
    DrawerIncognitoToggleButton(
        isIncognitoMode = isIncognitoMode,
        onToggle = actions.onToggleIncognitoMode,
        colors = colors,
    )
    DrawerCloseButton(onCloseDrawer = actions.onCloseDrawer, colors = colors)
}

/** Arguments for the drawer top bar. */
internal data class DrawerTopBarArgs(
    val tabCount: Int,
    val tabDisplayForm: String,
    val isIncognitoMode: Boolean,
    val colors: NoxColors,
    val actions: DrawerTopBarActions,
)

/** Top bar of the drawer with tab actions. */
@Composable
internal fun DrawerTopBar(args: DrawerTopBarArgs) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DrawerNewTabButton(onNewTab = args.actions.onNewTab, colors = args.colors)
        DrawerTabCountText(tabCount = args.tabCount, colors = args.colors)
        Spacer(modifier = Modifier.weight(1f))
        DrawerTopBarTrailingButtons(
            tabDisplayForm = args.tabDisplayForm,
            isIncognitoMode = args.isIncognitoMode,
            actions = args.actions,
            colors = args.colors,
        )
    }
}

/** Tab count badge in the drawer top bar. */
@Composable
private fun DrawerTabCountText(tabCount: Int, colors: NoxColors) {
    Text(
        text = pluralStringResource(R.plurals.sidebar_tab_count, tabCount, tabCount),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.muted,
        modifier =
            Modifier
                .padding(horizontal = 4.dp)
                .testTag("tabs_count_badge"),
    )
}

/** New-tab button in the drawer top bar. */
@Composable
private fun DrawerNewTabButton(onNewTab: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onNewTab,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_new_tab_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = stringResource(R.string.sidebar_new_tab),
            tint = colors.ink,
        )
    }
}

/** New-group button in the drawer top bar. */
@Composable
private fun DrawerNewGroupButton(onNewGroup: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onNewGroup,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_new_group_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.CreateNewFolder,
            contentDescription = stringResource(R.string.sidebar_new_group),
            tint = colors.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Icon of the display-form toggle in the drawer top bar. */
@Composable
private fun DrawerDisplayFormToggleIcon(isGrid: Boolean, colors: NoxColors) {
    Icon(
        imageVector =
            if (isGrid) {
                Icons.Outlined.ViewAgenda
            } else {
                Icons.Outlined.GridView
            },
        contentDescription =
            if (isGrid) {
                stringResource(R.string.sidebar_list_view)
            } else {
                stringResource(R.string.sidebar_grid_view)
            },
        tint = colors.ink,
        modifier = Modifier.size(20.dp),
    )
}

/** Display-form toggle in the drawer top bar. */
@Composable
private fun DrawerDisplayFormToggleButton(
    isGrid: Boolean,
    onToggle: () -> Unit,
    colors: NoxColors,
) {
    IconButton(
        onClick = onToggle,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_display_form_toggle"),
    ) {
        DrawerDisplayFormToggleIcon(isGrid = isGrid, colors = colors)
    }
}

/** Close button in the drawer top bar. */
@Composable
private fun DrawerCloseButton(onCloseDrawer: () -> Unit, colors: NoxColors) {
    IconButton(
        onClick = onCloseDrawer,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("right_sidebar_close_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.sidebar_close),
            tint = colors.muted,
        )
    }
}
