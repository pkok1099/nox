@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.app.DownloadManager
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [DownloadsScreen]. */
internal data class DownloadsScreenArgs(
    val downloads: List<DownloadEntity>,
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onDownloadClick: (DownloadEntity) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [DownloadsScreen]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadsScreenImpl(args: DownloadsScreenArgs) {
    val state =
        DownloadsScreenState(
            downloads = args.downloads,
            settings = args.settings,
            onBack = args.onBack,
            onDownloadClick = args.onDownloadClick,
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    DownloadsContent(state)
}

/**
 * State shared by the downloads screen sections.
 */
private data class DownloadsScreenState(
    val downloads: List<DownloadEntity>,
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onDownloadClick: (DownloadEntity) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the downloads screen content.
 */
@Composable
private fun DownloadsContent(state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.dataScreenColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.downloads_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
            content = { DownloadsSysAction() },
        )
        DownloadsList(state)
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
        DownloadsLocationText(state.settings.downloadLocation)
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
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (state.downloads.isEmpty()) {
            item {
                DownloadsEmptyList()
            }
        } else {
            items(state.downloads, key = { it.id }, contentType = { "download_item" }) { dl ->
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
 * Displays one download list item.
 */
@Composable
private fun DownloadsListItem(dl: DownloadEntity, state: DownloadsScreenState) {
    val colors = LocalNoxColors.current
    val statusRes = downloadStatusLabelRes(dl.status)
    val statusLabel =
        if (statusRes != null) {
            stringResource(statusRes)
        } else {
            dl.status
        }
    NoxRowItem(
        title = dl.fileName,
        subtitle = UrlHelper.formatBytes(dl.sizeBytes),
        value = statusLabel,
        leadingIcon = Icons.Outlined.Description,
        onClick = { state.onDownloadClick(dl) },
        colors = colors,
    )
}
