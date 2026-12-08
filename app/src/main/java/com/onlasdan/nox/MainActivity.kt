package com.onlasdan.nox

import android.Manifest
import android.app.Activity
import android.content.Context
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
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.onlasdan.nox.data.local.AppDatabase
import com.onlasdan.nox.data.model.AdvancedSettings
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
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
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.AdBlockingScreenState
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.BookmarksScreen
import com.onlasdan.nox.ui.screens.BrowserScreen
import com.onlasdan.nox.ui.screens.BrowserScreenActions
import com.onlasdan.nox.ui.screens.BrowserScreenState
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
import com.onlasdan.nox.ui.screens.SettingsScreenActions
import com.onlasdan.nox.ui.screens.SettingsScreenState
import com.onlasdan.nox.ui.screens.SiteConfigScreen
import com.onlasdan.nox.ui.screens.TabSwitcherScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.screens.ToolsScreen
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.PendingExternalAppRequest
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.state.PendingPopupRequest
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.NoxTheme
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.ui.viewmodel.NoxViewModelFactory
import com.onlasdan.nox.webview.WebViewPool

/** Duplicated string literals extracted as constants. */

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
            NoxAppContent()
        }
    }

    /**
     * The root composable of the app: state wiring, effects, navigation and overlays.
     */
    @Composable
    private fun NoxAppContent() {
        val (settings, effectiveSettings, effectiveNightMode, dynamicColorEnabled) = rememberNoxAppThemeSettings()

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

        val webPermissionLauncher = rememberWebPermissionLauncher()

        WebPermissionEffect(pendingWebPermission, webPermissionLauncher)

        val fileChooserLauncher = rememberFileChooserLauncher(pendingCaptureUriState)

        PendingFileChooserEffect(pendingFileChooser, pendingCaptureUriState, fileChooserLauncher)

        GameModeKeepScreenOnEffect(isGameMode)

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
            computeDarkPageActive(
                DarkPageInputs(viewSourceHtml, readerContent, effectiveSettings, isAtBrowserRoot, activeTab),
            )

        DarkPageEffect(darkPageActive)

        OrientationEffect(settings, customVideoView)

        FullScreenEffect(isFullScreen, customVideoView)

        NavigateEventEffect(navigateEvent, navController)

        /**
         * The handle menu action of the main activity.
         */
        val menuActionDeps =
            MenuActionDeps(
                viewModel = viewModel,
                navController = navController,
                activeTab = activeTab,
                isAtBrowserRoot = isAtBrowserRoot,
                activity = this@MainActivity,
                settings = settings,
            )
        val handleMenuAction: (String) -> Unit = { label ->
            handleMenuActionFor(label, menuActionDeps)
        }

        val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
        val searchedHistory by viewModel.searchedHistory.collectAsStateWithLifecycle()

        val currentIsAtBrowserRoot = rememberUpdatedState(isAtBrowserRoot)
        val currentSettings = rememberUpdatedState(settings)
        val extendedActionsDeps =
            ExtendedActionsDeps(navController, context, currentIsAtBrowserRoot, currentSettings)
        val extendedActions =
            remember(viewModel, navController, context) {
                ExtendedFeaturesActions()
                    .withFirstHalfActions(extendedActionsDeps)
                    .withSecondHalfActions(extendedActionsDeps)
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
        RootBackHandler(
            inputs =
                RootBackInputs(
                    isAtBrowserRoot = isAtBrowserRoot,
                    sheetStack = sheetStack,
                    morphStack = morphStack,
                    isFullScreen = isFullScreen,
                    isEditingAddress = isEditingAddress,
                    isFindOpen = isFindOpen,
                    viewSourceHtml = viewSourceHtml,
                    readerContent = readerContent,
                    activeTab = activeTab,
                    clearDataOnExitEnabled = settings.clearDataOnExitEnabled,
                ),
        )

        NoxAppShell(
            inputs = NoxAppShellInputs(effectiveSettings, effectiveNightMode, dynamicColorEnabled, extendedBundle),
        ) {
            NoxNavHost(navController, viewModel, handleMenuAction)

            // Dismiss top sheet on system back (takes priority over NavHost)
            BackHandler(enabled = sheetStack.isNotEmpty()) {
                viewModel.popSheet()
            }

            NoxSheetStackOverlay(viewModel, sheetStack, settings)

            GlobalLoadingOverlay(state = globalLoadingState)

            NoxToastOverlay(
                toast = toastState,
                onUndo = viewModel::undoCloseTab,
                onDismiss = viewModel::dismissToast,
            )

            PendingPopupDialog(viewModel, pendingPopupRequest)

            PendingExternalAppDialog(viewModel, pendingExternalAppRequest, context)

            CustomVideoViewOverlay(viewModel, customVideoView)
        }
    }

    /** The settings and derived theme values of the app content. */
    private data class NoxAppThemeSettings(
        /** The raw settings. */
        val settings: NoxSettings,
        /** The settings with the effective night mode and dynamic color applied. */
        val effectiveSettings: NoxSettings,
        /** The effective night mode. */
        val effectiveNightMode: Boolean,
        /** Whether dynamic color is enabled. */
        val dynamicColorEnabled: Boolean,
    )

    /** Collects the settings and derives the effective night mode and settings. */
    @Composable
    private fun rememberNoxAppThemeSettings(): NoxAppThemeSettings {
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
        val systemInDark = isSystemInDarkTheme()
        val currentSystemInDark by rememberUpdatedState(systemInDark)
        LaunchedEffect(systemInDark) {
            viewModel.syncSystemDarkMode(systemInDark)
        }
        val effectiveNightMode = rememberEffectiveNightMode(settings, currentSystemInDark)
        val effectiveSettings = rememberEffectiveSettings(settings, effectiveNightMode, dynamicColorEnabled)
        return NoxAppThemeSettings(settings, effectiveSettings, effectiveNightMode, dynamicColorEnabled)
    }

    /** Derives the effective night mode from the settings and the system theme. */
    @Composable
    private fun rememberEffectiveNightMode(settings: NoxSettings, currentSystemInDark: Boolean): Boolean {
        val effectiveNightMode by remember(settings, currentSystemInDark) {
            derivedStateOf {
                if (settings.followSystemDarkMode) {
                    currentSystemInDark
                } else {
                    settings.nightMode
                }
            }
        }
        return effectiveNightMode
    }

    /** Derives the effective settings with night mode and dynamic color applied. */
    @Composable
    private fun rememberEffectiveSettings(
        settings: NoxSettings,
        effectiveNightMode: Boolean,
        dynamicColorEnabled: Boolean,
    ): NoxSettings {
        val effectiveSettings by remember(settings, effectiveNightMode, dynamicColorEnabled) {
            derivedStateOf {
                settings.copy(
                    nightMode = effectiveNightMode,
                    dynamicColorEnabled = dynamicColorEnabled,
                )
            }
        }
        return effectiveSettings
    }

    /** The launcher that completes a pending web permission request. */
    @Composable
    private fun rememberWebPermissionLauncher(): ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>> =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            viewModel.completeWebPermission(results)
        }

    /** Launches the web permission request when a pending request arrives. */
    @Composable
    private fun WebPermissionEffect(
        pendingWebPermission: PendingWebPermissionRequest?,
        webPermissionLauncher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
    ) {
        LaunchedEffect(pendingWebPermission?.id) {
            pendingWebPermission?.let { req ->
                if (req.androidPermissions.isEmpty()) {
                    viewModel.completeWebPermission(emptyMap())
                } else {
                    webPermissionLauncher.launch(req.androidPermissions.toTypedArray())
                }
            }
        }
    }

    /** Resolves the URIs chosen by the file chooser result, preferring multi-select results. */
    private fun resolveFileChooserUris(result: ActivityResult, captureUri: Uri?): Array<Uri>? {
        if (result.resultCode != Activity.RESULT_OK) {
            return null
        }
        val data = result.data
        val clip = data?.clipData
        return when {
            clip != null && clip.itemCount > 0 -> Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
            data != null -> parseChooserResult(result, data, captureUri)
            captureUri != null -> arrayOf(captureUri)
            else -> null
        }
    }

    /** Parses the chooser result data into URIs, falling back to the capture URI. */
    private fun parseChooserResult(
        result: ActivityResult,
        data: Intent,
        captureUri: Uri?,
    ): Array<Uri>? =
        WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
            ?: captureUri?.let { arrayOf(it) }

    /** The launcher that completes a pending file chooser request. */
    @Composable
    private fun rememberFileChooserLauncher(
        pendingCaptureUriState: MutableState<Uri?>,
    ): ManagedActivityResultLauncher<Intent, ActivityResult> =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val captureUri = pendingCaptureUriState.value
            pendingCaptureUriState.value = null
            viewModel.completeFileChooser(resolveFileChooserUris(result, captureUri))
        }

    /** Launches the file chooser for a pending request. */
    @Composable
    private fun PendingFileChooserEffect(
        pendingFileChooser: PendingFileChooserRequest?,
        pendingCaptureUriState: MutableState<Uri?>,
        fileChooserLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>,
    ) {
        LaunchedEffect(pendingFileChooser?.id) {
            pendingFileChooser?.let { req ->
                handlePendingFileChooser(req, pendingCaptureUriState, fileChooserLauncher)
            }
        }
    }

    /** Keeps the screen on while game mode is active. */
    @Composable
    private fun GameModeKeepScreenOnEffect(isGameMode: Boolean) {
        LaunchedEffect(isGameMode) {
            if (isGameMode) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    /** Applies the requested orientation, freeing it for custom video playback. */
    @Composable
    private fun OrientationEffect(settings: NoxSettings, customVideoView: CustomVideoViewState?) {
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
    }

    /** Hides or shows the system bars for fullscreen and custom video playback. */
    @Composable
    private fun FullScreenEffect(isFullScreen: Boolean, customVideoView: CustomVideoViewState?) {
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
    }

    /** Navigates when the view model emits a navigation event. */
    @Composable
    private fun NavigateEventEffect(navigateEvent: NoxRoute?, navController: NavHostController) {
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
    }

    /** The inputs for deciding whether the page behind the system bars is dark. */
    private data class DarkPageInputs(
        /** The view-source HTML, or null when not viewing source. */
        val viewSourceHtml: String?,
        /** The reader content, or null when reader mode is off. */
        val readerContent: ReaderContent?,
        /** The effective settings. */
        val effectiveSettings: NoxSettings,
        /** Whether the current route is the browser root. */
        val isAtBrowserRoot: Boolean,
        /** The active tab, or null when none. */
        val activeTab: BrowserTab?,
    )

    /** Returns whether the page behind the system bars is dark. */
    private fun computeDarkPageActive(inputs: DarkPageInputs): Boolean =
        when {
            inputs.viewSourceHtml != null -> true
            inputs.readerContent != null -> isDarkReaderTheme(inputs.effectiveSettings)
            inputs.effectiveSettings.nightMode -> true
            isDarkHomepageBackground(inputs) -> true
            else -> false
        }

    /** Returns whether the reader theme is a dark theme. */
    private fun isDarkReaderTheme(settings: NoxSettings): Boolean =
        settings.readerTheme == ReaderTheme.GELAP || settings.readerTheme == ReaderTheme.ARANG

    /** Returns whether the homepage uses a dark background theme. */
    private fun isDarkHomepageBackground(inputs: DarkPageInputs): Boolean =
        inputs.isAtBrowserRoot &&
            inputs.activeTab?.isHomepage != false &&
            inputs.effectiveSettings.customization.backgroundThemeColor == "Dark"

    /** Returns the system bar style for a dark or light page. */
    private fun darkPageSystemBarStyle(darkPageActive: Boolean): SystemBarStyle =
        if (darkPageActive) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }

    /** Applies the system bar styles for a dark or light page. */
    @Composable
    private fun DarkPageEffect(darkPageActive: Boolean) {
        LaunchedEffect(darkPageActive) {
            val style = darkPageSystemBarStyle(darkPageActive)
            enableEdgeToEdge(
                statusBarStyle = style,
                navigationBarStyle = style,
            )
            window.decorView.setBackgroundColor(
                if (darkPageActive) {
                    android.graphics.Color.parseColor("#17191C")
                } else {
                    android.graphics.Color.WHITE
                },
            )
        }
    }

    /** The dependencies of the extended features actions. */
    private data class ExtendedActionsDeps(
        /** The navigation controller. */
        val navController: NavHostController,
        /** The activity context. */
        val context: Context,
        /** The live browser-root state. */
        val currentIsAtBrowserRoot: State<Boolean>,
        /** The live settings state. */
        val currentSettings: State<NoxSettings>,
    )

    /** Attaches the first half of the extended features actions. */
    private fun ExtendedFeaturesActions.withFirstHalfActions(deps: ExtendedActionsDeps): ExtendedFeaturesActions {
        var actions = this
        actions = actions.withAdBlockingAActions(viewModel, deps.navController, deps.currentIsAtBrowserRoot)
        actions = actions.withAdBlockingBActions(viewModel)
        actions = actions.withScriptsActions(viewModel, deps.navController, deps.currentIsAtBrowserRoot)
        actions = actions.withTranslateReadAloudActions(viewModel, deps.currentSettings)
        actions = actions.withSnifferNetworkAActions(viewModel, deps.navController, deps.currentIsAtBrowserRoot)
        actions =
            actions.withSnifferNetworkBActions(viewModel, deps.navController, deps.context, deps.currentIsAtBrowserRoot)
        actions = actions.withSavedPagesActions(viewModel, deps.navController, deps.currentIsAtBrowserRoot)
        actions = actions.withPasswordsActions(viewModel, deps.context)
        actions =
            actions.withWebDavBackupActions(viewModel, deps.navController, deps.context, deps.currentIsAtBrowserRoot)
        actions = actions.withClipboardHomeGameAActions(viewModel, deps.context)
        return actions
    }

    /** Attaches the second half of the extended features actions. */
    private fun ExtendedFeaturesActions.withSecondHalfActions(deps: ExtendedActionsDeps): ExtendedFeaturesActions {
        var actions = this
        actions = actions.withClipboardHomeGameBActions(viewModel)
        actions = actions.withHistorySearchActions(viewModel)
        actions = actions.withBookmarksActions(viewModel)
        actions = actions.withUiTogglesAActions(viewModel, deps.context, deps.currentSettings)
        actions = actions.withUiTogglesBActions(viewModel, deps.context)
        actions = actions.withSidebarTabGroupsA1Actions(viewModel, deps.currentSettings)
        actions = actions.withSidebarTabGroupsA2Actions(viewModel, deps.currentSettings)
        actions = actions.withSidebarTabGroupsBActions(viewModel, deps.currentSettings)
        actions = actions.withMiscActions(viewModel)
        return actions
    }

    /** The inputs of the root back-gesture handler. */
    private data class RootBackInputs(
        /** Whether the current route is the browser root. */
        val isAtBrowserRoot: Boolean,
        /** The sheet stack. */
        val sheetStack: List<NoxSheet>,
        /** The morph sheet stack. */
        val morphStack: List<MorphSheet>,
        /** Whether fullscreen is active. */
        val isFullScreen: Boolean,
        /** Whether the address is being edited. */
        val isEditingAddress: Boolean,
        /** Whether find-in-page is open. */
        val isFindOpen: Boolean,
        /** The view-source HTML, or null when not viewing source. */
        val viewSourceHtml: String?,
        /** The reader content, or null when reader mode is off. */
        val readerContent: ReaderContent?,
        /** The active tab, or null when none. */
        val activeTab: BrowserTab?,
        /** Whether clear-on-exit is enabled. */
        val clearDataOnExitEnabled: Boolean,
    )

    /** Returns whether the root back gesture handler is enabled. */
    private fun isRootBackEnabled(inputs: RootBackInputs): Boolean =
        inputs.isAtBrowserRoot &&
            inputs.viewSourceHtml == null &&
            inputs.readerContent == null &&
            (inputs.activeTab?.isHomepage != false) &&
            hasNoRootBackUiBlockers(inputs)

    /** Returns whether no sheet, fullscreen, editing, or find state blocks the root back gesture. */
    private fun hasNoRootBackUiBlockers(inputs: RootBackInputs): Boolean =
        inputs.sheetStack.isEmpty() &&
            inputs.morphStack.isEmpty() &&
            !inputs.isFullScreen &&
            !inputs.isEditingAddress &&
            !inputs.isFindOpen

    /**
     * Handles the root back gesture on Homepage: prompts clear-on-exit when enabled,
     * otherwise requires a double-back within 2s so accidental gestures don't close the app.
     */
    @Composable
    private fun RootBackHandler(inputs: RootBackInputs) {
        val lastRootBackPressMs = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        BackHandler(enabled = isRootBackEnabled(inputs)) {
            if (inputs.clearDataOnExitEnabled) {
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
    }

    /** The navigation host of the app content. */
    @Composable
    private fun NoxNavHost(
        navController: NavHostController,
        viewModel: BrowserViewModel,
        handleMenuAction: (String) -> Unit,
    ) {
        NavHost(
            navController = navController,
            startDestination = NoxRoute.Browser,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            noxBrowserDestinations(navController, viewModel, handleMenuAction)
            noxToolsDataDestinations(navController, viewModel)
            noxDataSettingsDestinations(navController, viewModel)
            noxReaderDestinations(navController, viewModel)
            noxPrivacyDestinations(navController, viewModel)
            noxAdBlockingDestinations(navController, viewModel)
            noxNetworkDestinations(navController, viewModel)
            noxCustomizationDestinations(navController, viewModel)
            noxConnectionDestinations(navController, viewModel)
            noxThemeDestinations(navController, viewModel)
        }
    }

    /** Registers the browser, tabs and menu destinations. */
    private fun NavGraphBuilder.noxBrowserDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
        handleMenuAction: (String) -> Unit,
    ) {
        composable<NoxRoute.Browser> {
            BrowserDestination(
                viewModel = viewModel,
                navController = navController,
                webViewPool = webViewPool,
                handleMenuAction = handleMenuAction,
            )
        }
        composable<NoxRoute.Tabs> {
            TabsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
        composable<NoxRoute.Menu> {
            MenuDestination(
                viewModel = viewModel,
                navController = navController,
                handleMenuAction = handleMenuAction,
            )
        }
    }

    /** Registers the tools, bookmarks and history destinations. */
    private fun NavGraphBuilder.noxToolsDataDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
    ) {
        composable<NoxRoute.Tools> {
            ToolsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.Bookmarks> {
            BookmarksDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.History> {
            HistoryDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the downloads, settings and clear-data destinations. */
    private fun NavGraphBuilder.noxDataSettingsDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
    ) {
        composable<NoxRoute.Downloads> {
            DownloadsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.Settings> {
            SettingsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.ClearData> {
            ClearDataDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the site config, reader mode and toolbars destinations. */
    private fun NavGraphBuilder.noxReaderDestinations(navController: NavHostController, viewModel: BrowserViewModel) {
        composable<NoxRoute.SiteConfig> {
            SiteConfigDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.ReaderMode> {
            ReaderModeDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.Toolbars> {
            ToolbarsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the privacy, advanced and password manager destinations. */
    private fun NavGraphBuilder.noxPrivacyDestinations(navController: NavHostController, viewModel: BrowserViewModel) {
        composable<NoxRoute.Privacy> {
            PrivacyDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.Advanced> {
            AdvancedDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.PasswordManager> {
            PasswordManagerDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the ad blocking, scripts and resource sniffer destinations. */
    private fun NavGraphBuilder.noxAdBlockingDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
    ) {
        composable<NoxRoute.AdBlocking> {
            AdBlockingDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.Scripts> {
            ScriptsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.ResourceSniffer> {
            ResourceSnifferDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the network log, saved pages and WebDAV sync destinations. */
    private fun NavGraphBuilder.noxNetworkDestinations(navController: NavHostController, viewModel: BrowserViewModel) {
        composable<NoxRoute.NetworkLog> {
            NetworkLogDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.SavedPages> {
            SavedPagesDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.WebDavSync> {
            WebDavSyncDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the customization, customize menu and customize context menu destinations. */
    private fun NavGraphBuilder.noxCustomizationDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
    ) {
        composable<NoxRoute.Customization> {
            CustomizationDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.CustomizeMenu> {
            CustomizeMenuDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.CustomizeContextMenu> {
            CustomizeContextMenuDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the proxy, DNS and font settings destinations. */
    private fun NavGraphBuilder.noxConnectionDestinations(
        navController: NavHostController,
        viewModel: BrowserViewModel,
    ) {
        composable<NoxRoute.ProxySettings> {
            ProxySettingsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.DnsSettings> {
            DnsSettingsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.FontSettings> {
            FontSettingsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }
    }

    /** Registers the theme settings and about destinations. */
    private fun NavGraphBuilder.noxThemeDestinations(navController: NavHostController, viewModel: BrowserViewModel) {
        composable<NoxRoute.ThemeSettings> {
            ThemeSettingsDestination(
                viewModel = viewModel,
                navController = navController,
            )
        }

        composable<NoxRoute.About> {
            AboutDestination(navController = navController)
        }
    }

    /** The bottom sheet stack overlay of the app content. */
    @Composable
    private fun NoxSheetStackOverlay(
        viewModel: BrowserViewModel,
        sheetStack: List<NoxSheet>,
        settings: NoxSettings,
    ) {
        NoxBottomSheetStack(
            sheets = sheetStack,
            initialClearSelection = settings.clearDataSelection,
            onDismissTop = viewModel::popSheet,
            onConfirmPadam = viewModel::confirmPadam,
            onConfirmClearOnExit = ::confirmClearOnExit,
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
            onPickAdBlock = { choice -> handleSheetAdBlockPick(choice, settings) },
            onPickTextSize = viewModel::selectTextSizePercent,
            onPickOrientation = viewModel::selectOrientation,
            onPickLanguage = viewModel::selectLanguage,
            onPickFont = viewModel::selectFont,
        )
    }

    /** Confirms the clear-on-exit sheet: clears data, closes sheets and finishes the activity. */
    private fun confirmClearOnExit(selection: ClearDataSelection) {
        viewModel.executeClearData(selection)
        viewModel.clearSheets()
        finish()
    }

    /** Applies the ad-block picker choice, toggling ad blocking when it changes. */
    private fun handleSheetAdBlockPick(choice: String, settings: NoxSettings) {
        viewModel.popSheet()
        val enable = choice == "Enabled"
        if (enable != settings.adBlockingEnabled) {
            viewModel.toggleAdBlocking()
        }
    }

    /** The pop-up permission dialog for a pending pop-up request. */
    @Composable
    private fun PendingPopupDialog(viewModel: BrowserViewModel, pendingPopupRequest: PendingPopupRequest?) {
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
    }

    /** The external-app confirmation dialog for a pending external-app request. */
    @Composable
    private fun PendingExternalAppDialog(
        viewModel: BrowserViewModel,
        pendingExternalAppRequest: PendingExternalAppRequest?,
        context: Context,
    ) {
        pendingExternalAppRequest?.let { appReq ->
            AlertDialog(
                onDismissRequest = viewModel::dismissPendingExternalApp,
                title = { Text("Buka aplikasi eksternal?") },
                text = { ExternalAppDialogText(appReq.url) },
                confirmButton = {
                    TextButton(
                        onClick = { openExternalApp(appReq, context) },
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
    }

    /** The body text of the external-app confirmation dialog. */
    @Composable
    private fun ExternalAppDialogText(url: String) {
        Text(text = "Tautan ini ingin membuka aplikasi lain:\n$url")
    }

    /** Opens the pending external-app URL, dismissing the request first. */
    private fun openExternalApp(appReq: PendingExternalAppRequest, context: Context) {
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
    }

    /** The fullscreen custom video view overlay. */
    @Composable
    private fun CustomVideoViewOverlay(viewModel: BrowserViewModel, customVideoView: CustomVideoViewState?) {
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
                    factory = { ctx -> createCustomVideoContainer(ctx) },
                    update = { container -> attachCustomVideoView(container, videoState) },
                    onRelease = { container -> detachCustomVideoView(container) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    /** Creates the container view for the fullscreen custom video view. */
    private fun createCustomVideoContainer(context: Context): FrameLayout =
        FrameLayout(context).apply {
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            setBackgroundColor(android.graphics.Color.BLACK)
        }

    /** Attaches the custom video view to its container, detaching it from any previous parent. */
    private fun attachCustomVideoView(container: FrameLayout, videoState: CustomVideoViewState) {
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
    }

    /** Detaches all views from the custom video container. */
    private fun detachCustomVideoView(container: FrameLayout) {
        container.removeAllViews()
    }

    /** The inputs of the app theme and layout shell. */
    private data class NoxAppShellInputs(
        /** The effective settings. */
        val effectiveSettings: NoxSettings,
        /** The effective night mode. */
        val effectiveNightMode: Boolean,
        /** Whether dynamic color is enabled. */
        val dynamicColorEnabled: Boolean,
        /** The extended features bundle. */
        val extendedBundle: com.onlasdan.nox.ui.state.ExtendedFeaturesBundle,
    )

    /** The theme and layout shell of the app content. */
    @Composable
    private fun NoxAppShell(inputs: NoxAppShellInputs, content: @Composable () -> Unit) {
        val sharedBackdropState = rememberFrostedBackdropState()
        sharedBackdropState.backdropStyle = inputs.effectiveSettings.customization.backdropStyle
        androidx.compose.runtime.CompositionLocalProvider(
            com.onlasdan.nox.ui.state.LocalExtendedFeatures provides inputs.extendedBundle,
            LocalFrostedBackdropState provides sharedBackdropState,
        ) {
            NoxTheme(
                nightMode = inputs.effectiveNightMode,
                dynamicColor = inputs.dynamicColorEnabled,
                fontChoice = inputs.effectiveSettings.fontChoice,
                uiFontScalePercent = inputs.effectiveSettings.uiFontScalePercent,
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0),
                ) { innerPadding ->
                    NoxAppShellBox(innerPadding, content)
                }
            }
        }
    }

    /** The padded content box of the app shell. */
    @Composable
    private fun NoxAppShellBox(innerPadding: PaddingValues, content: @Composable () -> Unit) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            content()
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
        val baseIntent = fileChooserBaseIntent(params)
        val hasCameraPermission =
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
        val captureIntent = buildCaptureIntent(params, hasCameraPermission, captureUriState)
        val chooser =
            Intent.createChooser(baseIntent, "Pilih file").apply {
                if (captureIntent != null) {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
                }
            }
        launchFileChooser(fileChooserLauncher, chooser, captureUriState)
    }

    /** Builds the base file-picker intent from the chooser params, defaulting to a generic picker. */
    private fun fileChooserBaseIntent(params: WebChromeClient.FileChooserParams?): Intent {
        val baseIntent =
            runCatching { params?.createIntent() }.getOrNull()
                ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
        if (params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
            baseIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        return baseIntent
    }

    /** Launches the file chooser, clearing the capture URI and completing with null on failure. */
    private fun launchFileChooser(
        fileChooserLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>,
        chooser: Intent,
        captureUriState: MutableState<Uri?>,
    ) {
        runCatching {
            fileChooserLauncher.launch(chooser)
        }.onFailure {
            captureUriState.value = null
            viewModel.completeFileChooser(null)
            viewModel.showToast("Pemilih file tidak tersedia di perangkat ini.")
        }
    }

    private fun buildCaptureIntent(
        params: WebChromeClient.FileChooserParams?,
        hasCameraPermission: Boolean,
        captureUriState: MutableState<Uri?>,
    ): Intent? {
        if (params?.isCaptureEnabled != true || !hasCameraPermission) {
            captureUriState.value = null
            return null
        }
        return runCatching {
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

/**
 * Collects the settings actually applied to the UI: the stored settings with
 * the effective night mode (system or manual) and the dynamic-color flag.
 */
@Composable
private fun collectEffectiveSettings(viewModel: BrowserViewModel): NoxSettings {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val systemInDark = isSystemInDarkTheme()
    val currentSystemInDark by rememberUpdatedState(systemInDark)
    val effectiveNightMode by remember {
        derivedStateOf {
            if (settings.followSystemDarkMode) {
                currentSystemInDark
            } else {
                settings.nightMode
            }
        }
    }
    return remember {
        derivedStateOf {
            settings.copy(
                nightMode = effectiveNightMode,
                dynamicColorEnabled = dynamicColorEnabled,
            )
        }
    }.value
}

@Composable
private fun TabsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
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

@Composable
private fun MenuDestination(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    handleMenuAction: (String) -> Unit,
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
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

@Composable
private fun ToolsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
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

@Composable
private fun BookmarksDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    BookmarksScreen(
        bookmarks = bookmarks,
        onBack = { navController.popBackStack() },
        onOpenBookmark = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
        onDeleteBookmark = viewModel::deleteBookmark,
        onImportUri = { uri -> viewModel.importBookmarksFromUri(context, uri) },
        onExportUri = { uri -> viewModel.exportBookmarksToUri(context, uri) },
    )
}

@Composable
private fun HistoryDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    HistoryScreen(
        history = history,
        onBack = { navController.popBackStack() },
        onOpenHistory = { url, title -> viewModel.openOrSwitchToUrl(url, title) },
        onDeleteHistoryItem = viewModel::deleteHistoryItem,
        onClearAllHistory = viewModel::clearHistory,
    )
}

@Composable
private fun DownloadsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
    DownloadsScreen(
        downloads = downloads,
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onDownloadClick = { dl -> viewModel.openDownloadedFile(context, dl) },
    )
}

@Composable
private fun SettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
    val state =
        SettingsScreenState(
            settings = effectiveSettings,
            cacheSizeMb = cacheSizeMb,
        )
    var actions = SettingsScreenActions()
    actions = actions.withTogglesAActions(viewModel, navController)
    actions = actions.withTogglesBActions(viewModel)
    actions = actions.withNavigationAActions(viewModel, navController, effectiveSettings)
    actions = actions.withNavigationBActions(navController)
    actions = actions.withNavigationCActions(viewModel, effectiveSettings)
    actions = actions.withNavigationDActions(viewModel, effectiveSettings)
    actions = actions.withNavigationEActions(viewModel, navController, effectiveSettings)
    actions = actions.withNavigationFActions(viewModel, navController, effectiveSettings)
    SettingsScreen(
        state = state,
        actions = actions,
    )
}

@Composable
private fun ClearDataDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ClearDataScreen(
        initialSelection = settings.clearDataSelection,
        onBack = { navController.popBackStack() },
        onConfirmClear = viewModel::executeClearData,
    )
}

@Composable
private fun SiteConfigDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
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

@Composable
private fun ReaderModeDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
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

@Composable
private fun ToolbarsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ToolbarsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleAutoHide = { viewModel.updateSettings { it.copy(autoHideToolbars = !it.autoHideToolbars) } },
        onToggleTabBar = { viewModel.updateSettings { it.copy(enableTabBar = !it.enableTabBar) } },
        onCycleUrlFieldContent = {
            viewModel.updateSettings { it.copy(urlFieldContent = cycleUrlFieldContent(it.urlFieldContent)) }
        },
        onToggleColorMode = { viewModel.updateSettings { it.copy(colorModeAutoAdjust = !it.colorModeAutoAdjust) } },
    )
}

@Composable
private fun PrivacyDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    PrivacyScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleDnt = {
            viewModel.updateSettings {
                it.copy(
                    privacy = it.privacy.copy(doNotTrack = !it.privacy.doNotTrack),
                )
            }
        },
        onToggleWebRtc = {
            viewModel.updateSettings { it.copy(privacy = it.privacy.copy(disableWebRtc = !it.privacy.disableWebRtc)) }
        },
        onToggleDoNotSell = {
            viewModel.updateSettings {
                it.copy(privacy = it.privacy.copy(doNotSellOrShareData = !it.privacy.doNotSellOrShareData))
            }
        },
    )
}

@Composable
private fun AdvancedDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    AdvancedScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggle = { key ->
            viewModel.updateSettings { cfg ->
                cfg.copy(advanced = toggleAdvancedSetting(cfg.advanced, key))
            }
        },
    )
}

@Composable
private fun PasswordManagerDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    PasswordManagerScreen(
        offerToSave = effectiveSettings.offerToSavePasswords,
        onBack = { navController.popBackStack() },
        onToggleOfferToSave = {
            viewModel.updateSettings {
                it.copy(offerToSavePasswords = !it.offerToSavePasswords)
            }
        },
        neverSaveDomains = effectiveSettings.neverSavePasswordDomains,
    )
}

@Composable
private fun AdBlockingDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val state = collectAdBlockingState(viewModel)
    var actions = AdBlockingScreenActions()
    actions = actions.withNavActions(navController)
    actions = actions.withFiltersActions(viewModel)
    com.onlasdan.nox.ui.screens.AdBlockingScreen(
        state = state,
        actions = actions,
    )
}

@Composable
private fun collectAdBlockingState(viewModel: BrowserViewModel): AdBlockingScreenState {
    val adFilterSubscriptions by viewModel.adFilterSubscriptions.collectAsStateWithLifecycle()
    val blockedSessionCount by viewModel.blockedSessionCount.collectAsStateWithLifecycle()
    val activeTabBlockedCount by viewModel.activeTabBlockedCount.collectAsStateWithLifecycle()
    val totalAdsBlocked by viewModel.totalAdsBlocked.collectAsStateWithLifecycle()
    val activeAdRuleCount by viewModel.activeAdRuleCount.collectAsStateWithLifecycle()
    val isUpdatingFilters by viewModel.isUpdatingFilters.collectAsStateWithLifecycle()
    return AdBlockingScreenState(
        settings = collectEffectiveSettings(viewModel),
        subscriptions = adFilterSubscriptions,
        blockedSessionCount = blockedSessionCount,
        activeTabBlockedCount = activeTabBlockedCount,
        totalAdsBlocked = totalAdsBlocked,
        activeRuleCount = activeAdRuleCount,
        isUpdatingFilters = isUpdatingFilters,
    )
}

@Composable
private fun ScriptsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val userScripts by viewModel.userScripts.collectAsStateWithLifecycle()
    val isUpdatingScripts by viewModel.isUpdatingScripts.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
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

@Composable
private fun ResourceSnifferDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val sniffedResources by viewModel.sniffedResources.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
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

@Composable
private fun NetworkLogDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val networkLogs by viewModel.networkLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current
    com.onlasdan.nox.ui.screens.NetworkLogScreen(
        entries = networkLogs,
        onBack = { navController.popBackStack() },
        onCopyUrl = { url -> viewModel.copyTextToClipboard(context, "URL", url) },
        onBlockDomain = { dom -> viewModel.addCustomAdFilter("||$dom^") },
        onClear = viewModel::clearNetworkLogs,
    )
}

@Composable
private fun SavedPagesDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val savedPages by viewModel.savedPages.collectAsStateWithLifecycle()
    com.onlasdan.nox.ui.screens.SavedPagesScreen(
        savedPages = savedPages,
        onBack = { navController.popBackStack() },
        onOpenSavedPage = viewModel::openSavedPageOffline,
        onDeleteSavedPage = viewModel::deleteSavedPage,
    )
}

@Composable
private fun WebDavSyncDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val isSyncingWebDav by viewModel.isSyncingWebDav.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val context = LocalContext.current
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

@Composable
private fun CustomizationDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizationScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onUpdateCustomization = viewModel::updateCustomization,
    )
}

@Composable
private fun CustomizeMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeMenuScreen(
        activeItems = effectiveSettings.activeMenuItems,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel::toggleMenuItemInMenu,
        onMoveItem = viewModel::moveMenuItem,
        onReset = viewModel::resetMenuItems,
    )
}

@Composable
private fun CustomizeContextMenuDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    CustomizeContextMenuScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onToggleItem = viewModel::toggleContextMenuItem,
        onReset = viewModel::resetContextMenuItems,
    )
}

@Composable
private fun ProxySettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val effectiveSettings = collectEffectiveSettings(viewModel)
    ProxySettingsScreen(
        settings = effectiveSettings,
        onBack = { navController.popBackStack() },
        onApplyProxy = viewModel::applyProxySettings,
    )
}

@Composable
private fun DnsSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val dnsTestState by viewModel.dnsTestState.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    DnsSettingsScreen(
        settings = effectiveSettings,
        dnsTestState = dnsTestState,
        onBack = { navController.popBackStack() },
        onApplyDns = viewModel::applyDnsSettings,
        onTestDns = viewModel::testDnsResolution,
    )
}

@Composable
private fun FontSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    FontSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onSelectFontFamily = { family -> viewModel.updateSettings { it.copy(fontChoice = family) } },
        onUiFontScaleChange = { pct ->
            viewModel.updateSettings { it.copy(uiFontScalePercent = coerceUiFontScale(pct)) }
        },
        onWebpageTextSizeChange = { pct ->
            viewModel.updateSettings {
                it.copy(
                    siteConfig = it.siteConfig.copy(textSizePercent = coerceWebTextSize(pct)),
                )
            }
        },
    )
}

@Composable
private fun ThemeSettingsDestination(viewModel: BrowserViewModel, navController: NavHostController) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ThemeSettingsScreen(
        settings = settings,
        onBack = { navController.popBackStack() },
        onToggleNightMode = viewModel::toggleNightMode,
        onToggleDynamicColor = viewModel::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.updateCustomization { cfg -> cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle)) }
        },
    )
}

@Composable
private fun AboutDestination(navController: NavHostController) {
    AboutScreen(onBack = { navController.popBackStack() })
}

/** Dependencies captured by the menu-action dispatcher. */
private data class MenuActionDeps(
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
private val MORPH_MENU_DESTINATIONS: Map<String, Pair<MorphSheet, NoxRoute>> =
    mapOf(
        MENU_LABEL_BOOKMARKS to (MorphSheet.Bookmarks to NoxRoute.Bookmarks),
        "History" to (MorphSheet.History to NoxRoute.History),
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
private val SIMPLE_MENU_ACTIONS: Map<String, (MenuActionDeps) -> Unit> =
    mapOf(
        "Night mode" to { deps -> deps.viewModel.toggleNightMode() },
        "Incognito mode" to { deps -> deps.viewModel.toggleIncognitoForNextTab() },
        "Share" to { deps -> deps.viewModel.shareActivePage(deps.activity) },
        "Add bookmark" to { deps -> deps.viewModel.addActiveTabToBookmarks(asFavorite = false) },
        "Add favorite" to { deps -> deps.viewModel.addActiveTabToBookmarks(asFavorite = true) },
        "Desktop site" to { deps -> deps.viewModel.toggleDesktopSiteForActiveTab() },
        "Find in page" to { deps -> deps.viewModel.openFindInPage() },
        "View source" to { deps -> deps.viewModel.openViewSource() },
        "Show images" to { deps -> deps.viewModel.toggleShowImages() },
        "Reader mode" to { deps -> deps.viewModel.openReaderMode() },
        "Full-screen" to { deps -> deps.viewModel.toggleFullScreen() },
        "Mark as ad" to { deps -> deps.viewModel.startMarkAsAd() },
        "Read aloud" to { deps -> deps.viewModel.startReadAloud() },
        "Save" to { deps -> deps.viewModel.saveActivePageOffline() },
        "Game mode" to { deps -> deps.viewModel.toggleGameMode() },
        "AI" to { deps -> deps.viewModel.showToast("Fitur AI dinonaktifkan sesuai preferensi.") },
        "Settings" to { deps ->
            if (deps.isAtBrowserRoot) {
                deps.viewModel.selectMorphRoot(MorphSheet.Settings)
            } else {
                deps.navController.navigate(NoxRoute.Settings)
            }
        },
        "Reload" to { deps ->
            deps.viewModel.reloadActiveTab()
            deps.viewModel.collapsePillPanel()
            if (!deps.isAtBrowserRoot) {
                deps.navController.popBackStack()
            }
        },
        "Print/PDF" to { deps -> deps.viewModel.printActivePage(deps.activity) },
        "Open with" to { deps -> deps.viewModel.openActivePageExternally(deps.activity) },
        "Add to home screen" to { deps -> deps.viewModel.addActivePageToHomeScreen(deps.activity) },
        "User-agent" to { deps ->
            deps.viewModel.pushSheet(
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
            deps.viewModel.pushSheet(
                NoxSheet.TextSizeQuickPicker(deps.settings.siteConfig.textSizePercent),
            )
        },
        "Orientation" to { deps ->
            deps.viewModel.pushSheet(
                NoxSheet.OrientationPicker(deps.settings.orientation),
            )
        },
        "Translate" to { deps ->
            deps.viewModel.pushSheet(
                NoxSheet.TranslatePicker(currentLang = deps.settings.translateTargetLang),
            )
        },
        "Report abuse" to { deps ->
            val usablePage = deps.activeTab?.takeIf { !it.isHomepage && it.url.isNotBlank() }
            if (usablePage == null) {
                deps.viewModel.showToast("Buka halaman web terlebih dahulu.")
            } else {
                deps.viewModel.pushSheet(
                    NoxSheet.ReportAbuseSheet(url = usablePage.url, domain = usablePage.domain),
                )
            }
        },
    )

/**
 * Dispatches a menu label to its action. Morph destinations open a sheet at
 * the browser root and navigate otherwise; anything unknown shows a toast.
 */
private fun handleMenuActionFor(label: String, deps: MenuActionDeps) {
    MORPH_MENU_DESTINATIONS[label]?.let { (sheet, route) ->
        if (deps.isAtBrowserRoot) {
            deps.viewModel.pushMorph(sheet)
        } else {
            deps.navController.navigate(route) { launchSingleTop = true }
        }
        return
    }
    SIMPLE_MENU_ACTIONS[label]?.let { action ->
        action(deps)
        return
    }
    deps.viewModel.showToast("$label belum tersedia.")
}

private fun ExtendedFeaturesActions.withAdBlockingAActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onOpenAdBlocking = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.AdBlocking)
            } else {
                navController.navigate(NoxRoute.AdBlocking) { launchSingleTop = true }
            }
        },
        onToggleAdBlocking = viewModel::toggleAdBlocking,
        onToggleBuiltinAdFilters = viewModel::toggleBuiltinAdFilters,
        onAddCustomAdFilter = viewModel::addCustomAdFilter,
        onRemoveCustomAdFilter = viewModel::removeCustomAdFilter,
        onRemoveCosmeticSelector = viewModel::removeCosmeticAdSelector,
    )

private fun ExtendedFeaturesActions.withAdBlockingBActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onAddAdSubscription = viewModel::addAdFilterSubscription,
        onToggleAdSubscription = viewModel::toggleAdSubscription,
        onDeleteAdSubscription = viewModel::deleteAdSubscription,
        onUpdateAllAdSubscriptions = viewModel::updateAllAdSubscriptions,
        onStartMarkAsAd = viewModel::startMarkAsAd,
        onToggleSiteAdBlocking = viewModel::toggleSiteAdBlocking,
    )

private fun ExtendedFeaturesActions.withScriptsActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onOpenScripts = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.Scripts)
            } else {
                navController.navigate(NoxRoute.Scripts) { launchSingleTop = true }
            }
        },
        onToggleScriptsEnabled = viewModel::toggleScriptsEnabled,
        onCycleScriptsUpdateInterval = viewModel::cycleScriptsUpdateInterval,
        onUpdateAllScripts = viewModel::updateAllUserScripts,
        onSaveUserScript = viewModel::saveUserScript,
        onToggleUserScript = viewModel::toggleUserScript,
        onDeleteUserScript = viewModel::deleteUserScript,
    )

private fun ExtendedFeaturesActions.withTranslateReadAloudActions(
    viewModel: BrowserViewModel,
    settingsState: State<NoxSettings>,
): ExtendedFeaturesActions =
    copy(
        onOpenTranslate = {
            viewModel.pushSheet(NoxSheet.TranslatePicker(settingsState.value.translateTargetLang))
        },
        onTranslateToLang = viewModel::translateActivePage,
        onStartReadAloud = viewModel::startReadAloud,
        onReadAloudPrev = viewModel::readAloudPrev,
        onReadAloudTogglePause = viewModel::readAloudTogglePause,
        onReadAloudNext = viewModel::readAloudNext,
        onReadAloudCycleRate = viewModel::readAloudCycleRate,
        onReadAloudStop = viewModel::readAloudStop,
    )

private fun ExtendedFeaturesActions.withSnifferNetworkAActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onOpenResourceSniffer = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.ResourceSniffer)
            } else {
                navController.navigate(NoxRoute.ResourceSniffer) { launchSingleTop = true }
            }
        },
        onRescanSniffer = viewModel::rescanSnifferForActiveTab,
        onClearSniffer = viewModel::clearSniffedResources,
        onToggleShowSnifferButton = viewModel::toggleShowSnifferButton,
        onDownloadSniffed = viewModel::downloadSniffedResource,
    )

