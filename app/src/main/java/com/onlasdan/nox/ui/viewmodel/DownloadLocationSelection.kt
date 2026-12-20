package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.screens.DOWNLOAD_LOCATION_DEFAULT

/** The stored download location and SAF tree URI pair selected by the user. */
internal data class DownloadLocationSelection(
    val location: String,
    val treeUri: String,
)

/**
 * Resolves a download location choice into the stored settings values.
 *
 * The default choice always stores the stable `"Default location"` sentinel and
 * clears the SAF tree URI. Custom folders keep the currently granted tree URI.
 */
internal fun resolveDownloadLocationSelection(choice: String, currentTreeUri: String): DownloadLocationSelection =
    if (choice == DOWNLOAD_LOCATION_DEFAULT) {
        DownloadLocationSelection(location = DOWNLOAD_LOCATION_DEFAULT, treeUri = "")
    } else {
        DownloadLocationSelection(location = choice, treeUri = currentTreeUri)
    }
