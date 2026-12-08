package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.tagList
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

private enum class DrawerBookmarkFilter {
    /**
     * The favorites entry.
     */
    FAVORITES,

    /**
     * The all entry.
     */
    ALL,
}

/** The bookmarks drawer sheet inputs. */
private data class DrawerSheetInputs(
    /** The active tab. */
    val activeTab: BrowserTab?,
    /** The favorites. */
    val favorites: List<BookmarkEntity>,
    /** The bookmarks. */
    val bookmarks: List<BookmarkEntity>,
    /** The open url callback. */
    val onOpenUrl: (String, String) -> Unit,
    /** The open all bookmarks callback. */
    val onOpenAllBookmarks: () -> Unit,
    /** The close drawer callback. */
    val onCloseDrawer: () -> Unit,
)

/** The bookmarks drawer sheet derived values. */
private data class DrawerSheetDerived(
    /** The active url. */
    val activeUrl: String,
    /** Whether the active tab is a web page. */
    val hasWebPage: Boolean,
    /** The active bookmark. */
    val activeBookmark: BookmarkEntity?,
    /** Whether the active page is bookmarked. */
    val isActiveBookmarked: Boolean,
    /** Whether the active page is favorited. */
    val isActiveFavorited: Boolean,
    /** The source list for the selected filter. */
    val sourceList: List<BookmarkEntity>,
    /** The displayed list after search filtering. */
    val displayedList: List<BookmarkEntity>,
)

/** The bookmarks drawer sheet state. */
private data class BookmarksDrawerSheetState(
    /** The active tab. */
    val activeTab: BrowserTab?,
    /** The favorites count. */
    val favoritesCount: Int,
    /** The bookmarks count. */
    val bookmarksCount: Int,
    /** The derived values. */
    val derived: DrawerSheetDerived,
    /** The search query. */
    val searchQuery: String,
    /** The search query change callback. */
    val onSearchQueryChange: (String) -> Unit,
    /** The selected filter. */
    val selectedFilter: DrawerBookmarkFilter,
    /** The filter select callback. */
    val onSelectFilter: (DrawerBookmarkFilter) -> Unit,
    /** Whether the add dialog is shown. */
    val showAddDialog: Boolean,
    /** The add url click callback. */
    val onAddUrlClick: () -> Unit,
    /** The dismiss add dialog callback. */
    val onDismissAddDialog: () -> Unit,
    /** The open url callback. */
    val onOpenUrl: (String, String) -> Unit,
    /** The close drawer callback. */
    val onCloseDrawer: () -> Unit,
    /** The open all bookmarks callback. */
    val onOpenAllBookmarks: () -> Unit,
)

/** The drawer filter chip data. */
private data class DrawerFilterChipData(
    /** The chip label. */
    val label: String,
    /** Whether the chip is selected. */
    val selected: Boolean,
    /** The chip icon. */
    val icon: ImageVector,
    /** The chip click callback. */
    val onClick: () -> Unit,
)

/** The drawer toggle action button data. */
private data class DrawerToggleActionData(
    /** Whether the action is selected. */
    val selected: Boolean,
    /** The selected icon. */
    val selectedIcon: ImageVector,
    /** The unselected icon. */
    val unselectedIcon: ImageVector,
    /** The action label. */
    val label: String,
    /** The action test tag. */
    val testTag: String,
    /** The action click callback. */
    val onClick: () -> Unit,
)

/** The drawer bookmark row data. */
private data class DrawerBookmarkRowData(
    /** The bookmark. */
    val bookmark: BookmarkEntity,
    /** The row click callback. */
    val onClick: () -> Unit,
    /** The toggle favorite callback. */
    val onToggleFavorite: () -> Unit,
    /** The delete callback. */
    val onDelete: () -> Unit,
)

