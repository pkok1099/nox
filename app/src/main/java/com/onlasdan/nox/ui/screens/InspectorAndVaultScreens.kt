package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Duplicated string literals extracted as constants. */
private const val NETWORK_LOG_MODE_BLOCKED = "BLOCKED"
private const val NETWORK_LOG_MODE_MEDIA = "MEDIA"
private const val NETWORK_LOG_MODE_SCRIPT = "SCRIPT"

private const val BYTES_PER_KB = 1024L

/**
 * Displays the resource sniffer screen.
 */
@Composable
public fun ResourceSnifferScreen(
    resources: List<SniffedResource>,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onDownloadResource: (SniffedResource) -> Unit,
    onPlayExternal: (SniffedResource) -> Unit,
    onClear: () -> Unit,
    showPopupButton: Boolean = true,
    onToggleShowPopupButton: (() -> Unit)? = null,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    if (!inSheet) {
        BackHandler { onBack() }
    }
    ResourceSnifferContent(
        resources = resources,
        actions =
            SnifferActions(
                onRescan = onRescan,
                resourceActions = SnifferResourceActions(onCopyUrl, onDownloadResource, onPlayExternal),
                onClear = onClear,
            ),
        chrome =
            SnifferChrome(
                inSheet = inSheet,
                onBack = onBack,
                onCloseSheet = onCloseSheet,
                showPopupButton = showPopupButton,
                onToggleShowPopupButton = onToggleShowPopupButton,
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
    onBlockDomain: (String) -> Unit,
    onClear: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    if (!inSheet) {
        BackHandler { onBack() }
    }
    NetworkLogContent(
        entries = entries,
        actions = NetworkLogActions(onCopyUrl, onBlockDomain, onClear),
        chrome = ScreenChrome(inSheet, onBack, onCloseSheet),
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
    onDeleteSavedPage: (SavedPageEntity) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    if (!inSheet) {
        BackHandler { onBack() }
    }
    SavedPagesContent(
        savedPages = savedPages,
        actions = SavedPageActions(onOpenSavedPage, onDeleteSavedPage),
        chrome = ScreenChrome(inSheet, onBack, onCloseSheet),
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
    onBack: () -> Unit,
    onToggleOfferToSave: () -> Unit,
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    onDeletePassword: (Long) -> Unit,
    onRemoveNeverSaveDomain: (String) -> Unit,
    onAddNeverSaveDomain: (String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    onImportCsvUri: (Uri) -> Unit,
    onExportCsvUri: (Uri) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    var revealedIds by remember { mutableStateOf(setOf<Long>()) }
    PasswordManagerBody(
        model =
            PasswordManagerModel(
                data = PasswordScreenData(passwords, neverSaveDomains, revealedIds),
                offerToSave = offerToSave,
                actions =
                    PasswordScreenActions(
                        onToggleOfferToSave = onToggleOfferToSave,
                        onDeletePassword = onDeletePassword,
                        onCopyText = onCopyText,
                        onToggleReveal = { id ->
                            revealedIds = (revealedIds - id).takeIf { id in revealedIds } ?: (revealedIds + id)
                        },
                    ),
                vaultActions = PasswordVaultActions(onRemoveNeverSaveDomain, onSavePassword, onAddNeverSaveDomain),
                csvHandlers = PasswordCsvHandlers(onImportCsvUri, onExportCsvUri),
            ),
        chrome = ScreenChrome(inSheet, onBack, onCloseSheet),
    )
}

/** Callbacks of the resource sniffer screen. */
private data class SnifferActions(
    val onRescan: () -> Unit,
    val resourceActions: SnifferResourceActions,
    val onClear: () -> Unit,
)

/** Copy, download and play callbacks of a sniffed resource card. */
private data class SnifferResourceActions(
    val onCopyUrl: (String) -> Unit,
    val onDownloadResource: (SniffedResource) -> Unit,
    val onPlayExternal: (SniffedResource) -> Unit,
)

/** Sheet and popup chrome of the resource sniffer screen. */
private data class SnifferChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
    val showPopupButton: Boolean,
    val onToggleShowPopupButton: (() -> Unit)?,
)

/** Sheet chrome shared by the inspector screens. */
private data class ScreenChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Callbacks of the network log screen. */
private data class NetworkLogActions(
    val onCopyUrl: (String) -> Unit,
    val onBlockDomain: (String) -> Unit,
    val onClear: () -> Unit,
)

/** Open and delete callbacks of the saved pages screen. */
private data class SavedPageActions(
    val onOpenSavedPage: (SavedPageEntity) -> Unit,
    val onDeleteSavedPage: (SavedPageEntity) -> Unit,
)

/** Saved passwords and never-save domains shown by the password manager. */
private data class PasswordScreenData(
    val passwords: List<SavedPasswordEntity>,
    val neverSaveDomains: List<String>,
    val revealedIds: Set<Long>,
)

/** Callbacks of the password manager screen. */
private data class PasswordScreenActions(
    val onToggleOfferToSave: () -> Unit,
    val onDeletePassword: (Long) -> Unit,
    val onCopyText: (label: String, text: String) -> Unit,
    val onToggleReveal: (Long) -> Unit,
)

/** Vault callbacks of the password manager screen. */
private data class PasswordVaultActions(
    val onRemoveNeverSaveDomain: (String) -> Unit,
    val onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    val onAddNeverSaveDomain: (String) -> Unit,
)

/** CSV handlers of the password manager screen. */
private data class PasswordCsvHandlers(
    val onImportCsvUri: (Uri) -> Unit,
    val onExportCsvUri: (Uri) -> Unit,
)

/** Model of the password manager screen. */
private data class PasswordManagerModel(
    val data: PasswordScreenData,
    val offerToSave: Boolean,
    val actions: PasswordScreenActions,
    val vaultActions: PasswordVaultActions,
    val csvHandlers: PasswordCsvHandlers,
)

/** CSV import and export launchers of the password manager. */
private data class PasswordCsvLaunchers(
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
)

/** Visibility of the three password manager dialogs. */
private data class PasswordDialogVisibility(
    val showAdd: Boolean,
    val showExportWarning: Boolean,
    val showNeverSave: Boolean,
)

/** Show callbacks for the three password manager dialogs. */
private data class PasswordDialogShowers(
    val onShowAdd: () -> Unit,
    val onShowExport: () -> Unit,
    val onShowNever: () -> Unit,
)

/** State of the three password manager dialogs. */
private data class PasswordDialogState(
    val visibility: PasswordDialogVisibility,
    val onVisibilityChange: (PasswordDialogVisibility) -> Unit,
)

/** Input of the password manager dialogs. */
private data class PasswordDialogInput(
    val newNeverDomain: String,
    val onNewNeverDomainChange: (String) -> Unit,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
)

/** Confirm callbacks of the password manager dialogs. */
private data class PasswordDialogActions(
    val onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    val onAddNeverSaveDomain: (String) -> Unit,
)

/** Fields of the add-password dialog. */
private data class AddPasswordFields(
    val title: String,
    val url: String,
    val username: String,
    val password: String,
    val showPw: Boolean,
)

/** Input of the never-save domain dialog. */
private data class NeverSaveDialogInput(
    val domain: String,
    val onDomainChange: (String) -> Unit,
)

/** Action callbacks of a saved password entry card. */
private data class PasswordEntryActions(
    val onToggleReveal: () -> Unit,
    val onCopyText: (label: String, text: String) -> Unit,
    val onDeletePassword: (Long) -> Unit,
)

/** Builds the outer modifier of an inspector screen from its sheet state. */
@Composable
private fun inspectorOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    val sheetModifier =
        if (inSheet) {
            Modifier
        } else {
            Modifier.background(colors.background).navigationBarsPadding()
        }
    return Modifier.fillMaxSize().then(sheetModifier)
}

/** Builds the centered 600dp content modifier of an inspector screen. */
private fun ColumnScope.centeredContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .padding(horizontal = 16.dp)

/** Renders the body of the resource sniffer screen. */
@Composable
private fun ResourceSnifferContent(
    resources: List<SniffedResource>,
    actions: SnifferActions,
    chrome: SnifferChrome,
) {
    var selectedCategory by remember { mutableStateOf<SniffedCategory?>(null) }
    val filtered =
        remember(resources, selectedCategory) {
            resources.filter { selectedCategory == null || it.category == selectedCategory }
        }
    Column(modifier = inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Resource sniffer (${resources.size})",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            trailing = { SnifferHeaderTrailing(resources.isNotEmpty(), actions.onRescan, actions.onClear) },
        )
        Column(modifier = centeredContentModifier()) {
            if (chrome.onToggleShowPopupButton != null) {
                SnifferPopupToggleRow(chrome.showPopupButton, chrome.onToggleShowPopupButton)
            }
            SnifferFilterRow(resources, selectedCategory) { selectedCategory = it }
            SnifferListBody(filtered, actions.resourceActions)
        }
    }
}

/** Renders the rescan and clear buttons of the sniffer header. */
@Composable
private fun SnifferHeaderTrailing(
    hasResources: Boolean,
    onRescan: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Row {
        IconButton(onClick = onRescan) {
            Icon(Icons.Outlined.Refresh, contentDescription = "Pindai ulang media", tint = colors.ink)
        }
        if (hasResources) {
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Bersihkan daftar", tint = colors.muted)
            }
        }
    }
}

/** Renders the popup-button toggle row of the sniffer screen. */
@Composable
private fun SnifferPopupToggleRow(showPopupButton: Boolean, onToggleShowPopupButton: () -> Unit) {
    NoxRowItem(
        title = stringResource(R.string.sniffer_popup_toggle_title),
        subtitle =
            if (showPopupButton) {
                stringResource(R.string.sniffer_popup_toggle_subtitle_on)
            } else {
                stringResource(R.string.sniffer_popup_toggle_subtitle_off)
            },
        showChevron = false,
        onClick = onToggleShowPopupButton,
        modifier = Modifier.testTag("sniffer_popup_button_toggle"),
        trailing = {
            NoxToggleSwitch(
                checked = showPopupButton,
                onCheckedChange = { onToggleShowPopupButton() },
            )
        },
    )
}

/** Renders the category filter chips of the sniffer screen. */
@Composable
private fun SnifferFilterRow(
    resources: List<SniffedResource>,
    selectedCategory: SniffedCategory?,
    onSelectCategory: (SniffedCategory?) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterPillChip("Semua (${resources.size})", selectedCategory == null) { onSelectCategory(null) }
        SniffedCategory.entries.forEach { cat ->
            val count = resources.count { it.category == cat }
            FilterPillChip("${cat.label} ($count)", selectedCategory == cat) { onSelectCategory(cat) }
        }
    }
}

