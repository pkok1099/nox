package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.viewmodel.PendingBackupConfirmation
import com.onlasdan.nox.ui.viewmodel.backupPhaseLabelRes
import com.onlasdan.nox.ui.viewmodel.formatBackupPreviewSummary

/** Arguments of [WebDavSyncScreen]. */
internal data class WebDavSyncScreenArgs(
    val settings: NoxSettings,
    val isSyncing: Boolean,
    val onBack: () -> Unit,
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    val onUploadSync: (WebDavSyncSettings, String) -> Unit,
    val onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    val pendingBackupConfirmation: PendingBackupConfirmation? = null,
    val onConfirmPendingBackupImport: () -> Unit = {},
    val onDismissPendingBackupImport: () -> Unit = {},
    val onRetryPendingBackupImport: () -> Unit = {},
    val pendingLocalBackupConfirmation: PendingBackupConfirmation? = null,
    val onConfirmLocalBackupRestore: () -> Unit = {},
    val onDismissLocalBackupRestore: () -> Unit = {},
    val onRetryLocalBackupRestore: () -> Unit = {},
    val onExportFullDataUri: (Uri, FullBackupSelection) -> Unit,
    val onImportFullDataUri: (Uri, FullBackupSelection) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [WebDavSyncScreen]. */
@Composable
internal fun WebDavSyncScreenImpl(args: WebDavSyncScreenArgs) {
    WebDavSyncContent(
        WebDavSyncContentArgs(
            cfg = args.settings.webDavSync,
            isSyncing = args.isSyncing,
            actions = webDavSyncActions(args),
            chrome = WebDavSyncChrome(args.inSheet, args.onBack, args.onCloseSheet),
            pendingBackupConfirmation = args.pendingBackupConfirmation,
            onConfirmPendingBackupImport = args.onConfirmPendingBackupImport,
            onDismissPendingBackupImport = args.onDismissPendingBackupImport,
            onRetryPendingBackupImport = args.onRetryPendingBackupImport,
            pendingLocalBackupConfirmation = args.pendingLocalBackupConfirmation,
            onConfirmLocalBackupRestore = args.onConfirmLocalBackupRestore,
            onDismissLocalBackupRestore = args.onDismissLocalBackupRestore,
            onRetryLocalBackupRestore = args.onRetryLocalBackupRestore,
        ),
    )
}

/** Builds the WebDAV form actions from the screen arguments. */
private fun webDavSyncActions(args: WebDavSyncScreenArgs): WebDavSyncActions =
    WebDavSyncActions(
        onSaveWebDavConfig = args.onSaveWebDavConfig,
        onUploadSync = args.onUploadSync,
        onDownloadSync = args.onDownloadSync,
        onExportFullDataUri = args.onExportFullDataUri,
        onImportFullDataUri = args.onImportFullDataUri,
    )

/** Callbacks of the WebDAV sync screen. */
internal data class WebDavSyncActions(
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    val onUploadSync: (WebDavSyncSettings, String) -> Unit,
    val onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    val onExportFullDataUri: (Uri, FullBackupSelection) -> Unit,
    val onImportFullDataUri: (Uri, FullBackupSelection) -> Unit,
)

/** Sheet chrome of the WebDAV sync screen. */
internal data class WebDavSyncChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Mutable credential states of the WebDAV form. */
internal data class WebDavCredentialsStates(
    val serverUrl: MutableState<String>,
    val username: MutableState<String>,
    val plainPassword: MutableState<String>,
    val showPassword: MutableState<Boolean>,
    val backupPassphrase: MutableState<String>,
    val showBackupPassphrase: MutableState<Boolean>,
)

/** Mutable sync-flag states of the WebDAV form. */
internal data class WebDavFlagStates(
    val autoSync: MutableState<Boolean>,
    val syncFavorites: MutableState<Boolean>,
    val syncBookmarks: MutableState<Boolean>,
    val syncSettings: MutableState<Boolean>,
    val syncScripts: MutableState<Boolean>,
    val syncAdFilters: MutableState<Boolean>,
    val syncHistory: MutableState<Boolean>,
    val syncTabs: MutableState<Boolean>,
    val syncDownloads: MutableState<Boolean>,
    val syncSavedPasswords: MutableState<Boolean>,
    val syncSavedPages: MutableState<Boolean>,
    val syncSearchHistory: MutableState<Boolean>,
    val encryptBackup: MutableState<Boolean>,
)

/** Mutable form state of the WebDAV sync screen. */
internal class WebDavForm(
    val credentials: WebDavCredentialsStates,
    val flags: WebDavFlagStates,
) {
    /** Builds the draft settings from the current form values. */
    fun currentDraft(cfg: WebDavSyncSettings): WebDavSyncSettings {
        val typedPassphrase = credentials.backupPassphrase.value
        val encryptedPassphrase =
            when {
                typedPassphrase.isBlank() -> {
                    ""
                }

                typedPassphrase == PasswordCrypto.decrypt(cfg.encryptedBackupPassphrase) -> {
                    cfg.encryptedBackupPassphrase
                }

                else -> {
                    PasswordCrypto.encrypt(typedPassphrase).getOrNull().orEmpty()
                }
            }
        return cfg.copy(
            serverUrl = credentials.serverUrl.value.trim(),
            username = credentials.username.value.trim(),
            autoSync = flags.autoSync.value,
            syncFavorites = flags.syncFavorites.value,
            syncBookmarks = flags.syncBookmarks.value,
            syncSettings = flags.syncSettings.value,
            syncScripts = flags.syncScripts.value,
            syncAdFilters = flags.syncAdFilters.value,
            syncHistory = flags.syncHistory.value,
            syncTabs = flags.syncTabs.value,
            syncDownloads = flags.syncDownloads.value,
            syncSavedPasswords = flags.syncSavedPasswords.value,
            syncSavedPages = flags.syncSavedPages.value,
            syncSearchHistory = flags.syncSearchHistory.value,
            encryptBackup = flags.encryptBackup.value,
            encryptedBackupPassphrase = encryptedPassphrase,
        )
    }
}

/** Launchers of the WebDAV backup section. */
private data class WebDavLaunchers(
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
)

/** Operation context of the WebDAV form sections. */
internal data class WebDavSyncOps(
    val cfg: WebDavSyncSettings,
    val isSyncing: Boolean,
    val actions: WebDavSyncActions,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val backupSelection: MutableState<FullBackupSelection>,
)

/** Creates and remembers the WebDAV form state, resetting fields when their setting changes. */
@Composable
private fun rememberWebDavForm(cfg: WebDavSyncSettings): WebDavForm {
    val credentials =
        WebDavCredentialsStates(
            serverUrl = remember(cfg.serverUrl) { mutableStateOf(cfg.serverUrl) },
            username = remember(cfg.username) { mutableStateOf(cfg.username) },
            plainPassword =
                remember(cfg.encryptedPassword) {
                    mutableStateOf(PasswordCrypto.decrypt(cfg.encryptedPassword))
                },
            showPassword = remember { mutableStateOf(false) },
            backupPassphrase =
                remember(cfg.encryptedBackupPassphrase) {
                    mutableStateOf(PasswordCrypto.decrypt(cfg.encryptedBackupPassphrase))
                },
            showBackupPassphrase = remember { mutableStateOf(false) },
        )
    val flags =
        WebDavFlagStates(
            autoSync = remember(cfg.autoSync) { mutableStateOf(cfg.autoSync) },
            syncFavorites = remember(cfg.syncFavorites) { mutableStateOf(cfg.syncFavorites) },
            syncBookmarks = remember(cfg.syncBookmarks) { mutableStateOf(cfg.syncBookmarks) },
            syncSettings = remember(cfg.syncSettings) { mutableStateOf(cfg.syncSettings) },
            syncScripts = remember(cfg.syncScripts) { mutableStateOf(cfg.syncScripts) },
            syncAdFilters = remember(cfg.syncAdFilters) { mutableStateOf(cfg.syncAdFilters) },
            syncHistory = remember(cfg.syncHistory) { mutableStateOf(cfg.syncHistory) },
            syncTabs = remember(cfg.syncTabs) { mutableStateOf(cfg.syncTabs) },
            syncDownloads = remember(cfg.syncDownloads) { mutableStateOf(cfg.syncDownloads) },
            syncSavedPasswords = remember(cfg.syncSavedPasswords) { mutableStateOf(cfg.syncSavedPasswords) },
            syncSavedPages = remember(cfg.syncSavedPages) { mutableStateOf(cfg.syncSavedPages) },
            syncSearchHistory = remember(cfg.syncSearchHistory) { mutableStateOf(cfg.syncSearchHistory) },
            encryptBackup = remember(cfg.encryptBackup) { mutableStateOf(cfg.encryptBackup) },
        )
    return WebDavForm(credentials, flags)
}

/** Creates and remembers the WebDAV backup launchers. */
@Composable
private fun rememberWebDavLaunchers(
    onExportFullDataUri: (Uri, FullBackupSelection) -> Unit,
    onImportFullDataUri: (Uri, FullBackupSelection) -> Unit,
    backupSelection: MutableState<FullBackupSelection>,
): WebDavLaunchers {
    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportFullDataUri(uri, backupSelection.value)
            }
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onImportFullDataUri(uri, backupSelection.value)
            }
        }
    return WebDavLaunchers(exportLauncher, importLauncher)
}