private fun ExtendedFeaturesActions.withSnifferNetworkBActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    context: Context,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onPlaySniffedExternal = { item -> viewModel.playMediaExternally(context, item) },
        onOpenNetworkLog = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.NetworkLog)
            } else {
                navController.navigate(NoxRoute.NetworkLog) { launchSingleTop = true }
            }
        },
        onClearNetworkLog = viewModel::clearNetworkLogs,
        onBlockDomainFromLog = { dom -> viewModel.addCustomAdFilter("||$dom^") },
    )

private fun ExtendedFeaturesActions.withSavedPagesActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onSaveActivePageOffline = viewModel::saveActivePageOffline,
        onOpenSavedPages = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.SavedPages)
            } else {
                navController.navigate(NoxRoute.SavedPages) { launchSingleTop = true }
            }
        },
        onOpenSavedPageFile = viewModel::openSavedPageOffline,
        onDeleteSavedPage = viewModel::deleteSavedPage,
    )

private fun ExtendedFeaturesActions.withPasswordsActions(
    viewModel: BrowserViewModel,
    context: Context,
): ExtendedFeaturesActions =
    copy(
        onSavePassword = viewModel::savePasswordEntry,
        onDeletePassword = viewModel::deletePasswordEntry,
        onAddNeverSaveDomain = viewModel::addNeverSavePasswordDomain,
        onRemoveNeverSaveDomain = viewModel::removeNeverSavePasswordDomain,
        onImportPasswordsCsv = { uri -> viewModel.importPasswordsCsvFromUri(context, uri) },
        onExportPasswordsCsv = { uri -> viewModel.exportPasswordsCsvToUri(context, uri) },
        onAcceptPendingPassword = viewModel::acceptPendingPasswordSave,
        onNeverPendingPassword = viewModel::neverPendingPasswordSave,
        onDismissPendingPassword = viewModel::dismissPendingPasswordSave,
    )