/** Renders the sniffed resource list, or an empty state when there is none. */
@Composable
private fun SnifferListBody(filtered: List<SniffedResource>, actions: SnifferResourceActions) {
    if (filtered.isEmpty()) {
        BoxEmptyState(
            icon = Icons.Outlined.Layers,
            title = "Belum ada resource terdeteksi",
            subtitle = "Buka halaman berisi video, audio, atau gambar lalu ketuk tombol pindai ulang.",
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }, contentType = { "sniffed_item" }) { item ->
                SniffedResourceCard(item = item, actions = actions)
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Renders one sniffed resource card. */
@Composable
private fun SniffedResourceCard(item: SniffedResource, actions: SnifferResourceActions) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SniffedResourceCardHeader(item = item)
            Text(
                text = item.url,
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            SniffedResourceCardActions(item = item, actions = actions)
        }
    }
}

/** Renders the category chip and title row of a sniffed resource card. */
@Composable
private fun SniffedResourceCardHeader(item: SniffedResource) {
    val colors = LocalNoxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SniffedCategoryChip(item.category)
        Text(
            text = item.title.ifBlank { item.category.label },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Renders the uppercase category chip of a sniffed resource card. */
@Composable
private fun SniffedCategoryChip(category: SniffedCategory) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.accentSoft,
    ) {
        Text(
            text = category.label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accentLabel,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Renders the play, copy and download buttons of a sniffed resource card. */
@Composable
private fun SniffedResourceCardActions(item: SniffedResource, actions: SnifferResourceActions) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        if (item.category == SniffedCategory.VIDEO || item.category == SniffedCategory.AUDIO) {
            SniffedAccentActionButton(Icons.Outlined.PlayCircle, "Putar eksternal") { actions.onPlayExternal(item) }
        }
        SniffedPlainActionButton(
            Icons.Outlined.ContentCopy,
            "Salin URL",
            onClick = { actions.onCopyUrl(item.url) },
            iconSize = 18.dp,
        )
        SniffedPlainActionButton(
            Icons.Outlined.Download,
            "Unduh",
            onClick = { actions.onDownloadResource(item) },
        )
    }
}

/** Renders an accent-tinted 44dp icon button in a sniffed resource card. */
@Composable
private fun SniffedAccentActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = description, tint = colors.accentLabel, modifier = Modifier.size(20.dp))
    }
}

