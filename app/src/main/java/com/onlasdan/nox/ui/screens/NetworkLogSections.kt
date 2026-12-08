package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.NetworkLogEntry
import java.text.SimpleDateFormat
import java.util.Locale

/** Renders the filter chips of the network log screen. */
@Composable
internal fun NetworkLogFilterRow(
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
internal fun NetworkLogListBody(filtered: List<NetworkLogEntry>, actions: NetworkLogActions) {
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