/** The add bookmark form data. */
private data class AddBookmarkFormData(
    /** The title input. */
    val titleInput: String,
    /** The title change callback. */
    val onTitleChange: (String) -> Unit,
    /** The url input. */
    val urlInput: String,
    /** The url change callback. */
    val onUrlChange: (String) -> Unit,
    /** Whether the bookmark is a favorite. */
    val isFavorite: Boolean,
    /** The favorite change callback. */
    val onFavoriteChange: (Boolean) -> Unit,
)

/**
 * Displays the nox bookmarks drawer sheet.
 */
@Composable
public fun NoxBookmarksDrawerSheet(
    activeTab: BrowserTab?,
    favorites: List<BookmarkEntity>,
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String, String) -> Unit,
    onOpenAllBookmarks: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    val inputs =
        DrawerSheetInputs(
            activeTab = activeTab,
            favorites = favorites,
            bookmarks = bookmarks,
            onOpenUrl = onOpenUrl,
            onOpenAllBookmarks = onOpenAllBookmarks,
            onCloseDrawer = onCloseDrawer,
        )
    val state = rememberDrawerSheetState(inputs)
    DrawerSheetContent(state)
    if (state.showAddDialog) {
        DrawerSheetAddDialog(state)
    }
}

/** Remembers the bookmarks drawer sheet state. */
@Composable
private fun rememberDrawerSheetState(inputs: DrawerSheetInputs): BookmarksDrawerSheetState {
    var selectedFilter by remember { mutableStateOf(DrawerBookmarkFilter.FAVORITES) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    val derived = rememberDrawerSheetDerived(inputs, selectedFilter, searchQuery)
    return BookmarksDrawerSheetState(
        activeTab = inputs.activeTab,
        favoritesCount = inputs.favorites.size,
        bookmarksCount = inputs.bookmarks.size,
        derived = derived,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        selectedFilter = selectedFilter,
        onSelectFilter = { selectedFilter = it },
        showAddDialog = showAddDialog,
        onAddUrlClick = { showAddDialog = true },
        onDismissAddDialog = { showAddDialog = false },
        onOpenUrl = inputs.onOpenUrl,
        onCloseDrawer = inputs.onCloseDrawer,
        onOpenAllBookmarks = inputs.onOpenAllBookmarks,
    )
}

/** Remembers the bookmarks drawer sheet derived values. */
@Composable
private fun rememberDrawerSheetDerived(
    inputs: DrawerSheetInputs,
    selectedFilter: DrawerBookmarkFilter,
    searchQuery: String,
): DrawerSheetDerived {
    val activeUrl =
        inputs.activeTab
            ?.url
            ?.trim()
            .orEmpty()
    val hasWebPage = inputs.activeTab != null && !inputs.activeTab.isHomepage && activeUrl.isNotBlank()
    val activeBookmark = rememberActiveBookmark(activeUrl, inputs.bookmarks)
    val isActiveBookmarked = activeBookmark != null
    val isActiveFavorited = activeBookmark?.isFavorite == true
    val sourceList = drawerSourceList(selectedFilter, inputs.favorites, inputs.bookmarks)
    val displayedList = rememberDisplayedBookmarks(sourceList, searchQuery)
    return DrawerSheetDerived(
        activeUrl = activeUrl,
        hasWebPage = hasWebPage,
        activeBookmark = activeBookmark,
        isActiveBookmarked = isActiveBookmarked,
        isActiveFavorited = isActiveFavorited,
        sourceList = sourceList,
        displayedList = displayedList,
    )
}

/** Remembers the bookmark matching the active url. */
@Composable
private fun rememberActiveBookmark(activeUrl: String, bookmarks: List<BookmarkEntity>): BookmarkEntity? =
    remember(activeUrl, bookmarks) {
        if (activeUrl.isEmpty()) {
            null
        } else {
            bookmarks.firstOrNull { it.url.trim().equals(activeUrl, ignoreCase = true) }
        }
    }

/** Returns the source list for the selected filter. */
private fun drawerSourceList(
    selectedFilter: DrawerBookmarkFilter,
    favorites: List<BookmarkEntity>,
    bookmarks: List<BookmarkEntity>,
): List<BookmarkEntity> =
    if (selectedFilter == DrawerBookmarkFilter.FAVORITES) {
        favorites
    } else {
        bookmarks
    }

/** Remembers the displayed bookmarks after search filtering. */
@Composable
private fun rememberDisplayedBookmarks(sourceList: List<BookmarkEntity>, searchQuery: String): List<BookmarkEntity> =
    remember(sourceList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            sourceList
        } else {
            sourceList.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.domain.contains(q, ignoreCase = true) ||
                    item.url.contains(q, ignoreCase = true) ||
                    item.tags.contains(q, ignoreCase = true)
            }
        }
    }