private fun ExtendedFeaturesActions.withWebDavBackupActions(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    context: Context,
    isAtBrowserRootState: State<Boolean>,
): ExtendedFeaturesActions =
    copy(
        onOpenWebDavSync = {
            if (isAtBrowserRootState.value) {
                viewModel.pushMorph(MorphSheet.WebDavSync)
            } else {
                navController.navigate(NoxRoute.WebDavSync) { launchSingleTop = true }
            }
        },
        onSaveWebDavConfig = viewModel::saveWebDavConfig,
        onUploadWebDavSync = viewModel::uploadWebDavSync,
        onDownloadWebDavSync = viewModel::downloadWebDavSync,
        onExportFullBackup = { uri -> viewModel.exportFullBackupToUri(context, uri) },
        onImportFullBackup = { uri -> viewModel.importFullBackupFromUri(context, uri) },
    )

private fun ExtendedFeaturesActions.withClipboardHomeGameAActions(
    viewModel: BrowserViewModel,
    context: Context,
): ExtendedFeaturesActions =
    copy(
        onCopyText = { label, text -> viewModel.copyTextToClipboard(context, label, text) },
        onAddToHomeScreen = { viewModel.addActivePageToHomeScreen(context) },
        onToggleGameMode = viewModel::toggleGameMode,
        onOpenReportSafeBrowsing = viewModel::openSafeBrowsingReport,
        onContextMenuAction = { id, target -> viewModel.handleContextMenuAction(context, id, target) },
    )

