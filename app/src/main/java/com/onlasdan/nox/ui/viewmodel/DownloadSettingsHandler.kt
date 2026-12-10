package com.onlasdan.nox.ui.viewmodel

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.runQuietly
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
    /**
     * Performs the select download manager operation.
     * @param choice the choice.
     */
    public fun selectDownloadManager(choice: String) {
        state.scope.launch {
            state.repository.updateSettings { it.copy(downloadManager = choice) }
        }
        sheetHandler.popSheet()
    }

    /**
     * Performs the select download location operation.
     * @param choice the choice.
     */
    public fun selectDownloadLocation(choice: String) {
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(
                    downloadLocation = choice,
                    downloadLocationTreeUri =
                        if (choice == "Default location") {
                            ""
                        } else {
                            it.downloadLocationTreeUri
                        },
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
        state.showToast("Lokasi unduhan: $folderLabel")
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
            state.showToast("File ${dl.fileName} belum tersedia di penyimpanan.")
            return
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = runCatching { dm.getUriForDownloadedFile(dl.systemDownloadId) }.getOrNull()
        if (uri == null) {
            state.showToast("File ${dl.fileName} tidak ditemukan atau belum selesai.")
            return
        }
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, dl.mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }.isSuccess
        if (!opened) {
            state.showToast("Tidak ada aplikasi untuk membuka ${dl.fileName}.")
        }
    }

    /**
     * Performs the import homepage background from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importHomepageBackgroundFromUri(context: Context, uri: Uri) {
        state.scope.launch(Dispatchers.IO) {
            val savedPath = runCatching { copyHomepageBackground(context, uri) }.getOrNull()
            if (savedPath != null) {
                state.repository.updateSettings { cfg ->
                    cfg.copy(customization = cfg.customization.copy(backgroundImagePath = savedPath))
                }
                state.showToast("Background diperbarui")
            } else {
                state.showToast("Gagal memuat gambar")
            }
        }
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
            state.showToast("Background dihapus")
        }
    }
}
