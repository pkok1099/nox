package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.onlasdan.nox.ui.reader.readerExportFileName

/**
 * Reports whether the active tab is bookmarked, from the cleaned active URL.
 */
@Composable
internal fun rememberReaderBookmarked(state: BrowserScreenState): Boolean =
    remember(state.activeTab?.url, state.bookmarks) {
        val clean =
            state.activeTab
                ?.url
                ?.trim()
                .orEmpty()
        clean.isNotEmpty() && state.bookmarks.any { it.url.trim().equals(clean, ignoreCase = true) }
    }

/**
 * Remembers the SAF HTML export launcher used by the reader overlay.
 */
@Composable
private fun rememberReaderExportLauncher(onExportUri: (Uri) -> Unit): ActivityResultLauncher<String> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri ->
        if (uri != null) {
            onExportUri(uri)
        }
    }

/**
 * Reader content of [BrowserScreen]: the reader overlay, or the extraction
 * loading overlay while the reader is being extracted.
 */
@Composable
internal fun BrowserReaderContent(state: BrowserScreenState, actions: BrowserScreenActions) {
    val exportLauncher = rememberReaderExportLauncher(onExportUri = actions.onExportReader)
    val readerContent = state.readerContent
    if (readerContent != null) {
        val isReaderBookmarked = rememberReaderBookmarked(state)
        com.onlasdan.nox.ui.components.ReaderModeOverlay(
            readerContent = readerContent,
            settings = state.settings,
            isBookmarked = isReaderBookmarked,
            onCloseReader = actions.onCloseReader,
            onSelectReaderTheme = actions.onSelectReaderTheme,
            onReaderTextSizeChange = actions.onReaderTextSizeChange,
            onShareReader = actions.onShareReader,
            onExportReader = {
                exportLauncher.launch(readerExportFileName(timeMillis = System.currentTimeMillis()))
            },
            onRetryReader = actions.onRetryReader,
        )
    } else if (com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state.isLoadingReader) {
        com.onlasdan.nox.ui.components
            .ReaderExtractionLoadingOverlay()
    }
}

/**
 * Distraction-free reader mode overlay of [BrowserScreen], with the reader
 * confirmation dialog.
 */
@Composable
internal fun BrowserScreenReaderOverlay(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val readerExt = chrome.rightExt
    BrowserReaderContent(state, actions)
    if (readerExt.state.pendingReaderConfirm) {
        com.onlasdan.nox.ui.components.ReaderConfirmDialog(
            pageTitle = state.activeTab?.title.orEmpty(),
            domain = state.activeTab?.domain.orEmpty(),
            onConfirm = readerExt.actions.onConfirmReaderMode,
            onDismiss = readerExt.actions.onDismissReaderConfirm,
        )
    }
}
