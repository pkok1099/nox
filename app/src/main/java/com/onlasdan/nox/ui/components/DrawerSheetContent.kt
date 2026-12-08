package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Displays the bookmarks drawer sheet content. */
@Composable
internal fun DrawerSheetContent(state: BookmarksDrawerSheetState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        DrawerSheetHeader(state.onCloseDrawer)
        DrawerQuickSaveSection(state)
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = colors.divider)
        DrawerBookmarkList(state)
        HorizontalDivider(color = colors.divider)
        DrawerSheetFooter(state)
    }
}

/** Displays the bookmarks drawer sheet header. */
@Composable
private fun DrawerSheetHeader(onCloseDrawer: () -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            NoxWordmark(fontSize = 26.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.drawer_title),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
            )
        }
        DrawerCloseButton(onCloseDrawer)
    }
}

/** Displays the bookmarks drawer sheet close button. */
@Composable
private fun DrawerCloseButton(onCloseDrawer: () -> Unit) {
    IconButton(
        onClick = onCloseDrawer,
        modifier = Modifier.size(48.dp).testTag("drawer_close_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.action_close),
            tint = LocalNoxColors.current.muted,
        )
    }
}

/** Displays the bookmarks drawer quick save section. */
@Composable
private fun DrawerQuickSaveSection(state: BookmarksDrawerSheetState) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tab = state.activeTab
        if (tab != null && state.derived.hasWebPage) {
            DrawerActivePageCard(tab, state)
        }
        DrawerAddUrlButton(state.onAddUrlClick)
        DrawerSearchField(state)
        DrawerFilterRow(state)
    }
}

/** Displays the active page card. */
@Composable
private fun DrawerActivePageCard(tab: BrowserTab, state: BookmarksDrawerSheetState) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DrawerActivePageHeader(tab, state.derived.isActiveFavorited)
            DrawerActivePageActions(state)
        }
    }
}

/** Displays the active page card header. */
@Composable
private fun DrawerActivePageHeader(tab: BrowserTab, isActiveFavorited: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxTabFavicon(
            letter = tab.title.firstOrNull()?.toString() ?: "N",
            favicon = LocalExtendedFeatures.current.state.tabFavicons[tab.id],
            highlighted = isActiveFavorited,
            sizeDp = 32,
        )
        DrawerActivePageTitles(tab)
    }
}

/** Displays the active page card titles. */
@Composable
private fun RowScope.DrawerActivePageTitles(tab: BrowserTab) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = tab.title.ifBlank { tab.domain },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = tab.domain,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Displays the active page card actions. */
@Composable
private fun DrawerActivePageActions(state: BookmarksDrawerSheetState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrawerToggleActionButton(data = favoriteToggleActionData(state))
        DrawerToggleActionButton(data = bookmarkToggleActionData(state))
    }
}

/** Displays the add bookmark dialog for the drawer sheet. */
@Composable
internal fun DrawerSheetAddDialog(state: BookmarksDrawerSheetState) {
    val ext = LocalExtendedFeatures.current
    NoxAddBookmarkDialog(
        initialUrl =
            if (state.derived.hasWebPage) {
                state.derived.activeUrl
            } else {
                ""
            },
        initialTitle =
            if (state.derived.hasWebPage) {
                state.activeTab?.title.orEmpty()
            } else {
                ""
            },
        defaultFavorite = true,
        onDismiss = state.onDismissAddDialog,
        onSave = { title, url, isFav ->
            ext.actions.onSaveManualBookmark(title, url, isFav)
            state.onDismissAddDialog()
        },
    )
}
