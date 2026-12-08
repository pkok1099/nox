package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the export-warning dialog of the password manager screen. */
@Composable
internal fun ExportWarningDialog(onDismiss: () -> Unit, exportLauncher: ManagedActivityResultLauncher<String, Uri?>) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_export_warning_title)) },
        text = { Text(stringResource(R.string.vault_export_warning_text)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    exportLauncher.launch("nox-passwords.csv")
                },
            ) { Text(stringResource(R.string.vault_export_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the never-save domain dialog of the password manager screen. */
@Composable
internal fun NeverSaveDialog(
    input: NeverSaveDialogInput,
    onDismiss: () -> Unit,
    onAddNeverSaveDomain: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_never_save_dialog_title)) },
        text = { NeverSaveDomainField(input) },
        confirmButton = {
            TextButton(
                onClick = {
                    if (input.domain.isNotBlank()) {
                        onAddNeverSaveDomain(input.domain.trim().lowercase())
                        input.onDomainChange("")
                        onDismiss()
                    }
                },
            ) { Text(stringResource(R.string.vault_never_save_add_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the domain field of the never-save dialog. */
@Composable
private fun NeverSaveDomainField(input: NeverSaveDialogInput) {
    OutlinedTextField(
        value = input.domain,
        onValueChange = input.onDomainChange,
        label = { Text(stringResource(R.string.vault_never_save_domain_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentDeep.takeIf { selected } ?: colors.softSurface
    val borderColor = colors.accentDeep.takeIf { selected } ?: colors.hairline
    val textColor = Color.White.takeIf { selected } ?: colors.ink
    val textWeight = FontWeight.SemiBold.takeIf { selected } ?: FontWeight.Medium
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.height(44.dp).clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = textWeight,
            color = textColor,
            modifier =
                Modifier.fillMaxHeight().wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 12.dp),
        )
    }
}

@Composable
internal fun BoxEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    val colors = LocalNoxColors.current
    val center = TextAlign.Center
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(24.dp))
            Text(title, fontWeight = FontWeight.SemiBold, color = colors.ink, fontSize = 14.sp, textAlign = center)
            Text(subtitle, fontSize = 12.sp, color = colors.muted, textAlign = center)
        }
    }
}