private fun ExtendedFeaturesActions.withClipboardHomeGameBActions(
    viewModel: BrowserViewModel,
): ExtendedFeaturesActions =
    copy(
        onDismissContextMenu = viewModel::dismissContextMenu,
        onUpdateReaderCustomCss = viewModel::updateReaderCustomCss,
        onToggleDynamicColor = viewModel::toggleDynamicColor,
        onToggleBlurEffect = {
            viewModel.updateCustomization { cfg -> cfg.copy(backdropStyle = toggleBackdropStyle(cfg.backdropStyle)) }
        },
    )

private fun ExtendedFeaturesActions.withHistorySearchActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onUpdateHistorySearchQuery = viewModel::updateHistorySearchQuery,
        onRefreshLocalData = viewModel::refreshLocalData,
        onSubmitSearchQuery = { q -> viewModel.submitAddressBarInput(q) },
        onDeleteSearchHistoryItem = viewModel::deleteSearchHistoryItem,
        onClearSearchHistory = viewModel::clearSearchHistory,
    )

private fun ExtendedFeaturesActions.withBookmarksActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onToggleActiveBookmark = viewModel::toggleBookmarkForActiveTab,
        onToggleActiveFavorite = viewModel::toggleFavoriteForActiveTab,
        onToggleBookmarkFavorite = viewModel::setBookmarkFavorite,
        onSaveManualBookmark = viewModel::saveManualBookmark,
        onDeleteBookmark = viewModel::deleteBookmark,
        onUpdateBookmarkTags = viewModel::updateBookmarkTags,
    )

