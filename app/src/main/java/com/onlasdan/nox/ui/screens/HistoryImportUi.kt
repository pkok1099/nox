package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** MIME types offered by the history import file picker. */
private val HISTORY_IMPORT_MIME_TYPES = arrayOf("application/json", "text/csv", "text/plain")

/**
 * Remembers the history import launcher, registering it even when import is hidden.
 * Returns null when no import callback was wired.
 */
@Composable
internal fun rememberHistoryImportLauncher(
    onImportUri: ((Uri) -> Unit)?,
): ActivityResultLauncher<Array<String>>? {
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                onImportUri?.invoke(uri)
            }
        }
    return if (onImportUri != null) {
        launcher
    } else {
        null
    }
}

/**
 * Displays the history import action.
 */
@Composable
internal fun HistoryImportAction(state: HistoryScreenState) {
    val launcher = state.importLauncher ?: return
    val colors = LocalNoxColors.current
    val label = stringResource(R.string.bookmarks_history_import)
    IconButton(
        onClick = { launcher.launch(HISTORY_IMPORT_MIME_TYPES) },
        modifier = Modifier.testTag("history_import_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = label,
            tint = colors.accentLabel,
        )
    }
}