/** Displays the bookmarks drawer sheet content. */
@Composable
private fun DrawerSheetContent(state: BookmarksDrawerSheetState) {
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

/** Builds the favorite toggle action data for the active page. */
@Composable
private fun favoriteToggleActionData(state: BookmarksDrawerSheetState): DrawerToggleActionData {
    val ext = LocalExtendedFeatures.current
    return DrawerToggleActionData(
        selected = state.derived.isActiveFavorited,
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarOutline,
        label =
            stringResource(
                if (state.derived.isActiveFavorited) {
                    R.string.bookmarks_favorited
                } else {
                    R.string.bookmarks_favorite
                },
            ),
        testTag = "drawer_save_active_favorite_button",
        onClick = { ext.actions.onToggleActiveFavorite() },
    )
}

/** Builds the bookmark toggle action data for the active page. */
@Composable
private fun bookmarkToggleActionData(state: BookmarksDrawerSheetState): DrawerToggleActionData {
    val ext = LocalExtendedFeatures.current
    return DrawerToggleActionData(
        selected = state.derived.isActiveBookmarked,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        label =
            stringResource(
                if (state.derived.isActiveBookmarked) {
                    R.string.bookmarks_saved
                } else {
                    R.string.bookmarks_bookmark
                },
            ),
        testTag = "drawer_toggle_active_bookmark_button",
        onClick = { ext.actions.onToggleActiveBookmark() },
    )
}

/** Displays a drawer toggle action button. */
@Composable
private fun RowScope.DrawerToggleActionButton(data: DrawerToggleActionData) {
    DrawerToggleActionSurface(data) {
        DrawerToggleActionContent(data)
    }
}

/** The toggle button surface, tinted by its selected state. */
@Composable
private fun RowScope.DrawerToggleActionSurface(data: DrawerToggleActionData, content: @Composable () -> Unit) {
    val colors = LocalNoxColors.current
    val background = if (data.selected) colors.accentSoft else colors.softSurface
    val borderColor = if (data.selected) colors.accentLabel else colors.hairline
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = background,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(4.dp))
                .testTag(data.testTag)
                .clickable { data.onClick() },
    ) {
        content()
    }
}

/** Displays the drawer toggle action button content. */
@Composable
private fun DrawerToggleActionContent(data: DrawerToggleActionData) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        DrawerToggleActionIcon(data)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = data.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color =
                if (data.selected) {
                    LocalNoxColors.current.accentLabel
                } else {
                    LocalNoxColors.current.ink
                },
            maxLines = 1,
        )
    }
}

/** Displays the drawer toggle action button icon. */
@Composable
private fun DrawerToggleActionIcon(data: DrawerToggleActionData) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector =
            if (data.selected) {
                data.selectedIcon
            } else {
                data.unselectedIcon
            },
        contentDescription = null,
        tint =
            if (data.selected) {
                colors.accentLabel
            } else {
                colors.ink
            },
        modifier = Modifier.size(16.dp),
    )
}

/** Displays the drawer add url button. */
@Composable
private fun DrawerAddUrlButton(onClick: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accentDeep, contentColor = Color.White),
        shape = RoundedCornerShape(4.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("drawer_add_url_button"),
    ) {
        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.drawer_add_favorite_url),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