private fun ExtendedFeaturesActions.withUiTogglesAActions(
    viewModel: BrowserViewModel,
    context: Context,
    settingsState: State<NoxSettings>,
): ExtendedFeaturesActions =
    copy(
        onToggleGoBackWithoutReloading = viewModel::toggleGoBackWithoutReloading,
        onCycleUiFontScale = viewModel::cycleUiFontScalePercent,
        onOpenTextSizePicker = {
            viewModel.pushSheet(NoxSheet.TextSizeQuickPicker(settingsState.value.siteConfig.textSizePercent))
        },
        onImportHomepageBackground = { uri -> viewModel.importHomepageBackgroundFromUri(context, uri) },
        onClearHomepageBackground = viewModel::clearHomepageBackground,
        onOpenIncognitoTab = {
            viewModel.collapsePillPanel()
            viewModel.createNewTab(incognito = true, switchToBrowser = true)
        },
        onToggleIncognitoMode = viewModel::toggleIncognitoForNextTab,
        onCloseAllIncognitoTabs = viewModel::closeAllIncognitoTabs,
    )

private fun ExtendedFeaturesActions.withUiTogglesBActions(
    viewModel: BrowserViewModel,
    context: Context,
): ExtendedFeaturesActions =
    copy(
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
        onSelectCustomDownloadFolder = { uri -> viewModel.selectCustomDownloadFolder(uri) },
    )

