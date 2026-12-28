package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.repository.HistoryExportFormat
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun BrowserScreenActions.withFindReaderBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onClearCache = viewModel.clearDataHandler::clearCacheOnly,
        onOpenAdBlock = { viewModel.sheetHandler.pushSheet(NoxSheet.AdBlockingPreview()) },
        onToggleNightMode = viewModel.appearanceSettingsHandler::toggleNightMode,
        onToggleFollowSystemDark = viewModel.appearanceSettingsHandler::toggleFollowSystemDarkMode,
        onToggleShowImages = viewModel.displaySettingsHandler::toggleShowImages,
        onToggleDesktopSiteGlobal = viewModel.displaySettingsHandler::toggleDesktopSiteGlobal,
        onToggleSearchSuggestions = viewModel.searchSettingsHandler::toggleSearchSuggestions,
    )

@Composable
internal fun BrowserScreenActions.withSettingsPickersAAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenSearchEngine = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.SearchEnginePicker(
                    current = settings.searchEngineName,
                    options = UrlHelper.allSearchEngines(settings).map { it.name },
                ),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersAABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenDownloadLocation = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.DownloadLocationPicker(settings.downloadLocation),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenVideoPlayer = {
            viewModel.sheetHandler.pushSheet(
                NoxSheet.VideoPlayerPicker(settings.externalVideoPlayer),
            )
        },
        onToggleClearOnExit = {
            viewModel.state.updateSettings {
                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
            }
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.state.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenLanguage = {
            viewModel.sheetHandler.pushSheet(NoxSheet.LanguagePicker(settings.language))
        },
        onOpenOrientation = {
            viewModel.sheetHandler.pushSheet(NoxSheet.OrientationPicker(settings.orientation))
        },
        onOpenFont = {
            viewModel.sheetHandler.pushMorph(MorphSheet.FontSettings)
        },
        onOpenTheme = {
            viewModel.sheetHandler.pushMorph(MorphSheet.ThemeSettings)
        },
    )
}

@Composable
internal fun BrowserScreenActions.withDataAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    val historyHandler = viewModel.historyHandler
    return copy(
        onDeleteBookmark = historyHandler::deleteBookmark,
        onImportBookmarksUri = { uri -> viewModel.bookmarkHandler.importBookmarksFromUri(context, uri) },
        onExportBookmarksUri = { uri -> viewModel.bookmarkHandler.exportBookmarksToUri(context, uri) },
        onExportBookmarksHtmlUri = { uri ->
            viewModel.bookmarkHandler.exportBookmarksToUri(context, uri, html = true)
        },
        onDeleteHistoryItem = historyHandler::deleteHistoryItem,
        onClearAllHistory = historyHandler::clearHistory,
        onExportHistoryJsonUri = { uri -> historyHandler.exportHistoryToUri(context, uri, HistoryExportFormat.JSON) },
        onExportHistoryCsvUri = { uri -> historyHandler.exportHistoryToUri(context, uri, HistoryExportFormat.CSV) },
        onImportHistoryUri = { uri -> historyHandler.importHistoryFromUri(context, uri) },
        onOpenDownloadFile = { dl -> viewModel.downloadSettingsHandler.openDownloadedFile(context, dl) },
        onCopyDownloadUrl = { dl ->
            viewModel.downloadSettingsHandler.downloadActions.copyDownloadUrl(context, dl)
        },
        onRetryDownload = viewModel.downloadSettingsHandler.downloadActions::retryDownload,
        onDeleteDownload = viewModel.downloadSettingsHandler.downloadActions::deleteDownload,
        onClearDownloads = viewModel.downloadSettingsHandler.downloadActions::clearDownloads,
    )
}

@Composable
internal fun BrowserScreenActions.withDataABActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onOpenFindInPage = viewModel.findHandler::openFindInPage,
        onOpenViewSource = viewModel.readerHandler::openViewSource,
        onConfirmClearData = viewModel.clearDataHandler::executeClearData,
        onUpdateSiteConfig = viewModel.state::updateSiteConfig,
        onToggleReaderConfirm = {
            viewModel.state.updateSettings {
                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
            }
        },
    )
