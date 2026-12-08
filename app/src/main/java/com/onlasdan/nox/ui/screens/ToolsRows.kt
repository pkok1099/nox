@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.isActive

/** Builds the outer modifier of the tools screen from its sheet state. */
@Composable
internal fun Modifier.toolsOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    val sheetModifier =
        if (inSheet) {
            Modifier
        } else {
            Modifier.background(colors.background).navigationBarsPadding()
        }
    return Modifier.fillMaxSize().then(sheetModifier)
}

/** Builds the centered scrollable content modifier of the tools screen. */
@Composable
internal fun ColumnScope.toolsContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

/** Renders the find, translate and view-source rows of the tools screen. */
@Composable
internal fun ToolsRowsA(
    settings: NoxSettings,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Find in page",
        leadingIcon = Icons.Outlined.Search,
        onClick = onFindInPage,
        modifier = Modifier.testTag("tool_find_in_page"),
    )
    NoxRowItem(
        title = "Translate",
        subtitle = "Terjemahkan halaman aktif",
        value = settings.translateTargetLang.uppercase(),
        leadingIcon = Icons.Outlined.Translate,
        onClick = ext.actions.onOpenTranslate,
        modifier = Modifier.testTag("tool_translate"),
    )
    NoxRowItem(
        title = "View source",
        leadingIcon = Icons.Outlined.Code,
        onClick = onViewSource,
        modifier = Modifier.testTag("tool_view_source"),
    )
}

/** Renders the read-aloud, reader-mode and show-images rows of the tools screen. */
@Composable
internal fun ToolsRowsB(
    settings: NoxSettings,
    onReaderMode: () -> Unit,
    onToggleShowImages: () -> Unit,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = TOGGLE_LABEL_READ_ALOUD,
        subtitle = readAloudSubtitle(ext.state.readAloudState.isActive),
        leadingIcon = Icons.AutoMirrored.Outlined.VolumeUp,
        onClick = ext.actions.onStartReadAloud,
        modifier = Modifier.testTag("tool_read_aloud"),
    )
    NoxRowItem(
        title = "Reader mode",
        leadingIcon = Icons.Outlined.Book,
        onClick = onReaderMode,
        modifier = Modifier.testTag("tool_reader_mode"),
    )
    NoxRowItem(
        title = TOGGLE_LABEL_SHOW_IMAGES,
        subtitle = showImagesSubtitle(settings.showImages),
        leadingIcon = Icons.Outlined.Image,
        showChevron = false,
        trailing = { ShowImagesToggle(settings.showImages, onToggleShowImages) },
        modifier = Modifier.testTag("tool_show_images"),
    )
}

/** Returns the subtitle of the read-aloud row. */
private fun readAloudSubtitle(isActive: Boolean): String =
    "Sedang membacakan…".takeIf { isActive } ?: "Bacakan artikel dengan TTS perangkat"

/** Returns the subtitle of the show-images row. */
private fun showImagesSubtitle(showImages: Boolean): String =
    "Gambar dimuat".takeIf { showImages } ?: "Gambar disembunyikan"

/** Renders the show-images toggle of the tools screen. */
@Composable
private fun ShowImagesToggle(checked: Boolean, onToggle: () -> Unit) {
    NoxToggleSwitch(checked = checked, onCheckedChange = { onToggle() })
}

/** Renders the resource-sniffer and network-log rows of the tools screen. */
@Composable
internal fun ToolsRowsC() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Resource sniffer",
        subtitle = "Deteksi video, audio, dan gambar",
        value = countValueOrNull(ext.state.sniffedResources.size),
        leadingIcon = Icons.Outlined.Layers,
        onClick = ext.actions.onOpenResourceSniffer,
        modifier = Modifier.testTag("tool_resource_sniffer"),
    )
    NoxRowItem(
        title = "Network log",
        subtitle = "Catatan permintaan jaringan & blokir iklan",
        value = countValueOrNull(ext.state.networkLogs.size),
        leadingIcon = Icons.Outlined.Terminal,
        onClick = ext.actions.onOpenNetworkLog,
        modifier = Modifier.testTag("tool_network_log"),
    )
}

/** Returns a count as text when it is positive, or null otherwise. */
internal fun countValueOrNull(count: Int): String? = count.takeIf { it > 0 }?.toString()