/** Displays the drawer search field. */
@Composable
private fun DrawerSearchField(state: BookmarksDrawerSheetState) {
    val colors = LocalNoxColors.current
    NoxSearchField(
        query = state.searchQuery,
        onQueryChange = state.onSearchQueryChange,
        placeholder = stringResource(R.string.bookmarks_search_hint),
        inputTestTag = "drawer_search_input",
        clearTestTag = "drawer_search_clear_button",
        clearContentDescription = stringResource(R.string.action_clear_search),
        borderColor =
            if (state.searchQuery.isNotBlank()) {
                colors.accentLabel.copy(alpha = 0.6f)
            } else {
                colors.hairline
            },
    )
}

/** Displays the drawer filter row. */
@Composable
private fun DrawerFilterRow(state: BookmarksDrawerSheetState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrawerFilterChip(
            data = favoritesFilterChipData(state),
            modifier = Modifier.weight(1f).testTag("drawer_tab_favorites"),
        )
        DrawerFilterChip(
            data = allFilterChipData(state),
            modifier = Modifier.weight(1f).testTag("drawer_tab_all"),
        )
    }
}

/** Builds the favorites filter chip data. */
@Composable
private fun favoritesFilterChipData(state: BookmarksDrawerSheetState): DrawerFilterChipData =
    DrawerFilterChipData(
        label = stringResource(R.string.bookmarks_filter_favorites, state.favoritesCount),
        selected = state.selectedFilter == DrawerBookmarkFilter.FAVORITES,
        icon = Icons.Filled.Star,
        onClick = { state.onSelectFilter(DrawerBookmarkFilter.FAVORITES) },
    )

/** Builds the all filter chip data. */
@Composable
private fun allFilterChipData(state: BookmarksDrawerSheetState): DrawerFilterChipData =
    DrawerFilterChipData(
        label = stringResource(R.string.bookmarks_filter_all, state.bookmarksCount),
        selected = state.selectedFilter == DrawerBookmarkFilter.ALL,
        icon = Icons.Outlined.Bookmarks,
        onClick = { state.onSelectFilter(DrawerBookmarkFilter.ALL) },
    )

