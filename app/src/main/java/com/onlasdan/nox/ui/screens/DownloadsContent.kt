@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.screens

import android.app.DownloadManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the downloads screen content.
 */
@Composable
internal fun DownloadsContent(state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    val args = state.args
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    Column(
        modifier = Modifier.dataScreenColumnModifier(args.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = args.inSheet,
            title = stringResource(R.string.downloads_title),
            onBack = args.onBack,
            onCloseSheet = args.onCloseSheet,
            content = { DownloadsHeaderActions(state) },
        )
        DownloadsList(state)
    }
    DownloadsDeleteDialog(state)
}

/**
 * Displays the downloads header actions.
 */
@Composable
private fun DownloadsHeaderActions(state: DownloadsScreenState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DownloadsSysAction()
        if (state.args.downloads.isNotEmpty()) {
            DownloadsClearAction(state.args.onClearDownloads)
        }
    }
}

/**
 * Displays the downloads system action.
 */
@Composable
private fun DownloadsSysAction() {
    val colors = LocalNoxColors.current
    val context = LocalContext.current
    TextButton(
        onClick = {
            try {
                val intent =
                    Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            } catch (_: Throwable) {
            }
        },
    ) {
        Text(
            stringResource(R.string.data_downloads_system),
            color = colors.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the downloads list.
 */
@Composable
private fun ColumnScope.DownloadsList(state: DownloadsScreenState) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        DownloadsLocationText(state.args.settings.downloadLocation)
        DownloadsSearchField(state)
        DownloadsSortControl(state)
        DownloadsRefreshList(state)
    }
}

/**
 * Displays the download location line of the downloads screen.
 */
@Composable
private fun DownloadsLocationText(location: String) {
    val colors = LocalNoxColors.current
    val locationRes = downloadLocationLabelRes(location)
    val locationLabel =
        if (locationRes != null) {
            stringResource(locationRes)
        } else {
            location
        }
    Text(
        text = stringResource(R.string.data_downloads_location, locationLabel),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/**
 * Displays the downloads pull-to-refresh list.
 */
@Composable
private fun ColumnScope.DownloadsRefreshList(state: DownloadsScreenState) {
    val ext = LocalExtendedFeatures.current
    val refreshLabel = stringResource(R.string.downloads_title)
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData(refreshLabel) },
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("downloads_pull_refresh"),
    ) {
        DownloadsListContent(state)
    }
}

/**
 * Displays the downloads list content.
 */
@Composable
private fun DownloadsListContent(state: DownloadsScreenState) {
    val args = state.args
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (args.downloads.isEmpty()) {
            item {
                DownloadsEmptyList()
            }
        } else if (state.displayedDownloads.isEmpty()) {
            item {
                DownloadsNoResults()
            }
        } else {
            items(state.displayedDownloads, key = { it.id }, contentType = { "download_item" }) { dl ->
                DownloadsListItem(dl, state)
            }
        }
    }
}

/**
 * Displays the downloads empty state.
 */
@Composable
private fun DownloadsEmptyList() {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.data_downloads_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.data_downloads_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Displays the no-search-results state.
 */
@Composable
private fun DownloadsNoResults() {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.bookmarks_no_results),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.downloads_no_results_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}
