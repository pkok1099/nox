@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the search bar preview.
 */
@Composable
internal fun CustomizationPreviewSearchBar(state: CustomizationScreenState) {
    if (state.customization.searchPartShow) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = customizationPreviewSearchShape(state.customization.searchCornerRadiusPercent),
            color = state.previewColors.surface,
            border =
                customizationPreviewSearchBorder(
                    state.customization.searchBorderWidthPx,
                    state.previewColors.hairline,
                ),
        ) {
            CustomizationPreviewSearchRow(state.previewColors)
        }
    }
}

/**
 * Displays the search bar preview row.
 */
@Composable
private fun CustomizationPreviewSearchRow(previewColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CustomizationPreviewSearchIcon(previewColors)
        Text(
            text = stringResource(R.string.search_hint),
            fontSize = 13.sp,
            color = previewColors.muted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Displays the search bar preview icon.
 */
@Composable
private fun CustomizationPreviewSearchIcon(previewColors: NoxColors) {
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = previewColors.muted,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Returns the preview search bar shape.
 */
private fun customizationPreviewSearchShape(searchCornerRadiusPercent: Int): Shape =
    RoundedCornerShape(
        (
            searchCornerRadiusPercent *
                SEARCH_CORNER_RADIUS_FACTOR
        ).dp,
    )

/**
 * Returns the preview search bar border.
 */
private fun customizationPreviewSearchBorder(searchBorderWidthPx: Int, hairline: Color): BorderStroke =
    BorderStroke(
        searchBorderWidthPx.coerceIn(MIN_BORDER_WIDTH_PX, MAX_BORDER_WIDTH_PX).dp,
        hairline,
    )

/**
 * Displays the favorites preview row.
 */
@Composable
internal fun CustomizationPreviewFavorites(state: CustomizationScreenState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("W", "G", "M", "K").forEach { letter ->
            CustomizationPreviewFavoriteChip(letter, state)
        }
    }
}

/**
 * Displays one favorites preview chip.
 */
@Composable
private fun CustomizationPreviewFavoriteChip(letter: String, state: CustomizationScreenState) {
    Surface(
        modifier = Modifier.size(customizationPreviewFavoriteSize(state.customization.favoriteWidthPx)),
        shape = customizationPreviewFavoriteShape(state.customization.favoriteCornerRadiusPercent),
        color = state.previewColors.surface,
        border = BorderStroke(1.dp, state.previewColors.hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                letter,
                fontWeight = FontWeight.Bold,
                color = state.previewColors.ink,
                fontSize = 13.sp,
            )
        }
    }
}

/**
 * Returns the preview favorites chip size.
 */
private fun customizationPreviewFavoriteSize(favoriteWidthPx: Int): Dp =
    favoriteWidthPx
        .coerceIn(
            PREVIEW_MIN_FAVORITE_WIDTH_PX,
            PREVIEW_MAX_FAVORITE_WIDTH_PX,
        ).dp

/**
 * Returns the preview favorites chip shape.
 */
private fun customizationPreviewFavoriteShape(favoriteCornerRadiusPercent: Int): Shape =
    RoundedCornerShape(
        (
            favoriteCornerRadiusPercent *
                FAVORITE_CORNER_RADIUS_FACTOR
        ).dp,
    )
