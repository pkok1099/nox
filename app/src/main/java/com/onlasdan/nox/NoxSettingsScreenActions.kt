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
import com.onlasdan.nox.ui.viewmodel.homepageModeLabelRes

internal fun SettingsScreenActions.withTogglesAActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
): SettingsScreenActions =
    copy(
        onBack = { navController.popBackStack() },
        onClearCache = viewModel.clearDataHandler::clearCacheOnly,
        onToggleNightMode = viewModel.appearanceSettingsHandler::toggleNightMode,
        onToggleFollowSystemDark = viewModel.appearanceSettingsHandler::toggleFollowSystemDarkMode,
        onToggleShowImages = viewModel.displaySettingsHandler::toggleShowImages,
        onToggleDesktopSiteGlobal = viewModel.displaySettingsHandler::toggleDesktopSiteGlobal,
        onToggleSearchSuggestions = viewModel.searchSettingsHandler::toggleSearchSuggestions,
        onToggleUndoCloseTab = {
            viewModel.state.updateSettings {
                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
            }
        },
    )

internal fun SettingsScreenActions.withTogglesBActions(viewModel: BrowserViewModel): SettingsScreenActions =
    copy(
        onToggleClearOnExit = {
            viewModel.state.updateSettings {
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
            viewModel.sheetHandler.pushSheet(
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
        onOpenAdBlock = { viewModel.sheetHandler.pushSheet(NoxSheet.AdBlockingPreview()) },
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
            viewModel.sheetHandler.pushSheet(
                NoxSheet.HomepagePicker(
                    current = viewModel.localizedString(homepageModeLabelRes(settings.homepageMode)),
                    options =
                        listOf(
                            viewModel.localizedString(R.string.msg_homepage_default),
                            viewModel.localizedString(R.string.msg_blank_page_title),
                            viewModel.localizedString(R.string.bookmarks_title),
                            viewModel.localizedString(R.string.msg_homepage_webpage),
                        ),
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
            viewModel.sheetHandler.pushSheet(
                NoxSheet.SearchEnginePicker(
                    current = settings.searchEngineName,
                    options = UrlHelper.allSearchEngines(settings).map { it.name },
                ),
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
            viewModel.sheetHandler.pushSheet(
                NoxSheet.DownloadLocationPicker(settings.downloadLocation),
            )
        },
        onOpenVideoPlayer = {
            viewModel.sheetHandler.pushSheet(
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
            viewModel.sheetHandler.pushSheet(NoxSheet.LanguagePicker(settings.language))
        },
        onOpenOrientation = {
            viewModel.sheetHandler.pushSheet(NoxSheet.OrientationPicker(settings.orientation))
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
