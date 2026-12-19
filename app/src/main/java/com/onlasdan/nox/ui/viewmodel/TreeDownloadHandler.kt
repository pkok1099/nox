package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.CookieManager
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.DownloadFailureReason
import com.onlasdan.nox.ui.error.NoxDownloadException
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxStorageException
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import com.onlasdan.nox.ui.error.StorageFailureReason
import com.onlasdan.nox.ui.error.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 20_000
private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
private const val DOWNLOAD_BUFFER_SIZE = 16 * 1024

/** Largest file this app fetches itself for a page-initiated download. */
private const val MAX_DOWNLOAD_BYTES = 256L * 1024 * 1024

/** Download failure label, also used by the system download handler. */
internal const val TOAST_PREFIX_FAILED = "Gagal"

/**
 * A download request shared by the custom folder and system download paths.
 */
internal data class DownloadRequest(
    val url: String,
    val userAgent: String,
    val mimeType: String,
    val fileName: String,
)

/**
 * Downloads files into the user-chosen SAF folder and records their status.
 */
internal class TreeDownloadHandler(
    private val application: Application,
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val onToast: (String) -> Unit,
) {
    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = repository.settings.value.language,
            id = resId,
            args = args,
        )

    /**
     * Opens an HTTP connection for a custom-folder download.
     * @param url the url to download.
     * @param userAgent the user agent header value.
     */
    private fun openDownloadConnection(url: String, userAgent: String): java.net.HttpURLConnection =
        (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
            readTimeout = DOWNLOAD_READ_TIMEOUT_MS
            if (userAgent.isNotBlank()) {
                setRequestProperty(HTTP_HEADER_USER_AGENT, userAgent)
            }
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            if (!cookie.isNullOrBlank()) {
                setRequestProperty("Cookie", cookie)
            }
        }

    /**
     * Copies a download stream into an output stream.
     * @param input the download input stream.
     * @param output the destination output stream.
     */
    private fun copyDownloadStream(input: java.io.InputStream, output: java.io.OutputStream): Long {
        val buf = ByteArray(DOWNLOAD_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) {
                break
            }
            output.write(buf, 0, read)
            total += read
            // SECURITY: bounded copy - a page could otherwise stream an endless body into the
            // user's storage.
            if (total > MAX_DOWNLOAD_BYTES) {
                throw NoxDownloadException(
                    reason = DownloadFailureReason.TOO_LARGE,
                    message = "Download exceeds the 256 MB size limit.",
                )
            }
        }
        return total
    }

    private fun copyDownloadToDocument(conn: java.net.HttpURLConnection, destUri: Uri): Long {
        val code = conn.responseCode
        if (code !in HTTP_SUCCESS_MIN..HTTP_SUCCESS_MAX) {
            throw NoxDownloadException(
                reason = DownloadFailureReason.HTTP_ERROR,
                httpCode = code,
                message = "Download failed (HTTP $code).",
            )
        }
        var total = 0L
        conn.inputStream.use { input ->
            application.contentResolver.openOutputStream(destUri)?.use { output ->
                total = copyDownloadStream(input, output)
                output.flush()
            } ?: throw NoxStorageException(
                reason = StorageFailureReason.WRITE_FAILED,
                message = "Could not open output stream.",
            )
        }
        return total
    }

    /**
     * Creates a document for a download inside the chosen SAF folder.
     * @param treeUriStr the chosen folder tree uri.
     * @param mimeType the mime type of the download.
     * @param fileName the destination file name.
     */
    private fun createTreeDocument(
        treeUriStr: String,
        mimeType: String,
        fileName: String,
    ): Uri {
        val treeUri = treeUriStr.toUri()
        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        return DocumentsContract.createDocument(
            application.contentResolver,
            parentDocUri,
            mimeType,
            fileName,
        ) ?: throw NoxStorageException(
            reason = StorageFailureReason.WRITE_FAILED,
            message = "Could not create document in chosen folder.",
        )
    }

    private suspend fun downloadToTreeDocument(request: DownloadRequest, treeUriStr: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolvedMime = request.mimeType.ifBlank { "application/octet-stream" }
                val destUri = createTreeDocument(treeUriStr, resolvedMime, request.fileName)
                val conn = openDownloadConnection(request.url, request.userAgent)
                try {
                    copyDownloadToDocument(conn, destUri)
                } finally {
                    conn.disconnect()
                }
            }
        }

    /**
     * Downloads a file into the user-chosen folder and records its status.
     * @param request the download request.
     * @param treeUriStr the chosen folder tree uri.
     */
    public fun downloadToCustomFolder(request: DownloadRequest, treeUriStr: String) {
        scope.launch {
            val rowId = repository.recordDownload(request.fileName, request.url, request.mimeType, -1L)
            onToast(message(R.string.msg_downloading_file, request.fileName))
            val result = downloadToTreeDocument(request, treeUriStr)
            val failure = result.exceptionOrNull()
            if (failure != null) {
                val spec = NoxTransferErrorMapper.mapDownloadFailure(failure)
                NoxErrorDiagnostics.record(area = NoxErrorArea.DOWNLOAD, spec = spec)
                repository.updateDownloadStatus(rowId, TOAST_PREFIX_FAILED, 0L)
                onToast(spec.localized(context = application, language = repository.settings.value.language))
            } else {
                val bytesWritten = result.getOrThrow()
                repository.updateDownloadStatus(rowId, "Selesai", bytesWritten)
                onToast(message(R.string.msg_download_complete_file, request.fileName))
            }
        }
    }
}
