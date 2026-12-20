package com.onlasdan.nox.ui.viewmodel

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebSettings
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import com.onlasdan.nox.ui.error.localized
import com.onlasdan.nox.ui.screens.DownloadRetryTarget
import com.onlasdan.nox.ui.screens.resolveDownloadRetryTarget
import kotlinx.coroutines.launch

/**
 * Handles the user actions of the downloads list: copy URL, retry, delete
 * entry and clear the list. Only database rows are removed; files on disk and
 * DownloadManager records are left untouched.
 */
internal class DownloadActionsHandler(private val state: BrowserState) {
    private val systemDownloadHandler =
        SystemDownloadHandler(state.application, state.repository, state.scope, state::showToast)
    private val treeDownloadHandler =
        TreeDownloadHandler(state.application, state.repository, state.scope, state::showToast)

    /**
     * Copies a download URL to the clipboard and reports the outcome.
     * @param context the context used for the clipboard service.
     * @param download the download entry whose URL is copied.
     */
    public fun copyDownloadUrl(context: Context, download: DownloadEntity) {
        if (download.url.isBlank()) {
            showUnavailable(
                code = "download_copy_url_unavailable",
                detail = "download id=${download.id} has no URL",
                messageRes = R.string.downloads_url_unavailable,
            )
            return
        }
        val failure = setClipboardUrl(context, download.url).exceptionOrNull()
        if (failure != null) {
            reportFailure(failure)
            return
        }
        val copiedLabel = state.localizedString(R.string.msg_clipboard_url_label)
        state.showToast(state.localizedString(R.string.msg_clipboard_copied, copiedLabel))
    }

    /** Places the download URL on the clipboard, returning the failure when it cannot. */
    private fun setClipboardUrl(context: Context, url: String): Result<Unit> =
        runCatching {
            val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    ?: error("Clipboard service unavailable")
            clipboard.setPrimaryClip(
                ClipData.newPlainText(state.localizedString(R.string.msg_clipboard_url_label), url),
            )
        }

    /**
     * Retries a failed download through the same path that created it.
     *
     * The old failed row is kept and the new attempt records its own row.
     * @param download the download entry to retry.
     */
    public fun retryDownload(download: DownloadEntity) {
        val treeUri = state.settings.value.downloadLocationTreeUri
        val target = resolveDownloadRetryTarget(download, treeUri)
        if (target == null) {
            showUnavailable(
                code = "download_retry_unavailable",
                detail = "status=${download.status}, urlBlank=${download.url.isBlank()}",
                messageRes = R.string.downloads_retry_unavailable,
            )
            return
        }
        val request = buildRequest(download)
        val result = runCatching { launchRetry(target, request, treeUri) }
        result.exceptionOrNull()?.let { failure -> reportFailure(failure) }
    }

    /**
     * Deletes one download history entry without deleting its file.
     * @param download the download entry to remove.
     */
    public fun deleteDownload(download: DownloadEntity) {
        state.scope.launch {
            val result = runCatching { state.repository.deleteDownload(download.id) }
            result.exceptionOrNull()?.let { failure -> reportFailure(failure) }
        }
    }

    /** Removes every download history entry without deleting any file. */
    public fun clearDownloads() {
        state.scope.launch {
            val result = runCatching { state.repository.clearDownloads() }
            result.exceptionOrNull()?.let { failure -> reportFailure(failure) }
        }
    }

    /** Dispatches the retry to the resolved download path. */
    private fun launchRetry(
        target: DownloadRetryTarget,
        request: DownloadRequest,
        treeUri: String,
    ) {
        when (target) {
            DownloadRetryTarget.SYSTEM -> {
                val dm =
                    state.application.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val sysId = systemDownloadHandler.enqueueSystemDownload(dm, request)
                systemDownloadHandler.pollSystemDownload(dm, sysId, request)
            }

            DownloadRetryTarget.TREE -> {
                treeDownloadHandler.downloadToCustomFolder(request, treeUri)
            }
        }
    }

    /** Builds a download request from a stored entry using the current user agent. */
    private fun buildRequest(download: DownloadEntity): DownloadRequest =
        DownloadRequest(
            url = download.url,
            userAgent = runCatching { WebSettings.getDefaultUserAgent(state.application) }.getOrDefault(""),
            mimeType = download.mimeType,
            fileName = download.fileName,
        )

    /** Records an expected precondition failure and shows its localized message. */
    private fun showUnavailable(
        code: String,
        detail: String,
        @StringRes messageRes: Int,
    ) {
        NoxErrorDiagnostics.record(area = NoxErrorArea.DOWNLOAD, code = code, detail = detail)
        state.showToast(state.localizedString(messageRes))
    }

    /** Maps, records and shows a technical failure through the shared error layer. */
    private fun reportFailure(failure: Throwable) {
        val spec = NoxTransferErrorMapper.mapDownloadFailure(failure)
        NoxErrorDiagnostics.record(area = NoxErrorArea.DOWNLOAD, spec = spec)
        state.showToast(spec.localized(context = state.application, language = state.settings.value.language))
    }
}
