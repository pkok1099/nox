@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays one history section header.
 */
@Composable
internal fun HistorySectionHeader(sectionLabel: String, count: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sectionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = colors.muted,
        )
    }
}

/**
 * Displays one history list item.
 */
@Composable
internal fun HistoryListItem(item: HistoryEntity, state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    val cleanDisplayUrl = historyItemCleanUrl(item)
    val initial = historyItemInitial(item)
    NoxRowItem(
        title = item.title,
        subtitle = cleanDisplayUrl,
        leadingLetter = initial,
        onClick = { state.onOpenHistory(item.url, item.title) },
        colors = colors,
        modifier = Modifier.testTag("history_item_${item.id}"),
        content = {
            HistoryListItemTrailing(item, state)
        },
    )
}

/**
 * Returns the display URL of one history item.
 */
private fun historyItemCleanUrl(item: HistoryEntity): String =
    item.url
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
        .ifBlank { item.domain }

/**
 * Returns the leading letter of one history item.
 */
private fun historyItemInitial(item: HistoryEntity): String =
    item.domain
        .removePrefix("www.")
        .firstOrNull()
        ?.uppercase()
        ?: "H"

/**
 * Displays the trailing content of one history list item.
 */
@Composable
private fun HistoryListItemTrailing(item: HistoryEntity, state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = UrlHelper.formatTimestamp(item.visitedAt, stringResource(R.string.data_history_yesterday)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
        )
        IconButton(
            onClick = { state.onDeleteHistoryItem(item.id) },
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("history_delete_${item.id}"),
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.data_history_delete_entry),
                tint = colors.muted,
            )
        }
    }
}