/** Builds the outer modifier of the WebDAV sync screen. */
@Composable
private fun Modifier.webDavOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Arguments of [WebDavSyncContent]. */
internal data class WebDavSyncContentArgs(
    val cfg: WebDavSyncSettings,
    val isSyncing: Boolean,
    val actions: WebDavSyncActions,
    val chrome: WebDavSyncChrome,
    val pendingBackupConfirmation: PendingBackupConfirmation? = null,
    val onConfirmPendingBackupImport: () -> Unit = {},
    val onDismissPendingBackupImport: () -> Unit = {},
    val onRetryPendingBackupImport: () -> Unit = {},
    val pendingLocalBackupConfirmation: PendingBackupConfirmation? = null,
    val onConfirmLocalBackupRestore: () -> Unit = {},
    val onDismissLocalBackupRestore: () -> Unit = {},
    val onRetryLocalBackupRestore: () -> Unit = {},
)

/** Renders the body of the WebDAV sync screen. */
@Composable
private fun WebDavSyncContent(args: WebDavSyncContentArgs) {
    val cfg = args.cfg
    val isSyncing = args.isSyncing
    val actions = args.actions
    val chrome = args.chrome
    if (!chrome.inSheet) {
        BackHandler { chrome.onBack() }
    }
    val form = rememberWebDavForm(cfg)
    val backupSelection = remember { mutableStateOf(FullBackupSelection()) }
    val launchers = rememberWebDavLaunchers(actions.onExportFullDataUri, actions.onImportFullDataUri, backupSelection)
    val ops =
        WebDavSyncOps(
            cfg = cfg,
            isSyncing = isSyncing,
            actions = actions,
            exportLauncher = launchers.exportLauncher,
            importLauncher = launchers.importLauncher,
            backupSelection = backupSelection,
        )
    Column(modifier = Modifier.webDavOuterModifier(chrome.inSheet)) {
        WebDavSyncHeader(chrome)
        WebDavSyncColumn(form, ops)
    }
    val localPending = args.pendingLocalBackupConfirmation
    if (localPending != null) {
        BackupConfirmationDialog(
            pending = localPending,
            actions =
                BackupConfirmationActions(
                    onConfirm = args.onConfirmLocalBackupRestore,
                    onDismiss = args.onDismissLocalBackupRestore,
                    onRetry = args.onRetryLocalBackupRestore,
                ),
        )
    } else {
        args.pendingBackupConfirmation?.let { pending ->
            BackupConfirmationDialog(
                pending = pending,
                actions =
                    BackupConfirmationActions(
                        onConfirm = args.onConfirmPendingBackupImport,
                        onDismiss = args.onDismissPendingBackupImport,
                        onRetry = args.onRetryPendingBackupImport,
                    ),
            )
        }
    }
}

