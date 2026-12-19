package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [FullPasswordManagerScreen]. */
internal data class FullPasswordManagerScreenArgs(
    val offerToSave: Boolean,
    val passwords: List<SavedPasswordEntity>,
    val neverSaveDomains: List<String>,
    val onBack: () -> Unit,
    val onToggleOfferToSave: () -> Unit,
    val onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    val onDeletePassword: (Long) -> Unit,
    val onRemoveNeverSaveDomain: (String) -> Unit,
    val onAddNeverSaveDomain: (String) -> Unit,
    val onCopyText: (label: String, text: String) -> Unit,
    val onImportCsvUri: (Uri) -> Unit,
    val onExportCsvUri: (Uri) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [FullPasswordManagerScreen]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullPasswordManagerScreenImpl(args: FullPasswordManagerScreenArgs) {
    var revealedIds by remember { mutableStateOf(setOf<Long>()) }
    PasswordManagerBody(
        model =
            passwordManagerModel(args, revealedIds) { id ->
                revealedIds = (revealedIds - id).takeIf { id in revealedIds } ?: (revealedIds + id)
            },
        chrome = ScreenChrome(args.inSheet, args.onBack, args.onCloseSheet),
    )
}

/** Builds the model of the full password manager screen from its arguments. */
private fun passwordManagerModel(
    args: FullPasswordManagerScreenArgs,
    revealedIds: Set<Long>,
    onToggleReveal: (Long) -> Unit,
): PasswordManagerModel =
    PasswordManagerModel(
        data = PasswordScreenData(args.passwords, args.neverSaveDomains, revealedIds),
        offerToSave = args.offerToSave,
        actions =
            PasswordScreenActions(
                onToggleOfferToSave = args.onToggleOfferToSave,
                onDeletePassword = args.onDeletePassword,
                onCopyText = args.onCopyText,
                onToggleReveal = onToggleReveal,
            ),
        vaultActions =
            PasswordVaultActions(
                args.onRemoveNeverSaveDomain,
                args.onSavePassword,
                args.onAddNeverSaveDomain,
            ),
        csvHandlers = PasswordCsvHandlers(args.onImportCsvUri, args.onExportCsvUri),
    )

/** Renders the body of the password manager screen, including its dialogs. */
@Composable
private fun PasswordManagerBody(model: PasswordManagerModel, chrome: ScreenChrome) {
    if (!chrome.inSheet) {
        BackHandler { chrome.onBack() }
    }
    var dialogVisibility by remember { mutableStateOf(PasswordDialogVisibility(false, false, false)) }
    var newNeverDomain by remember { mutableStateOf("") }
    val launchers = rememberPasswordCsvLaunchers(model.csvHandlers.onImportCsvUri, model.csvHandlers.onExportCsvUri)
    val showers = passwordDialogShowers({ dialogVisibility }) { dialogVisibility = it }
    PasswordManagerColumn(
        model = model,
        launchers = launchers,
        chrome = chrome,
        showers = showers,
    )
    PasswordManagerDialogs(
        PasswordDialogState(dialogVisibility, { dialogVisibility = it }),
        PasswordDialogInput(newNeverDomain, { newNeverDomain = it }, launchers.exportLauncher),
        PasswordDialogActions(model.vaultActions.onSavePassword, model.vaultActions.onAddNeverSaveDomain),
    )
}

/**
 * Builds the dialog showers that flip the password manager dialog visibility flags.
 * The current visibility is read through [getVisibility] at call time so the showers
 * always flip the latest flags.
 */
private fun passwordDialogShowers(
    getVisibility: () -> PasswordDialogVisibility,
    onVisibilityChange: (PasswordDialogVisibility) -> Unit,
): PasswordDialogShowers =
    PasswordDialogShowers(
        { onVisibilityChange(getVisibility().copy(showAdd = true)) },
        { onVisibilityChange(getVisibility().copy(showExportWarning = true)) },
        { onVisibilityChange(getVisibility().copy(showNeverSave = true)) },
    )

/** Creates the CSV import and export launchers of the password manager screen. */
@Composable
private fun rememberPasswordCsvLaunchers(
    onImportCsvUri: (Uri) -> Unit,
    onExportCsvUri: (Uri) -> Unit,
): PasswordCsvLaunchers {
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onImportCsvUri(uri)
            }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) {
                onExportCsvUri(uri)
            }
        }
    return PasswordCsvLaunchers(importLauncher, exportLauncher)
}

/** Renders the scrollable column of the password manager screen. */
@Composable
private fun PasswordManagerColumn(
    model: PasswordManagerModel,
    launchers: PasswordCsvLaunchers,
    chrome: ScreenChrome,
    showers: PasswordDialogShowers = PasswordDialogShowers({}, {}, {}),
) {
    val colors = LocalNoxColors.current
    val sheetModifier =
        if (chrome.inSheet) {
            Modifier
        } else {
            Modifier.background(colors.background).navigationBarsPadding()
        }
    Column(modifier = Modifier.fillMaxSize().then(sheetModifier)) {
        PasswordManagerHeader(chrome, showers)
        PasswordManagerRefreshBox(model, launchers, showers)
    }
}

/** Renders the pull-to-refresh box of the password manager screen. */
@Composable
private fun ColumnScope.PasswordManagerRefreshBox(
    model: PasswordManagerModel,
    launchers: PasswordCsvLaunchers,
    showers: PasswordDialogShowers,
) {
    val ext = LocalExtendedFeatures.current
    val refreshLabel = stringResource(R.string.vault_password_label)
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData(refreshLabel) },
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .testTag("passwords_pull_refresh"),
    ) {
        PasswordManagerSections(model, launchers.importLauncher, showers)
    }
}

/** The header of the password manager screen. */
@Composable
private fun PasswordManagerHeader(chrome: ScreenChrome, showers: PasswordDialogShowers) {
    NoxAdaptiveHeader(
        inSheet = chrome.inSheet,
        title = stringResource(R.string.data_password_manager_title),
        onBack = chrome.onBack,
        onCloseSheet = chrome.onCloseSheet,
        content = { PasswordAddButton(showers.onShowAdd) },
    )
}

/** Renders the add-password button in the password manager header. */
@Composable
private fun PasswordAddButton(onAddClick: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onAddClick, modifier = Modifier.testTag("password_add_button")) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = stringResource(R.string.vault_add_password),
            tint = colors.ink,
        )
    }
}
