package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import android.app.DownloadManager
import android.database.Cursor
import android.os.Environment
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_DOWNLOAD_STATUS_ATTEMPTS = 150
private const val DOWNLOAD_STATUS_POLL_DELAY_MS = 800L
private const val NO_DOWNLOAD_REASON = 0

/** The status, size and failure reason of one system download row. */
private data class DownloadSnapshot(
    val status: Int,
    val totalBytes: Long,
    val reason: Int,
)

/**
 * Enqueues downloads with the system DownloadManager and polls their status.
 */
internal class SystemDownloadHandler(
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
     * Reads the status and total bytes of a system download from its cursor.
     * @param cursor the download query cursor positioned at the row.
     */
    private fun readDownloadStatus(cursor: Cursor): DownloadSnapshot {
        val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
        val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
        val reasonCol = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
        val status =
            if (statusCol >= 0) {
                cursor.getInt(statusCol)
            } else {
                DownloadManager.STATUS_RUNNING
            }
        val totalBytes =
            if (totalCol >= 0) {
                cursor.getLong(totalCol).coerceAtLeast(0L)
            } else {
                0L
            }
        val reason =
            if (reasonCol >= 0) {
                cursor.getInt(reasonCol)
            } else {
                NO_DOWNLOAD_REASON
            }
        return DownloadSnapshot(status = status, totalBytes = totalBytes, reason = reason)
    }

    private suspend fun queryDownloadStatus(
        dm: DownloadManager,
        query: DownloadManager.Query,
        rowId: Long,
    ): Boolean {
        var done = false
        dm.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                done = updateDownloadStatusFromCursor(readDownloadStatus(cursor), rowId)
            } else {
                done = true
            }
        } ?: return true
        return done
    }

    /**
     * Resolves the recorded status label for a download status, or null to skip.
     * @param status the DownloadManager status.
     * @param totalBytes the total bytes reported so far.
     */
    private fun downloadStatusLabel(status: Int, totalBytes: Long): String? =
        when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                "Selesai"
            }

            DownloadManager.STATUS_FAILED -> {
                TOAST_PREFIX_FAILED
            }

            DownloadManager.STATUS_PAUSED -> {
                "Dijeda"
            }

            else -> {
                if (totalBytes > 0L) {
                    "Mengunduh"
                } else {
                    null
                }
            }
        }

    private suspend fun updateDownloadStatusFromCursor(snapshot: DownloadSnapshot, rowId: Long): Boolean {
        val done =
            snapshot.status == DownloadManager.STATUS_SUCCESSFUL || snapshot.status == DownloadManager.STATUS_FAILED
        val label = downloadStatusLabel(snapshot.status, snapshot.totalBytes)
        if (label == null) {
            return false
        }
        if (snapshot.status == DownloadManager.STATUS_FAILED) {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.DOWNLOAD,
                code = "download_manager_failed",
                detail =
                    "DownloadManager status=${snapshot.status}, reason=${snapshot.reason}, " +
                        "totalBytes=${snapshot.totalBytes}",
            )
        }
        repository.updateDownloadStatus(rowId, label, snapshot.totalBytes)
        return done
    }

    /**
     * Enqueues a download with the system DownloadManager.
     * @param dm the download manager.
     * @param request the download request.
     */
    public fun enqueueSystemDownload(dm: DownloadManager, request: DownloadRequest): Long {
        val result =
            runCatching {
                val req =
                    DownloadManager.Request(request.url.toUri()).apply {
                        setTitle(request.fileName)
                        setDescription(message(R.string.msg_download_notification_description))
                        setMimeType(request.mimeType)
                        if (request.userAgent.isNotBlank()) {
                            addRequestHeader(HTTP_HEADER_USER_AGENT, request.userAgent)
                        }
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, request.fileName)
                    }
                dm.enqueue(req)
            }
        val failure = result.exceptionOrNull()
        if (failure != null) {
            val spec = NoxTransferErrorMapper.mapDownloadFailure(failure)
            NoxErrorDiagnostics.record(area = NoxErrorArea.DOWNLOAD, spec = spec)
            return -1L
        }
        return result.getOrThrow()
    }

    /**
     * Records a system download and polls its status until it finishes.
     * @param dm the download manager.
     * @param sysId the system download id.
     * @param request the download request.
     */
    public fun pollSystemDownload(
        dm: DownloadManager,
        sysId: Long,
        request: DownloadRequest,
    ) {
        scope.launch {
            val rowId = repository.recordDownload(request.fileName, request.url, request.mimeType, sysId)
            if (sysId >= 0) {
                onToast(message(R.string.msg_downloading_file, request.fileName))
                withContext(Dispatchers.IO) {
                    pollDownloadUntilDone(dm, sysId, rowId)
                }
            } else {
                repository.updateDownloadStatus(rowId, TOAST_PREFIX_FAILED, 0L)
                onToast(message(R.string.msg_download_failed_start, request.fileName))
            }
        }
    }

    /** Polls the system download status until it finishes or attempts run out. */
    private suspend fun pollDownloadUntilDone(
        dm: DownloadManager,
        sysId: Long,
        rowId: Long,
    ) {
        val query = DownloadManager.Query().setFilterById(sysId)
        var attempts = 0
        while (attempts < MAX_DOWNLOAD_STATUS_ATTEMPTS) {
            attempts++
            delay(DOWNLOAD_STATUS_POLL_DELAY_MS)
            if (queryDownloadStatus(dm, query, rowId)) {
                break
            }
        }
    }
}
