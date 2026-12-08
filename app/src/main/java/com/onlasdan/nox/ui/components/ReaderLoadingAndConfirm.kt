package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Displays the reader extraction loading overlay.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ReaderExtractionLoadingOverlay(modifier: Modifier = Modifier) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .testTag("reader_loading_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        ReaderExtractionLoadingRow(colors)
    }
}

/**
 * Displays the reader extraction loading row.
 */
@Composable
private fun ReaderExtractionLoadingRow(colors: NoxColors) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReaderExtractionLoadingIndicator(colors)
            Text(
                text = stringResource(R.string.reader_extracting_message),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Displays the reader extraction loading indicator.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReaderExtractionLoadingIndicator(colors: NoxColors) {
    LoadingIndicator(
        modifier = Modifier.size(24.dp),
        color = colors.accent,
    )
}

/**
 * Displays the reader confirm dialog.
 */
@Composable
public fun ReaderConfirmDialog(
    pageTitle: String,
    domain: String = "",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalNoxColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        icon = { ReaderConfirmDialogIcon(colors) },
        title = { ReaderConfirmDialogTitle() },
        text = { ReaderConfirmDialogText(pageTitle, domain) },
        confirmButton = { ReaderConfirmDialogConfirmButton(colors, onConfirm) },
        dismissButton = { ReaderConfirmDialogDismissButton(colors, onDismiss) },
    )
}

/**
 * Displays the reader confirm dialog icon.
 */
@Composable
private fun ReaderConfirmDialogIcon(colors: NoxColors) {
    Icon(
        imageVector = Icons.Outlined.Book,
        contentDescription = null,
        tint = colors.accentLabel,
    )
}

/**
 * Displays the reader confirm dialog title.
 */
@Composable
private fun ReaderConfirmDialogTitle() {
    Text(
        text = stringResource(R.string.reader_confirm_title),
        fontWeight = FontWeight.Bold,
    )
}

/**
 * Displays the reader confirm dialog text.
 */
@Composable
private fun ReaderConfirmDialogText(pageTitle: String, domain: String) {
    Text(
        text =
            stringResource(
                R.string.reader_confirm_message,
                pageTitle.ifBlank { domain },
            ),
    )
}

/**
 * Displays the reader confirm dialog confirm button.
 */
@Composable
private fun ReaderConfirmDialogConfirmButton(colors: NoxColors, onConfirm: () -> Unit) {
    Button(
        onClick = onConfirm,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(44.dp).testTag("reader_confirm_open_button"),
    ) {
        Text(stringResource(R.string.reader_confirm_action))
    }
}

/**
 * Displays the reader confirm dialog dismiss button.
 */
@Composable
private fun ReaderConfirmDialogDismissButton(colors: NoxColors, onDismiss: () -> Unit) {
    TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(44.dp).testTag("reader_confirm_cancel_button"),
    ) {
        Text(stringResource(R.string.action_cancel), color = colors.muted)
    }
}
