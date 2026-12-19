@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxRowItem

/**
 * Subtitle of the custom reader CSS row.
 */
@Composable
private fun readerCssSubtitle(customCss: String): String =
    if (customCss.isBlank()) {
        stringResource(R.string.prefs_reader_css_subtitle)
    } else {
        customCss.take(CSS_PREVIEW_MAX_CHARS)
    }

/**
 * Value of the custom reader CSS row.
 */
@Composable
private fun readerCssValue(customCss: String): String =
    if (customCss.isBlank()) {
        stringResource(R.string.prefs_reader_css_default)
    } else {
        stringResource(R.string.tabs_active_badge)
    }

/**
 * Custom reader CSS row of the reader mode screen.
 */
@Composable
private fun ReaderCssRow(settings: NoxSettings, onShowDialog: () -> Unit) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_custom_reader_css),
        subtitle = readerCssSubtitle(customCss = settings.readerCustomCss),
        value = readerCssValue(customCss = settings.readerCustomCss),
        onClick = onShowDialog,
    )
}

/**
 * Actions of the custom reader CSS dialog.
 */
private data class ReaderCssDialogActions(
    val onSave: (String) -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * Text field of the custom reader CSS dialog.
 */
@Composable
private fun ReaderCssField(cssDraft: String, onCssDraftChange: (String) -> Unit) {
    OutlinedTextField(
        value = cssDraft,
        onValueChange = onCssDraftChange,
        placeholder = { Text(stringResource(R.string.prefs_reader_css_placeholder)) },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Custom reader CSS dialog of the reader mode screen.
 */
@Composable
private fun ReaderCssDialog(
    cssDraft: String,
    onCssDraftChange: (String) -> Unit,
    actions: ReaderCssDialogActions,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = actions.onDismiss,
        title = { Text(stringResource(R.string.prefs_title_custom_reader_css)) },
        text = {
            ReaderCssField(cssDraft = cssDraft, onCssDraftChange = onCssDraftChange)
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { actions.onSave(cssDraft.trim()) },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = actions.onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * Custom reader CSS section of the reader mode screen: row plus its dialog.
 */
@Composable
internal fun ReaderCssSection(settings: NoxSettings) {
    val extReader = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    var showCssDialog by remember { mutableStateOf(false) }
    var cssDraft by remember(settings.readerCustomCss) { mutableStateOf(settings.readerCustomCss) }
    ReaderCssRow(settings = settings, onShowDialog = { showCssDialog = true })
    if (showCssDialog) {
        ReaderCssDialog(
            cssDraft = cssDraft,
            onCssDraftChange = { cssDraft = it },
            actions =
                ReaderCssDialogActions(
                    onSave = { css ->
                        extReader.actions.onUpdateReaderCustomCss(css)
                        showCssDialog = false
                    },
                    onDismiss = { showCssDialog = false },
                ),
        )
    }
}
