package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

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
 * Reader content of [BrowserScreen]: the reader overlay, or the extraction
 * loading overlay while the reader is being extracted.
 */
@Composable
internal fun BrowserReaderContent(state: BrowserScreenState, actions: BrowserScreenActions) {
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
