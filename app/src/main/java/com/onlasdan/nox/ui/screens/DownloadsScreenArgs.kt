package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.model.NoxSettings

/** Arguments of [DownloadsScreen]. */
internal data class DownloadsScreenArgs(
    val downloads: List<DownloadEntity>,
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onDownloadClick: (DownloadEntity) -> Unit,
    val onCopyDownloadUrl: (DownloadEntity) -> Unit = {},
    val onRetryDownload: (DownloadEntity) -> Unit = {},
    val onDeleteDownload: (DownloadEntity) -> Unit = {},
    val onClearDownloads: () -> Unit = {},
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Mutable UI state of the downloads list: search, sort and pending deletion. */
internal class DownloadsListState {
    /** The active search query. */
    var query: String by mutableStateOf("")

    /** The selected ordering option. */
    var sort: DownloadSort by mutableStateOf(DownloadSort.NEWEST)

    /** The entry awaiting delete confirmation, or null when no dialog is open. */
    var pendingDelete: DownloadEntity? by mutableStateOf(null)
}

/** State shared by the downloads screen sections. */
internal data class DownloadsScreenState(
    val args: DownloadsScreenArgs,
    val listState: DownloadsListState,
    val displayedDownloads: List<DownloadEntity>,
)

/** Implementation of [DownloadsScreen]. */
@Composable
internal fun DownloadsScreenImpl(args: DownloadsScreenArgs) {
    val listState = remember { DownloadsListState() }
    val displayedDownloads =
        remember(args.downloads, listState.query, listState.sort) {
            sortDownloads(filterDownloads(args.downloads, listState.query), listState.sort)
        }
    DownloadsContent(
        state =
            DownloadsScreenState(
                args = args,
                listState = listState,
                displayedDownloads = displayedDownloads,
            ),
    )
}
