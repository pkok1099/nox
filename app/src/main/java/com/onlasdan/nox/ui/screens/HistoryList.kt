@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the history pull-to-refresh list.
 */
@Composable
internal fun ColumnScope.HistoryList(state: HistoryScreenState) {
    val ext = LocalExtendedFeatures.current
    val refreshLabel = stringResource(R.string.history_title)
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData(refreshLabel) },
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .testTag("history_pull_refresh"),
    ) {
        HistoryListContent(state)
    }
}

/**
 * Displays the history list content.
 */
@Composable
private fun HistoryListContent(state: HistoryScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        if (state.displayedHistory.isEmpty()) {
            item {
                HistoryEmptyList(state)
            }
        } else {
            historyListSections(state)
        }
    }
}

/**
 * Displays the grouped history sections in the list.
 */
private fun LazyListScope.historyListSections(state: HistoryScreenState) {
    state.groupedHistory.forEach { (sectionLabel, entries) ->
        item(key = "section_$sectionLabel", contentType = "history_section") {
            HistorySectionHeader(sectionLabel, entries.size)
        }
        items(entries, key = { it.id }, contentType = { "history_item" }) { item ->
            HistoryListItem(item, state)
        }
    }
}

/**
 * Displays the history empty state.
 */
@Composable
private fun HistoryEmptyList(state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.historyEmptyColumnModifier(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = historyEmptyTitleText(state.history.isEmpty()),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = historyEmptyHintText(state.history.isEmpty(), state.searchQuery),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
        HistoryEmptyClearButton(state)
    }
}

/**
 * Returns the column modifier for the history empty state.
 */
private fun Modifier.historyEmptyColumnModifier(): Modifier =
    fillMaxWidth()
        .padding(vertical = 48.dp)

/**
 * Returns the history empty state title.
 */
@Composable
private fun historyEmptyTitleText(isEmpty: Boolean): String =
    if (isEmpty) {
        stringResource(R.string.history_empty_title)
    } else {
        stringResource(R.string.history_no_results_title)
    }

/**
 * Returns the history empty state hint.
 */
@Composable
private fun historyEmptyHintText(isEmpty: Boolean, searchQuery: String): String =
    if (isEmpty) {
        stringResource(R.string.history_empty_hint)
    } else {
        stringResource(R.string.history_no_match, searchQuery.trim())
    }

/**
 * Displays the history empty state clear button.
 */
@Composable
private fun HistoryEmptyClearButton(state: HistoryScreenState) {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    if (state.searchQuery.isNotBlank()) {
        TextButton(onClick = { ext.actions.onUpdateHistorySearchQuery("") }) {
            Text(stringResource(R.string.action_clear_search), color = colors.accentLabel)
        }
    }
}