private fun ExtendedFeaturesActions.withSidebarTabGroupsA1Actions(
    viewModel: BrowserViewModel,
    settingsState: State<NoxSettings>,
): ExtendedFeaturesActions =
    copy(
        onOpenRightSidebar = { forceTabs -> viewModel.openRightSidebar(forceTabs) },
        onCloseRightSidebar = viewModel::closeRightSidebar,
        onOpenRightSidebarPicker = {
            viewModel.pushSheet(NoxSheet.RightSidebarPicker(settingsState.value.rightSidebarContent))
        },
        onPickRightSidebarContent = viewModel::selectRightSidebarContent,
        onOpenRightSidebarHistory = {
            viewModel.openRightSidebar(
                forceTabs = false,
                forceHistory = true,
            )
        },
    )

private fun ExtendedFeaturesActions.withSidebarTabGroupsA2Actions(
    viewModel: BrowserViewModel,
    settingsState: State<NoxSettings>,
): ExtendedFeaturesActions =
    copy(
        onOpenAddressBarButtonPicker = {
            viewModel.pushSheet(NoxSheet.AddressBarButtonPicker(settingsState.value.addressBarButton))
        },
        onPickAddressBarButton = viewModel::selectAddressBarButton,
        onCreateTabGroup = viewModel::createTabGroup,
        onUpdateTabGroup = viewModel::updateTabGroup,
    )

