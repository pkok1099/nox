package com.onlasdan.nox

import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.SettingsScreenActions
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

internal fun SettingsScreenActions.withTogglesAActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
): SettingsScreenActions =
    copy(
        onBack = { navController.popBackStack() },
        onClearCache = viewModel::clearCacheOnly,
        onToggleNightMode = viewModel::toggleNightMode,
        onToggleFollowSystemDark = viewModel::toggleFollowSystemDarkMode,
        onToggleShowImages = viewModel::toggleShowImages,
        onToggleDesktopSiteGlobal = viewModel::toggleDesktopSiteGlobal,
        onToggleSearchSuggestions = viewModel::toggleSearchSuggestions,
        onToggleUndoCloseTab = {
            viewModel.updateSettings {
                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
            }
        },
    )

internal fun SettingsScreenActions.withTogglesBActions(viewModel: BrowserViewModel): SettingsScreenActions =
    copy(
        onToggleClearOnExit = {
            viewModel.updateSettings {
                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
            }
        },
    )

internal fun SettingsScreenActions.withNavigationAActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    settings: NoxSettings,
): SettingsScreenActions =
    copy(
        onOpenUserAgent = {
            viewModel.pushSheet(
                NoxSheet.UserAgentPicker(
                    current = settings.userAgentName,
                    options =
                        (
                            NoxDefaults.builtinUserAgents +
                                settings.customUserAgents
                        ).map { it.name },
                ),
            )
        },
        onOpenClearData = { navController.navigate(NoxRoute.ClearData) },
        onOpenAdBlock = { viewModel.pushSheet(NoxSheet.AdBlockingPreview()) },
        onOpenSiteConfig = { navController.navigate(NoxRoute.SiteConfig) },
    )

internal fun SettingsScreenActions.withNavigationBActions(navController: NavHostController): SettingsScreenActions =
    copy(
        onOpenPasswordManager = { navController.navigate(NoxRoute.PasswordManager) },
        onOpenReaderMode = { navController.navigate(NoxRoute.ReaderMode) },
        onOpenToolbars = { navController.navigate(NoxRoute.Toolbars) },
        onOpenCustomization = { navController.navigate(NoxRoute.Customization) },
        onOpenCustomizeMenu = { navController.navigate(NoxRoute.CustomizeMenu) },
        onOpenCustomizeContext = {
            navController.navigate(
                NoxRoute.CustomizeContextMenu,
            )
        },
    )

internal fun SettingsScreenActions.withNavigationCActions(
    viewModel: BrowserViewModel,
    settings: NoxSettings,
): SettingsScreenActions =
    copy(
        onOpenHomepage = {
            viewModel.pushSheet(
                NoxSheet.HomepagePicker(
                    current = settings.homepageMode.label,
                    options = listOf("Default", "Blank page", MENU_LABEL_BOOKMARKS, "Webpage"),
                ),
            )
        },
    )

internal fun SettingsScreenActions.withNavigationDActions(
    viewModel: BrowserViewModel,
    settings: NoxSettings,
): SettingsScreenActions =
    copy(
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

internal fun SettingsScreenActions.withNavigationEActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    settings: NoxSettings,
): SettingsScreenActions =
    copy(
        onOpenDownloadLocation = {
            viewModel.pushSheet(
                NoxSheet.DownloadLocationPicker(settings.downloadLocation),
            )
        },
        onOpenVideoPlayer = {
            viewModel.pushSheet(
                NoxSheet.VideoPlayerPicker(settings.externalVideoPlayer),
            )
        },
        onOpenPrivacy = { navController.navigate(NoxRoute.Privacy) },
        onOpenAdvanced = { navController.navigate(NoxRoute.Advanced) },
        onOpenProxy = { navController.navigate(NoxRoute.ProxySettings) },
        onOpenDns = { navController.navigate(NoxRoute.DnsSettings) },
    )

internal fun SettingsScreenActions.withNavigationFActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    settings: NoxSettings,
): SettingsScreenActions =
    copy(
        onOpenLanguage = {
            viewModel.pushSheet(NoxSheet.LanguagePicker(settings.language))
        },
        onOpenOrientation = {
            viewModel.pushSheet(NoxSheet.OrientationPicker(settings.orientation))
        },
        onOpenFont = {
            navController.navigate(NoxRoute.FontSettings)
        },
        onOpenTheme = {
            navController.navigate(NoxRoute.ThemeSettings)
        },
        onOpenAbout = { navController.navigate(NoxRoute.About) },
    )

internal fun AdBlockingScreenActions.withNavActions(navController: NavHostController): AdBlockingScreenActions =
    copy(
        onBack = { navController.popBackStack() },
    )
