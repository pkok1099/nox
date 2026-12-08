package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.theme.LocalNoxColors
import java.text.SimpleDateFormat
import java.util.Locale

/** Arguments of [NetworkLogScreen]. */
internal data class NetworkLogScreenArgs(
    val entries: List<NetworkLogEntry>,
    val onBack: () -> Unit,
    val onCopyUrl: (String) -> Unit,
    val onBlockDomain: (String) -> Unit,
    val onClear: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [NetworkLogScreen]. */
@Composable
internal fun NetworkLogScreenImpl(args: NetworkLogScreenArgs) {
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    NetworkLogContent(
        entries = args.entries,
        actions = NetworkLogActions(args.onCopyUrl, args.onBlockDomain, args.onClear),
        chrome = ScreenChrome(args.inSheet, args.onBack, args.onCloseSheet),
    )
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
    Column(modifier = Modifier.inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Network log (${entries.size})",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            content = { NetworkLogHeaderTrailing(entries.isNotEmpty(), actions.onClear) },
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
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
