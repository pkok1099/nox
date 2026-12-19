package com.onlasdan.nox

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.webkit.WebChromeClient
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.onlasdan.nox.ui.state.PendingFileChooserRequest
import com.onlasdan.nox.ui.viewmodel.BrowserViewModel

/** Dependencies for handling a pending file chooser request. */
internal data class FileChooserDeps(
    /** The browser view model. */
    val viewModel: BrowserViewModel,
    /** The application context. */
    val context: Context,
    /** The pending capture URI state. */
    val captureUriState: MutableState<Uri?>,
    /** The launcher for the chooser intent. */
    val fileChooserLauncher: ManagedActivityResultLauncher<Intent, ActivityResult>,
)

/** Resolves the URIs chosen by the file chooser result, preferring multi-select results. */
internal fun resolveFileChooserUris(result: ActivityResult, captureUri: Uri?): Array<Uri>? {
    if (result.resultCode != Activity.RESULT_OK) {
        return null
    }
    val raw = rawChooserUris(result, captureUri) ?: return null
    // Our own FileProvider authority is trusted only for the camera capture this app created.
    return filterChooserUris(raw, ownAuthority = captureUri?.authority, allowedOwnUri = captureUri)
}

/** Returns the URIs a chooser result names, before any filtering. */
private fun rawChooserUris(result: ActivityResult, captureUri: Uri?): Array<Uri>? {
    val data = result.data
    val clip = data?.clipData
    return when {
        clip != null && clip.itemCount > 0 -> Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
        data != null -> parseChooserResult(result, data, captureUri)
        captureUri != null -> arrayOf(captureUri)
        else -> null
    }
}

/**
 * Drops every URI that a picker is not entitled to hand over.
 *
 * SECURITY: the page asked for a user-picked file. A hostile picker used to be able to answer
 * with a `file://` path or with this app's own private storage, which the WebView then read and
 * uploaded. Only `content://` URIs that do not belong to this app survive.
 */
internal fun filterChooserUris(
    uris: Array<Uri>,
    ownAuthority: String? = null,
    allowedOwnUri: Uri? = null,
): Array<Uri> {
    val safe =
        uris.filter { uri ->
            val isContent = uri.scheme?.lowercase() == "content"
            val isOurs = ownAuthority != null && uri.authority == ownAuthority
            isContent && (!isOurs || uri == allowedOwnUri)
        }
    return safe.toTypedArray()
}

/** Parses the chooser result data into URIs, falling back to the capture URI. */
internal fun parseChooserResult(
    result: ActivityResult,
    data: Intent,
    captureUri: Uri?,
): Array<Uri>? =
    WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
        ?: captureUri?.let { arrayOf(it) }

/** The launcher that completes a pending file chooser request. */
@Composable
internal fun rememberFileChooserLauncher(
    pendingCaptureUriState: MutableState<Uri?>,
    viewModel: BrowserViewModel,
): ManagedActivityResultLauncher<Intent, ActivityResult> =
    rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val captureUri = pendingCaptureUriState.value
        pendingCaptureUriState.value = null
        viewModel.interactionCallbacksHandler.completeFileChooser(resolveFileChooserUris(result, captureUri))
    }

/** Launches the file chooser for a pending request. */
@Composable
internal fun PendingFileChooserEffect(pendingFileChooser: PendingFileChooserRequest?, deps: FileChooserDeps) {
    LaunchedEffect(pendingFileChooser?.id) {
        pendingFileChooser?.let { req ->
            handlePendingFileChooser(req, deps)
        }
    }
}

/**
 * Handles a pending file chooser request: builds the chooser intent
 * (with an optional camera capture intent) and launches it.
 */
internal fun handlePendingFileChooser(req: PendingFileChooserRequest, deps: FileChooserDeps) {
    val params = req.params
    val baseIntent = fileChooserBaseIntent(params)
    val hasCameraPermission =
        ContextCompat.checkSelfPermission(
            deps.context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
    val captureIntent = buildCaptureIntent(params, hasCameraPermission, deps)
    val chooser =
        Intent.createChooser(baseIntent, deps.viewModel.localizedString(R.string.msg_file_chooser_title)).apply {
            if (captureIntent != null) {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(captureIntent))
            }
        }
    launchFileChooser(chooser, deps)
}

/** Builds the base file-picker intent from the chooser params, defaulting to a generic picker. */
internal fun fileChooserBaseIntent(params: WebChromeClient.FileChooserParams?): Intent {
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
internal fun launchFileChooser(chooser: Intent, deps: FileChooserDeps) {
    runCatching {
        deps.fileChooserLauncher.launch(chooser)
    }.onFailure {
        deps.captureUriState.value = null
        deps.viewModel.interactionCallbacksHandler.completeFileChooser(null)
        deps.viewModel.toastManager.showToast(
            deps.viewModel.localizedString(R.string.msg_file_chooser_unavailable),
        )
    }
}

internal fun buildCaptureIntent(
    params: WebChromeClient.FileChooserParams?,
    hasCameraPermission: Boolean,
    deps: FileChooserDeps,
): Intent? {
    if (params?.isCaptureEnabled != true || !hasCameraPermission) {
        deps.captureUriState.value = null
        return null
    }
    return runCatching {
        val captureDir = java.io.File(deps.context.cacheDir, "captures").apply { mkdirs() }
        val photoFile = java.io.File(captureDir, "capture_${System.currentTimeMillis()}.jpg")
        val photoUri =
            FileProvider.getUriForFile(
                deps.context,
                "${deps.context.packageName}.fileprovider",
                photoFile,
            )
        deps.captureUriState.value = photoUri
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
            addFlags(
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }.getOrNull()
}
