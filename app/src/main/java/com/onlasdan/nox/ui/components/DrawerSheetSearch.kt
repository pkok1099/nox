package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Displays the drawer add url button. */
@Composable
internal fun DrawerAddUrlButton(onClick: () -> Unit) {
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
internal fun DrawerSearchField(state: BookmarksDrawerSheetState) {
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
internal fun DrawerFilterRow(state: BookmarksDrawerSheetState) {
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