/** Renders a plain 44dp icon button in a sniffed resource card. */
@Composable
private fun SniffedPlainActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = description, tint = colors.ink, modifier = Modifier.size(iconSize))
    }
}

/** Renders the body of the network log screen. */
@Composable
private fun NetworkLogContent(
    entries: List<NetworkLogEntry>,
    actions: NetworkLogActions,
    chrome: ScreenChrome,
) {
    var filterMode by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }
    val filtered = remember(entries, filterMode, search) { filterNetworkLogEntries(entries, filterMode, search) }
    Column(modifier = inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Network log (${entries.size})",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            trailing = { NetworkLogHeaderTrailing(entries.isNotEmpty(), actions.onClear) },
        )
        Column(modifier = centeredContentModifier()) {
            NetworkLogSearchField(search) { search = it }
            NetworkLogFilterRow(entries, filterMode) { filterMode = it }
            NetworkLogListBody(filtered, actions)
        }
    }
}

/** Filters network log entries by mode and search text. */
private fun filterNetworkLogEntries(
    entries: List<NetworkLogEntry>,
    filterMode: String,
    search: String,
): List<NetworkLogEntry> =
    entries.filter { entry ->
        networkLogModeMatches(entry, filterMode) && networkLogSearchMatches(entry, search)
    }

