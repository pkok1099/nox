package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.local.DownloadEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ID_OLD = 11L
private const val ID_MID = 12L
private const val ID_NEW = 13L
private const val ID_ALPHA = 14L
private const val ID_BETA = 15L
private const val ID_TIE = 16L
private const val ID_SYSTEM = 7L
private const val TIME_OLD = 100L
private const val TIME_MID = 200L
private const val TIME_NEW = 300L

private val SAMPLE_DOWNLOADS: List<DownloadEntity> =
    listOf(
        download(
            id = ID_OLD,
            fileName = "Laporan Tahunan.PDF",
            url = "https://files.example.com/docs/laporan.pdf",
            status = DOWNLOAD_STATUS_DONE,
            createdAt = TIME_OLD,
        ),
        download(
            id = ID_MID,
            fileName = "foto.png",
            url = "https://cdn.other.org/foto.png",
            status = DOWNLOAD_STATUS_FAILED,
            createdAt = TIME_MID,
        ),
        download(
            id = ID_NEW,
            fileName = "video.mp4",
            url = "https://video.example.net/video.mp4",
            status = DOWNLOAD_STATUS_PAUSED,
            createdAt = TIME_NEW,
        ),
    )

/** Verifies the pure search, sort, retry and sentinel rules of the downloads list. */
public class DownloadsListLogicTest {
    /** Verifies filtering matches file name, URL/domain and status case-insensitively. */
    @Test
    public fun `filter matches name url domain and status case insensitively`() {
        assertEquals(listOf(ID_OLD), filterDownloads(SAMPLE_DOWNLOADS, "  LAPORAN ").map { it.id })
        assertEquals(listOf(ID_OLD), filterDownloads(SAMPLE_DOWNLOADS, "files.example.com").map { it.id })
        assertEquals(listOf(ID_MID), filterDownloads(SAMPLE_DOWNLOADS, "gagal").map { it.id })
        assertEquals(listOf(ID_OLD, ID_NEW), filterDownloads(SAMPLE_DOWNLOADS, "example").map { it.id })
    }

    /** Verifies a blank query returns every download unchanged. */
    @Test
    public fun `blank query returns all downloads`() {
        assertEquals(SAMPLE_DOWNLOADS, filterDownloads(SAMPLE_DOWNLOADS, ""))
        assertEquals(SAMPLE_DOWNLOADS, filterDownloads(SAMPLE_DOWNLOADS, "   "))
    }

    /** Verifies the default newest order and the oldest order use createdAt with id ties. */
    @Test
    public fun `newest and oldest sort by createdAt`() {
        val downloads =
            SAMPLE_DOWNLOADS +
                download(id = ID_TIE, fileName = "same.txt", status = DOWNLOAD_STATUS_DONE, createdAt = TIME_NEW)

        assertEquals(
            listOf(ID_TIE, ID_NEW, ID_MID, ID_OLD),
            sortDownloads(downloads, DownloadSort.NEWEST).map { it.id },
        )
        assertEquals(
            listOf(ID_OLD, ID_MID, ID_NEW, ID_TIE),
            sortDownloads(downloads, DownloadSort.OLDEST).map { it.id },
        )
    }

    /** Verifies name sorting ignores case and breaks ties by id. */
    @Test
    public fun `name sort is case insensitive and tie broken`() {
        val downloads =
            listOf(
                download(id = ID_BETA, fileName = "beta.txt"),
                download(id = ID_ALPHA, fileName = "Alpha.txt"),
                download(id = ID_TIE, fileName = "alpha.txt"),
            )

        assertEquals(
            listOf(ID_ALPHA, ID_TIE, ID_BETA),
            sortDownloads(downloads, DownloadSort.NAME_AZ).map { it.id },
        )
    }

    /** Verifies status sorting follows the download lifecycle and keeps ties deterministic. */
    @Test
    public fun `status sort groups download lifecycle`() {
        val downloads =
            listOf(
                download(id = ID_OLD, status = DOWNLOAD_STATUS_DONE, createdAt = TIME_NEW),
                download(id = ID_MID, status = DOWNLOAD_STATUS_FAILED, createdAt = TIME_MID),
                download(id = ID_NEW, status = DOWNLOAD_STATUS_PAUSED, createdAt = TIME_OLD),
                download(id = ID_TIE, status = DOWNLOAD_STATUS_DOWNLOADING, createdAt = TIME_OLD),
                download(id = ID_ALPHA, status = "Unknown", createdAt = TIME_OLD),
            )

        assertEquals(
            listOf(ID_TIE, ID_NEW, ID_MID, ID_OLD, ID_ALPHA),
            sortDownloads(downloads, DownloadSort.STATUS).map { it.id },
        )
    }

    /** Verifies only failed entries with a non-blank URL are eligible for retry. */
    @Test
    public fun `only failed downloads with url can be retried`() {
        val url = "https://example.com/a"

        assertTrue(canRetryDownload(download(id = ID_OLD, status = DOWNLOAD_STATUS_FAILED, url = url)))
        assertFalse(canRetryDownload(download(id = ID_OLD, status = DOWNLOAD_STATUS_FAILED, url = "   ")))
        assertFalse(canRetryDownload(download(id = ID_OLD, status = DOWNLOAD_STATUS_PAUSED, url = url)))
        assertFalse(canRetryDownload(download(id = ID_OLD, status = DOWNLOAD_STATUS_DONE, url = url)))
        assertFalse(canRetryDownload(download(id = ID_OLD, status = DOWNLOAD_STATUS_DOWNLOADING, url = url)))
    }

    /** Verifies retry targets the system path unless a SAF entry has a tree URI. */
    @Test
    public fun `retry target uses system or tree path`() {
        val failed = download(id = ID_OLD, status = DOWNLOAD_STATUS_FAILED, url = "https://example.com/a")

        assertEquals(
            DownloadRetryTarget.SYSTEM,
            resolveDownloadRetryTarget(failed.copy(systemDownloadId = ID_SYSTEM), "content://tree"),
        )
        assertEquals(DownloadRetryTarget.SYSTEM, resolveDownloadRetryTarget(failed, ""))
        assertEquals(DownloadRetryTarget.TREE, resolveDownloadRetryTarget(failed, "content://tree"))
        assertNull(resolveDownloadRetryTarget(failed.copy(url = ""), "content://tree"))
        assertNull(
            resolveDownloadRetryTarget(
                failed.copy(status = DOWNLOAD_STATUS_DONE, systemDownloadId = ID_SYSTEM),
                "content://tree",
            ),
        )
    }

    /** Verifies the stored sentinels remain the exact database values. */
    @Test
    public fun `download sentinels stay stable`() {
        assertEquals("Selesai", DOWNLOAD_STATUS_DONE)
        assertEquals("Gagal", DOWNLOAD_STATUS_FAILED)
        assertEquals("Dijeda", DOWNLOAD_STATUS_PAUSED)
        assertEquals("Mengunduh", DOWNLOAD_STATUS_DOWNLOADING)
        assertEquals("Default location", DOWNLOAD_LOCATION_DEFAULT)
    }
}

private fun download(
    id: Long,
    fileName: String = "file.bin",
    url: String = "https://example.com/file",
    status: String = DOWNLOAD_STATUS_DONE,
    createdAt: Long = TIME_OLD,
    systemDownloadId: Long = -1L,
): DownloadEntity =
    DownloadEntity(
        id = id,
        fileName = fileName,
        url = url,
        mimeType = "application/octet-stream",
        status = status,
        createdAt = createdAt,
        systemDownloadId = systemDownloadId,
    )
