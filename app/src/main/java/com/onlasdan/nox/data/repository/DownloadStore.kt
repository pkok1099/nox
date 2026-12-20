package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.DownloadDao
import com.onlasdan.nox.data.local.DownloadEntity
import kotlinx.coroutines.flow.Flow

/** The download operations of [NoxRepository]. */
public interface DownloadOperations {
    /**
     * The downloads as a flow.
     */
    public val downloads: Flow<List<DownloadEntity>>

    /**
     * Performs the record download operation.
     */
    public suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String,
        systemDownloadId: Long = -1L,
    ): Long

    /**
     * Updates the download status.
     */
    public suspend fun updateDownloadStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    )

    /**
     * Deletes the download.
     * @param id the id.
     */
    public suspend fun deleteDownload(id: Long)

    /** Removes every download history row without touching files on disk. */
    public suspend fun clearDownloads()
}

/** Implements [DownloadOperations] over [DownloadDao]. */
internal class DownloadStore(private val downloadDao: DownloadDao) : DownloadOperations {
    override val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()

    override suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String,
        systemDownloadId: Long,
    ): Long =
        downloadDao.insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                status = "Mengunduh",
                systemDownloadId = systemDownloadId,
            ),
        )

    override suspend fun updateDownloadStatus(
        id: Long,
        status: String,
        sizeBytes: Long,
    ) {
        downloadDao.updateStatus(id, status, sizeBytes)
    }

    override suspend fun deleteDownload(id: Long) {
        downloadDao.deleteById(id)
    }

    override suspend fun clearDownloads() {
        downloadDao.clearAll()
    }
}
