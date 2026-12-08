package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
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
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    val focusManager = LocalFocusManager.current

    var selectedFilter by remember { mutableStateOf(DrawerBookmarkFilter.FAVORITES) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val activeUrl = activeTab?.url?.trim().orEmpty()
    val hasWebPage = activeTab != null && !activeTab.isHomepage && activeUrl.isNotBlank()
    val activeBookmark =
        remember(activeUrl, bookmarks) {
            if (activeUrl.isEmpty()) {
                null
            } else {
                bookmarks.firstOrNull { it.url.trim().equals(activeUrl, ignoreCase = true) }
            }
        }
    val isActiveBookmarked = activeBookmark != null
    val isActiveFavorited = activeBookmark?.isFavorite == true

    val sourceList =
        if (selectedFilter == DrawerBookmarkFilter.FAVORITES) {
            favorites
        } else {
            bookmarks
        }
    val displayedList =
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

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        // 1. Nox Drawer Header
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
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
            IconButton(
                onClick = onCloseDrawer,
                modifier =
                    Modifier
                        .size(48.dp)
                        .testTag("drawer_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = colors.muted,
                )
            }
        }

        // 2. Quick Save Card (Active Page + Add Custom URL)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (activeTab != null && !activeTab.isHomepage && activeUrl.isNotBlank()) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            NoxTabFavicon(
                                letter = activeTab.title.firstOrNull()?.toString() ?: "N",
                                favicon = ext.state.tabFavicons[activeTab.id],
                                highlighted = isActiveFavorited,
                                sizeDp = 32,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeTab.title.ifBlank { activeTab.domain },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeTab.domain,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color =
                                    if (isActiveFavorited) {
                                        colors.accentSoft
                                    } else {
                                        colors.softSurface
                                    },
                                border =
                                    BorderStroke(
                                        1.dp,
                                        if (isActiveFavorited) {
                                            colors.accentLabel
                                        } else {
                                            colors.hairline
                                        },
                                    ),
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("drawer_save_active_favorite_button")
                                        .clickable { ext.actions.onToggleActiveFavorite() },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector =
                                            if (isActiveFavorited) {
                                                Icons.Filled.Star
                                            } else {
                                                Icons.Outlined.StarOutline
                                            },
                                        contentDescription = null,
                                        tint =
                                            if (isActiveFavorited) {
                                                colors.accentLabel
                                            } else {
                                                colors.ink
                                            },
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text =
                                            if (isActiveFavorited) {
                                                stringResource(
                                                    R.string.bookmarks_favorited,
                                                )
                                            } else {
                                                stringResource(R.string.bookmarks_favorite)
                                            },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color =
                                            if (isActiveFavorited) {
                                                colors.accentLabel
                                            } else {
                                                colors.ink
                                            },
                                        maxLines = 1,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color =
                                    if (isActiveBookmarked) {
                                        colors.accentSoft
                                    } else {
                                        colors.softSurface
                                    },
                                border =
                                    BorderStroke(
                                        1.dp,
                                        if (isActiveBookmarked) {
                                            colors.accentLabel
                                        } else {
                                            colors.hairline
                                        },
                                    ),
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("drawer_toggle_active_bookmark_button")
                                        .clickable { ext.actions.onToggleActiveBookmark() },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector =
                                            if (isActiveBookmarked) {
                                                Icons.Filled.Bookmark
                                            } else {
                                                Icons.Outlined.BookmarkBorder
                                            },
                                        contentDescription = null,
                                        tint =
                                            if (isActiveBookmarked) {
                                                colors.accentLabel
                                            } else {
                                                colors.ink
                                            },
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text =
                                            if (isActiveBookmarked) {
                                                stringResource(
                                                    R.string.bookmarks_saved,
                                                )
                                            } else {
                                                stringResource(R.string.bookmarks_bookmark)
                                            },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color =
                                            if (isActiveBookmarked) {
                                                colors.accentLabel
                                            } else {
                                                colors.ink
                                            },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { showAddDialog = true },
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.accentDeep,
                        contentColor = Color.White,
                    ),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("drawer_add_url_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.drawer_add_favorite_url),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }

            // 3. Search field
            NoxSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.bookmarks_search_hint),
                inputTestTag = "drawer_search_input",
                clearTestTag = "drawer_search_clear_button",
                clearContentDescription = stringResource(R.string.action_clear_search),
                borderColor =
                    if (searchQuery.isNotBlank()) {
                        colors.accentLabel.copy(
                            alpha = 0.6f,
                        )
                    } else {
                        colors.hairline
                    },
            )

            // 4. Filter Tabs (Favorit / Semua)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DrawerFilterChip(
                    label = stringResource(R.string.bookmarks_filter_favorites, favorites.size),
                    selected = selectedFilter == DrawerBookmarkFilter.FAVORITES,
                    icon = Icons.Filled.Star,
                    onClick = { selectedFilter = DrawerBookmarkFilter.FAVORITES },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("drawer_tab_favorites"),
                )
                DrawerFilterChip(
                    label = stringResource(R.string.bookmarks_filter_all, bookmarks.size),
                    selected = selectedFilter == DrawerBookmarkFilter.ALL,
                    icon = Icons.Outlined.Bookmarks,
                    onClick = { selectedFilter = DrawerBookmarkFilter.ALL },
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("drawer_tab_all"),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = colors.divider)

        // 5. Room-Backed URL List
        LazyColumn(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (displayedList.isEmpty()) {
                item(key = "drawer_empty_state", contentType = "drawer_empty") {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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
                        Text(
                            text =
                                when {
                                    searchQuery.isNotBlank() -> {
                                        stringResource(R.string.bookmarks_no_results)
                                    }

                                    selectedFilter == DrawerBookmarkFilter.FAVORITES -> {
                                        stringResource(
                                            R.string.bookmarks_empty_favorites,
                                        )
                                    }

                                    else -> {
                                        stringResource(R.string.bookmarks_empty_all)
                                    }
                                },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text =
                                if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.bookmarks_empty_hint_search)
                                } else {
                                    stringResource(R.string.bookmarks_empty_hint_default)
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            textAlign = TextAlign.Center,
                        )
                        if (searchQuery.isBlank()) {
                            TextButton(onClick = { showAddDialog = true }) {
                                Text(
                                    text = stringResource(R.string.bookmarks_add_url_now),
                                    color = colors.accentLabel,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            } else {
                items(displayedList, key = { it.id }, contentType = { "bookmark_row" }) { item ->
                    DrawerBookmarkRow(
                        bookmark = item,
                        colors = colors,
                        onClick = {
                            onCloseDrawer()
                            onOpenUrl(item.url, item.title)
                        },
                        onToggleFavorite = {
                            ext.actions.onToggleBookmarkFavorite(item.id, !item.isFavorite)
                        },
                        onDelete = {
                            ext.actions.onDeleteBookmark(item.id)
                        },
                    )
                }
            }
        }

        // 6. Footer -> Open Full Bookmarks Screen
        HorizontalDivider(color = colors.divider)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        onCloseDrawer()
                        onOpenAllBookmarks()
                    }.padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("drawer_manage_all_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
    }

    if (showAddDialog) {
        NoxAddBookmarkDialog(
            initialUrl =
                if (hasWebPage) {
                    activeUrl
                } else {
                    ""
                },
            initialTitle =
                if (hasWebPage) {
                    activeTab?.title.orEmpty()
                } else {
                    ""
                },
            defaultFavorite = true,
            onDismiss = { showAddDialog = false },
            onSave = { title, url, isFav ->
                ext.actions.onSaveManualBookmark(title, url, isFav)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun DrawerFilterChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color =
            if (selected) {
                colors.accentSoft
            } else {
                colors.softSurface
            },
        border =
            BorderStroke(
                width = 1.dp,
                color =
                    if (selected) {
                        colors.accentLabel
                    } else {
                        colors.hairline
                    },
            ),
        modifier =
            modifier
                .height(44.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onClick),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint =
                    if (selected) {
                        colors.accentLabel
                    } else {
                        colors.muted
                    },
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight =
                    if (selected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                color =
                    if (selected) {
                        colors.accentLabel
                    } else {
                        colors.ink
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DrawerBookmarkRow(
    bookmark: BookmarkEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    val cleanUrl =
        remember(bookmark.url) {
            bookmark.url
                .removePrefix("https://")
                .removePrefix("http://")
                .trimEnd('/')
        }
    val itemTags = remember(bookmark.tags) { bookmark.tagList() }

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onClick)
                .testTag("drawer_bookmark_row_${bookmark.id}"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoxFaviconLetter(
                letter = bookmark.title.firstOrNull()?.toString() ?: bookmark.domain.firstOrNull()?.toString() ?: "N",
                highlighted = bookmark.isFavorite,
                sizeDp = 34,
            )
            Spacer(modifier = Modifier.width(12.dp))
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
                    text =
                        if (itemTags.isEmpty()) {
                            cleanUrl
                        } else {
                            "$cleanUrl · ${itemTags.joinToString(
                                ", ",
                            ) { "#$it" }}"
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier =
                    Modifier
                        .size(44.dp)
                        .testTag("drawer_favorite_toggle_${bookmark.id}"),
            ) {
                Icon(
                    imageVector =
                        if (bookmark.isFavorite) {
                            Icons.Filled.Star
                        } else {
                            Icons.Outlined.StarOutline
                        },
                    contentDescription =
                        if (bookmark.isFavorite) {
                            stringResource(
                                R.string.bookmarks_remove_favorite,
                            )
                        } else {
                            stringResource(R.string.bookmarks_make_favorite)
                        },
                    tint =
                        if (bookmark.isFavorite) {
                            colors.accent
                        } else {
                            colors.muted
                        },
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier =
                    Modifier
                        .size(44.dp)
                        .testTag("drawer_delete_${bookmark.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.bookmarks_delete),
                    tint = colors.muted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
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
    var urlInput by remember { mutableStateOf(initialUrl) }
    var titleInput by remember { mutableStateOf(initialTitle) }
    var isFavorite by remember { mutableStateOf(defaultFavorite) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Text(
                text = stringResource(R.string.bookmarks_save_url),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(stringResource(R.string.bookmarks_title_label)) },
                    placeholder = { Text(stringResource(R.string.bookmarks_title_placeholder)) },
                    singleLine = true,
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentLabel,
                            unfocusedBorderColor = colors.hairline,
                            focusedLabelColor = colors.accentLabel,
                            unfocusedLabelColor = colors.muted,
                            focusedTextColor = colors.ink,
                            unfocusedTextColor = colors.ink,
                        ),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("add_bookmark_title_input"),
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(stringResource(R.string.bookmarks_url_label)) },
                    placeholder = { Text(stringResource(R.string.bookmarks_url_placeholder)) },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentLabel,
                            unfocusedBorderColor = colors.hairline,
                            focusedLabelColor = colors.accentLabel,
                            unfocusedLabelColor = colors.muted,
                            focusedTextColor = colors.ink,
                            unfocusedTextColor = colors.ink,
                        ),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("add_bookmark_url_input"),
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { isFavorite = !isFavorite }
                            .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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
                                    colors.accent
                                } else {
                                    colors.muted
                                },
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.bookmarks_mark_favorite),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink,
                        )
                    }
                    NoxToggleSwitch(
                        checked = isFavorite,
                        onCheckedChange = { isFavorite = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(titleInput, urlInput, isFavorite) },
                enabled = urlInput.isNotBlank(),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = colors.accentDeep,
                        contentColor = Color.White,
                    ),
                modifier = Modifier.height(44.dp).testTag("add_bookmark_save_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
                Text(stringResource(R.string.action_cancel), color = colors.muted)
            }
        },
    )
}
