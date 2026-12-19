package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the scrollable sections of the password manager screen. */
@Composable
internal fun PasswordManagerSections(
    model: PasswordManagerModel,
    importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    showers: PasswordDialogShowers,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { PasswordManagerToggles(model, importLauncher, showers.onShowExport) }
        passwordListItems(model)
        item {
            HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        }
        item {
            NeverSaveSection(
                model.data.neverSaveDomains,
                model.vaultActions.onRemoveNeverSaveDomain,
                showers.onShowNever,
            )
        }
    }
}

/** Renders the saved-password rows of the password manager screen, lazily. */
private fun LazyListScope.passwordListItems(model: PasswordManagerModel) {
    if (model.data.passwords.isEmpty()) {
        item {
            Text(
                text = stringResource(R.string.vault_empty_passwords),
                fontSize = 12.sp,
                color = LocalNoxColors.current.muted,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    } else {
        items(model.data.passwords, key = { it.id }) { entry ->
            PasswordEntryCard(
                entry = entry,
                isRevealed = entry.id in model.data.revealedIds,
                actions =
                    PasswordEntryActions(
                        { model.actions.onToggleReveal(entry.id) },
                        model.actions.onCopyText,
                        model.actions.onDeletePassword,
                    ),
            )
        }
    }
}

/** Renders the offer, import and export rows of the password manager screen. */
@Composable
private fun PasswordManagerToggles(
    model: PasswordManagerModel,
    importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    onShowExportWarning: () -> Unit,
) {
    val colors = LocalNoxColors.current
    PasswordOfferRow(model)
    PasswordImportRow(importLauncher)
    PasswordExportRow(onShowExportWarning)
    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))
    Text(
        text = stringResource(R.string.vault_passwords_count, model.data.passwords.size),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.ink,
    )
}

/** Renders the offer-to-save row of the password manager screen. */
@Composable
private fun PasswordOfferRow(model: PasswordManagerModel) {
    NoxRowItem(
        title = stringResource(R.string.data_vault_offer_to_save_title),
        subtitle = stringResource(R.string.data_vault_offer_to_save_subtitle),
        showChevron = false,
        onClick = { model.actions.onToggleOfferToSave() },
        toggleChecked = model.offerToSave,
        content = {
            NoxToggleSwitch(checked = model.offerToSave, onCheckedChange = null)
        },
    )
}

/** Renders the import row of the password manager screen. */
@Composable
private fun PasswordImportRow(importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>) {
    NoxRowItem(
        title = stringResource(R.string.vault_import_passwords),
        subtitle = stringResource(R.string.vault_import_csv_subtitle),
        leadingIcon = Icons.Outlined.Download,
        onClick = { importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
        modifier = Modifier.testTag("password_import_csv"),
    )
}

/** Renders the export row of the password manager screen. */
@Composable
private fun PasswordExportRow(onShowExportWarning: () -> Unit) {
    NoxRowItem(
        title = stringResource(R.string.vault_export_passwords),
        subtitle = stringResource(R.string.vault_export_csv_subtitle),
        leadingIcon = Icons.Outlined.Upload,
        onClick = onShowExportWarning,
        modifier = Modifier.testTag("password_export_csv"),
    )
}
