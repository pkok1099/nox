package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.state.SniffedResource

/** Duplicated string literals extracted as constants. */
internal const val NETWORK_LOG_MODE_BLOCKED = "BLOCKED"

internal const val NETWORK_LOG_MODE_MEDIA = "MEDIA"

internal const val NETWORK_LOG_MODE_SCRIPT = "SCRIPT"

internal const val BYTES_PER_KB = 1024L

/**
 * Displays the resource sniffer screen.
 */
@Composable
public fun ResourceSnifferScreen(
    resources: List<SniffedResource>,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onCopyUrl: (String) -> Unit = { _ -> },
    onDownloadResource: (SniffedResource) -> Unit = { _ -> },
    onPlayExternal: (SniffedResource) -> Unit = { _ -> },
    onClear: () -> Unit = {},
    showPopupButton: Boolean = true,
    onToggleShowPopupButton: (() -> Unit)? = null,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ResourceSnifferScreenImpl(
        ResourceSnifferScreenArgs(
            resources = resources,
            onBack = onBack,
            onRescan = onRescan,
            onCopyUrl = onCopyUrl,
            onDownloadResource = onDownloadResource,
            onPlayExternal = onPlayExternal,
            onClear = onClear,
            showPopupButton = showPopupButton,
            onToggleShowPopupButton = onToggleShowPopupButton,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the network log screen.
 */
@Composable
public fun NetworkLogScreen(
    entries: List<NetworkLogEntry>,
    onBack: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onBlockDomain: (String) -> Unit = { _ -> },
    onClear: () -> Unit = {},
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    NetworkLogScreenImpl(
        NetworkLogScreenArgs(
            entries = entries,
            onBack = onBack,
            onCopyUrl = onCopyUrl,
            onBlockDomain = onBlockDomain,
            onClear = onClear,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the saved pages screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SavedPagesScreen(
    savedPages: List<SavedPageEntity>,
    onBack: () -> Unit,
    onOpenSavedPage: (SavedPageEntity) -> Unit,
    onDeleteSavedPage: (SavedPageEntity) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    SavedPagesScreenImpl(
        SavedPagesScreenArgs(
            savedPages = savedPages,
            onBack = onBack,
            onOpenSavedPage = onOpenSavedPage,
            onDeleteSavedPage = onDeleteSavedPage,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * Displays the full password manager screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FullPasswordManagerScreen(
    offerToSave: Boolean,
    passwords: List<SavedPasswordEntity>,
    neverSaveDomains: List<String>,
    onBack: () -> Unit = {},
    onToggleOfferToSave: () -> Unit = {},
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit =
        { _, _, _, _, _ -> },
    onDeletePassword: (Long) -> Unit = { _ -> },
    onRemoveNeverSaveDomain: (String) -> Unit = { _ -> },
    onAddNeverSaveDomain: (String) -> Unit = { _ -> },
    onCopyText: (label: String, text: String) -> Unit = { _, _ -> },
    onImportCsvUri: (Uri) -> Unit = { _ -> },
    onExportCsvUri: (Uri) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    FullPasswordManagerScreenImpl(
        FullPasswordManagerScreenArgs(
            offerToSave = offerToSave,
            passwords = passwords,
            neverSaveDomains = neverSaveDomains,
            onBack = onBack,
            onToggleOfferToSave = onToggleOfferToSave,
            onSavePassword = onSavePassword,
            onDeletePassword = onDeletePassword,
            onRemoveNeverSaveDomain = onRemoveNeverSaveDomain,
            onAddNeverSaveDomain = onAddNeverSaveDomain,
            onCopyText = onCopyText,
            onImportCsvUri = onImportCsvUri,
            onExportCsvUri = onExportCsvUri,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Callbacks of the resource sniffer screen. */
internal data class SnifferActions(
    val onRescan: () -> Unit,
    val resourceActions: SnifferResourceActions,
    val onClear: () -> Unit,
)

/** Copy, download and play callbacks of a sniffed resource card. */
internal data class SnifferResourceActions(
    val onCopyUrl: (String) -> Unit,
    val onDownloadResource: (SniffedResource) -> Unit,
    val onPlayExternal: (SniffedResource) -> Unit,
)

/** Sheet and popup chrome of the resource sniffer screen. */
internal data class SnifferChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
    val showPopupButton: Boolean,
    val onToggleShowPopupButton: (() -> Unit)?,
)

/** Sheet chrome shared by the inspector screens. */
internal data class ScreenChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Callbacks of the network log screen. */
internal data class NetworkLogActions(
    val onCopyUrl: (String) -> Unit,
    val onBlockDomain: (String) -> Unit,
    val onClear: () -> Unit,
)

/** Open and delete callbacks of the saved pages screen. */
internal data class SavedPageActions(
    val onOpenSavedPage: (SavedPageEntity) -> Unit,
    val onDeleteSavedPage: (SavedPageEntity) -> Unit,
)

/** Saved passwords and never-save domains shown by the password manager. */
internal data class PasswordScreenData(
    val passwords: List<SavedPasswordEntity>,
    val neverSaveDomains: List<String>,
    val revealedIds: Set<Long>,
)

/** Callbacks of the password manager screen. */
internal data class PasswordScreenActions(
    val onToggleOfferToSave: () -> Unit,
    val onDeletePassword: (Long) -> Unit,
    val onCopyText: (label: String, text: String) -> Unit,
    val onToggleReveal: (Long) -> Unit,
)

/** Vault callbacks of the password manager screen. */
internal data class PasswordVaultActions(
    val onRemoveNeverSaveDomain: (String) -> Unit,
    val onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    val onAddNeverSaveDomain: (String) -> Unit,
)

/** CSV handlers of the password manager screen. */
internal data class PasswordCsvHandlers(
    val onImportCsvUri: (Uri) -> Unit,
    val onExportCsvUri: (Uri) -> Unit,
)

/** Model of the password manager screen. */
internal data class PasswordManagerModel(
    val data: PasswordScreenData,
    val offerToSave: Boolean,
    val actions: PasswordScreenActions,
    val vaultActions: PasswordVaultActions,
    val csvHandlers: PasswordCsvHandlers,
)

/** CSV import and export launchers of the password manager. */
internal data class PasswordCsvLaunchers(
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
)

/** Visibility of the three password manager dialogs. */
internal data class PasswordDialogVisibility(
    val showAdd: Boolean,
    val showExportWarning: Boolean,
    val showNeverSave: Boolean,
)

/** Show callbacks for the three password manager dialogs. */
internal data class PasswordDialogShowers(
    val onShowAdd: () -> Unit,
    val onShowExport: () -> Unit,
    val onShowNever: () -> Unit,
)

/** State of the three password manager dialogs. */
internal data class PasswordDialogState(
    val visibility: PasswordDialogVisibility,
    val onVisibilityChange: (PasswordDialogVisibility) -> Unit,
)

/** Input of the password manager dialogs. */
internal data class PasswordDialogInput(
    val newNeverDomain: String,
    val onNewNeverDomainChange: (String) -> Unit,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
)

/** Confirm callbacks of the password manager dialogs. */
internal data class PasswordDialogActions(
    val onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    val onAddNeverSaveDomain: (String) -> Unit,
)

/** Fields of the add-password dialog. */
internal data class AddPasswordFields(
    val title: String,
    val url: String,
    val username: String,
    val password: String,
    val showPw: Boolean,
)

/** Input of the never-save domain dialog. */
internal data class NeverSaveDialogInput(
    val domain: String,
    val onDomainChange: (String) -> Unit,
)

/** Action callbacks of a saved password entry card. */
internal data class PasswordEntryActions(
    val onToggleReveal: () -> Unit,
    val onCopyText: (label: String, text: String) -> Unit,
    val onDeletePassword: (Long) -> Unit,
)
