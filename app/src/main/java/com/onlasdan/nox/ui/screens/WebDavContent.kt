package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [WebDavSyncScreen]. */
internal data class WebDavSyncScreenArgs(
    val settings: NoxSettings,
    val isSyncing: Boolean,
    val onBack: () -> Unit,
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    val onUploadSync: (WebDavSyncSettings, String) -> Unit,
    val onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    val onExportFullDataUri: (Uri) -> Unit,
    val onImportFullDataUri: (Uri) -> Unit,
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
            actions =
                WebDavSyncActions(
                    onSaveWebDavConfig = args.onSaveWebDavConfig,
                    onUploadSync = args.onUploadSync,
                    onDownloadSync = args.onDownloadSync,
                    onExportFullDataUri = args.onExportFullDataUri,
                    onImportFullDataUri = args.onImportFullDataUri,
                ),
            chrome = WebDavSyncChrome(args.inSheet, args.onBack, args.onCloseSheet),
        ),
    )
}

/** Callbacks of the WebDAV sync screen. */
internal data class WebDavSyncActions(
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    val onUploadSync: (WebDavSyncSettings, String) -> Unit,
    val onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    val onExportFullDataUri: (Uri) -> Unit,
    val onImportFullDataUri: (Uri) -> Unit,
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
)

/** Mutable sync-flag states of the WebDAV form. */
internal data class WebDavFlagStates(
    val autoSync: MutableState<Boolean>,
    val syncFavorites: MutableState<Boolean>,
    val syncBookmarks: MutableState<Boolean>,
    val syncSettings: MutableState<Boolean>,
)

/** Mutable form state of the WebDAV sync screen. */
internal class WebDavForm(
    val credentials: WebDavCredentialsStates,
    val flags: WebDavFlagStates,
) {
    /** Builds the draft settings from the current form values. */
    fun currentDraft(cfg: WebDavSyncSettings): WebDavSyncSettings =
        cfg.copy(
            serverUrl = credentials.serverUrl.value.trim(),
            username = credentials.username.value.trim(),
            autoSync = flags.autoSync.value,
            syncFavorites = flags.syncFavorites.value,
            syncBookmarks = flags.syncBookmarks.value,
            syncSettings = flags.syncSettings.value,
        )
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
        )
    val flags =
        WebDavFlagStates(
            autoSync = remember(cfg.autoSync) { mutableStateOf(cfg.autoSync) },
            syncFavorites = remember(cfg.syncFavorites) { mutableStateOf(cfg.syncFavorites) },
            syncBookmarks = remember(cfg.syncBookmarks) { mutableStateOf(cfg.syncBookmarks) },
            syncSettings = remember(cfg.syncSettings) { mutableStateOf(cfg.syncSettings) },
        )
    return WebDavForm(credentials, flags)
}

/** Creates and remembers the WebDAV backup launchers. */
@Composable
private fun rememberWebDavLaunchers(
    onExportFullDataUri: (Uri) -> Unit,
    onImportFullDataUri: (Uri) -> Unit,
): WebDavLaunchers {
    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportFullDataUri(uri)
            }
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onImportFullDataUri(uri)
            }
        }
    return WebDavLaunchers(exportLauncher, importLauncher)
}

/** Builds the outer modifier of the WebDAV sync screen. */
@Composable
private fun Modifier.webDavOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Builds the centered scrollable content modifier of the WebDAV sync screen. */
@Composable
internal fun ColumnScope.webDavContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp)

/** Arguments of [WebDavSyncContent]. */
internal data class WebDavSyncContentArgs(
    val cfg: WebDavSyncSettings,
    val isSyncing: Boolean,
    val actions: WebDavSyncActions,
    val chrome: WebDavSyncChrome,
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
    val launchers = rememberWebDavLaunchers(actions.onExportFullDataUri, actions.onImportFullDataUri)
    val ops =
        WebDavSyncOps(
            cfg = cfg,
            isSyncing = isSyncing,
            actions = actions,
            exportLauncher = launchers.exportLauncher,
            importLauncher = launchers.importLauncher,
        )
    Column(modifier = Modifier.webDavOuterModifier(chrome.inSheet)) {
        WebDavSyncHeader(chrome)
        WebDavSyncColumn(form, ops)
    }
}
