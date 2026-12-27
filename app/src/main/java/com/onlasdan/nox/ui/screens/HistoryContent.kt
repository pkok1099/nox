@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [HistoryScreen]. */
internal data class HistoryScreenArgs(
    val history: List<HistoryEntity>,
    val onBack: () -> Unit,
    val onOpenHistory: (String, String) -> Unit,
    val onDeleteHistoryItem: (Long) -> Unit,
    val onClearAllHistory: () -> Unit,
    val onExportHistoryJsonUri: ((android.net.Uri) -> Unit)? = null,
    val onExportHistoryCsvUri: ((android.net.Uri) -> Unit)? = null,
    val onImportHistoryUri: ((android.net.Uri) -> Unit)? = null,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Launchers for the JSON and CSV history export documents. */
internal data class HistoryExportLaunchers(
    val json: ActivityResultLauncher<String>,
    val csv: ActivityResultLauncher<String>,
)

/** Implementation of [HistoryScreen]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryScreenImpl(args: HistoryScreenArgs) {
    val ext = LocalExtendedFeatures.current
    val displayedHistory = resolveDisplayedHistory(args, ext.state.historySearchQuery, ext.state.searchedHistory)
    val exportLaunchers = rememberHistoryExportLaunchers(args.onExportHistoryJsonUri, args.onExportHistoryCsvUri)
    val state =
        HistoryScreenState(
            history = args.history,
            searchQuery = ext.state.historySearchQuery,
            displayedHistory = displayedHistory,
            groupedHistory = rememberGroupedHistory(displayedHistory),
            onBack = args.onBack,
            onOpenHistory = args.onOpenHistory,
            onDeleteHistoryItem = args.onDeleteHistoryItem,
            onClearAllHistory = args.onClearAllHistory,
            onQueryChange = ext.actions.onUpdateHistorySearchQuery,
            jsonExportLauncher = exportLaunchers.json,
            csvExportLauncher = exportLaunchers.csv,
            showExportAction = args.onExportHistoryJsonUri != null || args.onExportHistoryCsvUri != null,
            importLauncher = rememberHistoryImportLauncher(args.onImportHistoryUri),
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    HistoryContent(state)
}

/**
 * State shared by the history screen sections.
 */
internal data class HistoryScreenState(
    val history: List<HistoryEntity>,
    val searchQuery: String,
    val displayedHistory: List<HistoryEntity>,
    val groupedHistory: List<Pair<String, List<HistoryEntity>>>,
    val onBack: () -> Unit,
    val onOpenHistory: (String, String) -> Unit,
    val onDeleteHistoryItem: (Long) -> Unit,
    val onClearAllHistory: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val jsonExportLauncher: ActivityResultLauncher<String>,
    val csvExportLauncher: ActivityResultLauncher<String>,
    val showExportAction: Boolean,
    val importLauncher: ActivityResultLauncher<Array<String>>?,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/** Resolves the history rows shown for [searchQuery]. */
private fun resolveDisplayedHistory(
    args: HistoryScreenArgs,
    searchQuery: String,
    searchedHistory: List<HistoryEntity>,
): List<HistoryEntity> =
    if (searchQuery.isBlank()) {
        args.history
    } else {
        searchedHistory
    }

/**
 * Displays the history screen content.
 */
@Composable
private fun HistoryContent(state: HistoryScreenState) {
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.dataScreenColumnModifier(state.inSheet, LocalNoxColors.current),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.history_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            content = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HistoryImportAction(state)
                    HistoryExportAction(state)
                    HistoryClearAction(state.onClearAllHistory)
                }
            },
        )
        HistorySearchField(state.searchQuery, state.onQueryChange)
        HistoryList(state)
    }
}

/**
 * Returns the start of today, yesterday and last week for the given time.
 */
private fun historyDayStarts(now: Long): Triple<Long, Long, Long> {
    val oneDayMs = ONE_DAY_MS
    val cal =
        java.util.Calendar.getInstance().apply {
            timeInMillis = now
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
    val todayStart = cal.timeInMillis
    val yesterdayStart = todayStart - oneDayMs
    val lastWeekStart = todayStart - (DAYS_PER_WEEK * oneDayMs)
    return Triple(todayStart, yesterdayStart, lastWeekStart)
}

/**
 * Remembers the history grouped by time bucket.
 */
@Composable
private fun rememberGroupedHistory(displayedHistory: List<HistoryEntity>): List<Pair<String, List<HistoryEntity>>> {
    val bucketLabels =
        mapOf(
            R.string.data_history_today to stringResource(R.string.data_history_today),
            R.string.data_history_yesterday to stringResource(R.string.data_history_yesterday),
            R.string.data_history_last_week to stringResource(R.string.data_history_last_week),
            R.string.data_history_older to stringResource(R.string.data_history_older),
        )
    val groupedHistory =
        remember(displayedHistory, bucketLabels) {
            val now = System.currentTimeMillis()
            val dayStarts = historyDayStarts(now)

            val buckets = linkedMapOf<String, MutableList<HistoryEntity>>()
            for (item in displayedHistory) {
                val label = bucketLabels.getValue(historyBucketLabelRes(item.visitedAt, dayStarts))
                buckets.getOrPut(label) { mutableListOf() }.add(item)
            }
            buckets.entries.map { it.key to it.value.toList() }
        }
    return groupedHistory
}

/**
 * Displays the history clear action.
 */
@Composable
private fun HistoryClearAction(onClearAllHistory: () -> Unit) {
    val colors = LocalNoxColors.current
    val label = stringResource(R.string.action_clear)
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.clear_history_confirm_title),
                message = stringResource(R.string.clear_history_confirm_message),
                confirmLabel = label,
                confirmTestTag = "confirm_clear_history_button",
                onConfirm = onClearAllHistory,
            ),
        trigger = { onClick ->
            TextButton(onClick = onClick, modifier = Modifier.testTag("history_clear_button")) {
                Text(text = label, color = colors.accentLabel, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

/**
 * Displays the history search field.
 */
@Composable
private fun ColumnScope.HistorySearchField(searchQuery: String, onQueryChange: (String) -> Unit) {
    val colors = LocalNoxColors.current
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.data_history_search_placeholder), color = colors.muted) },
        leadingIcon = { HistorySearchLeadingIcon() },
        trailingIcon = historySearchTrailingIcon(searchQuery, onQueryChange),
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        colors = historySearchFieldColors(colors),
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("history_search_input"),
    )
}

/**
 * Returns the clear icon of the history search field, or null when the query is empty.
 */
private fun historySearchTrailingIcon(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
): (@Composable () -> Unit)? =
    if (searchQuery.isNotEmpty()) {
        { HistorySearchClearIcon { onQueryChange("") } }
    } else {
        null
    }
