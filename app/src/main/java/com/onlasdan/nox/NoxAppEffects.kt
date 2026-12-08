package com.onlasdan.nox

import android.content.pm.ActivityInfo
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavHostController
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.PendingWebPermissionRequest
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** The launcher that completes a pending web permission request. */
@Composable
internal fun rememberWebPermissionLauncher(
    viewModel: BrowserViewModel,
): ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>> =
    rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        viewModel.windowCallbacksHandler.completeWebPermission(results)
    }

/** Launches the web permission request when a pending request arrives. */
@Composable
internal fun WebPermissionEffect(
    pendingWebPermission: PendingWebPermissionRequest?,
    webPermissionLauncher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>,
    viewModel: BrowserViewModel,
) {
    LaunchedEffect(pendingWebPermission?.id) {
        pendingWebPermission?.let { req ->
            if (req.androidPermissions.isEmpty()) {
                viewModel.windowCallbacksHandler.completeWebPermission(emptyMap())
            } else {
                webPermissionLauncher.launch(req.androidPermissions.toTypedArray())
            }
        }
    }
}

/** Keeps the screen on while game mode is active. */
@Composable
internal fun GameModeKeepScreenOnEffect(isGameMode: Boolean, window: Window) {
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
internal fun OrientationEffect(
    settings: NoxSettings,
    customVideoView: CustomVideoViewState?,
    activity: ComponentActivity,
) {
    LaunchedEffect(settings.orientation, customVideoView != null) {
        val isCustomVideoWithFreeOrientation =
            customVideoView != null &&
                settings.orientation != "Portrait" &&
                settings.orientation != "Landscape"
        activity.requestedOrientation =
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
internal fun FullScreenEffect(
    isFullScreen: Boolean,
    customVideoView: CustomVideoViewState?,
    window: Window,
) {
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
internal fun NavigateEventEffect(
    navigateEvent: NoxRoute?,
    navController: NavHostController,
    viewModel: BrowserViewModel,
) {
    LaunchedEffect(navigateEvent) {
        navigateEvent?.let { target ->
            viewModel.sheetHandler.consumeNavigateEvent()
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

/** The inputs of the root back-gesture handler. */
internal data class RootBackInputs(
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
internal fun isRootBackEnabled(inputs: RootBackInputs): Boolean =
    inputs.isAtBrowserRoot &&
        inputs.viewSourceHtml == null &&
        inputs.readerContent == null &&
        (inputs.activeTab?.isHomepage != false) &&
        hasNoRootBackUiBlockers(inputs)

/** Returns whether no sheet, fullscreen, editing, or find state blocks the root back gesture. */
internal fun hasNoRootBackUiBlockers(inputs: RootBackInputs): Boolean =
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
internal fun RootBackHandler(
    inputs: RootBackInputs,
    viewModel: BrowserViewModel,
    onFinish: () -> Unit,
) {
    val lastRootBackPressMs = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    BackHandler(enabled = isRootBackEnabled(inputs)) {
        if (inputs.clearDataOnExitEnabled) {
            viewModel.sheetHandler.pushSheet(NoxSheet.ClearOnExit())
        } else {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastRootBackPressMs.longValue <= DOUBLE_BACK_PRESS_WINDOW_MS) {
                onFinish()
            } else {
                lastRootBackPressMs.longValue = now
                viewModel.toastManager.showToast("Tekan kembali sekali lagi untuk keluar")
            }
        }
    }
}
