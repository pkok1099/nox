@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlinx.coroutines.isActive

/** Builds the outer modifier of the tools screen from its sheet state. */
@Composable
internal fun Modifier.toolsOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Renders the find, translate and view-source rows of the tools screen. */
@Composable
internal fun ToolsRowsA(
    settings: NoxSettings,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = stringResource(R.string.find_in_page_hint),
        leadingIcon = Icons.Outlined.Search,
        onClick = onFindInPage,
        modifier = Modifier.testTag("tool_find_in_page"),
    )
    NoxRowItem(
        title = stringResource(R.string.data_tools_translate),
        subtitle = stringResource(R.string.data_tools_translate_subtitle),
        value = settings.translateTargetLang.uppercase(),
        leadingIcon = Icons.Outlined.Translate,
        onClick = ext.actions.onOpenTranslate,
        modifier = Modifier.testTag("tool_translate"),
    )
    NoxRowItem(
        title = stringResource(R.string.data_tools_view_source),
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
        title = stringResource(R.string.browser_menu_read_aloud),
        subtitle = readAloudSubtitle(ext.state.readAloudState.isActive),
        leadingIcon = Icons.AutoMirrored.Outlined.VolumeUp,
        onClick = ext.actions.onStartReadAloud,
        modifier = Modifier.testTag("tool_read_aloud"),
    )
    NoxRowItem(
        title = stringResource(R.string.reader_mode_badge),
        leadingIcon = Icons.Outlined.Book,
        onClick = onReaderMode,
        modifier = Modifier.testTag("tool_reader_mode"),
    )
    ShowImagesRow(settings.showImages, onToggleShowImages)
}

/** Renders the show-images toggle row of the tools screen. */
@Composable
private fun ShowImagesRow(showImages: Boolean, onToggleShowImages: () -> Unit) {
    NoxRowItem(
        title = stringResource(R.string.browser_menu_show_images),
        subtitle = showImagesSubtitle(showImages),
        leadingIcon = Icons.Outlined.Image,
        showChevron = false,
        onClick = onToggleShowImages,
        toggleChecked = showImages,
        content = { NoxToggleSwitch(checked = showImages, onCheckedChange = null) },
        modifier = Modifier.testTag("tool_show_images"),
    )
}

/** Returns the subtitle of the read-aloud row. */
@Composable
private fun readAloudSubtitle(isActive: Boolean): String =
    stringResource(
        R.string.data_tools_read_aloud_active.takeIf { isActive }
            ?: R.string.data_tools_read_aloud_subtitle,
    )

/** Returns the subtitle of the show-images row. */
@Composable
private fun showImagesSubtitle(showImages: Boolean): String =
    stringResource(
        R.string.data_tools_show_images_on.takeIf { showImages }
            ?: R.string.data_tools_show_images_off,
    )

/** Renders the resource-sniffer and network-log rows of the tools screen. */
@Composable
internal fun ToolsRowsC() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = stringResource(R.string.data_tools_resource_sniffer),
        subtitle = stringResource(R.string.data_tools_resource_sniffer_subtitle),
        value = countValueOrNull(ext.state.sniffedResources.size),
        leadingIcon = Icons.Outlined.Layers,
        onClick = ext.actions.onOpenResourceSniffer,
        modifier = Modifier.testTag("tool_resource_sniffer"),
    )
    NoxRowItem(
        title = stringResource(R.string.data_tools_network_log),
        subtitle = stringResource(R.string.data_tools_network_log_subtitle),
        value = countValueOrNull(ext.state.networkLogs.size),
        leadingIcon = Icons.Outlined.Terminal,
        onClick = ext.actions.onOpenNetworkLog,
        modifier = Modifier.testTag("tool_network_log"),
    )
}

/** Returns a count as text when it is positive, or null otherwise. */
internal fun countValueOrNull(count: Int): String? = count.takeIf { it > 0 }?.toString()
