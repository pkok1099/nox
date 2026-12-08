package com.onlasdan.nox

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.onlasdan.nox.ui.components.GlobalLoadingOverlay
import com.onlasdan.nox.ui.components.NoxToastOverlay
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel
import com.onlasdan.nox.webview.WebViewPool

/** Scope shared by the app content composables. */
internal data class NoxAppContentScope(
    /** The browser view model. */
    val viewModel: BrowserViewModel,
    /** The WebView pool. */
    val webViewPool: WebViewPool,
    /** The hosting activity. */
    val activity: MainActivity,
    /** The theme settings. */
    val theme: NoxAppThemeSettings,
    /** The collected app state. */
    val state: NoxAppState,
)

/** Navigation scope of the app content. */
internal data class NoxAppNavScope(
    /** The app content scope. */
    val scope: NoxAppContentScope,
    /** The navigation controller. */
    val navController: NavHostController,
    /** The current context. */
    val context: Context,
    /** Whether the current route is the browser root. */
    val isAtBrowserRoot: Boolean,
)

/**
 * The body of the app content: navigation state, effects and shell.
 */
@Composable
internal fun NoxAppContentBody(scope: NoxAppContentScope) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val backEntry by navController.currentBackStackEntryAsState()
    val isAtBrowserRoot by remember {
        derivedStateOf { backEntry?.destination?.route?.contains("Browser") == true }
    }
    LaunchedEffect(isAtBrowserRoot) {
        scope.viewModel.sheetHandler.setRouteSheetsToMorphStack(isAtBrowserRoot)
    }
    val nav = NoxAppNavScope(scope, navController, context, isAtBrowserRoot)
    NoxAppContentLaunchers(nav)
    NoxAppContentEffects(nav)
    NoxAppContentShell(nav)
}

/**
 * The launchers and their effects of the app content.
 */
@Composable
internal fun NoxAppContentLaunchers(nav: NoxAppNavScope) {
    val pendingCaptureUriState = remember { mutableStateOf<Uri?>(null) }
    val webPermissionLauncher = rememberWebPermissionLauncher(nav.scope.viewModel)
    WebPermissionEffect(nav.scope.state.pendingWebPermission, webPermissionLauncher, nav.scope.viewModel)
    val fileChooserLauncher = rememberFileChooserLauncher(pendingCaptureUriState, nav.scope.viewModel)
    val fileChooserDeps =
        FileChooserDeps(
            viewModel = nav.scope.viewModel,
            context = nav.context.applicationContext,
            captureUriState = pendingCaptureUriState,
            fileChooserLauncher = fileChooserLauncher,
        )
    PendingFileChooserEffect(nav.scope.state.pendingFileChooser, fileChooserDeps)
}

/**
 * The display effects of the app content.
 */
@Composable
internal fun NoxAppContentEffects(nav: NoxAppNavScope) {
    GameModeKeepScreenOnEffect(nav.scope.state.isGameMode, nav.scope.activity.window)
    val darkPageActive =
        computeDarkPageActive(
            DarkPageInputs(
                viewSourceHtml = nav.scope.state.viewSourceHtml,
                readerContent = nav.scope.state.readerContent,
                effectiveSettings = nav.scope.theme.effectiveSettings,
                isAtBrowserRoot = nav.isAtBrowserRoot,
                activeTab = nav.scope.state.activeTab,
            ),
        )
    DarkPageEffect(darkPageActive, nav.scope.activity)
    OrientationEffect(nav.scope.theme.effectiveSettings, nav.scope.state.customVideoView, nav.scope.activity)
    FullScreenEffect(nav.scope.state.isFullScreen, nav.scope.state.customVideoView, nav.scope.activity.window)
    NavigateEventEffect(nav.scope.state.navigateEvent, nav.navController, nav.scope.viewModel)
}

/**
 * The shell of the app content: back handling, theme shell and overlays.
 */
