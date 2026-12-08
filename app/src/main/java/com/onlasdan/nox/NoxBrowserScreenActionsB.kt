package com.onlasdan.nox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

@Composable
internal fun BrowserScreenActions.withFindReaderBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onClearCache = viewModel::clearCacheOnly,
        onOpenAdBlock = { viewModel.pushSheet(NoxSheet.AdBlockingPreview()) },
        onToggleNightMode = viewModel::toggleNightMode,
        onToggleFollowSystemDark = viewModel::toggleFollowSystemDarkMode,
        onToggleShowImages = viewModel::toggleShowImages,
        onToggleDesktopSiteGlobal = viewModel::toggleDesktopSiteGlobal,
        onToggleSearchSuggestions = viewModel::toggleSearchSuggestions,
    )

@Composable
internal fun BrowserScreenActions.withSettingsPickersAAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenSearchEngine = {
            viewModel.pushSheet(
                NoxSheet.SearchEnginePicker(
                    current = settings.searchEngineName,
                    options = UrlHelper.allSearchEngines(settings).map { it.name },
                ),
            )
        },
        onOpenDownloadManager = {
            viewModel.pushSheet(
                NoxSheet.DownloadManagerPicker(settings.downloadManager),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersAABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenDownloadLocation = {
            viewModel.pushSheet(
                NoxSheet.DownloadLocationPicker(settings.downloadLocation),
            )
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenVideoPlayer = {
            viewModel.pushSheet(
                NoxSheet.VideoPlayerPicker(settings.externalVideoPlayer),
            )
        },
        onToggleClearOnExit = {
            viewModel.updateSettings {
                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
            }
        },
    )
}

@Composable
internal fun BrowserScreenActions.withSettingsPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onOpenLanguage = {
            viewModel.pushSheet(NoxSheet.LanguagePicker(settings.language))
        },
        onOpenOrientation = {
            viewModel.pushSheet(NoxSheet.OrientationPicker(settings.orientation))
        },
        onOpenFont = {
            viewModel.pushMorph(MorphSheet.FontSettings)
        },
        onOpenTheme = {
            viewModel.pushMorph(MorphSheet.ThemeSettings)
        },
    )
}

@Composable
internal fun BrowserScreenActions.withDataAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    return copy(
        onDeleteBookmark = viewModel::deleteBookmark,
        onImportBookmarksUri = { uri ->
            viewModel.importBookmarksFromUri(context, uri)
        },
        onExportBookmarksUri = { uri -> viewModel.exportBookmarksToUri(context, uri) },
        onDeleteHistoryItem = viewModel::deleteHistoryItem,
        onClearAllHistory = viewModel::clearHistory,
        onOpenDownloadFile = { dl -> viewModel.openDownloadedFile(context, dl) },
    )
}

@Composable
internal fun BrowserScreenActions.withDataABActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onOpenFindInPage = viewModel::openFindInPage,
        onOpenViewSource = viewModel::openViewSource,
        onConfirmClearData = viewModel::executeClearData,
        onUpdateSiteConfig = viewModel::updateSiteConfig,
        onToggleReaderConfirm = {
            viewModel.updateSettings {
                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
            }
        },
    )
