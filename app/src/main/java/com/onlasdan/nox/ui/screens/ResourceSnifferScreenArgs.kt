package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [ResourceSnifferScreen]. */
internal data class ResourceSnifferScreenArgs(
    val resources: List<SniffedResource>,
    val onBack: () -> Unit,
    val onRescan: () -> Unit,
    val onCopyUrl: (String) -> Unit,
    val onDownloadResource: (SniffedResource) -> Unit,
    val onPlayExternal: (SniffedResource) -> Unit,
    val onClear: () -> Unit,
    val showPopupButton: Boolean = true,
    val onToggleShowPopupButton: (() -> Unit)? = null,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ResourceSnifferScreen]. */
@Composable
internal fun ResourceSnifferScreenImpl(args: ResourceSnifferScreenArgs) {
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    ResourceSnifferContent(
        resources = args.resources,
        actions =
            SnifferActions(
                onRescan = args.onRescan,
                resourceActions = SnifferResourceActions(args.onCopyUrl, args.onDownloadResource, args.onPlayExternal),
                onClear = args.onClear,
            ),
        chrome =
            SnifferChrome(
                inSheet = args.inSheet,
                onBack = args.onBack,
                onCloseSheet = args.onCloseSheet,
                showPopupButton = args.showPopupButton,
                onToggleShowPopupButton = args.onToggleShowPopupButton,
            ),
    )
}

/** Builds the outer modifier of an inspector screen from its sheet state. */
@Composable
internal fun Modifier.inspectorOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    val sheetModifier =
        if (inSheet) {
            Modifier
        } else {
            Modifier.background(colors.background).navigationBarsPadding()
        }
    return Modifier.fillMaxSize().then(sheetModifier)
}

/** Renders the body of the resource sniffer screen. */
@Composable
private fun ResourceSnifferContent(
    resources: List<SniffedResource>,
    actions: SnifferActions,
    chrome: SnifferChrome,
) {
    var selectedCategory by remember { mutableStateOf<SniffedCategory?>(null) }
    val filtered = rememberFilteredResources(resources, selectedCategory)
    Column(modifier = Modifier.inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Resource sniffer (${resources.size})",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            content = { SnifferHeaderTrailing(resources.isNotEmpty(), actions.onRescan, actions.onClear) },
        )
        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
        ) {
            if (chrome.onToggleShowPopupButton != null) {
                SnifferPopupToggleRow(chrome.showPopupButton, chrome.onToggleShowPopupButton)
            }
            SnifferFilterRow(resources, selectedCategory) { selectedCategory = it }
            SnifferListBody(filtered, actions.resourceActions)
        }
    }
}

/** Remembers the resources filtered by the selected category. */
@Composable
private fun rememberFilteredResources(
    resources: List<SniffedResource>,
    selectedCategory: SniffedCategory?,
): List<SniffedResource> =
    remember(resources, selectedCategory) {
        resources.filter { selectedCategory == null || it.category == selectedCategory }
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
        content = {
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