private fun ExtendedFeaturesActions.withSidebarTabGroupsBActions(
    viewModel: BrowserViewModel,
    settingsState: State<NoxSettings>,
): ExtendedFeaturesActions =
    copy(
        onToggleTabGroupCollapsed = viewModel::toggleTabGroupCollapsed,
        onCloseTabGroup = viewModel::closeTabGroup,
        onOpenTabDisplayFormPicker = {
            viewModel.pushSheet(NoxSheet.TabDisplayFormPicker(settingsState.value.tabDisplayForm))
        },
        onPickTabDisplayForm = viewModel::selectTabDisplayForm,
        onToggleTabDisplayForm = viewModel::toggleTabDisplayForm,
        onRequestTabThumbnail = viewModel::requestTabThumbnail,
        onDropTabOnTab = viewModel::handleTabDropOnTab,
        onReorderTabInList = viewModel::reorderTabInList,
    )

private fun ExtendedFeaturesActions.withMiscActions(viewModel: BrowserViewModel): ExtendedFeaturesActions =
    copy(
        onMoveTabToGroup = viewModel::moveTabToGroup,
        onRemoveTabFromGroup = viewModel::removeTabFromGroup,
    )

@Composable
private fun collectBrowserScreenStatePartA(viewModel: BrowserViewModel, webViewPool: WebViewPool): BrowserScreenState {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val effectiveSettings = collectEffectiveSettings(viewModel)
    val dnsTestState by viewModel.dnsTestState.collectAsStateWithLifecycle()
    val cacheSizeMb by viewModel.cacheSizeMb.collectAsStateWithLifecycle()
    return BrowserScreenState(
        activeTab = activeTab,
        tabs = tabs,
        bookmarks = bookmarks,
        downloads = downloads,
        settings = effectiveSettings,
        dnsTestState = dnsTestState,
        cacheSizeMb = cacheSizeMb,
        webViewPool = webViewPool,
    )
}

@Composable
private fun BrowserScreenState.collectBrowserScreenStatePartB(viewModel: BrowserViewModel): BrowserScreenState {
    val morphStack by viewModel.morphStack.collectAsStateWithLifecycle()
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val isEditingAddress by viewModel.isEditingAddress.collectAsStateWithLifecycle()
    val addressInput by viewModel.addressInput.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    return copy(
        morphStack = morphStack,
        isIncognitoNext = pendingIncognito,
        favorites = favorites,
        recentHistory = history,
        isEditingAddress = isEditingAddress,
        addressInput = addressInput,
        suggestions = suggestions,
    )
}

@Composable
private fun BrowserScreenState.collectBrowserScreenStatePartC(viewModel: BrowserViewModel): BrowserScreenState {
    val isFindOpen by viewModel.isFindOpen.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val findMatchCount by viewModel.findMatchCount.collectAsStateWithLifecycle()
    val findActiveIndex by viewModel.findActiveIndex.collectAsStateWithLifecycle()
    val viewSourceHtml by viewModel.viewSourceHtml.collectAsStateWithLifecycle()
    val readerContent by viewModel.readerContent.collectAsStateWithLifecycle()
    val toolbarsHidden by viewModel.toolbarsHidden.collectAsStateWithLifecycle()
    return copy(
        isFindOpen = isFindOpen,
        findQuery = findQuery,
        findMatchCount = findMatchCount,
        findActiveIndex = findActiveIndex,
        viewSourceHtml = viewSourceHtml,
        readerContent = readerContent,
        toolbarsHidden = toolbarsHidden,
    )
}

@Composable
private fun BrowserScreenState.collectBrowserScreenStatePartD(viewModel: BrowserViewModel): BrowserScreenState {
    val isFullScreen by viewModel.isFullScreen.collectAsStateWithLifecycle()
    val menuLowerToHalfTrigger by viewModel.menuLowerToHalfTrigger.collectAsStateWithLifecycle()
    val menuDismissTrigger by viewModel.menuDismissTrigger.collectAsStateWithLifecycle()
    return copy(
        isFullScreen = isFullScreen,
        webViewPool = webViewPool,
        menuLowerToHalfTrigger = menuLowerToHalfTrigger,
        menuDismissTrigger = menuDismissTrigger,
    )
}

@Composable
private fun BrowserDestination(
    viewModel: BrowserViewModel,
    navController: NavHostController,
    webViewPool: WebViewPool,
    handleMenuAction: (String) -> Unit,
) {
    val state = collectBrowserScreenState(viewModel, webViewPool)
    val actions = buildBrowserScreenActions(viewModel, handleMenuAction)
    BrowserScreen(
        state = state,
        actions = actions,
    )
}

@Composable
private fun collectBrowserScreenState(viewModel: BrowserViewModel, webViewPool: WebViewPool): BrowserScreenState {
    val partA = collectBrowserScreenStatePartA(viewModel, webViewPool)
    val partB = partA.collectBrowserScreenStatePartB(viewModel)
    val partC = partB.collectBrowserScreenStatePartC(viewModel)
    return partC.collectBrowserScreenStatePartD(viewModel)
}

@Composable
private fun buildBrowserScreenActions(
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    var actions = BrowserScreenActions()
    actions = applyBrowserScreenActionsFirst(actions, viewModel, handleMenuAction)
    actions = applyBrowserScreenActionsSecond(actions, viewModel)
    return actions
}

@Composable
private fun applyBrowserScreenActionsFirst(
    actions: BrowserScreenActions,
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    var result = actions.withAddressActions(viewModel)
    result = result.withNavigationAActions(viewModel)
    result = result.withNavigationBAActions(viewModel, handleMenuAction)
    result = result.withNavigationBBAActions(viewModel)
    result = result.withNavigationBBBActions(viewModel)
    result = result.withFindReaderAAActions(viewModel)
    result = result.withFindReaderABActions(viewModel)
    result = result.withFindReaderBActions(viewModel)
    result = result.withSettingsPickersAAAActions(viewModel)
    result = result.withSettingsPickersAABActions(viewModel)
    return result
}