@Composable
internal fun NoxAppContentShell(nav: NoxAppNavScope) {
    val handleMenuAction = buildHandleMenuAction(nav)
    val extendedBundle = rememberExtendedFeaturesBundle(nav)
    RootBackHandler(buildRootBackInputs(nav), nav.scope.viewModel, nav.scope.activity::finish)
    val sheetInputs = buildSheetStackOverlayInputs(nav)
    NoxAppShell(inputs = buildNoxAppShellInputs(nav, extendedBundle)) {
        NoxAppShellContent(nav, handleMenuAction, sheetInputs)
    }
}

/**
 * The content inside the app shell: navigation host and overlays.
 */
@Composable
internal fun NoxAppShellContent(
    nav: NoxAppNavScope,
    handleMenuAction: (String) -> Unit,
    sheetInputs: SheetStackOverlayInputs,
) {
    NoxNavHost(buildDestinationsDeps(nav, handleMenuAction))
    val hasSheets =
        nav.scope.state.sheetStack
            .isNotEmpty()
    BackHandler(enabled = hasSheets) {
        nav.scope.viewModel.sheetHandler
            .popSheet()
    }
    NoxSheetStackOverlay(sheetInputs)
    GlobalLoadingOverlay(state = nav.scope.state.globalLoadingState)
    NoxToastOverlay(
        toast = nav.scope.state.toastState,
        onUndo = nav.scope.viewModel.tabLifecycleHandler::undoCloseTab,
        onDismiss = nav.scope.viewModel.toastManager::dismissToast,
    )
    PendingPopupDialog(nav.scope.viewModel, nav.scope.state.pendingPopupRequest)
    PendingExternalAppDialog(nav.scope.viewModel, nav.scope.state.pendingExternalAppRequest, nav.context)
    CustomVideoViewOverlay(nav.scope.viewModel, nav.scope.state.customVideoView)
}

/**
 * Builds the menu action handler of the app content.
 */
internal fun buildHandleMenuAction(nav: NoxAppNavScope): (String) -> Unit {
    val menuActionDeps =
        MenuActionDeps(
            viewModel = nav.scope.viewModel,
            navController = nav.navController,
            activeTab = nav.scope.state.activeTab,
            isAtBrowserRoot = nav.isAtBrowserRoot,
            activity = nav.scope.activity,
            settings = nav.scope.theme.settings,
        )
    return { label -> handleMenuActionFor(label, menuActionDeps) }
}

/**
 * Builds the root back-gesture inputs of the app content.
 */
internal fun buildRootBackInputs(nav: NoxAppNavScope): RootBackInputs =
    RootBackInputs(
        isAtBrowserRoot = nav.isAtBrowserRoot,
        sheetStack = nav.scope.state.sheetStack,
        morphStack = nav.scope.state.morphStack,
        isFullScreen = nav.scope.state.isFullScreen,
        isEditingAddress = nav.scope.state.isEditingAddress,
        isFindOpen = nav.scope.state.isFindOpen,
        viewSourceHtml = nav.scope.state.viewSourceHtml,
        readerContent = nav.scope.state.readerContent,
        activeTab = nav.scope.state.activeTab,
        clearDataOnExitEnabled = nav.scope.theme.settings.clearDataOnExitEnabled,
    )

/**
 * Builds the app shell inputs of the app content.
 */
internal fun buildNoxAppShellInputs(nav: NoxAppNavScope, extendedBundle: ExtendedFeaturesBundle): NoxAppShellInputs =
    NoxAppShellInputs(
        effectiveSettings = nav.scope.theme.effectiveSettings,
        effectiveNightMode = nav.scope.theme.effectiveNightMode,
        dynamicColorEnabled = nav.scope.theme.dynamicColorEnabled,
        extendedBundle = extendedBundle,
    )

/**
 * Builds the sheet stack overlay inputs of the app content.
 */
internal fun buildSheetStackOverlayInputs(nav: NoxAppNavScope): SheetStackOverlayInputs =
    SheetStackOverlayInputs(
        viewModel = nav.scope.viewModel,
        sheetStack = nav.scope.state.sheetStack,
        settings = nav.scope.theme.settings,
        onFinish = nav.scope.activity::finish,
    )
