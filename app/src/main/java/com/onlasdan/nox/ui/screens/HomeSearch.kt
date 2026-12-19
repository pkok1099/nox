package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the homepage search bar.
 */
@Composable
internal fun HomeSearchBar(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    if (!custom.searchPartShow) {
        return
    }
    val searchCorner = (custom.searchCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * SEARCH_CORNER_RADIUS_FACTOR).dp
    val searchSurface =
        if (custom.searchBarStyle == "Filled") {
            homeColors.softSurface
        } else {
            homeColors.surface
        }
    Spacer(modifier = Modifier.height(24.dp))
    HomeSearchBarSurface(state, searchCorner, searchSurface)
}

/**
 * Displays the homepage search bar surface.
 */
@Composable
private fun HomeSearchBarSurface(
    state: HomepageContentState,
    searchCorner: Dp,
    searchSurface: Color,
) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("home_search_bar")
                .clickable(enabled = state.interactionsEnabled, onClick = state.onSearchClick),
        shape = RoundedCornerShape(searchCorner),
        color = searchSurface,
        border = searchBarBorder(custom, homeColors),
        shadowElevation = 2.dp,
    ) {
        HomeSearchBarRow()
    }
}

/**
 * Builds the homepage search bar border.
 */
private fun searchBarBorder(custom: CustomizationSettings, colors: NoxColors): BorderStroke =
    BorderStroke(
        width =
            custom.searchBorderWidthPx
                .coerceIn(
                    MIN_BORDER_WIDTH_PX,
                    MAX_BORDER_WIDTH_PX,
                ).dp,
        color = colors.hairline,
    )

/**
 * Displays the homepage search bar row content.
 */
@Composable
private fun HomeSearchBarRow() {
    val homeColors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.browser_search),
            tint = homeColors.muted,
            modifier = Modifier.size(18.dp),
        )
        HomeSearchHintText()
    }
}

/**
 * Displays the homepage search bar hint text.
 */
@Composable
private fun RowScope.HomeSearchHintText() {
    Text(
        text = stringResource(R.string.search_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = LocalNoxColors.current.muted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Displays the homepage recent searches section.
 */
@Composable
internal fun HomeRecentSearches(state: HomepageContentState) {
    val ext = LocalExtendedFeatures.current
    val recentSearches = ext.state.searchHistory.take(MAX_HOME_RECENT_SEARCHES)
    if (recentSearches.isEmpty()) {
        return
    }
    Spacer(modifier = Modifier.height(16.dp))
    HomeRecentSearchesHeader(state)
    recentSearches.forEach { item ->
        HomeRecentSearchItem(item, state.interactionsEnabled)
    }
}

/**
 * Displays the homepage recent searches section header.
 */
@Composable
private fun HomeRecentSearchesHeader(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("home_recent_searches_section"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.recent_searches_title),
            style = MaterialTheme.typography.labelLarge,
            color = homeColors.muted,
            modifier = Modifier.weight(1f),
        )
        HomeClearSearchHistoryButton(state)
    }
}

/**
 * Displays the clear button for the homepage recent searches.
 */
@Composable
private fun HomeClearSearchHistoryButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val label = stringResource(R.string.action_clear)
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.clear_search_history_confirm_title),
                message = stringResource(R.string.clear_search_history_confirm_message),
                confirmLabel = label,
                confirmTestTag = "confirm_clear_search_history_button",
                onConfirm = LocalExtendedFeatures.current.actions.onClearSearchHistory,
            ),
        trigger = { onClick ->
            TextButton(
                onClick = onClick,
                enabled = state.interactionsEnabled,
                modifier = Modifier.testTag("home_clear_search_history"),
            ) {
                Text(text = label, color = homeColors.accentLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

/**
 * Displays one homepage recent search row.
 */
@Composable
private fun HomeRecentSearchItem(item: SearchHistoryEntity, interactionsEnabled: Boolean) {
    val ext = LocalExtendedFeatures.current
    NoxRowItem(
        title = item.query,
        leadingIcon = Icons.Outlined.History,
        showChevron = false,
        enabled = interactionsEnabled,
        onClick = { ext.actions.onSubmitSearchQuery(item.query) },
        content = {
            HomeDeleteSearchHistoryButton(item, interactionsEnabled)
        },
    )
}
