package com.onlasdan.nox

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ManagedActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.data.repository.SettingsRepository
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.GlobalLoadingOverlay
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.NoxBottomSheetStack
import com.onlasdan.nox.ui.components.NoxToastOverlay
import com.onlasdan.nox.ui.components.rememberFrostedBackdropState
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.BookmarksScreen
import com.onlasdan.nox.ui.screens.BrowserScreen
import com.onlasdan.nox.ui.screens.ClearDataScreen
import com.onlasdan.nox.ui.screens.CustomizationScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.CustomizeMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.DownloadsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.screens.MenuScreen
import com.onlasdan.nox.ui.screens.PasswordManagerScreen
import com.onlasdan.nox.ui.screens.PrivacyScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ReaderModeScreen
import com.onlasdan.nox.ui.screens.SettingsScreen
import com.onlasdan.nox.ui.screens.SiteConfigScreen
import com.onlasdan.nox.ui.screens.TabSwitcherScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.screens.ToolsScreen
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.theme.NoxTheme
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.NoxViewModelFactory
import com.onlasdan.nox.webview.WebViewPool
private const val MENU_LABEL_BOOKMARKS = "Bookmarks"

private const val DOUBLE_BACK_PRESS_WINDOW_MS = 2000L
private const val MIN_UI_FONT_SCALE_PERCENT = 85
private const val MAX_UI_FONT_SCALE_PERCENT = 130
private const val MIN_WEB_TEXT_SIZE_PERCENT = 90
private const val MAX_WEB_TEXT_SIZE_PERCENT = 125

/**
 * The main activity.
 */
