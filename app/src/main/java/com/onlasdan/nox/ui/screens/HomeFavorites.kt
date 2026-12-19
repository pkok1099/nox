package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Bounds of the favorite icon width on the homepage. These differ from the
 * customization preview bounds (28–42px): the homepage historically clamps
 * the width to 32–44px.
 */
private const val HOME_FAVORITE_WIDTH_MIN_PX = 32

private const val HOME_FAVORITE_WIDTH_MAX_PX = 44

/**
 * Displays the delete button for one homepage recent search row.
 */
@Composable
internal fun HomeDeleteSearchHistoryButton(item: SearchHistoryEntity, interactionsEnabled: Boolean) {
    val homeColors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    IconButton(
        onClick = { ext.actions.onDeleteSearchHistoryItem(item.id) },
        enabled = interactionsEnabled,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.action_clear_search),
            tint = homeColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Displays the homepage favorites section.
 */
@Composable
internal fun HomeFavorites(state: HomepageContentState) {
    Spacer(modifier = Modifier.height(24.dp))
    HomeFavoritesHeader(state)
    Spacer(modifier = Modifier.height(4.dp))
    val homeColors = LocalNoxColors.current
    if (state.favorites.isEmpty()) {
        Text(
            text = stringResource(R.string.browser_home_favorites_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
        )
    } else {
        HomeFavoriteChips(state)
    }
}

/**
 * Displays the homepage favorites section header.
 */
@Composable
private fun HomeFavoritesHeader(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.section_favorites),
            style = MaterialTheme.typography.labelLarge,
            color = homeColors.muted,
            modifier = Modifier.weight(1f),
        )
        HomeFavoritesDrawerLink(state)
    }
}

/**
 * Displays the homepage favorites drawer link.
 */
@Composable
private fun HomeFavoritesDrawerLink(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    TextButton(
        onClick = state.onOpenDrawer,
        enabled = state.interactionsEnabled,
        modifier = Modifier.testTag("home_favorites_drawer_link"),
    ) {
        Text(
            text = stringResource(R.string.browser_home_drawer_link),
            color = homeColors.accentLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the homepage favorite chips row.
 */
@Composable
private fun HomeFavoriteChips(state: HomepageContentState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.favorites.take(MAX_HOME_FAVORITES).forEach { fav ->
            HomeFavoriteChip(fav, state)
        }
    }
}

/**
 * Displays one homepage favorite chip.
 */
@Composable
private fun RowScope.HomeFavoriteChip(fav: BookmarkEntity, state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    val favCorner = (custom.favoriteCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * FAVORITE_CORNER_RADIUS_FACTOR).dp
    Surface(
        modifier =
            Modifier
                .weight(1f)
                .testTag("home_favorite_chip")
                .clickable(enabled = state.interactionsEnabled) { state.onOpenUrl(fav.url, fav.title) },
        shape = RoundedCornerShape(favCorner),
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
    ) {
        HomeFavoriteChipContent(fav, state)
    }
}

/**
 * Displays the content of one homepage favorite chip.
 */
@Composable
private fun HomeFavoriteChipContent(fav: BookmarkEntity, state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    Column(
        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeFavoriteFavicon(fav, custom)
        Text(
            text = fav.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = homeColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Displays the favicon letter of one homepage favorite chip.
 */
@Composable
private fun HomeFavoriteFavicon(fav: BookmarkEntity, custom: CustomizationSettings) {
    NoxFaviconLetter(
        letter =
            fav.title.firstOrNull()?.toString()
                ?: fav.domain.firstOrNull()?.toString()
                ?: "N",
        sizeDp =
            custom.favoriteWidthPx.coerceIn(
                HOME_FAVORITE_WIDTH_MIN_PX,
                HOME_FAVORITE_WIDTH_MAX_PX,
            ),
    )
}