/** The callbacks a backup confirmation dialog can invoke. */
private data class BackupConfirmationActions(
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val onRetry: () -> Unit,
)

/** Asks the user to review the safe preview before importing a backup. */
@Composable
private fun BackupConfirmationDialog(pending: PendingBackupConfirmation, actions: BackupConfirmationActions) {
    val content =
        listOfNotNull(
            pending.message.takeIf { it.isNotBlank() },
            formatBackupPreviewSummary(pending.preview, LocalResources.current),
            backupPhaseLabelRes(pending.phase)?.takeIf { pending.isApplying }?.let { stringResource(it) },
            pending.errorMessage,
        ).joinToString("\n\n")
    AlertDialog(
        onDismissRequest = {
            if (!pending.isApplying) {
                actions.onDismiss()
            }
        },
        title = { Text(stringResource(R.string.backup_confirm_title)) },
        text = { BackupConfirmationBody(content) },
        confirmButton = { BackupConfirmationConfirmButton(pending, actions) },
        dismissButton = {
            TextButton(onClick = actions.onDismiss, enabled = !pending.isApplying) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/** Scrollable message, preview, phase and error text of a pending backup. */
@Composable
private fun BackupConfirmationBody(content: String) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(content)
    }
}

/** Renders the confirm or retry button of a pending backup. */
@Composable
private fun BackupConfirmationConfirmButton(pending: PendingBackupConfirmation, actions: BackupConfirmationActions) {
    if (pending.canRetry) {
        TextButton(onClick = actions.onRetry, enabled = !pending.isApplying) {
            Text(stringResource(R.string.downloads_action_retry))
        }
    } else {
        TextButton(onClick = actions.onConfirm, enabled = !pending.isApplying) {
            Text(stringResource(R.string.action_import))
        }
    }
}