/** Checks whether a network log entry matches the selected filter mode. */
private fun networkLogModeMatches(entry: NetworkLogEntry, filterMode: String): Boolean =
    when (filterMode) {
        NETWORK_LOG_MODE_BLOCKED -> entry.blocked
        NETWORK_LOG_MODE_SCRIPT -> entry.resourceType == "Script" || entry.resourceType == "XHR/API"
        NETWORK_LOG_MODE_MEDIA -> entry.resourceType in listOf("Video", "Audio", "Image")
        else -> true
    }

/** Checks whether a network log entry matches the search text. */
private fun networkLogSearchMatches(entry: NetworkLogEntry, search: String): Boolean =
    search.isBlank() ||
        entry.url.contains(search.trim(), ignoreCase = true) ||
        entry.domain.contains(search.trim(), ignoreCase = true)

/** Renders the clear button of the network log header. */
@Composable
private fun NetworkLogHeaderTrailing(hasEntries: Boolean, onClear: () -> Unit) {
    val colors = LocalNoxColors.current
    if (hasEntries) {
        IconButton(onClick = onClear) {
            Icon(Icons.Outlined.DeleteSweep, contentDescription = "Bersihkan log", tint = colors.muted)
        }
    }
}

/** Renders the domain/URL filter field of the network log screen. */
@Composable
private fun NetworkLogSearchField(search: String, onSearchChange: (String) -> Unit) {
    OutlinedTextField(
        value = search,
        onValueChange = onSearchChange,
        placeholder = { Text("Filter domain atau URL…", fontSize = 13.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

/** Renders the filter chips of the network log screen. */
@Composable
private fun NetworkLogFilterRow(
    entries: List<NetworkLogEntry>,
    filterMode: String,
    onFilterModeChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterPillChip("Semua (${entries.size})", filterMode == "ALL") { onFilterModeChange("ALL") }
        FilterPillChip("Diblokir (${entries.count { it.blocked }})", filterMode == NETWORK_LOG_MODE_BLOCKED) {
            onFilterModeChange(NETWORK_LOG_MODE_BLOCKED)
        }
        FilterPillChip(
            "Script/API",
            filterMode == NETWORK_LOG_MODE_SCRIPT,
        ) { onFilterModeChange(NETWORK_LOG_MODE_SCRIPT) }
        FilterPillChip("Media", filterMode == NETWORK_LOG_MODE_MEDIA) { onFilterModeChange(NETWORK_LOG_MODE_MEDIA) }
    }
}

/** Renders the network log list, or an empty state when there is none. */
@Composable
private fun NetworkLogListBody(filtered: List<NetworkLogEntry>, actions: NetworkLogActions) {
    if (filtered.isEmpty()) {
        BoxEmptyState(
            icon = Icons.Outlined.Terminal,
            title = "Log jaringan kosong",
            subtitle = "Permintaan HTTP/HTTPS dari tab aktif akan tercatat di sini secara langsung.",
        )
    } else {
        val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }, contentType = { "network_log_item" }) { entry ->
                NetworkLogEntryCard(entry = entry, timeFmt = timeFmt, actions = actions)
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Renders one network log entry card. */
@Composable
private fun NetworkLogEntryCard(
    entry: NetworkLogEntry,
    timeFmt: SimpleDateFormat,
    actions: NetworkLogActions,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.accentSoft.takeIf { entry.blocked } ?: colors.softSurface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f).takeIf { entry.blocked } ?: colors.hairline),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { actions.onCopyUrl(entry.url) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NetworkLogEntryCardTexts(entry = entry, timeFmt = timeFmt)
            if (!entry.blocked && entry.domain.isNotBlank()) {
                NetworkLogBlockButton(entry = entry, onBlockDomain = actions.onBlockDomain)
            }
        }
    }
}

/** Renders the method, type, time and URL texts of a network log entry card. */
@Composable
private fun RowScope.NetworkLogEntryCardTexts(entry: NetworkLogEntry, timeFmt: SimpleDateFormat) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NetworkLogEntryCardMeta(entry = entry, timeFmt = timeFmt)
        Text(
            text = entry.url,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Renders the method, type and time row of a network log entry card. */
@Composable
private fun NetworkLogEntryCardMeta(entry: NetworkLogEntry, timeFmt: SimpleDateFormat) {
    val colors = LocalNoxColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = NETWORK_LOG_MODE_BLOCKED.takeIf { entry.blocked } ?: entry.method,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accentLabel.takeIf { entry.blocked } ?: colors.ink,
        )
        Text(text = entry.resourceType, fontSize = 12.sp, color = colors.muted)
        Text(
            text = timeFmt.format(Date(entry.timestamp)),
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the block-domain button of a network log entry card. */
@Composable
private fun NetworkLogBlockButton(entry: NetworkLogEntry, onBlockDomain: (String) -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = { onBlockDomain(entry.domain) }, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.Block,
            contentDescription = "Blokir ${entry.domain}",
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the body of the saved pages screen. */
@Composable
private fun SavedPagesContent(
    savedPages: List<SavedPageEntity>,
    actions: SavedPageActions,
    chrome: ScreenChrome,
) {
    Column(modifier = inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Saved pages",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
        )
        val ext = LocalExtendedFeatures.current
        PullToRefreshBox(
            isRefreshing = ext.state.isRefreshingLocalData,
            onRefresh = { ext.actions.onRefreshLocalData("Halaman tersimpan") },
            modifier = savedPagesRefreshModifier(),
        ) {
            SavedPagesList(savedPages = savedPages, actions = actions)
        }
    }
}

/** Builds the pull-to-refresh modifier of the saved pages screen. */
private fun ColumnScope.savedPagesRefreshModifier(): Modifier =
    Modifier
        .weight(1f)
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .testTag("saved_pages_pull_refresh")

/** Renders the lazy list of saved pages, or an empty state when there is none. */
@Composable
private fun SavedPagesList(savedPages: List<SavedPageEntity>, actions: SavedPageActions) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (savedPages.isEmpty()) {
            item(key = "saved_empty", contentType = "saved_empty") {
                BoxEmptyState(
                    icon = Icons.Outlined.Bookmarks,
                    title = "Belum ada halaman tersimpan",
                    subtitle = "Gunakan aksi Save di Menu untuk menyimpan halaman web agar bisa dibaca offline.",
                )
            }
        } else {
            items(savedPages, key = { it.id }, contentType = { "saved_page_item" }) { page ->
                SavedPageRow(page = page, dateFmt = dateFmt, actions = actions)
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Renders one saved page row. */
@Composable
private fun SavedPageRow(
    page: SavedPageEntity,
    dateFmt: SimpleDateFormat,
    actions: SavedPageActions,
) {
    val colors = LocalNoxColors.current
    val sizeKb = (page.sizeBytes / BYTES_PER_KB).coerceAtLeast(1L)
    val dateStr = dateFmt.format(Date(page.savedAt))
    NoxRowItem(
        title = page.title,
        subtitle = "${page.domain} · $sizeKb KB · $dateStr",
        leadingLetter = page.domain.firstOrNull()?.uppercase() ?: "S",
        showChevron = false,
        onClick = { actions.onOpenSavedPage(page) },
        colors = colors,
        trailing = {
            IconButton(onClick = { actions.onDeleteSavedPage(page) }) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus halaman tersimpan",
                    tint = colors.muted,
                )
            }
        },
    )
}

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
        val ext = LocalExtendedFeatures.current
        PullToRefreshBox(
            isRefreshing = ext.state.isRefreshingLocalData,
            onRefresh = { ext.actions.onRefreshLocalData("Kata sandi") },
            modifier = passwordRefreshModifier(),
        ) {
            PasswordManagerSections(model, launchers.importLauncher, showers)
        }
    }
}

/** The header of the password manager screen. */
@Composable
private fun PasswordManagerHeader(chrome: ScreenChrome, showers: PasswordDialogShowers) {
    NoxAdaptiveHeader(
        inSheet = chrome.inSheet,
        title = "Password manager",
        onBack = chrome.onBack,
        onCloseSheet = chrome.onCloseSheet,
        trailing = { PasswordAddButton(showers.onShowAdd) },
    )
}

/** Builds the pull-to-refresh modifier of the password manager screen. */
private fun ColumnScope.passwordRefreshModifier(): Modifier =
    Modifier
        .weight(1f)
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth()
        .testTag("passwords_pull_refresh")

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

/** Renders the scrollable sections of the password manager screen. */
@Composable
private fun PasswordManagerSections(
    model: PasswordManagerModel,
    importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    showers: PasswordDialogShowers,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PasswordManagerToggles(model, importLauncher, showers.onShowExport)
        PasswordListSection(model)
        HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        NeverSaveSection(model.data.neverSaveDomains, model.vaultActions.onRemoveNeverSaveDomain, showers.onShowNever)
        Spacer(modifier = Modifier.height(24.dp))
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
        title = "Offer to save passwords",
        subtitle = "Terenkripsi lokal dengan Android Keystore (AES-GCM)",
        showChevron = false,
        trailing = {
            NoxToggleSwitch(checked = model.offerToSave, onCheckedChange = { model.actions.onToggleOfferToSave() })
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

/** Renders the saved password list of the password manager screen. */
@Composable
private fun PasswordListSection(model: PasswordManagerModel) {
    if (model.data.passwords.isEmpty()) {
        Text(
            text = stringResource(R.string.vault_empty_passwords),
            fontSize = 12.sp,
            color = LocalNoxColors.current.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    } else {
        model.data.passwords.forEach { entry ->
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

/** Renders one saved password entry card. */
@Composable
private fun PasswordEntryCard(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PasswordEntryCardHeader(entry, isRevealed, actions)
            PasswordEntryPasswordText(entry, isRevealed, actions)
        }
    }
}

/** Renders the icon, title, username and action buttons of a saved password entry card. */
@Composable
private fun PasswordEntryCardHeader(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.Key,
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        PasswordEntryCardTitles(entry)
        PasswordRevealButton(isRevealed, actions.onToggleReveal)
        PasswordCopyButton(entry, actions.onCopyText)
        PasswordDeleteButton(entry, actions.onDeletePassword)
    }
}

/** Renders the title and username texts of a saved password entry card. */
@Composable
private fun RowScope.PasswordEntryCardTitles(entry: SavedPasswordEntity) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f).padding(start = 12.dp),
    ) {
        Text(
            entry.title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            entry.username.ifBlank { entry.domain },
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the decrypted password text of a saved password entry card. */
@Composable
private fun PasswordEntryPasswordText(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    val decrypted =
        remember(entry.encryptedPassword, isRevealed) {
            if (isRevealed) {
                PasswordCrypto.decrypt(entry.encryptedPassword)
            } else {
                "••••••••••"
            }
        }
    val copyUsernameLabel = stringResource(R.string.vault_copy_username)
    Text(
        text = decrypted,
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        color = colors.ink,
        modifier = Modifier.padding(start = 28.dp).clickable { actions.onCopyText(copyUsernameLabel, entry.username) },
    )
}

/** Renders the reveal/hide button of a saved password entry card. */
@Composable
private fun PasswordRevealButton(isRevealed: Boolean, onToggleReveal: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onToggleReveal, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.VisibilityOff.takeIf { isRevealed } ?: Icons.Outlined.Visibility,
            contentDescription = stringResource(R.string.vault_view_password),
            tint = colors.ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the copy-password button of a saved password entry card. */
@Composable
private fun PasswordCopyButton(entry: SavedPasswordEntity, onCopyText: (label: String, text: String) -> Unit) {
    val colors = LocalNoxColors.current
    val passwordLabel = stringResource(R.string.vault_password_label)
    IconButton(
        onClick = { onCopyText(passwordLabel, PasswordCrypto.decrypt(entry.encryptedPassword)) },
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.vault_copy_password_desc),
            tint = colors.ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the delete button of a saved password entry card. */
@Composable
private fun PasswordDeleteButton(entry: SavedPasswordEntity, onDeletePassword: (Long) -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = { onDeletePassword(entry.id) }, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.vault_delete_password),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the never-save domains section of the password manager screen. */
@Composable
private fun NeverSaveSection(
    domains: List<String>,
    onRemoveDomain: (String) -> Unit,
    onShowDialog: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.vault_never_save_title, domains.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onShowDialog) {
            Text(stringResource(R.string.vault_never_save_add), color = colors.accentLabel)
        }
    }
    if (domains.isEmpty()) {
        Text(stringResource(R.string.vault_never_save_empty), fontSize = 12.sp, color = colors.muted)
    } else {
        domains.forEach { dom ->
            NeverSaveDomainRow(dom, onRemoveDomain)
        }
    }
}

/** Renders one never-save domain row. */
@Composable
private fun NeverSaveDomainRow(domain: String, onRemoveDomain: (String) -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.softSurface, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(domain, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
        IconButton(onClick = { onRemoveDomain(domain) }, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.vault_remove_never_save),
                tint = colors.muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Renders the add, export-warning and never-save dialogs of the password manager screen. */
@Composable
private fun PasswordManagerDialogs(
    state: PasswordDialogState,
    input: PasswordDialogInput,
    actions: PasswordDialogActions,
) {
    if (state.visibility.showAdd) {
        AddPasswordDialog(
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showAdd = false)) },
            onSavePassword = actions.onSavePassword,
        )
    }
    if (state.visibility.showExportWarning) {
        ExportWarningDialog(
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showExportWarning = false)) },
            exportLauncher = input.exportLauncher,
        )
    }
    if (state.visibility.showNeverSave) {
        NeverSaveDialog(
            input = NeverSaveDialogInput(input.newNeverDomain, input.onNewNeverDomainChange),
            onDismiss = { state.onVisibilityChange(state.visibility.copy(showNeverSave = false)) },
            onAddNeverSaveDomain = actions.onAddNeverSaveDomain,
        )
    }
}

