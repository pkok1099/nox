package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the homepage recent history section.
 */
@Composable
internal fun HomeRecentHistory(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.section_recent),
        style = MaterialTheme.typography.labelLarge,
        color = homeColors.muted,
    )
    Spacer(modifier = Modifier.height(8.dp))
    if (state.recentHistory.isEmpty()) {
        Text(
            text = stringResource(R.string.history_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    } else {
        state.recentHistory.take(2).forEach { item ->
            HomeRecentHistoryItem(item, state)
        }
    }
}

/**
 * Displays one homepage recent history row.
 */
@Composable
private fun HomeRecentHistoryItem(item: HistoryEntity, state: HomepageContentState) {
    NoxRowItem(
        title = item.title,
        subtitle = item.domain,
        value = UrlHelper.formatTimestamp(item.visitedAt, stringResource(R.string.data_history_yesterday)),
        onClick = { state.onOpenUrl(item.url, item.title) },
        enabled = state.interactionsEnabled,
    )
}

/**
 * Displays the homepage other section.
 */
@Composable
internal fun ColumnScope.HomeOtherSection(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.section_other),
        style = MaterialTheme.typography.labelLarge,
        color = homeColors.muted,
    )
    Spacer(modifier = Modifier.height(4.dp))
    HomeOtherRows(state)
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        text = "com.onlasdan.nox",
        fontSize = 12.sp,
        color = homeColors.muted,
        modifier = Modifier.align(Alignment.CenterHorizontally),
    )
}

/**
 * Displays the homepage other section rows.
 */
@Composable
private fun HomeOtherRows(state: HomepageContentState) {
    NoxRowItem(
        title = stringResource(R.string.action_open_incognito),
        leadingIcon = Icons.Outlined.VisibilityOff,
        onClick = state.onOpenIncognito,
        modifier = Modifier.testTag("home_open_incognito"),
        enabled = state.interactionsEnabled,
    )
    NoxRowItem(
        title = stringResource(R.string.action_view_downloads),
        leadingIcon = Icons.Outlined.Download,
        onClick = state.onOpenDownloads,
        modifier = Modifier.testTag("home_open_downloads"),
        enabled = state.interactionsEnabled,
    )
    NoxRowItem(
        title = stringResource(R.string.action_settings),
        leadingIcon = Icons.Outlined.Settings,
        onClick = state.onOpenSettings,
        modifier = Modifier.testTag("home_open_settings"),
        enabled = state.interactionsEnabled,
    )
}
