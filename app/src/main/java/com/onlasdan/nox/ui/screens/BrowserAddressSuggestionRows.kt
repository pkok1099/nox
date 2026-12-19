package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Fill-query button of a suggestion row: fills the field with the query.
 */
@Composable
internal fun AddressSuggestionFillButton(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
) {
    val glassColors = LocalNoxColors.current
    IconButton(
        onClick = { editState.fillQuery(item) },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("suggestion_fill_$idx"),
    ) {
        Icon(
            imageVector = Icons.Outlined.NorthWest,
            contentDescription =
                stringResource(
                    R.string.suggestions_fill_query,
                ),
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Open-in-new-tab button of a suggestion row.
 */
@Composable
internal fun AddressSuggestionNewTabButton(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
) {
    val glassColors = LocalNoxColors.current
    IconButton(
        onClick = { editState.finishAndOpenSuggestion(item, true) },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("suggestion_new_tab_$idx"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = stringResource(R.string.browser_open_in_new_tab),
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Modifier of a suggestion row: opens the suggestion on tap.
 */
internal fun Modifier.suggestionRowModifier(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
): Modifier =
    fillMaxWidth()
        .heightIn(min = 52.dp)
        .testTag("suggestion_row_$idx")
        .clickable { editState.finishAndOpenSuggestion(item, false) }
        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)

/**
 * One suggestion row: icon, texts and the fill or open-in-new-tab button.
 */
@Composable
internal fun AddressSuggestionRow(
    editState: AddressEditState,
    glassColors: NoxColors,
    indexedItem: IndexedValue<SuggestionItem>,
) {
    val item = indexedItem.value
    val idx = indexedItem.index
    Row(
        modifier = Modifier.suggestionRowModifier(editState, item, idx),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AddressSuggestionIcon(item, glassColors)
        AddressSuggestionTexts(item, editState, glassColors)
        if (item.isSearchQuery && !item.queryText.isNullOrBlank()) {
            AddressSuggestionFillButton(editState, item, idx)
        } else {
            AddressSuggestionNewTabButton(editState, item, idx)
        }
    }
}

/**
 * Suggestions card of the address edit dropdown.
 */
@Composable
internal fun AddressSuggestionsCard(editState: AddressEditState, glassColors: NoxColors) {
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = Modifier.addressCardBoxModifier("address_suggestions_card")) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (editState.trimmedQuery.isNotEmpty()) {
                AddressSuggestionsHeader(editState, glassColors)
                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
            }
            editState.suggestions.forEachIndexed { idx, item ->
                AddressSuggestionRow(editState, glassColors, IndexedValue(idx, item))
                if (idx < editState.suggestions.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                }
            }
        }
    }
}

/**
 * Highlight and normal colors of a highlighted suggestion.
 */
internal data class SuggestionHighlightColors(
    val highlight: Color,
    val normal: Color,
)

/**
 * Finds the query match in a suggestion text, or null when there is none.
 */
internal fun findSuggestionMatch(text: String, query: String): IntRange? {
    val matchIdx =
        if (query.isBlank()) {
            -1
        } else {
            text.indexOf(query, ignoreCase = true)
        }
    return if (matchIdx < 0) {
        null
    } else {
        matchIdx until matchIdx + query.length
    }
}

/**
 * Builds a suggestion text with the matched range highlighted in bold.
 */
internal fun buildHighlightedMatch(
    text: String,
    match: IntRange,
    colors: SuggestionHighlightColors,
): AnnotatedString =
    buildAnnotatedString {
        if (match.first > 0) {
            withStyle(SpanStyle(color = colors.normal, fontWeight = FontWeight.Normal)) {
                append(text.substring(0, match.first))
            }
        }
        withStyle(SpanStyle(color = colors.highlight, fontWeight = FontWeight.Bold)) {
            append(text.substring(match))
        }
        if (match.last + 1 < text.length) {
            withStyle(SpanStyle(color = colors.normal, fontWeight = FontWeight.Normal)) {
                append(text.substring(match.last + 1))
            }
        }
    }

/**
 * Builds a suggestion text with the query match highlighted, or the plain
 * text when there is no match.
 */
internal fun buildHighlightedSuggestion(
    text: String,
    query: String,
    colors: SuggestionHighlightColors,
): AnnotatedString {
    val match = findSuggestionMatch(text, query)
    if (match == null) {
        return AnnotatedString(text, spanStyle = SpanStyle(color = colors.normal))
    }
    return buildHighlightedMatch(text, match, colors)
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
