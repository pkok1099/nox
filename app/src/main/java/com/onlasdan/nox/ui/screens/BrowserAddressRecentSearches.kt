package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Active page card of the address edit dropdown: favicon, title, URL and
 * actions for the currently loaded page.
 */
@Composable
internal fun AddressActivePageCard(editState: AddressEditState, glassColors: NoxColors) {
    val activeTab = editState.activeTab ?: return
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = Modifier.addressCardBoxModifier("address_active_page_card")) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AddressActivePageFavicon(activeTab)
            AddressActivePageTitle(activeTab, glassColors)
            AddressActivePageActions(editState, activeTab, glassColors)
        }
    }
}

/**
 * Clear-all button of the recent searches header.
 */
@Composable
internal fun AddressClearSearchHistoryButton(editState: AddressEditState, glassColors: NoxColors) {
    val label = stringResource(R.string.action_clear_all)
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.clear_search_history_confirm_title),
                message = stringResource(R.string.clear_search_history_confirm_message),
                confirmLabel = stringResource(R.string.action_clear),
                confirmTestTag = "confirm_clear_search_history_button",
                onConfirm = editState.ext.actions.onClearSearchHistory,
            ),
        trigger = { onClick ->
            TextButton(
                onClick = onClick,
                modifier = Modifier.heightIn(min = 44.dp).testTag("clear_search_history_button"),
            ) {
                Text(text = label, color = glassColors.accentLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

/**
 * Header of the recent searches card: title and clear-all button.
 */
@Composable
internal fun AddressRecentSearchesHeader(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.recent_searches_title),
            style = MaterialTheme.typography.labelLarge,
            color = glassColors.muted,
            modifier = Modifier.weight(1f),
        )
        AddressClearSearchHistoryButton(editState, glassColors)
    }
}

/**
 * Modifier of a recent search row: submits the query on tap.
 */
internal fun Modifier.recentSearchRowModifier(editState: AddressEditState, entry: SearchHistoryEntity): Modifier =
    fillMaxWidth()
        .clickable {
            editState.finishEditing()
            editState.ext.actions.onSubmitSearchQuery(entry.query)
        }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
        .testTag("recent_search_row")

/**
 * Delete button of a recent search row.
 */
@Composable
internal fun AddressRecentSearchDeleteButton(
    editState: AddressEditState,
    glassColors: NoxColors,
    entry: SearchHistoryEntity,
) {
    IconButton(
        onClick = { editState.ext.actions.onDeleteSearchHistoryItem(entry.id) },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("delete_search_history_item"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription =
                stringResource(
                    R.string.action_clear_search,
                ),
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * One recent search row: history icon, query text and delete button.
 */
@Composable
internal fun AddressRecentSearchRow(
    editState: AddressEditState,
    glassColors: NoxColors,
    entry: SearchHistoryEntity,
) {
    Row(
        modifier = Modifier.recentSearchRowModifier(editState, entry),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = entry.query,
            style = MaterialTheme.typography.bodyLarge,
            color = glassColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AddressRecentSearchDeleteButton(editState, glassColors, entry)
    }
}

/**
 * Recent searches card of the address edit dropdown.
 */
@Composable
internal fun AddressRecentSearchesCard(editState: AddressEditState, glassColors: NoxColors) {
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = Modifier.addressCardBoxModifier("recent_searches_card")) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AddressRecentSearchesHeader(editState, glassColors)
            HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
            editState.recentSearches.forEachIndexed { idx, entry ->
                AddressRecentSearchRow(editState, glassColors, entry)
                if (idx < editState.recentSearches.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                }
            }
        }
    }
}

/**
 * Copy, share and edit-URL actions of the active page card.
 */
@Composable
internal fun AddressActivePageActions(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AddressActivePageCopyButton(editState, activeTab, glassColors)
        AddressActivePageShareButton(editState, glassColors)
        AddressActivePageEditUrlButton(editState, activeTab, glassColors)
    }
}
