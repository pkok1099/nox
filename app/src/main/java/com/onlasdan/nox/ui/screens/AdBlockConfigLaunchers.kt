package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

private const val CONFIG_JSON_MIME = "application/json"
private const val CONFIG_TEXT_MIME = "text/plain"
private const val CONFIG_FILE_PREFIX = "nox-adblock-config"
private const val CONFIG_FILE_EXTENSION = "json"

/** Launch callbacks of the ad filter/userscript configuration rows. */
internal data class AdBlockConfigLaunchers(
    val onExport: () -> Unit,
    val onImport: () -> Unit,
)

/**
 * Remembers the SAF launchers for exporting and importing the ad filter/userscript config.
 */
@Composable
internal fun rememberAdBlockConfigLaunchers(
    onExportUri: (Uri) -> Unit,
    onImportUri: (Uri) -> Unit,
): AdBlockConfigLaunchers {
    val exportLauncher = rememberConfigExportLauncher(onExportUri = onExportUri)
    val importLauncher = rememberConfigImportLauncher(onImportUri = onImportUri)
    return AdBlockConfigLaunchers(
        onExport = {
            launchTimestampedDocument(
                launcher = exportLauncher,
                prefix = CONFIG_FILE_PREFIX,
                extension = CONFIG_FILE_EXTENSION,
            )
        },
        onImport = { importLauncher.launch(arrayOf(CONFIG_JSON_MIME, CONFIG_TEXT_MIME)) },
    )
}

/** Remembers the JSON `CreateDocument` launcher of the configuration export. */
@Composable
private fun rememberConfigExportLauncher(onExportUri: (Uri) -> Unit): ActivityResultLauncher<String> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(CONFIG_JSON_MIME),
    ) { uri ->
        if (uri != null) {
            onExportUri(uri)
        }
    }

/** Remembers the JSON/text `OpenDocument` launcher of the configuration import. */
@Composable
private fun rememberConfigImportLauncher(onImportUri: (Uri) -> Unit): ActivityResultLauncher<Array<String>> =
    rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportUri(uri)
        }
    }
