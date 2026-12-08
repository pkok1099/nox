package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var selectedCategory by remember { mutableStateOf<SniffedCategory?>(null) }
    val filtered =
        remember(resources, selectedCategory) {
            if (selectedCategory == null) {
                resources
            } else {
                resources.filter { it.category == selectedCategory }
            }
        }

    /**
     * The header trailing of the .
     */
    val headerTrailing: @Composable () -> Unit = {
        Row {
            IconButton(onClick = onRescan) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Pindai ulang media", tint = colors.ink)
            }
            if (resources.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Bersihkan daftar", tint = colors.muted)
                }
            }
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier.background(colors.background).navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Resource sniffer (${resources.size})",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = headerTrailing,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            if (onToggleShowPopupButton != null) {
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
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPillChip("Semua (${resources.size})", selectedCategory == null) { selectedCategory = null }
                SniffedCategory.entries.forEach { cat ->
                    val count = resources.count { it.category == cat }
                    FilterPillChip("${cat.label} ($count)", selectedCategory == cat) { selectedCategory = cat }
                }
            }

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
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.softSurface,
                            border = BorderStroke(1.dp, colors.hairline),
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = colors.accentSoft,
                                    ) {
                                        Text(
                                            text = item.category.label.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.accentLabel,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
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
                                Text(
                                    text = item.url,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 12.sp,
                                    color = colors.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    if (item.category == SniffedCategory.VIDEO ||
                                        item.category == SniffedCategory.AUDIO
                                    ) {
                                        IconButton(
                                            onClick = { onPlayExternal(item) },
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.PlayCircle,
                                                contentDescription = "Putar eksternal",
                                                tint = colors.accentLabel,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onCopyUrl(item.url) }, modifier = Modifier.size(44.dp)) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = "Salin URL",
                                            tint = colors.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDownloadResource(item) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Download,
                                            contentDescription = "Unduh",
                                            tint = colors.ink,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var filterMode by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }
    val filtered =
        remember(entries, filterMode, search) {
            entries.filter { entry ->
                val modeOk =
                    when (filterMode) {
                        "BLOCKED" -> entry.blocked
                        "SCRIPT" -> entry.resourceType == "Script" || entry.resourceType == "XHR/API"
                        "MEDIA" -> entry.resourceType in listOf("Video", "Audio", "Image")
                        else -> true
                    }
                val searchOk =
                    search.isBlank() ||
                        entry.url.contains(search.trim(), ignoreCase = true) ||
                        entry.domain.contains(search.trim(), ignoreCase = true)
                modeOk && searchOk
            }
        }

    /**
     * The header trailing of the .
     */
    val headerTrailing: @Composable () -> Unit = {
        if (entries.isNotEmpty()) {
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Bersihkan log", tint = colors.muted)
            }
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier.background(colors.background).navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Network log (${entries.size})",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = headerTrailing,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter domain atau URL…", fontSize = 13.sp) },
                singleLine = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPillChip("Semua (${entries.size})", filterMode == "ALL") { filterMode = "ALL" }
                FilterPillChip("Diblokir (${entries.count { it.blocked }})", filterMode == "BLOCKED") {
                    filterMode =
                        "BLOCKED"
                }
                FilterPillChip("Script/API", filterMode == "SCRIPT") { filterMode = "SCRIPT" }
                FilterPillChip("Media", filterMode == "MEDIA") { filterMode = "MEDIA" }
            }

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
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color =
                                if (entry.blocked) {
                                    colors.accentSoft
                                } else {
                                    colors.softSurface
                                },
                            border =
                                BorderStroke(
                                    1.dp,
                                    if (entry.blocked) {
                                        colors.accent.copy(alpha = 0.5f)
                                    } else {
                                        colors.hairline
                                    },
                                ),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onCopyUrl(entry.url) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text =
                                                if (entry.blocked) {
                                                    "BLOCKED"
                                                } else {
                                                    entry.method
                                                },
                                            fontFamily = JetBrainsMono,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color =
                                                if (entry.blocked) {
                                                    colors.accentLabel
                                                } else {
                                                    colors.ink
                                                },
                                        )
                                        Text(
                                            text = entry.resourceType,
                                            fontSize = 12.sp,
                                            color = colors.muted,
                                        )
                                        Text(
                                            text = timeFmt.format(Date(entry.timestamp)),
                                            fontFamily = JetBrainsMono,
                                            fontSize = 12.sp,
                                            color = colors.muted,
                                        )
                                    }
                                    Text(
                                        text = entry.url,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 12.sp,
                                        color = colors.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!entry.blocked && entry.domain.isNotBlank()) {
                                    IconButton(
                                        onClick = { onBlockDomain(entry.domain) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Block,
                                            contentDescription = "Blokir ${entry.domain}",
                                            tint = colors.muted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier.background(colors.background).navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Saved pages",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )

        val ext = LocalExtendedFeatures.current
        PullToRefreshBox(
            isRefreshing = ext.state.isRefreshingLocalData,
            onRefresh = { ext.actions.onRefreshLocalData("Halaman tersimpan") },
            modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .testTag("saved_pages_pull_refresh"),
        ) {
            val savedDateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (savedPages.isEmpty()) {
                    item(key = "saved_empty", contentType = "saved_empty") {
                        BoxEmptyState(
                            icon = Icons.Outlined.Bookmarks,
                            title = "Belum ada halaman tersimpan",
                            subtitle =
                                "Gunakan aksi Save di Menu untuk " +
                                    "menyimpan halaman web agar bisa dibaca offline.",
                        )
                    }
                } else {
                    items(savedPages, key = { it.id }, contentType = { "saved_page_item" }) { page ->
                        val sizeKb = (page.sizeBytes / BYTES_PER_KB).coerceAtLeast(1L)
                        val dateStr = savedDateFmt.format(Date(page.savedAt))
                        NoxRowItem(
                            title = page.title,
                            subtitle = "${page.domain} · $sizeKb KB · $dateStr",
                            leadingLetter = page.domain.firstOrNull()?.uppercase() ?: "S",
                            showChevron = false,
                            onClick = { onOpenSavedPage(page) },
                            colors = colors,
                            trailing = {
                                IconButton(onClick = { onDeleteSavedPage(page) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus halaman tersimpan",
                                        tint = colors.muted,
                                    )
                                }
                            },
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showExportWarning by remember { mutableStateOf(false) }
    var showNeverSaveDialog by remember { mutableStateOf(false) }
    var revealedIds by remember { mutableStateOf(setOf<Long>()) }
    var newNeverDomain by remember { mutableStateOf("") }

    val importLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                onImportCsvUri(uri)
            }
        }

    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/csv"),
        ) { uri ->
            if (uri != null) {
                onExportCsvUri(uri)
            }
        }

    /**
     * The header trailing of the .
     */
    val headerTrailing: @Composable () -> Unit = {
        IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("password_add_button")) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = stringResource(R.string.vault_add_password),
                tint = colors.ink,
            )
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier.background(colors.background).navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Password manager",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = headerTrailing,
        )

        val ext = LocalExtendedFeatures.current
        PullToRefreshBox(
            isRefreshing = ext.state.isRefreshingLocalData,
            onRefresh = { ext.actions.onRefreshLocalData("Kata sandi") },
            modifier =
                Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .testTag("passwords_pull_refresh"),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoxRowItem(
                    title = "Offer to save passwords",
                    subtitle = "Terenkripsi lokal dengan Android Keystore (AES-GCM)",
                    showChevron = false,
                    trailing = { NoxToggleSwitch(checked = offerToSave, onCheckedChange = { onToggleOfferToSave() }) },
                )

                NoxRowItem(
                    title = stringResource(R.string.vault_import_passwords),
                    subtitle = stringResource(R.string.vault_import_csv_subtitle),
                    leadingIcon = Icons.Outlined.Download,
                    onClick = {
                        importLauncher.launch(
                            arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"),
                        )
                    },
                    modifier = Modifier.testTag("password_import_csv"),
                )
                NoxRowItem(
                    title = stringResource(R.string.vault_export_passwords),
                    subtitle = stringResource(R.string.vault_export_csv_subtitle),
                    leadingIcon = Icons.Outlined.Upload,
                    onClick = { showExportWarning = true },
                    modifier = Modifier.testTag("password_export_csv"),
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = stringResource(R.string.vault_passwords_count, passwords.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                )

                if (passwords.isEmpty()) {
                    Text(
                        text = stringResource(R.string.vault_empty_passwords),
                        fontSize = 12.sp,
                        color = colors.muted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    passwords.forEach { entry ->
                        val isRevealed = entry.id in revealedIds
                        val decrypted =
                            remember(entry.encryptedPassword, isRevealed) {
                                if (isRevealed) {
                                    PasswordCrypto.decrypt(entry.encryptedPassword)
                                } else {
                                    "••••••••••"
                                }
                            }
                        val passwordLabel = stringResource(R.string.vault_password_label)
                        val copyUsernameLabel = stringResource(R.string.vault_copy_username)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = colors.softSurface,
                            border = BorderStroke(1.dp, colors.hairline),
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Key,
                                        contentDescription = null,
                                        tint = colors.accentLabel,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .padding(start = 12.dp),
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
                                    IconButton(
                                        onClick = {
                                            revealedIds =
                                                if (isRevealed) {
                                                    revealedIds - entry.id
                                                } else {
                                                    revealedIds + entry.id
                                                }
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            if (isRevealed) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Outlined.Visibility
                                            },
                                            contentDescription = stringResource(R.string.vault_view_password),
                                            tint = colors.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onCopyText(passwordLabel, PasswordCrypto.decrypt(entry.encryptedPassword))
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = stringResource(R.string.vault_copy_password_desc),
                                            tint = colors.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeletePassword(entry.id) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.vault_delete_password),
                                            tint = colors.muted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = decrypted,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 12.sp,
                                    color = colors.ink,
                                    modifier =
                                        Modifier
                                            .padding(start = 28.dp)
                                            .clickable {
                                                onCopyText(copyUsernameLabel, entry.username)
                                            },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.vault_never_save_title, neverSaveDomains.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { showNeverSaveDialog = true }) {
                        Text(stringResource(R.string.vault_never_save_add), color = colors.accentLabel)
                    }
                }

                if (neverSaveDomains.isEmpty()) {
                    Text(stringResource(R.string.vault_never_save_empty), fontSize = 12.sp, color = colors.muted)
                } else {
                    neverSaveDomains.forEach { dom ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(colors.softSurface, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(dom, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveNeverSaveDomain(dom) }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.vault_remove_never_save),
                                    tint = colors.muted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPw by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.vault_add_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = {
                        title = it
                    }, label = {
                        Text(stringResource(R.string.vault_site_name_label))
                    }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = {
                        url = it
                    }, label = {
                        Text(stringResource(R.string.vault_url_label))
                    }, placeholder = {
                        Text(
                            "https://example.com",
                        )
                    }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = {
                        username = it
                    }, label = {
                        Text(stringResource(R.string.vault_username_email_label))
                    }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.vault_password_label)) },
                        singleLine = true,
                        visualTransformation =
                            if (showPw) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(
                                    if (showPw) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = null,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (url.isNotBlank() && password.isNotBlank()) {
                            onSavePassword(0L, title.trim(), url.trim(), username.trim(), password)
                            showAddDialog = false
                        }
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showExportWarning) {
        AlertDialog(
            onDismissRequest = { showExportWarning = false },
            title = { Text(stringResource(R.string.vault_export_warning_title)) },
            text = {
                Text(stringResource(R.string.vault_export_warning_text))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportWarning = false
                        exportLauncher.launch("nox-passwords.csv")
                    },
                ) { Text(stringResource(R.string.vault_export_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showExportWarning = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showNeverSaveDialog) {
        AlertDialog(
            onDismissRequest = { showNeverSaveDialog = false },
            title = { Text(stringResource(R.string.vault_never_save_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = newNeverDomain,
                    onValueChange = { newNeverDomain = it },
                    label = { Text(stringResource(R.string.vault_never_save_domain_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newNeverDomain.isNotBlank()) {
                            onAddNeverSaveDomain(newNeverDomain.trim().lowercase())
                            newNeverDomain = ""
                            showNeverSaveDialog = false
                        }
                    },
                ) { Text(stringResource(R.string.vault_never_save_add_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showNeverSaveDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color =
            if (selected) {
                colors.accentDeep
            } else {
                colors.softSurface
            },
        border =
            BorderStroke(
                1.dp,
                if (selected) {
                    colors.accentDeep
                } else {
                    colors.hairline
                },
            ),
        modifier = Modifier.height(44.dp).clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight =
                if (selected) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
            color =
                if (selected) {
                    Color.White
                } else {
                    colors.ink
                },
            modifier =
                Modifier
                    .fillMaxHeight()
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = 12.dp),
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
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.size(24.dp))
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Text(subtitle, fontSize = 12.sp, color = colors.muted, textAlign = TextAlign.Center)
        }
    }
}
