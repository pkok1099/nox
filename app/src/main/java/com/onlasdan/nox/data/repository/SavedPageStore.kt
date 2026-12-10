package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.SavedPageDao
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.runQuietly
import kotlinx.coroutines.flow.Flow
import java.io.File

/** The saved-page operations of [NoxRepository]. */
public interface SavedPageOperations {
    /**
     * The saved pages as a flow.
     */
    public val savedPages: Flow<List<SavedPageEntity>>

    /**
     * Performs the record saved page operation.
     */
    public suspend fun recordSavedPage(
        title: String = "",
        url: String,
        domain: String,
        filePath: String,
        sizeBytes: Long = 0L,
    ): Long

    /**
     * Deletes the saved page.
     * @param page the page.
     */
    public suspend fun deleteSavedPage(page: SavedPageEntity)
}

/** Implements [SavedPageOperations] over [SavedPageDao]. */
internal class SavedPageStore(
    private val savedPageDao: SavedPageDao,
    private val savedPagesDir: File,
) : SavedPageOperations {
    override val savedPages: Flow<List<SavedPageEntity>> = savedPageDao.observeAll()

    override suspend fun recordSavedPage(
        title: String,
        url: String,
        domain: String,
        filePath: String,
        sizeBytes: Long,
    ): Long =
        savedPageDao.insert(
            SavedPageEntity(
                title = title.ifBlank { domain },
                url = url,
                domain = domain,
                filePath = filePath,
                sizeBytes = sizeBytes,
            ),
        )

    override suspend fun deleteSavedPage(page: SavedPageEntity) {
        // Only unlink files that are direct children of the saved-pages
        // directory; a foreign path stored in the record must never be deleted.
        runQuietly {
            val file = File(page.filePath).canonicalFile
            if (file.parentFile?.canonicalFile == savedPagesDir.canonicalFile) {
                file.delete()
            }
        }
        savedPageDao.deleteById(page.id)
    }
}