/** Renders the add-password dialog of the password manager screen. */
@Composable
private fun AddPasswordDialog(
    onDismiss: () -> Unit,
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
) {
    var fields by remember {
        mutableStateOf(AddPasswordFields(title = "", url = "", username = "", password = "", showPw = false))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_add_title)) },
        text = { AddPasswordDialogFields(fields) { fields = it } },
        confirmButton = {
            AddPasswordConfirmButton(fields, onSavePassword, onDismiss)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the save button of the add-password dialog. */
@Composable
private fun AddPasswordConfirmButton(
    fields: AddPasswordFields,
    onSavePassword: (id: Long, title: String, url: String, username: String, password: String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextButton(
        onClick = {
            if (fields.url.isNotBlank() && fields.password.isNotBlank()) {
                onSavePassword(
                    0L,
                    fields.title.trim(),
                    fields.url.trim(),
                    fields.username.trim(),
                    fields.password,
                )
                onDismiss()
            }
        },
    ) { Text(stringResource(R.string.action_save)) }
}

/** Renders the input fields of the add-password dialog. */
@Composable
private fun AddPasswordDialogFields(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddPasswordTitleField(fields, onFieldsChange)
        AddPasswordUrlField(fields, onFieldsChange)
        AddPasswordUsernameField(fields, onFieldsChange)
        AddPasswordPasswordField(fields, onFieldsChange)
    }
}

/** Renders the site name field of the add-password dialog. */
@Composable
private fun AddPasswordTitleField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.title,
        onValueChange = { onFieldsChange(fields.copy(title = it)) },
        label = { Text(stringResource(R.string.vault_site_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the URL field of the add-password dialog. */
@Composable
private fun AddPasswordUrlField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.url,
        onValueChange = { onFieldsChange(fields.copy(url = it)) },
        label = { Text(stringResource(R.string.vault_url_label)) },
        placeholder = { Text("https://example.com") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the username field of the add-password dialog. */
@Composable
private fun AddPasswordUsernameField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.username,
        onValueChange = { onFieldsChange(fields.copy(username = it)) },
        label = { Text(stringResource(R.string.vault_username_email_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the password field of the add-password dialog. */
@Composable
private fun AddPasswordPasswordField(fields: AddPasswordFields, onFieldsChange: (AddPasswordFields) -> Unit) {
    OutlinedTextField(
        value = fields.password,
        onValueChange = { onFieldsChange(fields.copy(password = it)) },
        label = { Text(stringResource(R.string.vault_password_label)) },
        singleLine = true,
        visualTransformation =
            VisualTransformation.None.takeIf { fields.showPw } ?: PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { onFieldsChange(fields.copy(showPw = !fields.showPw)) }) {
                Icon(
                    Icons.Outlined.VisibilityOff.takeIf { fields.showPw } ?: Icons.Outlined.Visibility,
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the export-warning dialog of the password manager screen. */
@Composable
private fun ExportWarningDialog(onDismiss: () -> Unit, exportLauncher: ManagedActivityResultLauncher<String, Uri?>) {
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
private fun NeverSaveDialog(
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
private fun FilterPillChip(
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
private fun BoxEmptyState(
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
