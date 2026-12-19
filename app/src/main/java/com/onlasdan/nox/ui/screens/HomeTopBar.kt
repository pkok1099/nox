package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.components.TabCountGlyphIcon
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the homepage top bar with the drawer and sidebar buttons.
 */
@Composable
internal fun HomeTopBar(state: HomepageContentState) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        HomeDrawerButton(state)
        HomeRightSidebarButton(state)
    }
}

/**
 * Displays the homepage drawer button.
 */
@Composable
private fun HomeDrawerButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Surface(
        shape = CircleShape,
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
        shadowElevation = 2.dp,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("home_drawer_button")
                .clickable(enabled = state.interactionsEnabled, onClick = state.onOpenDrawer),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Bookmarks,
                contentDescription = stringResource(R.string.drawer_open_description),
                tint = homeColors.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Displays the homepage right sidebar button.
 */
@Composable
private fun HomeRightSidebarButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val homeExt = LocalExtendedFeatures.current
    val homeRightIsHistory = state.settings.addressBarButton == "History"
    Surface(
        shape = CircleShape,
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
        shadowElevation = 2.dp,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("home_right_sidebar_button")
                .clickable(
                    enabled = state.interactionsEnabled,
                ) { openRightSidebar(homeExt.actions, homeRightIsHistory) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            HomeRightSidebarIcon(homeRightIsHistory, state.tabCount)
        }
    }
}

/**
 * Opens the right sidebar, or its history view when the history button is configured.
 */
private fun openRightSidebar(actions: ExtendedFeaturesActions, isHistory: Boolean) {
    if (isHistory) {
        actions.onOpenRightSidebarHistory()
    } else {
        actions.onOpenRightSidebar(true)
    }
}

/**
 * Displays the homepage right sidebar button icon.
 */
@Composable
private fun HomeRightSidebarIcon(isHistory: Boolean, tabCount: Int) {
    val homeColors = LocalNoxColors.current
    if (isHistory) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = stringResource(R.string.history_title),
            tint = homeColors.ink,
            modifier = Modifier.size(20.dp),
        )
    } else {
        TabCountGlyphIcon(
            tabCount = tabCount,
            tint = homeColors.ink,
        )
    }
}

/**
 * Displays the homepage wordmark and tagline.
 */
@Composable
internal fun HomeWordmark() {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(8.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoxWordmark(fontSize = 52.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
            textAlign = TextAlign.Center,
        )
    }
}