/** Displays the drawer bookmark list. */
@Composable
private fun ColumnScope.DrawerBookmarkList(state: BookmarksDrawerSheetState) {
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
private fun DrawerSheetFooter(state: BookmarksDrawerSheetState) {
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

/** Displays the add bookmark dialog for the drawer sheet. */
@Composable
private fun DrawerSheetAddDialog(state: BookmarksDrawerSheetState) {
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

@Composable
private fun DrawerFilterChip(data: DrawerFilterChipData, modifier: Modifier = Modifier) {
    val colors = LocalNoxColors.current
    val containerColor =
        if (data.selected) {
            colors.accentSoft
        } else {
            colors.softSurface
        }
    val borderColor =
        if (data.selected) {
            colors.accentLabel
        } else {
            colors.hairline
        }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier.height(44.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = data.onClick),
    ) {
        DrawerFilterChipContent(data)
    }
}

/** Displays the drawer filter chip content. */
@Composable
private fun DrawerFilterChipContent(data: DrawerFilterChipData) {
    val colors = LocalNoxColors.current
    val iconTint =
        if (data.selected) {
            colors.accentLabel
        } else {
            colors.muted
        }
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = data.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        DrawerFilterChipLabel(data)
    }
}

/** Displays the drawer filter chip label. */
@Composable
private fun DrawerFilterChipLabel(data: DrawerFilterChipData) {
    val colors = LocalNoxColors.current
    Text(
        text = data.label,
        fontSize = 12.sp,
        fontWeight =
            if (data.selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        color =
            if (data.selected) {
                colors.accentLabel
            } else {
                colors.ink
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun DrawerBookmarkRow(data: DrawerBookmarkRowData, colors: NoxColors = LocalNoxColors.current) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = data.onClick)
                .testTag("drawer_bookmark_row_${data.bookmark.id}"),
    ) {
        DrawerBookmarkRowContent(data)
    }
}

/** Displays the drawer bookmark row content. */
@Composable
private fun DrawerBookmarkRowContent(data: DrawerBookmarkRowData) {
    val bookmark = data.bookmark
    val cleanUrl = rememberCleanBookmarkUrl(bookmark.url)
    val itemTags = remember(bookmark.tags) { bookmark.tagList() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoxFaviconLetter(
            letter =
                bookmark.title.firstOrNull()?.toString()
                    ?: bookmark.domain.firstOrNull()?.toString() ?: "N",
            highlighted = bookmark.isFavorite,
            sizeDp = 34,
        )
        Spacer(modifier = Modifier.width(12.dp))
        DrawerBookmarkRowText(bookmark, cleanUrl, itemTags)
        DrawerBookmarkRowFavoriteButton(data)
        DrawerBookmarkRowDeleteButton(data)
    }
}

/** Remembers the cleaned bookmark url. */
@Composable
private fun rememberCleanBookmarkUrl(url: String): String =
    remember(url) {
        url.removePrefix("https://").removePrefix("http://").trimEnd('/')
    }

/** Displays the drawer bookmark row texts. */
@Composable
private fun RowScope.DrawerBookmarkRowText(
    bookmark: BookmarkEntity,
    cleanUrl: String,
    itemTags: List<String>,
) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = bookmark.title.ifBlank { bookmark.domain },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = drawerBookmarkRowSubtitle(cleanUrl, itemTags),
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Returns the bookmark row subtitle. */
private fun drawerBookmarkRowSubtitle(cleanUrl: String, itemTags: List<String>): String =
    if (itemTags.isEmpty()) {
        cleanUrl
    } else {
        "$cleanUrl · ${itemTags.joinToString(", ") { "#$it" }}"
    }

/** Displays the drawer bookmark row favorite button. */
@Composable
private fun DrawerBookmarkRowFavoriteButton(data: DrawerBookmarkRowData) {
    IconButton(
        onClick = data.onToggleFavorite,
        modifier = Modifier.size(44.dp).testTag("drawer_favorite_toggle_${data.bookmark.id}"),
    ) {
        DrawerBookmarkRowFavoriteIcon(data)
    }
}

/** The star icon of the drawer bookmark row favorite button. */
@Composable
private fun DrawerBookmarkRowFavoriteIcon(data: DrawerBookmarkRowData) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = if (data.bookmark.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
        contentDescription =
            stringResource(
                if (data.bookmark.isFavorite) {
                    R.string.bookmarks_remove_favorite
                } else {
                    R.string.bookmarks_make_favorite
                },
            ),
        tint = if (data.bookmark.isFavorite) colors.accent else colors.muted,
        modifier = Modifier.size(20.dp),
    )
}

/** Displays the drawer bookmark row delete button. */
@Composable
private fun DrawerBookmarkRowDeleteButton(data: DrawerBookmarkRowData) {
    IconButton(
        onClick = data.onDelete,
        modifier = Modifier.size(44.dp).testTag("drawer_delete_${data.bookmark.id}"),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.bookmarks_delete),
            tint = LocalNoxColors.current.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Displays the nox add bookmark dialog.
 */
@Composable
public fun NoxAddBookmarkDialog(
    initialUrl: String = "",
    initialTitle: String = "",
    defaultFavorite: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, isFavorite: Boolean) -> Unit,
) {
    val colors = LocalNoxColors.current
    val formData = rememberAddBookmarkFormData(initialUrl, initialTitle, defaultFavorite)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = { AddBookmarkDialogTitle() },
        text = { AddBookmarkDialogFields(formData) },
        confirmButton = { AddBookmarkDialogConfirmButton(formData, onSave) },
        dismissButton = { AddBookmarkDialogDismissButton(onDismiss) },
    )
}

