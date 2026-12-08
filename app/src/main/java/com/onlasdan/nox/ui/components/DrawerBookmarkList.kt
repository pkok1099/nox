package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Displays the drawer bookmark list. */
@Composable
internal fun ColumnScope.DrawerBookmarkList(state: BookmarksDrawerSheetState) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.derived.displayedList.isEmpty()) {
            item(key = "drawer_empty_state", contentType = "drawer_empty") {
                DrawerBookmarkEmptyState(state)
            }
        } else {
            items(state.derived.displayedList, key = { it.id }, contentType = { "bookmark_row" }) { item ->
                DrawerBookmarkRow(
                    data = drawerBookmarkRowData(item, state),
                    colors = LocalNoxColors.current,
                )
            }
        }
    }
}

/** Builds the drawer bookmark row data for an item. */
@Composable
private fun drawerBookmarkRowData(item: BookmarkEntity, state: BookmarksDrawerSheetState): DrawerBookmarkRowData {
    val ext = LocalExtendedFeatures.current
    return DrawerBookmarkRowData(
        bookmark = item,
        onClick = {
            state.onCloseDrawer()
            state.onOpenUrl(item.url, item.title)
        },
        onToggleFavorite = { ext.actions.onToggleBookmarkFavorite(item.id, !item.isFavorite) },
        onDelete = { ext.actions.onDeleteBookmark(item.id) },
    )
}

/** Displays the drawer bookmark empty state. */
@Composable
private fun DrawerBookmarkEmptyState(state: BookmarksDrawerSheetState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrawerBookmarkEmptyIcon(state.selectedFilter)
        Text(
            text = drawerEmptyStateTitle(state),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        DrawerBookmarkEmptyHint(state)
        if (state.searchQuery.isBlank()) {
            DrawerBookmarkEmptyAddButton(state.onAddUrlClick)
        }
    }
}

/** Displays the drawer bookmark empty state icon. */
@Composable
private fun DrawerBookmarkEmptyIcon(selectedFilter: DrawerBookmarkFilter) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector =
                if (selectedFilter == DrawerBookmarkFilter.FAVORITES) {
                    Icons.Outlined.StarOutline
                } else {
                    Icons.Outlined.Bookmarks
                },
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Returns the drawer bookmark empty state title. */
@Composable
private fun drawerEmptyStateTitle(state: BookmarksDrawerSheetState): String =
    when {
        state.searchQuery.isNotBlank() -> stringResource(R.string.bookmarks_no_results)
        state.selectedFilter == DrawerBookmarkFilter.FAVORITES -> stringResource(R.string.bookmarks_empty_favorites)
        else -> stringResource(R.string.bookmarks_empty_all)
    }

/** Displays the drawer bookmark empty state hint. */
@Composable
private fun DrawerBookmarkEmptyHint(state: BookmarksDrawerSheetState) {
    val colors = LocalNoxColors.current
    Text(
        text =
            if (state.searchQuery.isNotBlank()) {
                stringResource(R.string.bookmarks_empty_hint_search)
            } else {
                stringResource(R.string.bookmarks_empty_hint_default)
            },
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
}

/** Displays the drawer bookmark empty state add button. */
@Composable
private fun DrawerBookmarkEmptyAddButton(onAddUrlClick: () -> Unit) {
    TextButton(onClick = onAddUrlClick) {
        Text(
            text = stringResource(R.string.bookmarks_add_url_now),
            color = LocalNoxColors.current.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Displays the bookmarks drawer sheet footer. */
@Composable
internal fun DrawerSheetFooter(state: BookmarksDrawerSheetState) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable {
                    state.onCloseDrawer()
                    state.onOpenAllBookmarks()
                }.padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("drawer_manage_all_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrawerSheetFooterContent()
    }
}

/** Displays the bookmarks drawer sheet footer content. */
@Composable
private fun RowScope.DrawerSheetFooterContent() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Bookmarks,
        contentDescription = null,
        tint = colors.accentLabel,
        modifier = Modifier.size(20.dp),
    )
    Text(
        text = stringResource(R.string.drawer_manage_all),
        style = MaterialTheme.typography.labelLarge,
        color = colors.ink,
        modifier = Modifier.weight(1f),
    )
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = colors.muted,
        modifier = Modifier.size(18.dp),
    )
}
