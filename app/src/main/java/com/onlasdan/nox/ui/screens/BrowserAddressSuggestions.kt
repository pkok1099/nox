@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Header text of the suggestions card: the search engine name.
 */
@Composable
internal fun RowScope.AddressSuggestionsHeaderText(editState: AddressEditState, glassColors: NoxColors) {
    Text(
        text =
            stringResource(
                R.string.suggestions_header,
                editState.ext.state.activeSearchEngineName,
            ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = glassColors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Loading indicator of the suggestions header.
 */
@Composable
internal fun AddressSuggestionsLoadingIndicator(glassColors: NoxColors) {
    LoadingIndicator(
        modifier =
            Modifier
                .size(18.dp)
                .testTag("suggestions_loading_indicator"),
        color = glassColors.accentLabel,
    )
}

/**
 * Header of the suggestions card: search icon, engine name and the loading
 * indicator while suggestions load.
 */
@Composable
internal fun AddressSuggestionsHeader(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = glassColors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        AddressSuggestionsHeaderText(editState, glassColors)
        if (editState.isLoadingSuggestions) {
            AddressSuggestionsLoadingIndicator(glassColors)
        }
    }
}

/**
 * Background of a search-query suggestion icon: accented for remote
 * suggestions.
 */
internal fun suggestionQueryIconBackground(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentSoft
    } else {
        colors.softSurface
    }

/**
 * Border color of a search-query suggestion icon: accented for remote
 * suggestions.
 */
internal fun suggestionQueryIconBorderColor(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentLabel.copy(alpha = 0.35f)
    } else {
        colors.hairline
    }

/**
 * Icon of a search-query suggestion: history for past searches, search
 * otherwise.
 */
internal fun suggestionQueryIconImage(sourceLabel: String): ImageVector =
    if (sourceLabel == "Riwayat cari") {
        Icons.Outlined.History
    } else {
        Icons.Default.Search
    }

/**
 * Tint of a search-query suggestion icon: accented for remote suggestions.
 */
internal fun suggestionQueryIconTint(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentLabel
    } else {
        colors.muted
    }

/**
 * Icon of a search-query suggestion.
 */
@Composable
internal fun AddressSuggestionQueryIcon(item: SuggestionItem, glassColors: NoxColors) {
    Box(
        modifier =
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(suggestionQueryIconBackground(item.isRemoteSuggestion, glassColors))
                .border(
                    width = 1.dp,
                    color = suggestionQueryIconBorderColor(item.isRemoteSuggestion, glassColors),
                    shape = RoundedCornerShape(4.dp),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = suggestionQueryIconImage(item.sourceLabel),
            contentDescription = null,
            tint = suggestionQueryIconTint(item.isRemoteSuggestion, glassColors),
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Icon of a suggestion row: query icon for searches, favicon otherwise.
 */
@Composable
internal fun AddressSuggestionIcon(item: SuggestionItem, glassColors: NoxColors) {
    if (item.isSearchQuery) {
        AddressSuggestionQueryIcon(item, glassColors)
    } else {
        NoxFaviconLetter(
            letter = item.title.firstOrNull()?.toString() ?: "S",
            highlighted = item.existingTabId != null,
        )
    }
}

/**
 * Title and domain of a suggestion row, with the query match highlighted.
 */
@Composable
internal fun RowScope.AddressSuggestionTexts(
    item: SuggestionItem,
    editState: AddressEditState,
    glassColors: NoxColors,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text =
                buildHighlightedSuggestion(
                    text = item.title,
                    query = editState.trimmedQuery,
                    colors = SuggestionHighlightColors(highlight = glassColors.accentLabel, normal = glassColors.ink),
                ),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${item.domain} · ${item.sourceLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = glassColors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
