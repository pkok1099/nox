package com.onlasdan.nox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.ui.state.BrowserTab

internal enum class DrawerBookmarkFilter {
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
internal data class DrawerSheetInputs(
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
internal data class DrawerSheetDerived(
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
internal data class BookmarksDrawerSheetState(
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
internal data class DrawerFilterChipData(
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
internal data class DrawerToggleActionData(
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
internal data class DrawerBookmarkRowData(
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
internal data class AddBookmarkFormData(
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
    NoxBookmarksDrawerSheet(
        inputs =
            DrawerSheetInputs(
                activeTab = activeTab,
                favorites = favorites,
                bookmarks = bookmarks,
                onOpenUrl = onOpenUrl,
                onOpenAllBookmarks = onOpenAllBookmarks,
                onCloseDrawer = onCloseDrawer,
            ),
    )
}

/** Displays the nox bookmarks drawer sheet with grouped inputs. */
@Composable
internal fun NoxBookmarksDrawerSheet(inputs: DrawerSheetInputs) {
    val state = rememberBookmarksDrawerSheetState(inputs)
    DrawerSheetContent(state)
    if (state.showAddDialog) {
        DrawerSheetAddDialog(state)
    }
}