@Composable
private fun applyBrowserScreenActionsSecond(
    actions: BrowserScreenActions,
    viewModel: BrowserViewModel,
): BrowserScreenActions {
    var result = actions.withSettingsPickersABActions(viewModel)
    result = result.withSettingsPickersBActions(viewModel)
    result = result.withDataAAActions(viewModel)
    result = result.withDataABActions(viewModel)
    result = result.withDataBAAActions(viewModel)
    result = result.withDataBABAActions(viewModel)
    result = result.withDataBABBActions(viewModel)
    result = result.withDataBBActions(viewModel)
    result = result.withNetworkToastActions(viewModel)
    result = result.withPickersAActions(viewModel)
    result = result.withPickersBActions(viewModel)
    return result
}

@Composable
private fun BrowserScreenActions.withAddressActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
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
    )

@Composable
private fun BrowserScreenActions.withNavigationAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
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
    )

@Composable
private fun BrowserScreenActions.withNavigationBAActions(
    viewModel: BrowserViewModel,
    handleMenuAction: (String) -> Unit,
): BrowserScreenActions {
    val pendingIncognito by viewModel.pendingIncognito.collectAsStateWithLifecycle()
    return copy(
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
    )
}

@Composable
private fun BrowserScreenActions.withNavigationBBAActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
        onReorderMenuItems = viewModel::reorderMenuItems,
        onSelectTabChip = viewModel::selectTab,
        onOpenHomepagePicker = {
            viewModel.pushSheet(
                NoxSheet.HomepagePicker(
                    current = settings.homepageMode.label,
                    options = listOf("Default", "Blank page", MENU_LABEL_BOOKMARKS, "Webpage"),
                ),
            )
        },
    )
}

@Composable
private fun BrowserScreenActions.withNavigationBBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleUndoCloseTab = {
            viewModel.updateSettings {
                it.copy(showUndoCloseTabToast = !it.showUndoCloseTabToast)
            }
        },
        onPickHomepage = viewModel::selectHomepageMode,
        onSaveCustomHomepageUrl = viewModel::saveCustomHomepageUrl,
    )

@Composable
private fun BrowserScreenActions.withFindReaderAAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onFindQueryChange = viewModel::updateFindQuery,
        onFindStep = viewModel::findStep,
        onCloseFind = viewModel::closeFindInPage,
        onCloseViewSource = viewModel::closeViewSource,
    )

@Composable
private fun BrowserScreenActions.withFindReaderABActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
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
    )
}

@Composable
private fun BrowserScreenActions.withFindReaderBActions(viewModel: BrowserViewModel): BrowserScreenActions =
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
private fun BrowserScreenActions.withSettingsPickersAAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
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
private fun BrowserScreenActions.withSettingsPickersAABActions(viewModel: BrowserViewModel): BrowserScreenActions {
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
private fun BrowserScreenActions.withSettingsPickersABActions(viewModel: BrowserViewModel): BrowserScreenActions {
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
private fun BrowserScreenActions.withSettingsPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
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
private fun BrowserScreenActions.withDataAAActions(viewModel: BrowserViewModel): BrowserScreenActions {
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
private fun BrowserScreenActions.withDataABActions(viewModel: BrowserViewModel): BrowserScreenActions =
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

@Composable
private fun BrowserScreenActions.withDataBAAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onSelectReaderTheme = viewModel::setReaderTheme,
        onReaderTextSizeChange = viewModel::setReaderTextSize,
        onUpdateSettings = viewModel::updateSettings,
    )

@Composable
private fun BrowserScreenActions.withDataBABAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleAdvanced = { key ->
            viewModel.updateSettings { cfg ->
                cfg.copy(advanced = toggleAdvancedSetting(cfg.advanced, key))
            }
        },
    )

@Composable
private fun BrowserScreenActions.withDataBABBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onUpdateCustomization = viewModel::updateCustomization,
    )

@Composable
private fun BrowserScreenActions.withDataBBActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
        onToggleCustomizeMenuItem = viewModel::toggleMenuItemInMenu,
        onMoveCustomizeMenuItem = viewModel::moveMenuItem,
        onResetCustomizeMenuItems = viewModel::resetMenuItems,
        onToggleContextMenuItem = viewModel::toggleContextMenuItem,
        onResetContextMenuItems = viewModel::resetContextMenuItems,
    )

@Composable
private fun BrowserScreenActions.withNetworkToastActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val context = LocalContext.current
    return copy(
        onApplyProxy = viewModel::applyProxySettings,
        onApplyDns = viewModel::applyDnsSettings,
        onTestDns = viewModel::testDnsResolution,
        onToastMessage = { msg -> viewModel.showToast(msg) },
        onConfirmPadam = viewModel::confirmPadam,
        onConfirmClearOnExit = { sel ->
            viewModel.executeClearData(sel)
            viewModel.clearSheets()
            (context as? Activity)?.finish()
        },
    )
}

@Composable
private fun BrowserScreenActions.withPickersAActions(viewModel: BrowserViewModel): BrowserScreenActions =
    copy(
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
        onPickDownloadManager = viewModel::selectDownloadManager,
    )

@Composable
private fun BrowserScreenActions.withPickersBActions(viewModel: BrowserViewModel): BrowserScreenActions {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    return copy(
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

private fun SettingsScreenActions.withTogglesAActions(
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

private fun SettingsScreenActions.withTogglesBActions(viewModel: BrowserViewModel): SettingsScreenActions =
    copy(
        onToggleClearOnExit = {
            viewModel.updateSettings {
                it.copy(clearDataOnExitEnabled = !it.clearDataOnExitEnabled)
            }
        },
    )

private fun SettingsScreenActions.withNavigationAActions(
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

private fun SettingsScreenActions.withNavigationBActions(navController: NavHostController): SettingsScreenActions =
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

private fun SettingsScreenActions.withNavigationCActions(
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

private fun SettingsScreenActions.withNavigationDActions(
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

private fun SettingsScreenActions.withNavigationEActions(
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

private fun SettingsScreenActions.withNavigationFActions(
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

private fun AdBlockingScreenActions.withNavActions(navController: NavHostController): AdBlockingScreenActions =
    copy(
        onBack = { navController.popBackStack() },
    )

private fun AdBlockingScreenActions.withFiltersActions(viewModel: BrowserViewModel): AdBlockingScreenActions =
    copy(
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

/** Toggles one boolean field in [AdvancedSettings] by its key. */
private fun toggleAdvancedSetting(advanced: AdvancedSettings, key: String): AdvancedSettings =
    when (key) {
        "saveData" -> advanced.copy(saveData = !advanced.saveData)
        "sniffer" -> advanced.copy(showSnifferButton = !advanced.showSnifferButton)
        "webdebug" -> advanced.copy(enableWebpageDebugging = !advanced.enableWebpageDebugging)
        "predBack" -> advanced.copy(disablePredictiveBackGesture = !advanced.disablePredictiveBackGesture)
        else -> toggleAdvancedSettingMore(advanced, key)
    }

/** Toggles the remaining advanced settings keys. */
private fun toggleAdvancedSettingMore(advanced: AdvancedSettings, key: String): AdvancedSettings =
    when (key) {
        "customTabs" -> advanced.copy(disableCustomTabs = !advanced.disableCustomTabs)
        "safeBrowsing" -> advanced.copy(disableSafeBrowsing = !advanced.disableSafeBrowsing)
        "sslWarn" -> advanced.copy(ignoreSslWarnings = !advanced.ignoreSslWarnings)
        else -> advanced
    }

/** Cycles the URL field content mode between domain and full URL. */
private fun cycleUrlFieldContent(current: UrlFieldContent): UrlFieldContent =
    if (current == UrlFieldContent.DOMAIN) {
        UrlFieldContent.FULL_URL
    } else {
        UrlFieldContent.DOMAIN
    }

/** Cycles the backdrop style between Blur and Solid. */
private fun toggleBackdropStyle(current: String): String =
    if (current == "Blur") {
        "Solid"
    } else {
        "Blur"
    }

/** Coerces a UI font scale percent into the supported range. */
private fun coerceUiFontScale(percent: Int): Int =
    percent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)

/** Coerces a web text size percent into the supported range. */
private fun coerceWebTextSize(percent: Int): Int =
    percent.coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT)