public class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val settingsRepo = SettingsRepository.getInstance(applicationContext)
        val repo =
            NoxRepository(
                settingsRepository = settingsRepo,
                bookmarkDao = db.bookmarkDao(),
                historyDao = db.historyDao(),
                downloadDao = db.downloadDao(),
                tabDao = db.tabDao(),
                searchHistoryDao = db.searchHistoryDao(),
                savedPasswordDao = db.savedPasswordDao(),
                userScriptDao = db.userScriptDao(),
                savedPageDao = db.savedPageDao(),
                adFilterSubscriptionDao = db.adFilterSubscriptionDao(),
            )
        NoxViewModelFactory(application, repo)
    }

    private val webViewPoolLazy = lazy { WebViewPool(this, viewModel) }
    private val webViewPool: WebViewPool by webViewPoolLazy

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.attachWebViewPool(webViewPool)
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
            val systemInDark = isSystemInDarkTheme()
            val currentSystemInDark by rememberUpdatedState(systemInDark)
            LaunchedEffect(systemInDark) {
                viewModel.syncSystemDarkMode(systemInDark)
            }
            val effectiveNightMode by remember {
                derivedStateOf {
                    if (settings.followSystemDarkMode) {
                        currentSystemInDark
                    } else {
                        settings.nightMode
                    }
                }
            }
            val effectiveSettings by remember {
                derivedStateOf {
                    settings.copy(
                        nightMode = effectiveNightMode,
                        dynamicColorEnabled = dynamicColorEnabled,
                    )
                }
            }

            val tabs by viewModel.tabs.collectAsStateWithLifecycle()
            val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
            val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
            val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
            val isRightSidebarOpen by viewModel.isRightSidebarOpen.collectAsStateWithLifecycle()
            val rightSidebarForceTabs by viewModel.rightSidebarForceTabs.collectAsStateWithLifecycle()
            val rightSidebarForceHistory by viewModel.rightSidebarForceHistory.collectAsStateWithLifecycle()
            val tabFavicons by viewModel.tabFavicons.collectAsStateWithLifecycle()
            val tabThumbnails by viewModel.tabThumbnails.collectAsStateWithLifecycle()
            val favorites by viewModel.favorites.collectAsStateWithLifecycle()
            val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()
            val downloads by viewModel.downloads.collectAsStateWithLifecycle()
            val isEditingAddress by viewModel.isEditingAddress.collectAsStateWithLifecycle()
            val addressInput by viewModel.addressInput.collectAsStateWithLifecycle()
            val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
            val isLoadingSuggestions by viewModel.isLoadingSuggestions.collectAsStateWithLifecycle()
            val isFindOpen by viewModel.isFindOpen.collectAsStateWithLifecycle()
            val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
            val findMatchCount by viewModel.findMatchCount.collectAsStateWithLifecycle()
            val findActiveIndex by viewModel.findActiveIndex.collectAsStateWithLifecycle()
            val viewSourceHtml by viewModel.viewSourceHtml.collectAsStateWithLifecycle()
            val readerContent by viewModel.readerContent.collectAsStateWithLifecycle()
            val isLoadingReader by viewModel.isLoadingReader.collectAsStateWithLifecycle()
            val pendingReaderConfirm by viewModel.pendingReaderConfirm.collectAsStateWithLifecycle()
            val toolbarsHidden by viewModel.toolbarsHidden.collectAsStateWithLifecycle()
            val isFullScreen by viewModel.isFullScreen.collectAsStateWithLifecycle()
            val sheetStack by viewModel.sheetStack.collectAsStateWithLifecycle()
            val morphStack by viewModel.morphStack.collectAsStateWithLifecycle()
            val menuLowerToHalfTrigger by viewModel.menuLowerToHalfTrigger.collectAsStateWithLifecycle()
            val menuDismissTrigger by viewModel.menuDismissTrigger.collectAsStateWithLifecycle()
            val toastState by viewModel.toastState.collectAsStateWithLifecycle()
            val navigateEvent by viewModel.navigateEvent.collectAsStateWithLifecycle()
            val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
            val dnsTestState by viewModel.dnsTestState.collectAsStateWithLifecycle()
            val savedPasswords by viewModel.savedPasswords.collectAsStateWithLifecycle()
            val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
            val userScripts by viewModel.userScripts.collectAsStateWithLifecycle()
            val savedPages by viewModel.savedPages.collectAsStateWithLifecycle()
            val adFilterSubscriptions by viewModel.adFilterSubscriptions.collectAsStateWithLifecycle()
            val networkLogs by viewModel.networkLogs.collectAsStateWithLifecycle()
            val sniffedResources by viewModel.sniffedResources.collectAsStateWithLifecycle()
            val blockedSessionCount by viewModel.blockedSessionCount.collectAsStateWithLifecycle()
            val activeTabBlockedCount by viewModel.activeTabBlockedCount.collectAsStateWithLifecycle()
            val totalAdsBlocked by viewModel.totalAdsBlocked.collectAsStateWithLifecycle()
            val activeAdRuleCount by viewModel.activeAdRuleCount.collectAsStateWithLifecycle()
            val isUpdatingFilters by viewModel.isUpdatingFilters.collectAsStateWithLifecycle()
            val isUpdatingScripts by viewModel.isUpdatingScripts.collectAsStateWithLifecycle()
            val isSyncingWebDav by viewModel.isSyncingWebDav.collectAsStateWithLifecycle()
            val isRefreshingLocalData by viewModel.isRefreshingLocalData.collectAsStateWithLifecycle()
            val globalLoadingState by viewModel.globalLoadingState.collectAsStateWithLifecycle()
            val isGameMode by viewModel.isGameMode.collectAsStateWithLifecycle()
            val readAloudState by viewModel.readAloudState.collectAsStateWithLifecycle()
            val pendingPasswordSave by viewModel.pendingPasswordSave.collectAsStateWithLifecycle()
            val contextMenuTarget by viewModel.contextMenuTarget.collectAsStateWithLifecycle()
            val pendingFileChooser by viewModel.pendingFileChooser.collectAsStateWithLifecycle()
            val customVideoView by viewModel.customVideoView.collectAsStateWithLifecycle()
            val pendingPopupRequest by viewModel.pendingPopupRequest.collectAsStateWithLifecycle()
            val pendingWebPermission by viewModel.pendingWebPermission.collectAsStateWithLifecycle()
            val pendingExternalAppRequest by viewModel.pendingExternalAppRequest.collectAsStateWithLifecycle()

            val pendingCaptureUriState = remember { androidx.compose.runtime.mutableStateOf<Uri?>(null) }

            val webPermissionLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) { results ->
                    viewModel.completeWebPermission(results)
                }

            LaunchedEffect(pendingWebPermission?.id) {
                pendingWebPermission?.let { req ->
                    if (req.androidPermissions.isEmpty()) {
                        viewModel.completeWebPermission(emptyMap())
                    } else {
                        webPermissionLauncher.launch(req.androidPermissions.toTypedArray())
                    }
                }
            }

            val fileChooserLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult(),
                ) { result ->
                    val data = result.data
                    val captureUri = pendingCaptureUriState.value
                    pendingCaptureUriState.value = null
                    /**
                     * The uris of the main activity.
                     */
                    val uris: Array<Uri>? =
                        if (result.resultCode == Activity.RESULT_OK) {
                            val clip = data?.clipData
                            when {
                                clip != null && clip.itemCount > 0 -> {
                                    Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
                                }

                                data != null -> {
                                    WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
                                        ?: captureUri?.let { arrayOf(it) }
                                }

                                captureUri != null -> {
                                    arrayOf(captureUri)
                                }

                                else -> {
                                    null
                                }
                            }
                        } else {
                            null
                        }
                    viewModel.completeFileChooser(uris)
                }

            LaunchedEffect(pendingFileChooser?.id) {
                pendingFileChooser?.let { req ->
                    handlePendingFileChooser(req, pendingCaptureUriState, fileChooserLauncher)
                }
            }

            LaunchedEffect(isGameMode) {
                if (isGameMode) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val navController = rememberNavController()
            val context = LocalContext.current

            val backEntry by navController.currentBackStackEntryAsState()
            val isAtBrowserRoot by remember {
                derivedStateOf { backEntry?.destination?.route?.contains("Browser") == true }
            }

            LaunchedEffect(isAtBrowserRoot) {
                viewModel.setRouteSheetsToMorphStack(isAtBrowserRoot)
            }

            val darkPageActive =
                when {
                    viewSourceHtml != null -> {
                        true
                    }

                    readerContent != null -> {
                        effectiveSettings.readerTheme == ReaderTheme.GELAP ||
                            effectiveSettings.readerTheme == ReaderTheme.ARANG
                    }

                    effectiveSettings.nightMode -> {
                        true
                    }

                    isAtBrowserRoot &&
                        activeTab?.isHomepage != false &&
                        effectiveSettings.customization.backgroundThemeColor == "Dark" -> {
                        true
                    }

                    else -> {
                        false
                    }
                }

            LaunchedEffect(darkPageActive) {
                enableEdgeToEdge(
                    statusBarStyle =
                        if (darkPageActive) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        },
                    navigationBarStyle =
                        if (darkPageActive) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                        },
                )
                window.decorView.setBackgroundColor(
                    if (darkPageActive) {
                        android.graphics.Color.parseColor("#17191C")
                    } else {
                        android.graphics.Color.WHITE
                    },
                )
            }

            LaunchedEffect(settings.orientation, customVideoView != null) {
                val isCustomVideoWithFreeOrientation =
                    customVideoView != null &&
                        settings.orientation != "Portrait" &&
                        settings.orientation != "Landscape"
                requestedOrientation =
                    if (isCustomVideoWithFreeOrientation) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    } else {
                        when (settings.orientation) {
                            "Portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            "Landscape" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    }
            }

            LaunchedEffect(isFullScreen, customVideoView != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (isFullScreen || customVideoView != null) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            LaunchedEffect(navigateEvent) {
                navigateEvent?.let { target ->
                    viewModel.consumeNavigateEvent()
                    if (target == NoxRoute.Browser) {
                        navController.popBackStack(NoxRoute.Browser, inclusive = false)
                    } else {
                        navController.navigate(target) {
                            launchSingleTop = true
                        }
                    }
                }
            }

            /**
             * The navigate single top of the main activity.
             */
            val navigateSingleTop: (NoxRoute) -> Unit = { route ->
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }

            /**
             * The handle menu action of the main activity.
             */
            val handleMenuAction: (String) -> Unit = { label ->
                when (label) {
                    "Night mode" -> {
                        viewModel.toggleNightMode()
                    }

                    MENU_LABEL_BOOKMARKS -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.Bookmarks)
                        } else {
                            navigateSingleTop(NoxRoute.Bookmarks)
                        }
                    }

                    "History" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.History)
                        } else {
                            navigateSingleTop(NoxRoute.History)
                        }
                    }

                    "Downloads" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.Downloads)
                        } else {
                            navigateSingleTop(NoxRoute.Downloads)
                        }
                    }

                    "Incognito mode" -> {
                        viewModel.toggleIncognitoForNextTab()
                    }

                    "Share" -> {
                        viewModel.shareActivePage(context)
                    }

                    "Add bookmark" -> {
                        viewModel.addActiveTabToBookmarks(asFavorite = false)
                    }

                    "Add favorite" -> {
                        viewModel.addActiveTabToBookmarks(asFavorite = true)
                    }

                    "Desktop site" -> {
                        viewModel.toggleDesktopSiteForActiveTab()
                    }

                    "Tools" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.Tools)
                        } else {
                            navigateSingleTop(NoxRoute.Tools)
                        }
                    }

                    "Settings" -> {
                        if (isAtBrowserRoot) {
                            viewModel.selectMorphRoot(MorphSheet.Settings)
                        } else {
                            navController.navigate(NoxRoute.Settings)
                        }
                    }

                    "Find in page" -> {
                        viewModel.openFindInPage()
                    }

                    "View source" -> {
                        viewModel.openViewSource()
                    }

                    "Show images" -> {
                        viewModel.toggleShowImages()
                    }

                    "User-agent" -> {
                        viewModel.pushSheet(
                            NoxSheet.UserAgentPicker(
                                current = settings.userAgentName,
                                options = (NoxDefaults.builtinUserAgents + settings.customUserAgents).map { it.name },
                            ),
                        )
                    }

                    "Site configuration" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.SiteConfig)
                        } else {
                            navigateSingleTop(NoxRoute.SiteConfig)
                        }
                    }

                    "Reload" -> {
                        viewModel.reloadActiveTab()
                        viewModel.collapsePillPanel()
                        if (!isAtBrowserRoot) {
                            navController.popBackStack()
                        }
                    }

                    "Reader mode" -> {
                        viewModel.openReaderMode()
                    }

                    "Clear data" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.ClearData)
                        } else {
                            navigateSingleTop(NoxRoute.ClearData)
                        }
                    }

                    "Customize menu" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.CustomizeMenu)
                        } else {
                            navigateSingleTop(NoxRoute.CustomizeMenu)
                        }
                    }

                    "Print/PDF" -> {
                        viewModel.printActivePage(this@MainActivity)
                    }

                    "Open with" -> {
                        viewModel.openActivePageExternally(context)
                    }

                    "Full-screen" -> {
                        viewModel.toggleFullScreen()
                    }

                    "Text size" -> {
                        viewModel.pushSheet(
                            NoxSheet.TextSizeQuickPicker(settings.siteConfig.textSizePercent),
                        )
                    }

                    "Orientation" -> {
                        viewModel.pushSheet(
                            NoxSheet.OrientationPicker(settings.orientation),
                        )
                    }

                    "Ad blocking" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.AdBlocking)
                        } else {
                            navigateSingleTop(NoxRoute.AdBlocking)
                        }
                    }

                    "Mark as ad" -> {
                        viewModel.startMarkAsAd()
                    }

                    "Scripts" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.Scripts)
                        } else {
                            navigateSingleTop(NoxRoute.Scripts)
                        }
                    }

                    "Translate" -> {
                        viewModel.pushSheet(
                            NoxSheet.TranslatePicker(currentLang = settings.translateTargetLang),
                        )
                    }

                    "Read aloud" -> {
                        viewModel.startReadAloud()
                    }

                    "Resource sniffer" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.ResourceSniffer)
                        } else {
                            navigateSingleTop(NoxRoute.ResourceSniffer)
                        }
                    }

                    "Network log" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.NetworkLog)
                        } else {
                            navigateSingleTop(NoxRoute.NetworkLog)
                        }
                    }

                    "Save" -> {
                        viewModel.saveActivePageOffline()
                    }

                    "Saved pages" -> {
                        if (isAtBrowserRoot) {
                            viewModel.pushMorph(MorphSheet.SavedPages)
                        } else {
                            navigateSingleTop(NoxRoute.SavedPages)
                        }
                    }

                    "Add to home screen" -> {
                        viewModel.addActivePageToHomeScreen(context)
                    }

                    "Report abuse" -> {
                        val usablePage = activeTab?.takeIf { !it.isHomepage && it.url.isNotBlank() }
                        if (usablePage == null) {
                            viewModel.showToast("Buka halaman web terlebih dahulu.")
                        } else {
                            viewModel.pushSheet(NoxSheet.ReportAbuseSheet(url = usablePage.url, domain = usablePage.domain))
                        }
                    }

                    "Game mode" -> {
                        viewModel.toggleGameMode()
                    }

                    "AI" -> {
                        viewModel.showToast("Fitur AI dinonaktifkan sesuai preferensi.")
                    }

                    else -> {
                        viewModel.showToast("$label belum tersedia.")
                    }
                }
            }

            val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
            val searchedHistory by viewModel.searchedHistory.collectAsStateWithLifecycle()

            val currentIsAtBrowserRoot by rememberUpdatedState(isAtBrowserRoot)
            val currentTranslateLang by rememberUpdatedState(settings.translateTargetLang)
            val currentTextSizePercent by rememberUpdatedState(settings.siteConfig.textSizePercent)
            val currentSettings by rememberUpdatedState(settings)
            val extendedActions =
                remember(viewModel, navController, context) {
                    com.onlasdan.nox.ui.state.ExtendedFeaturesActions(
                        onOpenAdBlocking = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.AdBlocking)
                            } else {
                                navigateSingleTop(NoxRoute.AdBlocking)
                            }
                        },
                        onToggleAdBlocking = viewModel::toggleAdBlocking,
                        onToggleBuiltinAdFilters = viewModel::toggleBuiltinAdFilters,
                        onAddCustomAdFilter = viewModel::addCustomAdFilter,
                        onRemoveCustomAdFilter = viewModel::removeCustomAdFilter,
                        onRemoveCosmeticSelector = viewModel::removeCosmeticAdSelector,
                        onAddAdSubscription = viewModel::addAdFilterSubscription,
                        onToggleAdSubscription = viewModel::toggleAdSubscription,
                        onDeleteAdSubscription = viewModel::deleteAdSubscription,
                        onUpdateAllAdSubscriptions = viewModel::updateAllAdSubscriptions,
                        onStartMarkAsAd = viewModel::startMarkAsAd,
                        onOpenScripts = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.Scripts)
                            } else {
                                navigateSingleTop(NoxRoute.Scripts)
                            }
                        },
                        onToggleScriptsEnabled = viewModel::toggleScriptsEnabled,
                        onCycleScriptsUpdateInterval = viewModel::cycleScriptsUpdateInterval,
                        onUpdateAllScripts = viewModel::updateAllUserScripts,
                        onSaveUserScript = viewModel::saveUserScript,
                        onToggleUserScript = viewModel::toggleUserScript,
                        onDeleteUserScript = viewModel::deleteUserScript,
                        onOpenTranslate = {
                            viewModel.pushSheet(NoxSheet.TranslatePicker(currentTranslateLang))
                        },
                        onTranslateToLang = viewModel::translateActivePage,
                        onStartReadAloud = viewModel::startReadAloud,
                        onReadAloudPrev = viewModel::readAloudPrev,
                        onReadAloudTogglePause = viewModel::readAloudTogglePause,
                        onReadAloudNext = viewModel::readAloudNext,
                        onReadAloudCycleRate = viewModel::readAloudCycleRate,
                        onReadAloudStop = viewModel::readAloudStop,
                        onOpenResourceSniffer = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.ResourceSniffer)
                            } else {
                                navigateSingleTop(NoxRoute.ResourceSniffer)
                            }
                        },
                        onRescanSniffer = viewModel::rescanSnifferForActiveTab,
                        onClearSniffer = viewModel::clearSniffedResources,
                        onToggleShowSnifferButton = viewModel::toggleShowSnifferButton,
                        onDownloadSniffed = viewModel::downloadSniffedResource,
                        onPlaySniffedExternal = { item -> viewModel.playMediaExternally(context, item) },
                        onOpenNetworkLog = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.NetworkLog)
                            } else {
                                navigateSingleTop(NoxRoute.NetworkLog)
                            }
                        },
                        onClearNetworkLog = viewModel::clearNetworkLogs,
                        onBlockDomainFromLog = { dom -> viewModel.addCustomAdFilter("||$dom^") },
                        onSaveActivePageOffline = viewModel::saveActivePageOffline,
                        onOpenSavedPages = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.SavedPages)
                            } else {
                                navigateSingleTop(NoxRoute.SavedPages)
                            }
                        },
                        onOpenSavedPageFile = viewModel::openSavedPageOffline,
                        onDeleteSavedPage = viewModel::deleteSavedPage,
                        onSavePassword = viewModel::savePasswordEntry,
                        onDeletePassword = viewModel::deletePasswordEntry,
                        onAddNeverSaveDomain = viewModel::addNeverSavePasswordDomain,
                        onRemoveNeverSaveDomain = viewModel::removeNeverSavePasswordDomain,
                        onImportPasswordsCsv = { uri -> viewModel.importPasswordsCsvFromUri(context, uri) },
                        onExportPasswordsCsv = { uri -> viewModel.exportPasswordsCsvToUri(context, uri) },
                        onAcceptPendingPassword = viewModel::acceptPendingPasswordSave,
                        onNeverPendingPassword = viewModel::neverPendingPasswordSave,
                        onDismissPendingPassword = viewModel::dismissPendingPasswordSave,
                        onOpenWebDavSync = {
                            if (currentIsAtBrowserRoot) {
                                viewModel.pushMorph(MorphSheet.WebDavSync)
                            } else {
                                navigateSingleTop(NoxRoute.WebDavSync)
                            }
                        },
                        onSaveWebDavConfig = viewModel::saveWebDavConfig,
                        onUploadWebDavSync = viewModel::uploadWebDavSync,
                        onDownloadWebDavSync = viewModel::downloadWebDavSync,
                        onExportFullBackup = { uri -> viewModel.exportFullBackupToUri(context, uri) },
                        onImportFullBackup = { uri -> viewModel.importFullBackupFromUri(context, uri) },
                        onCopyText = { label, text -> viewModel.copyTextToClipboard(context, label, text) },
                        onAddToHomeScreen = { viewModel.addActivePageToHomeScreen(context) },
                        onToggleGameMode = viewModel::toggleGameMode,
                        onOpenReportSafeBrowsing = viewModel::openSafeBrowsingReport,
                        onContextMenuAction = { id, target -> viewModel.handleContextMenuAction(context, id, target) },
                        onDismissContextMenu = viewModel::dismissContextMenu,
                        onUpdateReaderCustomCss = viewModel::updateReaderCustomCss,
                        onToggleDynamicColor = viewModel::toggleDynamicColor,
                        onToggleBlurEffect = {
                            viewModel.updateCustomization { cfg ->
                                cfg.copy(
                                    backdropStyle =
                                        if (cfg.backdropStyle == "Blur") {
                                            "Solid"
                                        } else {
                                            "Blur"
                                        },
                                )
                            }
                        },
                        onUpdateHistorySearchQuery = viewModel::updateHistorySearchQuery,
                        onRefreshLocalData = viewModel::refreshLocalData,
                        onSubmitSearchQuery = { q -> viewModel.submitAddressBarInput(q) },
                        onDeleteSearchHistoryItem = viewModel::deleteSearchHistoryItem,
                        onClearSearchHistory = viewModel::clearSearchHistory,
                        onToggleActiveBookmark = viewModel::toggleBookmarkForActiveTab,
                        onToggleActiveFavorite = viewModel::toggleFavoriteForActiveTab,
                        onToggleBookmarkFavorite = viewModel::setBookmarkFavorite,
                        onSaveManualBookmark = viewModel::saveManualBookmark,
                        onDeleteBookmark = viewModel::deleteBookmark,
                        onUpdateBookmarkTags = viewModel::updateBookmarkTags,
                        onToggleGoBackWithoutReloading = viewModel::toggleGoBackWithoutReloading,
                        onCycleUiFontScale = viewModel::cycleUiFontScalePercent,
                        onOpenTextSizePicker = {
                            viewModel.pushSheet(NoxSheet.TextSizeQuickPicker(currentTextSizePercent))
                        },
                        onImportHomepageBackground = { uri -> viewModel.importHomepageBackgroundFromUri(context, uri) },
                        onClearHomepageBackground = viewModel::clearHomepageBackground,
                        onOpenIncognitoTab = {
                            viewModel.collapsePillPanel()
                            viewModel.createNewTab(incognito = true, switchToBrowser = true)
                        },
                        onToggleIncognitoMode = viewModel::toggleIncognitoForNextTab,
                        onCloseAllIncognitoTabs = viewModel::closeAllIncognitoTabs,
                        onCloseAllTabs = viewModel::closeAllTabs,
                        onShareActivePage = { viewModel.shareActivePage(context) },
                        onToggleReaderSerif = viewModel::toggleReaderSerifFont,
                        onConfirmReaderMode = viewModel::confirmReaderMode,
                        onDismissReaderConfirm = viewModel::dismissReaderConfirm,
                        onOpenReaderSettings = {
                            viewModel.closeReaderMode()
                            viewModel.pushMorph(MorphSheet.ReaderMode)
                        },
                        onOpenPageInfo = viewModel::openPageInfoSheet,
                        onToggleSiteAdBlocking = viewModel::toggleSiteAdBlocking,
                        onSelectCustomDownloadFolder = { uri -> viewModel.selectCustomDownloadFolder(uri) },
                        onOpenRightSidebar = { forceTabs -> viewModel.openRightSidebar(forceTabs) },
                        onCloseRightSidebar = viewModel::closeRightSidebar,
                        onOpenRightSidebarPicker = {
                            viewModel.pushSheet(NoxSheet.RightSidebarPicker(currentSettings.rightSidebarContent))
                        },
                        onPickRightSidebarContent = viewModel::selectRightSidebarContent,
                        onOpenRightSidebarHistory = {
                            viewModel.openRightSidebar(
                                forceTabs = false,
                                forceHistory = true,
                            )
                        },
                        onOpenAddressBarButtonPicker = {
                            viewModel.pushSheet(NoxSheet.AddressBarButtonPicker(currentSettings.addressBarButton))
                        },
                        onPickAddressBarButton = viewModel::selectAddressBarButton,
                        onCreateTabGroup = viewModel::createTabGroup,
                        onUpdateTabGroup = viewModel::updateTabGroup,
                        onToggleTabGroupCollapsed = viewModel::toggleTabGroupCollapsed,
                        onMoveTabToGroup = viewModel::moveTabToGroup,
                        onRemoveTabFromGroup = viewModel::removeTabFromGroup,
                        onCloseTabGroup = viewModel::closeTabGroup,
                        onOpenTabDisplayFormPicker = {
                            viewModel.pushSheet(NoxSheet.TabDisplayFormPicker(currentSettings.tabDisplayForm))
                        },
                        onPickTabDisplayForm = viewModel::selectTabDisplayForm,
                        onToggleTabDisplayForm = viewModel::toggleTabDisplayForm,
                        onRequestTabThumbnail = viewModel::requestTabThumbnail,
                        onDropTabOnTab = viewModel::handleTabDropOnTab,
                        onReorderTabInList = viewModel::reorderTabInList,
                    )
                }

            val extendedBundle =
                com.onlasdan.nox.ui.state.ExtendedFeaturesBundle(
                    state =
                        com.onlasdan.nox.ui.state.ExtendedFeaturesState(
                            savedPasswords = savedPasswords,
                            searchHistory = searchHistory,
                            historySearchQuery = historySearchQuery,
                            searchedHistory = searchedHistory,
                            userScripts = userScripts,
                            savedPages = savedPages,
                            adFilterSubscriptions = adFilterSubscriptions,
                            networkLogs = networkLogs,
                            sniffedResources = sniffedResources,
                            blockedSessionCount = blockedSessionCount,
                            activeTabBlockedCount = activeTabBlockedCount,
                            totalAdsBlocked = totalAdsBlocked,
                            activeAdRuleCount = activeAdRuleCount,
                            isUpdatingFilters = isUpdatingFilters,
                            isUpdatingScripts = isUpdatingScripts,
                            isSyncingWebDav = isSyncingWebDav,
                            isRefreshingLocalData = isRefreshingLocalData,
                            isGameMode = isGameMode,
                            readAloudState = readAloudState,
                            pendingPasswordSave = pendingPasswordSave,
                            contextMenuTarget = contextMenuTarget,
                            isIncognitoMode = pendingIncognito,
                            isRightSidebarOpen = isRightSidebarOpen,
                            rightSidebarForceTabs = rightSidebarForceTabs,
                            rightSidebarForceHistory = rightSidebarForceHistory,
                            tabFavicons = tabFavicons,
                            tabThumbnails = tabThumbnails,
                            isLoadingSuggestions = isLoadingSuggestions,
                            activeSearchEngineName =
                                UrlHelper.extractSuggestionQuery(addressInput, effectiveSettings)?.engine?.name
                                    ?: effectiveSettings.searchEngineName,
                            isLoadingReader = isLoadingReader,
                            pendingReaderConfirm = pendingReaderConfirm,
                        ),
                    actions = extendedActions,
                )

            // Guard root back gesture on Homepage: prompt clear-on-exit if enabled,
            // otherwise require double-back within 2s so accidental gestures don't close the app.
            val lastRootBackPressMs = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
            BackHandler(
                enabled =
                    isAtBrowserRoot &&
                        sheetStack.isEmpty() &&
                        morphStack.isEmpty() &&
                        !isFullScreen &&
                        !isEditingAddress &&
                        !isFindOpen &&
                        viewSourceHtml == null &&
                        readerContent == null &&
                        (activeTab?.isHomepage != false),
            ) {
                if (settings.clearDataOnExitEnabled) {
                    viewModel.pushSheet(NoxSheet.ClearOnExit())
                } else {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastRootBackPressMs.longValue <= DOUBLE_BACK_PRESS_WINDOW_MS) {
                        finish()
                    } else {
                        lastRootBackPressMs.longValue = now
                        viewModel.showToast("Tekan kembali sekali lagi untuk keluar")
                    }
                }
            }

            val sharedBackdropState = rememberFrostedBackdropState()
            sharedBackdropState.backdropStyle = effectiveSettings.customization.backdropStyle
            androidx.compose.runtime.CompositionLocalProvider(
                com.onlasdan.nox.ui.state.LocalExtendedFeatures provides extendedBundle,
                LocalFrostedBackdropState provides sharedBackdropState,
            ) {
                NoxTheme(
                    nightMode = effectiveNightMode,
                    dynamicColor = dynamicColorEnabled,
                    fontChoice = effectiveSettings.fontChoice,
                    uiFontScalePercent = effectiveSettings.uiFontScalePercent,
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0),
                    ) { innerPadding ->
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = NoxRoute.Browser,
                                enterTransition = { EnterTransition.None },
                                exitTransition = { ExitTransition.None },
                                popEnterTransition = { EnterTransition.None },
                                popExitTransition = { ExitTransition.None },
                            ) {
                                composable<NoxRoute.Browser> {
                                    BrowserScreen(
                                        activeTab = activeTab,
                                        tabs = tabs,
                                        bookmarks = bookmarks,
                                        downloads = downloads,
                                        settings = effectiveSettings,
                                        dnsTestState = dnsTestState,
                                        cacheSizeMb = cacheSizeMb,
                                        morphStack = morphStack,
                                        isIncognitoNext = pendingIncognito,
                                        favorites = favorites,
                                        recentHistory = history,
                                        isEditingAddress = isEditingAddress,
                                        addressInput = addressInput,
                                        suggestions = suggestions,
                                        isFindOpen = isFindOpen,
                                        findQuery = findQuery,
                                        findMatchCount = findMatchCount,
                                        findActiveIndex = findActiveIndex,
                                        viewSourceHtml = viewSourceHtml,
                                        readerContent = readerContent,
                                        toolbarsHidden = toolbarsHidden,
                                        isFullScreen = isFullScreen,
                                        webViewPool = webViewPool,
                                        onBeginEditAddress = { viewModel.beginEditAddress(fromHomeSearch = false) },
                                        onUpdateAddressInput = viewModel::updateAddressInput,
                                        onClearAddressInput = viewModel::clearAddressInput,
                                        onExpandAddressInput = viewModel::toggleExpandAddressInput,
                                        onSubmitAddress = { viewModel.submitAddressBarInput() },
                                        onCancelEditAddress = viewModel::cancelEditAddress,
                                        onOpenSuggestion = { item, openInNewTab ->
                                            viewModel.openSuggestion(item, openInNewTab)
                                        },
                                        onOpenUrl = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
                                        onOpenIncognito = { viewModel.openNewIncognitoTabImmediately() },
                                        onOpenDownloads = { viewModel.pushMorph(MorphSheet.Downloads) },
                                        onOpenSettings = { viewModel.selectMorphRoot(MorphSheet.Settings) },
                                        onReload = viewModel::reloadActiveTab,
                                        onOpenReader = viewModel::openReaderMode,
                                        onExitFullScreen = viewModel::exitFullScreen,
                                        onBack = viewModel::navigateBackInTab,
                                        onForward = viewModel::navigateForwardInTab,
                                        onHome = viewModel::goHomeForActiveTab,
                                        onSelectMorphRoot = viewModel::selectMorphRoot,
                                        onPushMorph = viewModel::pushMorph,
                                        onPopMorph = viewModel::popMorph,
                                        onCollapseAll = viewModel::collapsePillPanel,
                                        menuLowerToHalfTrigger = menuLowerToHalfTrigger,
                                        menuDismissTrigger = menuDismissTrigger,
                                        onMenuAnchorChanged = viewModel::onMenuSheetAnchorChanged,
                                        onNewTabLongPress = {
                                            viewModel.createNewTab(incognito = false, switchToBrowser = true)
                                        },
                                        onSelectTab = viewModel::selectTab,
                                        onCloseTab = viewModel::closeTab,
                                        onNewTab = {
                                            viewModel.createNewTab(
                                                incognito = pendingIncognito,
                                                switchToBrowser = true,
                                            )
                                        },
                                        onMenuItemClick = handleMenuAction,
                                        onReorderMenuItems = viewModel::reorderMenuItems,
                                        onSelectTabChip = viewModel::selectTab,
                                        onFindQueryChange = viewModel::updateFindQuery,
                                        onFindStep = viewModel::findStep,
                                        onCloseFind = viewModel::closeFindInPage,
                                        onCloseViewSource = viewModel::closeViewSource,
                                        onCopyViewSource = { viewModel.copyViewSource(context) },
                                        onCloseReader = viewModel::closeReaderMode,
                                        onOpenUserAgent = {
                                            viewModel.pushSheet(
                                                NoxSheet.UserAgentPicker(
                                                    current = settings.userAgentName,
                                                    options =
                                                        (NoxDefaults.builtinUserAgents + settings.customUserAgents)
                                                            .map {
                                                                it.name
                                                            },
                                                ),
                                            )
                                        },
                                        onClearCache = viewModel::clearCacheOnly,
                                        onOpenAdBlock = { viewModel.pushSheet(NoxSheet.AdBlockingPreview()) },
                                        onToggleNightMode = viewModel::toggleNightMode,
                                        onToggleFollowSystemDark = viewModel::toggleFollowSystemDarkMode,
                                        onToggleShowImages = viewModel::toggleShowImages,
                                        onToggleDesktopSiteGlobal = viewModel::toggleDesktopSiteGlobal,
                                        onToggleSearchSuggestions = viewModel::toggleSearchSuggestions,
                                        onOpenHomepagePicker = {
                                            viewModel.pushSheet(
                                                NoxSheet.HomepagePicker(
                                                    current = settings.homepageMode.label,
                                                    options = listOf("Default", "Blank page", "Bookmarks", "Webpage"),
                                                ),
                                            )
                                        },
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
                                        onToggleUndoCloseTab = {
                                            viewModel.updateSettings {
                                                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
                                            }
                                        },
                                        onToggleClearOnExit = {
                                            viewModel.updateSettings {
                                                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
                                            }
                                        },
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
                                        onDeleteBookmark = viewModel::deleteBookmark,
                                        onImportBookmarksUri = { uri ->
                                            viewModel.importBookmarksFromUri(context, uri)
                                        },
                                        onExportBookmarksUri = { uri -> viewModel.exportBookmarksToUri(context, uri) },
                                        onDeleteHistoryItem = viewModel::deleteHistoryItem,
                                        onClearAllHistory = viewModel::clearHistory,
                                        onOpenDownloadFile = { dl -> viewModel.openDownloadedFile(context, dl) },
                                        onOpenFindInPage = viewModel::openFindInPage,
                                        onOpenViewSource = viewModel::openViewSource,
                                        onConfirmClearData = viewModel::executeClearData,
                                        onUpdateSiteConfig = viewModel::updateSiteConfig,
                                        onToggleReaderConfirm = {
                                            viewModel.updateSettings {
                                                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
                                            }
                                        },
                                        onSelectReaderTheme = viewModel::setReaderTheme,
                                        onReaderTextSizeChange = viewModel::setReaderTextSize,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onToggleAdvanced = { key ->
                                            viewModel.updateSettings { cfg ->
                                                val adv = cfg.advanced
                                                val next =
                                                    when (key) {
                                                        "saveData" -> {
                                                            adv.copy(saveData = !adv.saveData)
                                                        }

                                                        "sniffer" -> {
                                                            adv.copy(showSnifferButton = !adv.showSnifferButton)
                                                        }

                                                        "webdebug" -> {
                                                            adv.copy(
                                                                enableWebpageDebugging = !adv.enableWebpageDebugging,
                                                            )
                                                        }

                                                        "predBack" -> {
                                                            adv.copy(
                                                                disablePredictiveBackGesture =
                                                                    !adv.disablePredictiveBackGesture,
                                                            )
                                                        }

                                                        "customTabs" -> {
                                                            adv.copy(disableCustomTabs = !adv.disableCustomTabs)
                                                        }

                                                        "safeBrowsing" -> {
                                                            adv.copy(disableSafeBrowsing = !adv.disableSafeBrowsing)
                                                        }

                                                        "sslWarn" -> {
                                                            adv.copy(ignoreSslWarnings = !adv.ignoreSslWarnings)
                                                        }

                                                        else -> {
                                                            adv
                                                        }
                                                    }
                                                cfg.copy(advanced = next)
                                            }
                                        },
                                        onUpdateCustomization = viewModel::updateCustomization,
                                        onToggleCustomizeMenuItem = viewModel::toggleMenuItemInMenu,
                                        onMoveCustomizeMenuItem = viewModel::moveMenuItem,
                                        onResetCustomizeMenuItems = viewModel::resetMenuItems,
                                        onToggleContextMenuItem = viewModel::toggleContextMenuItem,
                                        onResetContextMenuItems = viewModel::resetContextMenuItems,
                                        onApplyProxy = viewModel::applyProxySettings,
                                        onApplyDns = viewModel::applyDnsSettings,
                                        onTestDns = viewModel::testDnsResolution,
                                        onToastMessage = { msg -> viewModel.showToast(msg) },
                                        onConfirmPadam = viewModel::confirmPadam,
                                        onConfirmClearOnExit = { sel ->
                                            viewModel.executeClearData(sel)
                                            viewModel.clearSheets()
                                            finish()
                                        },
                                        onPickUserAgent = viewModel::selectUserAgent,
                                        onOpenCustomUserAgent = {
                                            viewModel.pushSheet(
                                                NoxSheet.CustomUserAgentInput(),
                                            )
                                        },
                                        onSaveCustomUserAgent = viewModel::addCustomUserAgent,
                                        onPickSearchEngine = viewModel::selectSearchEngine,
                                        onOpenCustomSearchEngine = {
                                            viewModel.pushSheet(
                                                NoxSheet.CustomSearchEngineInput(),
                                            )
                                        },
                                        onSaveCustomSearchEngine = viewModel::addCustomSearchEngine,
                                        onPickHomepage = viewModel::selectHomepageMode,
                                        onSaveCustomHomepageUrl = viewModel::saveCustomHomepageUrl,
                                        onPickDownloadManager = viewModel::selectDownloadManager,
                                        onPickDownloadLocation = viewModel::selectDownloadLocation,
                                        onPickVideoPlayer = viewModel::selectVideoPlayer,
                                        onPickAdBlock = { choice ->
                                            viewModel.popSheet()
                                            val enable = choice == "Enabled"
                                            if (enable != settings.adBlockingEnabled) {
                                                viewModel.toggleAdBlocking()
                                            }
                                        },
                                        onPickTextSize = viewModel::selectTextSizePercent,
                                        onPickOrientation = viewModel::selectOrientation,
                                        onPickLanguage = viewModel::selectLanguage,
                                        onPickFont = viewModel::selectFont,
                                    )
                                }

                                composable<NoxRoute.Tabs> {
                                    TabSwitcherScreen(
                                        tabs = tabs,
                                        activeTabId = activeTabId,
                                        onSelectTab = viewModel::selectTab,
                                        onCloseTab = viewModel::closeTab,
                                        onNewTab = {
                                            viewModel.createNewTab(
                                                incognito = pendingIncognito,
                                                switchToBrowser = true,
                                            )
                                        },
                                        onReloadActive = viewModel::reloadActiveTab,
                                        onDone = {
                                            navController.popBackStack(NoxRoute.Browser, inclusive = false)
                                        },
                                    )
                                }

                                composable<NoxRoute.Menu> {
                                    MenuScreen(
                                        settings = effectiveSettings,
                                        isDesktopActive = activeTab?.isDesktopSite == true,
                                        isIncognitoNext = pendingIncognito,
                                        onMenuItemClick = handleMenuAction,
                                        onReorderMenuItems = viewModel::reorderMenuItems,
                                        onCustomizeMenu = { navController.navigate(NoxRoute.CustomizeMenu) },
                                        onClose = { navController.popBackStack() },
                                    )
                                }

                                composable<NoxRoute.Tools> {
                                    ToolsScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onFindInPage = viewModel::openFindInPage,
                                        onViewSource = viewModel::openViewSource,
                                        onReaderMode = viewModel::openReaderMode,
                                        onToggleShowImages = viewModel::toggleShowImages,
                                        onOpenUserAgent = {
                                            viewModel.pushSheet(
                                                NoxSheet.UserAgentPicker(
                                                    current = effectiveSettings.userAgentName,
                                                    options =
                                                        (
                                                            NoxDefaults.builtinUserAgents +
                                                                effectiveSettings.customUserAgents
                                                        ).map { it.name },
                                                ),
                                            )
                                        },
                                        onOpenSiteConfig = { navController.navigate(NoxRoute.SiteConfig) },
                                    )
                                }

                                composable<NoxRoute.Bookmarks> {
                                    BookmarksScreen(
                                        bookmarks = bookmarks,
                                        onBack = { navController.popBackStack() },
                                        onOpenBookmark = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
                                        onDeleteBookmark = viewModel::deleteBookmark,
                                        onImportUri = { uri -> viewModel.importBookmarksFromUri(context, uri) },
                                        onExportUri = { uri -> viewModel.exportBookmarksToUri(context, uri) },
                                    )
                                }

                                composable<NoxRoute.History> {
                                    HistoryScreen(
                                        history = history,
                                        onBack = { navController.popBackStack() },
                                        onOpenHistory = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
                                        onDeleteHistoryItem = viewModel::deleteHistoryItem,
                                        onClearAllHistory = viewModel::clearHistory,
                                    )
                                }

                                composable<NoxRoute.Downloads> {
                                    DownloadsScreen(
                                        downloads = downloads,
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onDownloadClick = { dl -> viewModel.openDownloadedFile(context, dl) },
                                    )
                                }

                                composable<NoxRoute.Settings> {
                                    SettingsScreen(
                                        settings = effectiveSettings,
                                        cacheSizeMb = cacheSizeMb,
                                        onBack = { navController.popBackStack() },
                                        onOpenUserAgent = {
                                            viewModel.pushSheet(
                                                NoxSheet.UserAgentPicker(
                                                    current = effectiveSettings.userAgentName,
                                                    options =
                                                        (
                                                            NoxDefaults.builtinUserAgents +
                                                                effectiveSettings.customUserAgents
                                                        ).map { it.name },
                                                ),
                                            )
                                        },
                                        onClearCache = viewModel::clearCacheOnly,
                                        onOpenClearData = { navController.navigate(NoxRoute.ClearData) },
                                        onOpenAdBlock = { viewModel.pushSheet(NoxSheet.AdBlockingPreview()) },
                                        onOpenSiteConfig = { navController.navigate(NoxRoute.SiteConfig) },
                                        onOpenPasswordManager = { navController.navigate(NoxRoute.PasswordManager) },
                                        onToggleNightMode = viewModel::toggleNightMode,
                                        onToggleFollowSystemDark = viewModel::toggleFollowSystemDarkMode,
                                        onToggleShowImages = viewModel::toggleShowImages,
                                        onToggleDesktopSiteGlobal = viewModel::toggleDesktopSiteGlobal,
                                        onToggleSearchSuggestions = viewModel::toggleSearchSuggestions,
                                        onOpenReaderMode = { navController.navigate(NoxRoute.ReaderMode) },
                                        onOpenToolbars = { navController.navigate(NoxRoute.Toolbars) },
                                        onOpenCustomization = { navController.navigate(NoxRoute.Customization) },
                                        onOpenCustomizeMenu = { navController.navigate(NoxRoute.CustomizeMenu) },
                                        onOpenCustomizeContext = {
                                            navController.navigate(
                                                NoxRoute.CustomizeContextMenu,
                                            )
                                        },
                                        onOpenHomepage = {
                                            viewModel.pushSheet(
                                                NoxSheet.HomepagePicker(
                                                    current = settings.homepageMode.label,
                                                    options = listOf("Default", "Blank page", "Bookmarks", "Webpage"),
                                                ),
                                            )
                                        },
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
                                        onToggleUndoCloseTab = {
                                            viewModel.updateSettings {
                                                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
                                            }
                                        },
                                        onToggleClearOnExit = {
                                            viewModel.updateSettings {
                                                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
                                            }
                                        },
                                        onOpenPrivacy = { navController.navigate(NoxRoute.Privacy) },
                                        onOpenAdvanced = { navController.navigate(NoxRoute.Advanced) },
                                        onOpenProxy = { navController.navigate(NoxRoute.ProxySettings) },
                                        onOpenDns = { navController.navigate(NoxRoute.DnsSettings) },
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
                                }

                                composable<NoxRoute.ClearData> {
                                    ClearDataScreen(
                                        initialSelection = settings.clearDataSelection,
                                        onBack = { navController.popBackStack() },
                                        onConfirmClear = viewModel::executeClearData,
                                    )
                                }

                                composable<NoxRoute.SiteConfig> {
                                    SiteConfigScreen(
                                        siteConfig = settings.siteConfig,
                                        userAgentName = settings.userAgentName,
                                        onBack = { navController.popBackStack() },
                                        onOpenUserAgent = {
                                            viewModel.pushSheet(
                                                NoxSheet.UserAgentPicker(
                                                    current = settings.userAgentName,
                                                    options =
                                                        (NoxDefaults.builtinUserAgents + settings.customUserAgents)
                                                            .map {
                                                                it.name
                                                            },
                                                ),
                                            )
                                        },
                                        onUpdateSiteConfig = viewModel::updateSiteConfig,
                                    )
                                }

                                composable<NoxRoute.ReaderMode> {
                                    ReaderModeScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onToggleConfirm = {
                                            viewModel.updateSettings {
                                                it.copy(readerRequireConfirmation = !it.readerRequireConfirmation)
                                            }
                                        },
                                        onSelectTheme = viewModel::setReaderTheme,
                                        onTextSizeChange = viewModel::setReaderTextSize,
                                    )
                                }

                                composable<NoxRoute.Toolbars> {
                                    ToolbarsScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onToggleAutoHide = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    autoHideToolbars = !it.autoHideToolbars,
                                                )
                                            }
                                        },
                                        onToggleTabBar = {
                                            viewModel.updateSettings { it.copy(enableTabBar = !it.enableTabBar) }
                                        },
                                        onCycleUrlFieldContent = {
                                            viewModel.updateSettings {
                                                val next =
                                                    if (it.urlFieldContent == UrlFieldContent.DOMAIN) {
                                                        UrlFieldContent.FULL_URL
                                                    } else {
                                                        UrlFieldContent.DOMAIN
                                                    }
                                                it.copy(urlFieldContent = next)
                                            }
                                        },
                                        onToggleColorMode = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    colorModeAutoAdjust = !it.colorModeAutoAdjust,
                                                )
                                            }
                                        },
                                    )
                                }

                                composable<NoxRoute.Privacy> {
                                    PrivacyScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onToggleDnt = {
                                            viewModel.updateSettings {
                                                it.copy(privacy = it.privacy.copy(doNotTrack = !it.privacy.doNotTrack))
                                            }
                                        },
                                        onToggleWebRtc = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    privacy =
                                                        it.privacy.copy(
                                                            disableWebRtc = !it.privacy.disableWebRtc,
                                                        ),
                                                )
                                            }
                                        },
                                        onToggleDoNotSell = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    privacy =
                                                        it.privacy.copy(
                                                            doNotSellOrShareData = !it.privacy.doNotSellOrShareData,
                                                        ),
                                                )
                                            }
                                        },
                                    )
                                }

                                composable<NoxRoute.Advanced> {
                                    AdvancedScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onToggle = { key ->
                                            viewModel.updateSettings { cfg ->
                                                val adv = cfg.advanced
                                                val next =
                                                    when (key) {
                                                        "saveData" -> {
                                                            adv.copy(saveData = !adv.saveData)
                                                        }

                                                        "sniffer" -> {
                                                            adv.copy(showSnifferButton = !adv.showSnifferButton)
                                                        }

                                                        "webdebug" -> {
                                                            adv.copy(
                                                                enableWebpageDebugging = !adv.enableWebpageDebugging,
                                                            )
                                                        }

                                                        "predBack" -> {
                                                            adv.copy(
                                                                disablePredictiveBackGesture =
                                                                    !adv.disablePredictiveBackGesture,
                                                            )
                                                        }

                                                        "customTabs" -> {
                                                            adv.copy(disableCustomTabs = !adv.disableCustomTabs)
                                                        }

                                                        "safeBrowsing" -> {
                                                            adv.copy(disableSafeBrowsing = !adv.disableSafeBrowsing)
                                                        }

                                                        "sslWarn" -> {
                                                            adv.copy(ignoreSslWarnings = !adv.ignoreSslWarnings)
                                                        }

                                                        else -> {
                                                            adv
                                                        }
                                                    }
                                                cfg.copy(advanced = next)
                                            }
                                        },
                                    )
                                }

                                composable<NoxRoute.PasswordManager> {
                                    PasswordManagerScreen(
                                        offerToSave = effectiveSettings.offerToSavePasswords,
                                        onBack = { navController.popBackStack() },
                                        onToggleOfferToSave = {
                                            viewModel.updateSettings {
                                                it.copy(offerToSavePasswords = !it.offerToSavePasswords)
                                            }
                                        },
                                        onToastMessage = { msg -> viewModel.showToast(msg) },
                                        neverSaveDomains = effectiveSettings.neverSavePasswordDomains,
                                    )
                                }

                                composable<NoxRoute.AdBlocking> {
                                    com.onlasdan.nox.ui.screens.AdBlockingScreen(
                                        settings = effectiveSettings,
                                        subscriptions = adFilterSubscriptions,
                                        blockedSessionCount = blockedSessionCount,
                                        activeTabBlockedCount = activeTabBlockedCount,
                                        totalAdsBlocked = totalAdsBlocked,
                                        activeRuleCount = activeAdRuleCount,
                                        isUpdatingFilters = isUpdatingFilters,
                                        onBack = { navController.popBackStack() },
                                        onToggleEnabled = viewModel::toggleAdBlocking,
                                        onToggleBuiltin = viewModel::toggleBuiltinAdFilters,
                                        onAddCustomFilter = viewModel::addCustomAdFilter,
                                        onRemoveCustomFilter = viewModel::removeCustomAdFilter,
                                        onRemoveCosmeticSelector = viewModel::removeCosmeticAdSelector,
                                        onAddSubscription = viewModel::addAdFilterSubscription,
                                        onToggleSubscription = viewModel::toggleAdSubscription,
                                        onDeleteSubscription = viewModel::deleteAdSubscription,
                                        onUpdateAllSubscriptions = viewModel::updateAllAdSubscriptions,
                                        onStartMarkAsAd = viewModel::startMarkAsAd,
                                    )
                                }

                                composable<NoxRoute.Scripts> {
                                    com.onlasdan.nox.ui.screens.ScriptsScreen(
                                        settings = effectiveSettings,
                                        scripts = userScripts,
                                        isUpdatingScripts = isUpdatingScripts,
                                        onBack = { navController.popBackStack() },
                                        onToggleScriptsEnabled = viewModel::toggleScriptsEnabled,
                                        onCycleUpdateInterval = viewModel::cycleScriptsUpdateInterval,
                                        onUpdateAllScripts = viewModel::updateAllUserScripts,
                                        onSaveScript = viewModel::saveUserScript,
                                        onToggleScript = viewModel::toggleUserScript,
                                        onDeleteScript = viewModel::deleteUserScript,
                                    )
                                }

                                composable<NoxRoute.ResourceSniffer> {
                                    com.onlasdan.nox.ui.screens.ResourceSnifferScreen(
                                        resources = sniffedResources,
                                        onBack = { navController.popBackStack() },
                                        onRescan = viewModel::rescanSnifferForActiveTab,
                                        onCopyUrl = { url -> viewModel.copyTextToClipboard(context, "URL media", url) },
                                        onDownloadResource = viewModel::downloadSniffedResource,
                                        onPlayExternal = { item -> viewModel.playMediaExternally(context, item) },
                                        onClear = viewModel::clearSniffedResources,
                                        showPopupButton = effectiveSettings.advanced.showSnifferButton,
                                        onToggleShowPopupButton = viewModel::toggleShowSnifferButton,
                                    )
                                }

                                composable<NoxRoute.NetworkLog> {
                                    com.onlasdan.nox.ui.screens.NetworkLogScreen(
                                        entries = networkLogs,
                                        onBack = { navController.popBackStack() },
                                        onCopyUrl = { url -> viewModel.copyTextToClipboard(context, "URL", url) },
                                        onBlockDomain = { dom -> viewModel.addCustomAdFilter("||$dom^") },
                                        onClear = viewModel::clearNetworkLogs,
                                    )
                                }

                                composable<NoxRoute.SavedPages> {
                                    com.onlasdan.nox.ui.screens.SavedPagesScreen(
                                        savedPages = savedPages,
                                        onBack = { navController.popBackStack() },
                                        onOpenSavedPage = viewModel::openSavedPageOffline,
                                        onDeleteSavedPage = viewModel::deleteSavedPage,
                                    )
                                }

                                composable<NoxRoute.WebDavSync> {
                                    com.onlasdan.nox.ui.screens.WebDavSyncScreen(
                                        settings = effectiveSettings,
                                        isSyncing = isSyncingWebDav,
                                        onBack = { navController.popBackStack() },
                                        onSaveWebDavConfig = viewModel::saveWebDavConfig,
                                        onUploadSync = viewModel::uploadWebDavSync,
                                        onDownloadSync = viewModel::downloadWebDavSync,
                                        onExportFullDataUri = { uri -> viewModel.exportFullBackupToUri(context, uri) },
                                        onImportFullDataUri = { uri ->
                                            viewModel.importFullBackupFromUri(context, uri)
                                        },
                                    )
                                }

                                composable<NoxRoute.Customization> {
                                    CustomizationScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateCustomization = viewModel::updateCustomization,
                                    )
                                }

                                composable<NoxRoute.CustomizeMenu> {
                                    CustomizeMenuScreen(
                                        activeItems = effectiveSettings.activeMenuItems,
                                        onBack = { navController.popBackStack() },
                                        onToggleItem = viewModel::toggleMenuItemInMenu,
                                        onMoveItem = viewModel::moveMenuItem,
                                        onReset = viewModel::resetMenuItems,
                                    )
                                }

                                composable<NoxRoute.CustomizeContextMenu> {
                                    CustomizeContextMenuScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onToggleItem = viewModel::toggleContextMenuItem,
                                        onReset = viewModel::resetContextMenuItems,
                                    )
                                }

                                composable<NoxRoute.ProxySettings> {
                                    ProxySettingsScreen(
                                        settings = effectiveSettings,
                                        onBack = { navController.popBackStack() },
                                        onApplyProxy = viewModel::applyProxySettings,
                                    )
                                }

                                composable<NoxRoute.DnsSettings> {
                                    DnsSettingsScreen(
                                        settings = effectiveSettings,
                                        dnsTestState = dnsTestState,
                                        onBack = { navController.popBackStack() },
                                        onApplyDns = viewModel::applyDnsSettings,
                                        onTestDns = viewModel::testDnsResolution,
                                    )
                                }

                                composable<NoxRoute.FontSettings> {
                                    FontSettingsScreen(
                                        settings = settings,
                                        onBack = { navController.popBackStack() },
                                        onSelectFontFamily = { family ->
                                            viewModel.updateSettings { it.copy(fontChoice = family) }
                                        },
                                        onUiFontScaleChange = { pct ->
                                            viewModel.updateSettings {
                                                it.copy(
                                                    uiFontScalePercent =
                                                        pct.coerceIn(
                                                            MIN_UI_FONT_SCALE_PERCENT,
                                                            MAX_UI_FONT_SCALE_PERCENT,
                                                        ),
                                                )
                                            }
                                        },
                                        onWebpageTextSizeChange = { pct ->
                                            viewModel.updateSettings {
                                                it.copy(
                                                    siteConfig =
                                                        it.siteConfig.copy(
                                                            textSizePercent =
                                                                pct.coerceIn(
                                                                    MIN_WEB_TEXT_SIZE_PERCENT,
                                                                    MAX_WEB_TEXT_SIZE_PERCENT,
                                                                ),
                                                        ),
                                                )
                                            }
                                        },
                                    )
                                }

                                composable<NoxRoute.ThemeSettings> {
                                    ThemeSettingsScreen(
                                        settings = settings,
                                        onBack = { navController.popBackStack() },
                                        onToggleNightMode = viewModel::toggleNightMode,
                                        onToggleDynamicColor = viewModel::toggleDynamicColor,
                                        onToggleBlurEffect = {
                                            viewModel.updateCustomization { cfg ->
                                                cfg.copy(
                                                    backdropStyle =
                                                        if (cfg.backdropStyle ==
                                                            "Blur"
                                                        ) {
                                                            "Solid"
                                                        } else {
                                                            "Blur"
                                                        },
                                                )
                                            }
                                        },
                                    )
                                }

                                composable<NoxRoute.About> {
                                    AboutScreen(onBack = { navController.popBackStack() })
                                }
                            }

                            // Dismiss top sheet on system back (takes priority over NavHost)
                            BackHandler(enabled = sheetStack.isNotEmpty()) {
                                viewModel.popSheet()
                            }

                            NoxBottomSheetStack(
                                sheets = sheetStack,
                                initialClearSelection = settings.clearDataSelection,
                                onDismissTop = viewModel::popSheet,
                                onConfirmPadam = viewModel::confirmPadam,
                                onConfirmClearOnExit = { sel ->
                                    viewModel.executeClearData(sel)
                                    viewModel.clearSheets()
                                    finish()
                                },
                                onPickUserAgent = viewModel::selectUserAgent,
                                onOpenCustomUserAgent = { viewModel.pushSheet(NoxSheet.CustomUserAgentInput()) },
                                onSaveCustomUserAgent = viewModel::addCustomUserAgent,
                                onPickSearchEngine = viewModel::selectSearchEngine,
                                onOpenCustomSearchEngine = { viewModel.pushSheet(NoxSheet.CustomSearchEngineInput()) },
                                onSaveCustomSearchEngine = viewModel::addCustomSearchEngine,
                                onPickHomepage = viewModel::selectHomepageMode,
                                onSaveCustomHomepageUrl = viewModel::saveCustomHomepageUrl,
                                onPickDownloadManager = viewModel::selectDownloadManager,
                                onPickDownloadLocation = viewModel::selectDownloadLocation,
                                onPickVideoPlayer = viewModel::selectVideoPlayer,
                                onPickAdBlock = { choice ->
                                    viewModel.popSheet()
                                    val enable = choice == "Enabled"
                                    if (enable != settings.adBlockingEnabled) {
                                        viewModel.toggleAdBlocking()
                                    }
                                },
                                onPickTextSize = viewModel::selectTextSizePercent,
                                onPickOrientation = viewModel::selectOrientation,
                                onPickLanguage = viewModel::selectLanguage,
                                onPickFont = viewModel::selectFont,
                            )

                            GlobalLoadingOverlay(state = globalLoadingState)

                            NoxToastOverlay(
                                toast = toastState,
                                onUndo = viewModel::undoCloseTab,
                                onDismiss = viewModel::dismissToast,
                            )

                            pendingPopupRequest?.let { popupReq ->
                                AlertDialog(
                                    onDismissRequest = viewModel::dismissPendingPopup,
                                    title = { Text("Izinkan pop-up?") },
                                    text = {
                                        Text(
                                            text = "Situs ingin membuka jendela baru:\n${popupReq.url}",
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = viewModel::approvePendingPopup) {
                                            Text("Buka di tab baru")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = viewModel::dismissPendingPopup) {
                                            Text("Blokir")
                                        }
                                    },
                                )
                            }

                            pendingExternalAppRequest?.let { appReq ->
                                AlertDialog(
                                    onDismissRequest = viewModel::dismissPendingExternalApp,
                                    title = { Text("Buka aplikasi eksternal?") },
                                    text = {
                                        Text(
                                            text = "Tautan ini ingin membuka aplikasi lain:\n${appReq.url}",
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                viewModel.dismissPendingExternalApp()
                                                runCatching {
                                                    val intent =
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(appReq.url)).apply {
                                                            addCategory(Intent.CATEGORY_BROWSABLE)
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    context.startActivity(intent)
                                                }.onFailure {
                                                    viewModel.showToast(
                                                        "Tidak ada aplikasi yang dapat membuka tautan ini.",
                                                    )
                                                }
                                            },
                                        ) {
                                            Text("Buka")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = viewModel::dismissPendingExternalApp) {
                                            Text("Batal")
                                        }
                                    },
                                )
                            }

                            customVideoView?.let { videoState ->
                                BackHandler(enabled = true) {
                                    viewModel.exitCustomVideoFullScreen()
                                }
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black),
                                ) {
                                    AndroidView(
                                        factory = { ctx ->
                                            FrameLayout(ctx).apply {
                                                layoutParams =
                                                    ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                    )
                                                setBackgroundColor(android.graphics.Color.BLACK)
                                            }
                                        },
                                        update = { container ->
                                            val v = videoState.view
                                            if (v.parent !== container) {
                                                (v.parent as? ViewGroup)?.removeView(v)
                                                container.removeAllViews()
                                                container.addView(
                                                    v,
                                                    ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ),
                                                )
                                            }
                                        },
                                        onRelease = { container ->
                                            container.removeAllViews()
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /**
     * Handles a pending file chooser request: builds the chooser intent
     * (with an optional camera capture intent) and launches it.
     */
    private fun handlePendingFileChooser(
        req: PendingFileChooserRequest,
        captureUriState: MutableState<Uri?>,
        fileChooserLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>,
    ) {
        val params = req.params
        val baseIntent =
            runCatching { params?.createIntent() }.getOrNull()
                ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
        if (params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
            baseIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        val hasCameraPermission =
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
        val captureIntent =
            if (params?.isCaptureEnabled == true && hasCameraPermission) {
                runCatching {
                    val captureDir = java.io.File(applicationContext.cacheDir, "captures").apply { mkdirs() }
                    val photoFile = java.io.File(captureDir, "capture_${System.currentTimeMillis()}.jpg")
                    val photoUri =
                        FileProvider.getUriForFile(
                            applicationContext,
                            "${applicationContext.packageName}.fileprovider",
                            photoFile,
                        )
                    captureUriState.value = photoUri
                    Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                        putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
                        addFlags(
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }.getOrNull()
            } else {
                captureUriState.value = null
                null
            }
        val chooser =
            Intent.createChooser(baseIntent, "Pilih file").apply {
                if (captureIntent != null) {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
                }
            }
        runCatching {
            fileChooserLauncher.launch(chooser)
        }.onFailure {
            captureUriState.value = null
            viewModel.completeFileChooser(null)
            viewModel.showToast("Pemilih file tidak tersedia di perangkat ini.")
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        val scheme = uri.scheme?.lowercase()
        val isViewHttpIntent =
            intent.action == Intent.ACTION_VIEW && (scheme == "http" || scheme == "https")
        if (isViewHttpIntent) {
            viewModel.openExternalUrl(uri.toString())
        }
    }

    override fun onDestroy() {
        viewModel.detachWebViewPool()
        if (webViewPoolLazy.isInitialized()) {
            webViewPool.destroyAll()
        }
        super.onDestroy()
    }
}
