package com.onlasdan.nox.ui.viewmodel

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.runQuietly
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Selects download and video settings and the homepage background.
 */
internal class DownloadSettingsHandler(
    private val state: BrowserState,
    private val sheetHandler: SheetHandler,
) {
    /** The download list actions handler. */
    internal val downloadActions: DownloadActionsHandler = DownloadActionsHandler(state)

    /**
     * Performs the select download location operation.
     * @param choice the choice.
     */
    public fun selectDownloadLocation(choice: String) {
        state.scope.launch {
            state.repository.updateSettings {
                val selection = resolveDownloadLocationSelection(choice, it.downloadLocationTreeUri)
                it.copy(
                    downloadLocation = selection.location,
                    downloadLocationTreeUri = selection.treeUri,
                )
            }
        }
        sheetHandler.popSheet()
    }

    /**
     * Performs the select custom download folder operation.
     * @param uri the uri.
     */
    public fun selectCustomDownloadFolder(uri: Uri) {
        val seg = uri.lastPathSegment.orEmpty()
        val folderLabel = seg.substringAfter(':', seg).ifBlank { "Custom folder" }
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(
                    downloadLocation = folderLabel,
                    downloadLocationTreeUri = uri.toString(),
                )
            }
        }
        sheetHandler.popSheet()
        state.showToast(state.localizedString(R.string.msg_download_location_set, folderLabel))
    }

    /**
     * Performs the select video player operation.
     * @param choice the choice.
     */
    public fun selectVideoPlayer(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(externalVideoPlayer = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Opens the downloaded file.
     * @param context the context.
     * @param dl the dl.
     */
    public fun openDownloadedFile(context: Context, dl: DownloadEntity) {
        if (dl.systemDownloadId < 0) {
            state.showToast(state.localizedString(R.string.msg_download_file_not_available, dl.fileName))
            return
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uriResult = runCatching { dm.getUriForDownloadedFile(dl.systemDownloadId) }
        uriResult.exceptionOrNull()?.let { failure ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.DOWNLOAD,
                code = "download_uri_failed",
                detail = NoxErrorMapper.throwableDetail(failure),
            )
        }
        val uri = uriResult.getOrNull()
        if (uri == null) {
            state.showToast(state.localizedString(R.string.msg_download_file_not_found, dl.fileName))
            return
        }
        if (!startViewIntent(context, uri, dl.mimeType)) {
            state.showToast(state.localizedString(R.string.msg_download_no_app, dl.fileName))
        }
    }

    /** Starts the view intent for a downloaded file and records its failure. */
    private fun startViewIntent(
        context: Context,
        uri: Uri,
        mimeType: String,
    ): Boolean {
        val result =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }
        result.exceptionOrNull()?.let { failure ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.DOWNLOAD,
                code = "open_download_failed",
                detail = NoxErrorMapper.throwableDetail(failure),
            )
        }
        return result.isSuccess
    }

    /**
     * Performs the import homepage background from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importHomepageBackgroundFromUri(context: Context, uri: Uri) {
        state.scope.launch(Dispatchers.IO) {
            val savedPath = copyHomepageBackgroundOrNull(context, uri)
            if (savedPath != null) {
                state.repository.updateSettings { cfg ->
                    cfg.copy(customization = cfg.customization.copy(backgroundImagePath = savedPath))
                }
                state.showToast(state.localizedString(R.string.msg_background_updated))
            } else {
                state.showToast(state.localizedString(R.string.msg_background_load_failed))
            }
        }
    }

    /** Copies the background, records a failure, and returns the saved path or null. */
    private fun copyHomepageBackgroundOrNull(context: Context, uri: Uri): String? {
        val result = runCatching { copyHomepageBackground(context, uri) }
        result.exceptionOrNull()?.let { failure ->
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.BACKGROUND,
                code = "background_copy_failed",
                detail = NoxErrorMapper.throwableDetail(failure),
            )
        }
        val savedPath = result.getOrNull()
        if (savedPath == null && result.isSuccess) {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.BACKGROUND,
                code = "background_copy_failed",
                detail = "Source stream could not be read for $uri",
            )
        }
        return savedPath
    }

    private fun copyHomepageBackground(context: Context, uri: Uri): String? {
        val dest = java.io.File(context.filesDir, "home_background_${System.currentTimeMillis()}.jpg")
        context.filesDir
            .listFiles()
            ?.filter { it.name.startsWith("home_background_") && it != dest }
            ?.forEach { it.delete() }
        val copied =
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        return if (copied == null) {
            null
        } else {
            dest.absolutePath
        }
    }

    /**
     * Deletes the homepage background.
     */
    public fun clearHomepageBackground() {
        val oldPath = state.settings.value.customization.backgroundImagePath
        state.scope.launch(Dispatchers.IO) {
            if (oldPath.isNotBlank()) {
                // Only delete files the app itself wrote as a homepage
                // background; a stored path from an imported backup must never
                // become a delete target for arbitrary app files.
                runQuietly {
                    val file = java.io.File(oldPath).canonicalFile
                    val filesDir = state.application.filesDir.canonicalFile
                    if (file.parentFile == filesDir && file.name.startsWith("home_background_")) {
                        file.delete()
                    }
                }
            }
            state.repository.updateSettings { cfg ->
                cfg.copy(customization = cfg.customization.copy(backgroundImagePath = ""))
            }
            state.showToast(state.localizedString(R.string.msg_background_deleted))
        }
    }
}
