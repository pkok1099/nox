package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.screens.DOWNLOAD_LOCATION_DEFAULT
import org.junit.Assert.assertEquals
import org.junit.Test

private const val CUSTOM_LOCATION = "Dokumen/Unduhan"
private const val TRANSLATED_DEFAULT = "Lokasi default"
private const val TREE_URI = "content://com.android.externalstorage.documents/tree/primary%3ADownload"

/** Verifies the stored sentinel and SAF tree URI rules of the download location picker. */
public class DownloadLocationSentinelTest {
    /** Verifies choosing the default stores the sentinel and clears the tree URI. */
    @Test
    public fun `default choice stores sentinel and clears tree uri`() {
        val selection = resolveDownloadLocationSelection(DOWNLOAD_LOCATION_DEFAULT, TREE_URI)

        assertEquals("Default location", selection.location)
        assertEquals("", selection.treeUri)
    }

    /** Verifies a custom folder keeps its granted tree URI. */
    @Test
    public fun `custom folder keeps tree uri`() {
        val selection = resolveDownloadLocationSelection(CUSTOM_LOCATION, TREE_URI)

        assertEquals(CUSTOM_LOCATION, selection.location)
        assertEquals(TREE_URI, selection.treeUri)
    }

    /** Verifies a translated default label is not mistaken for the stable sentinel. */
    @Test
    public fun `translated default label is not the sentinel`() {
        val selection = resolveDownloadLocationSelection(TRANSLATED_DEFAULT, TREE_URI)

        assertEquals(TRANSLATED_DEFAULT, selection.location)
        assertEquals(TREE_URI, selection.treeUri)
        assertEquals("Default location", DOWNLOAD_LOCATION_DEFAULT)
    }
}
