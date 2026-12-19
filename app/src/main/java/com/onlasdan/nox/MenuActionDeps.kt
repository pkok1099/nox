package com.onlasdan.nox

import android.app.Activity
import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.screens.localizedMenuLabel
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** Dependencies captured by the menu-action dispatcher. */
internal data class MenuActionDeps(
    val viewModel: BrowserViewModel,
    val navController: NavHostController,
    val activeTab: BrowserTab?,
    val isAtBrowserRoot: Boolean,
    val activity: Activity,
    val settings: NoxSettings,
)

/**
 * Menu labels that open a sheet when already at the browser root and navigate
 * to a dedicated route otherwise.
 */
internal val MORPH_MENU_DESTINATIONS: Map<String, Pair<MorphSheet, NoxRoute>> =
    mapOf(
        MENU_LABEL_BOOKMARKS to (MorphSheet.Bookmarks to NoxRoute.Bookmarks),
        "Downloads" to (MorphSheet.Downloads to NoxRoute.Downloads),
        "Tools" to (MorphSheet.Tools to NoxRoute.Tools),
        "Site configuration" to (MorphSheet.SiteConfig to NoxRoute.SiteConfig),
        "Clear data" to (MorphSheet.ClearData to NoxRoute.ClearData),
        "Customize menu" to (MorphSheet.CustomizeMenu to NoxRoute.CustomizeMenu),
        "Ad blocking" to (MorphSheet.AdBlocking to NoxRoute.AdBlocking),
        "Scripts" to (MorphSheet.Scripts to NoxRoute.Scripts),
        "Resource sniffer" to (MorphSheet.ResourceSniffer to NoxRoute.ResourceSniffer),
        "Network log" to (MorphSheet.NetworkLog to NoxRoute.NetworkLog),
        "Saved pages" to (MorphSheet.SavedPages to NoxRoute.SavedPages),
    )

/** Menu labels handled by a single view-model call. */
internal val SIMPLE_MENU_ACTIONS: Map<String, (MenuActionDeps) -> Unit> =
    mapOf(
        "Night mode" to { deps -> deps.viewModel.appearanceSettingsHandler.toggleNightMode() },
        "Incognito mode" to { deps -> deps.viewModel.tabLifecycleHandler.toggleIncognitoForNextTab() },
        "Share" to { deps -> deps.viewModel.pageActionHandler.shareActivePage(deps.activity) },
        "Add bookmark" to { deps -> deps.viewModel.bookmarkHandler.addActiveTabToBookmarks(asFavorite = false) },
        "Add favorite" to { deps -> deps.viewModel.bookmarkHandler.addActiveTabToBookmarks(asFavorite = true) },
        "Desktop site" to { deps -> deps.viewModel.tabLifecycleHandler.toggleDesktopSiteForActiveTab() },
        "Find in page" to { deps -> deps.viewModel.findHandler.openFindInPage() },
        "View source" to { deps -> deps.viewModel.readerHandler.openViewSource() },
        "Show images" to { deps -> deps.viewModel.displaySettingsHandler.toggleShowImages() },
        "Reader mode" to { deps -> deps.viewModel.readerHandler.openReaderMode() },
        "Full-screen" to { deps -> deps.viewModel.uiModeHandler.toggleFullScreen() },
        "Mark as ad" to { deps -> deps.viewModel.adBlockingHandler.startMarkAsAd() },
        "Read aloud" to { deps -> deps.viewModel.readAloudHandler.startReadAloud() },
        "Save" to { deps -> deps.viewModel.savedPageHandler.saveActivePageOffline() },
        "Game mode" to { deps -> deps.viewModel.uiModeHandler.toggleGameMode() },
        "History" to { deps ->
            if (deps.isAtBrowserRoot) {
                deps.viewModel.sheetHandler.selectMorphRoot(MorphSheet.History)
            } else {
                deps.navController.navigate(NoxRoute.History) { launchSingleTop = true }
            }
        },
        "Settings" to { deps ->
            if (deps.isAtBrowserRoot) {
                deps.viewModel.sheetHandler.selectMorphRoot(MorphSheet.Settings)
            } else {
                deps.navController.navigate(NoxRoute.Settings)
            }
        },
        "Reload" to { deps ->
            deps.viewModel.tabNavigationHandler.reloadActiveTab()
            deps.viewModel.state.collapsePillPanel()
            if (!deps.isAtBrowserRoot) {
                deps.navController.popBackStack()
            }
        },
        "Print/PDF" to { deps -> deps.viewModel.pageActionHandler.printActivePage(deps.activity) },
        "Open with" to { deps -> deps.viewModel.pageActionHandler.openActivePageExternally(deps.activity) },
        "Add to home screen" to { deps -> deps.viewModel.pageActionHandler.addActivePageToHomeScreen(deps.activity) },
        "User-agent" to { deps ->
            deps.viewModel.sheetHandler.pushSheet(
                NoxSheet.UserAgentPicker(
                    current = deps.settings.userAgentName,
                    options =
                        (
                            NoxDefaults.builtinUserAgents +
                                deps.settings.customUserAgents
                        ).map { it.name },
                ),
            )
        },
        "Text size" to { deps ->
            deps.viewModel.sheetHandler.pushSheet(
                NoxSheet.TextSizeQuickPicker(deps.settings.siteConfig.textSizePercent),
            )
        },
        "Orientation" to { deps ->
            deps.viewModel.sheetHandler.pushSheet(
                NoxSheet.OrientationPicker(deps.settings.orientation),
            )
        },
        "Translate" to { deps ->
            deps.viewModel.sheetHandler.pushSheet(
                NoxSheet.TranslatePicker(currentLang = deps.settings.translateTargetLang),
            )
        },
        "Report abuse" to { deps ->
            val usablePage = deps.activeTab?.takeIf { !it.isHomepage && it.url.isNotBlank() }
            if (usablePage == null) {
                val message =
                    AppLanguage.localizedString(
                        base = deps.activity,
                        value = deps.settings.language,
                        id = R.string.browser_open_page_first,
                    )
                deps.viewModel.toastManager.showToast(message)
            } else {
                deps.viewModel.sheetHandler.pushSheet(
                    NoxSheet.ReportAbuseSheet(url = usablePage.url, domain = usablePage.domain),
                )
            }
        },
    )

/**
 * Dispatches a menu label to its action. Morph destinations open a sheet at
 * the browser root and navigate otherwise; anything unknown shows a toast.
 */
internal fun handleMenuActionFor(label: String, deps: MenuActionDeps) {
    MORPH_MENU_DESTINATIONS[label]?.let { (sheet, route) ->
        if (deps.isAtBrowserRoot) {
            deps.viewModel.sheetHandler.pushMorph(sheet)
        } else {
            deps.navController.navigate(route) { launchSingleTop = true }
        }
        return
    }
    SIMPLE_MENU_ACTIONS[label]?.let { action ->
        action(deps)
        return
    }
    val displayLabel = localizedMenuLabel(base = deps.activity, language = deps.settings.language, key = label)
    val message =
        AppLanguage.localizedString(
            base = deps.activity,
            value = deps.settings.language,
            id = R.string.browser_menu_not_available,
            displayLabel,
        )
    deps.viewModel.toastManager.showToast(message)
}
