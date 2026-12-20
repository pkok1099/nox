package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.ui.state.SniffedCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val TODAY_START = 100L
private const val YESTERDAY_START = 50L
private const val LAST_WEEK_START = 10L
private const val VISIT_OLDER = 5L

/**
 * Tests the display label mappings for stored download, history, script and sniffer values.
 */
public class DataDisplayLabelsTest {
    /** Verifies the stored download sentinels map to the expected display resources. */
    @Test
    public fun `download statuses map to labels`() {
        assertEquals(R.string.action_done, downloadStatusLabelRes("Selesai"))
        assertEquals(R.string.data_download_status_failed, downloadStatusLabelRes("Gagal"))
        assertEquals(R.string.data_download_status_paused, downloadStatusLabelRes("Dijeda"))
        assertEquals(R.string.data_download_status_downloading, downloadStatusLabelRes("Mengunduh"))
    }

    /** Verifies unknown download statuses fall back to the raw stored value. */
    @Test
    public fun `unknown download statuses fall back`() {
        listOf("", "Downloading", "Gagal: penyimpanan penuh", "Selesai ").forEach { status ->
            assertNull(downloadStatusLabelRes(status))
        }
    }

    /** Verifies the stored default download sentinel stays unchanged while it maps to a label. */
    @Test
    public fun `stored download status stays unchanged`() {
        val entity =
            DownloadEntity(
                fileName = "laporan.pdf",
                url = "https://example.com/laporan.pdf",
                mimeType = "application/pdf",
            )

        assertEquals("Selesai", entity.status)
        assertEquals(R.string.action_done, downloadStatusLabelRes(entity.status))
    }

    /** Verifies the default download location maps to a label while custom folders stay raw. */
    @Test
    public fun `download locations map default and keep custom folders`() {
        assertEquals(R.string.download_location_default, downloadLocationLabelRes("Default location"))
        assertNull(downloadLocationLabelRes("Dokumen/Unduhan"))
        assertNull(downloadLocationLabelRes(""))
    }

    /** Verifies every downloads sort option maps to its display label. */
    @Test
    public fun `download sort options map to labels`() {
        assertEquals(R.string.downloads_sort_newest, downloadSortLabelRes(DownloadSort.NEWEST))
        assertEquals(R.string.downloads_sort_oldest, downloadSortLabelRes(DownloadSort.OLDEST))
        assertEquals(R.string.downloads_sort_name, downloadSortLabelRes(DownloadSort.NAME_AZ))
        assertEquals(R.string.downloads_sort_status, downloadSortLabelRes(DownloadSort.STATUS))
    }

    /** Verifies visit times map to the expected history bucket label at each boundary. */
    @Test
    public fun `history buckets map to labels`() {
        val dayStarts = Triple(TODAY_START, YESTERDAY_START, LAST_WEEK_START)

        assertEquals(R.string.data_history_today, historyBucketLabelRes(TODAY_START, dayStarts))
        assertEquals(R.string.data_history_yesterday, historyBucketLabelRes(YESTERDAY_START, dayStarts))
        assertEquals(R.string.data_history_last_week, historyBucketLabelRes(LAST_WEEK_START, dayStarts))
        assertEquals(R.string.data_history_older, historyBucketLabelRes(VISIT_OLDER, dayStarts))
    }

    /** Verifies known stored script intervals map to labels and unknown values fall back. */
    @Test
    public fun `script intervals map to labels and fall back`() {
        assertEquals(R.string.data_scripts_interval_daily, scriptsIntervalLabelRes("Every day"))
        assertEquals(R.string.data_scripts_interval_three_days, scriptsIntervalLabelRes("Every 3 days"))
        assertEquals(R.string.data_scripts_interval_weekly, scriptsIntervalLabelRes("Every week"))
        assertEquals(R.string.data_scripts_interval_manual, scriptsIntervalLabelRes("Manual"))
        assertNull(scriptsIntervalLabelRes("Setiap hari"))
        assertNull(scriptsIntervalLabelRes(""))
    }

    /** Verifies every sniffed resource category maps to a display label resource. */
    @Test
    public fun `sniffed categories map to labels`() {
        assertEquals(R.string.data_sniffer_category_video, sniffedCategoryLabelRes(SniffedCategory.VIDEO))
        assertEquals(R.string.data_sniffer_category_audio, sniffedCategoryLabelRes(SniffedCategory.AUDIO))
        assertEquals(R.string.data_sniffer_category_image, sniffedCategoryLabelRes(SniffedCategory.IMAGE))
        assertEquals(R.string.section_other, sniffedCategoryLabelRes(SniffedCategory.OTHER))
    }
}