/** Remembers the add bookmark form data. */
@Composable
private fun rememberAddBookmarkFormData(
    initialUrl: String,
    initialTitle: String,
    defaultFavorite: Boolean,
): AddBookmarkFormData {
    var urlInput by remember { mutableStateOf(initialUrl) }
    var titleInput by remember { mutableStateOf(initialTitle) }
    var isFavorite by remember { mutableStateOf(defaultFavorite) }
    return AddBookmarkFormData(
        titleInput = titleInput,
        onTitleChange = { titleInput = it },
        urlInput = urlInput,
        onUrlChange = { urlInput = it },
        isFavorite = isFavorite,
        onFavoriteChange = { isFavorite = it },
    )
}

/** Displays the add bookmark dialog title. */
@Composable
private fun AddBookmarkDialogTitle() {
    Text(
        text = stringResource(R.string.bookmarks_save_url),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

/** Displays the add bookmark dialog fields. */
@Composable
private fun AddBookmarkDialogFields(data: AddBookmarkFormData) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AddBookmarkTitleField(data)
        AddBookmarkUrlField(data)
        AddBookmarkFavoriteRow(data)
    }
}

/** Displays the add bookmark title field. */
@Composable
private fun AddBookmarkTitleField(data: AddBookmarkFormData) {
    OutlinedTextField(
        value = data.titleInput,
        onValueChange = data.onTitleChange,
        label = { Text(stringResource(R.string.bookmarks_title_label)) },
        placeholder = { Text(stringResource(R.string.bookmarks_title_placeholder)) },
        singleLine = true,
        colors = addBookmarkFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("add_bookmark_title_input"),
    )
}

/** Displays the add bookmark url field. */
@Composable
private fun AddBookmarkUrlField(data: AddBookmarkFormData) {
    OutlinedTextField(
        value = data.urlInput,
        onValueChange = data.onUrlChange,
        label = { Text(stringResource(R.string.bookmarks_url_label)) },
        placeholder = { Text(stringResource(R.string.bookmarks_url_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        colors = addBookmarkFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("add_bookmark_url_input"),
    )
}

/** Returns the add bookmark field colors. */
@Composable
private fun addBookmarkFieldColors(): TextFieldColors {
    val colors = LocalNoxColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentLabel,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
    )
}

/** Displays the add bookmark favorite row. */
@Composable
private fun AddBookmarkFavoriteRow(data: AddBookmarkFormData) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable { data.onFavoriteChange(!data.isFavorite) }
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AddBookmarkFavoriteLabel(data.isFavorite)
        NoxToggleSwitch(
            checked = data.isFavorite,
            onCheckedChange = data.onFavoriteChange,
        )
    }
}

/** Displays the add bookmark favorite label. */
@Composable
private fun AddBookmarkFavoriteLabel(isFavorite: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AddBookmarkFavoriteIcon(isFavorite)
        Text(
            text = stringResource(R.string.bookmarks_mark_favorite),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalNoxColors.current.ink,
        )
    }
}

/** Displays the add bookmark favorite icon. */
@Composable
private fun AddBookmarkFavoriteIcon(isFavorite: Boolean) {
    Icon(
        imageVector =
            if (isFavorite) {
                Icons.Filled.Star
            } else {
                Icons.Outlined.StarOutline
            },
        contentDescription = null,
        tint =
            if (isFavorite) {
                LocalNoxColors.current.accent
            } else {
                LocalNoxColors.current.muted
            },
        modifier = Modifier.size(20.dp),
    )
}

/** Displays the add bookmark dialog confirm button. */
@Composable
private fun AddBookmarkDialogConfirmButton(
    data: AddBookmarkFormData,
    onSave: (title: String, url: String, isFavorite: Boolean) -> Unit,
) {
    Button(
        onClick = { onSave(data.titleInput, data.urlInput, data.isFavorite) },
        enabled = data.urlInput.isNotBlank(),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = LocalNoxColors.current.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(44.dp).testTag("add_bookmark_save_button"),
    ) {
        Text(stringResource(R.string.action_save))
    }
}

/** Displays the add bookmark dialog dismiss button. */
@Composable
private fun AddBookmarkDialogDismissButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
        Text(stringResource(R.string.action_cancel), color = LocalNoxColors.current.muted)
    }
}
