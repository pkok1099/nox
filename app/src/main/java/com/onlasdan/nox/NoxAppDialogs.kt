package com.onlasdan.nox

import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.onlasdan.nox.ui.state.CustomVideoViewState
import com.onlasdan.nox.ui.state.PendingExternalAppRequest
import com.onlasdan.nox.ui.state.PendingPopupRequest
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** The pop-up permission dialog for a pending pop-up request. */
@Composable
internal fun PendingPopupDialog(viewModel: BrowserViewModel, pendingPopupRequest: PendingPopupRequest?) {
    pendingPopupRequest?.let { popupReq ->
        AlertDialog(
            onDismissRequest = viewModel.windowCallbacksHandler::dismissPendingPopup,
            title = { Text(stringResource(R.string.msg_popup_dialog_title)) },
            text = {
                Text(
                    text = stringResource(R.string.msg_popup_dialog_message, popupReq.url),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel.windowCallbacksHandler::approvePendingPopup) {
                    Text(stringResource(R.string.msg_popup_dialog_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel.windowCallbacksHandler::dismissPendingPopup) {
                    Text(stringResource(R.string.msg_popup_dialog_block))
                }
            },
        )
    }
}

/** The external-app confirmation dialog for a pending external-app request. */
@Composable
internal fun PendingExternalAppDialog(
    viewModel: BrowserViewModel,
    pendingExternalAppRequest: PendingExternalAppRequest?,
    context: Context,
) {
    pendingExternalAppRequest?.let { appReq ->
        AlertDialog(
            onDismissRequest = viewModel.windowCallbacksHandler::dismissPendingExternalApp,
            title = { Text(stringResource(R.string.msg_external_app_dialog_title)) },
            text = { ExternalAppDialogText(appReq.url) },
            confirmButton = {
                TextButton(
                    onClick = { openExternalApp(appReq, context, viewModel) },
                ) {
                    Text(stringResource(R.string.msg_dialog_open))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel.windowCallbacksHandler::dismissPendingExternalApp) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** The body text of the external-app confirmation dialog. */
@Composable
internal fun ExternalAppDialogText(url: String) {
    Text(text = stringResource(R.string.msg_external_app_dialog_message, url))
}

/** Opens the pending external-app URL, dismissing the request first. */
internal fun openExternalApp(
    appReq: PendingExternalAppRequest,
    context: Context,
    viewModel: BrowserViewModel,
) {
    viewModel.windowCallbacksHandler.dismissPendingExternalApp()
    runCatching {
        val intent =
            Intent(Intent.ACTION_VIEW, appReq.url.toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(intent)
    }.onFailure {
        viewModel.toastManager.showToast(
            viewModel.localizedString(R.string.msg_no_app_open_link_dialog),
        )
    }
}

/** The fullscreen custom video view overlay. */
@Composable
internal fun CustomVideoViewOverlay(viewModel: BrowserViewModel, customVideoView: CustomVideoViewState?) {
    customVideoView?.let { videoState ->
        BackHandler(enabled = true) {
            viewModel.interactionCallbacksHandler.exitCustomVideoFullScreen()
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
internal fun createCustomVideoContainer(context: Context): FrameLayout =
    FrameLayout(context).apply {
        layoutParams =
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        setBackgroundColor(android.graphics.Color.BLACK)
    }

/** Attaches the custom video view to its container, detaching it from any previous parent. */
internal fun attachCustomVideoView(container: FrameLayout, videoState: CustomVideoViewState) {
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
internal fun detachCustomVideoView(container: FrameLayout) {
    container.removeAllViews()
}
