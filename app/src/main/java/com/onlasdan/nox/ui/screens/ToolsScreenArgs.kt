@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem

/** Arguments of [ToolsScreen]. */
internal data class ToolsScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onFindInPage: () -> Unit,
    val onViewSource: () -> Unit,
    val onReaderMode: () -> Unit,
    val onToggleShowImages: () -> Unit,
    val onOpenUserAgent: () -> Unit,
    val onOpenSiteConfig: () -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ToolsScreen]. */
@Composable
internal fun ToolsScreenImpl(args: ToolsScreenArgs) {
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    Column(modifier = Modifier.toolsOuterModifier(args.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = args.inSheet,
            title = stringResource(R.string.tools_title),
            onBack = args.onBack,
            onCloseSheet = args.onCloseSheet,
        )
        ToolsBodyColumn(args)
    }
}

/** Renders the scrollable body column of the tools screen. */
@Composable
private fun ColumnScope.ToolsBodyColumn(args: ToolsScreenArgs) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item { ToolsRowsA(args.settings, args.onFindInPage, args.onViewSource) }
        item { ToolsRowsB(args.settings, args.onReaderMode, args.onToggleShowImages) }
        item { ToolsRowsC() }
        item { ToolsRowsD(args.settings) }
        item { ToolsRowsE() }
        item { ToolsRowsF(args.settings, args.onOpenUserAgent, args.onOpenSiteConfig) }
    }
}

/** Renders the scripts, ad-blocking and mark-as-ad rows of the tools screen. */
@Composable
private fun ToolsRowsD(settings: NoxSettings) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = stringResource(R.string.data_scripts_title),
        subtitle = scriptsSubtitle(settings.scriptsEnabled, ext.state.userScripts.count { it.enabled }),
        leadingIcon = Icons.Outlined.Code,
        onClick = ext.actions.onOpenScripts,
        modifier = Modifier.testTag("tool_scripts"),
    )
    ToolsAdBlockingRow(settings, ext)
    NoxRowItem(
        title = stringResource(R.string.data_tools_mark_as_ad),
        subtitle = stringResource(R.string.data_tools_mark_as_ad_subtitle),
        leadingIcon = Icons.Outlined.Block,
        onClick = ext.actions.onStartMarkAsAd,
        modifier = Modifier.testTag("tool_mark_as_ad"),
    )
}

/** Returns the subtitle of the scripts row. */
@Composable
private fun scriptsSubtitle(scriptsEnabled: Boolean, activeCount: Int): String =
    if (scriptsEnabled) {
        pluralStringResource(R.plurals.data_tools_scripts_active, activeCount, activeCount)
    } else {
        stringResource(R.string.data_status_inactive)
    }

/** Renders the ad-blocking row of the tools screen. */
@Composable
private fun ToolsAdBlockingRow(settings: NoxSettings, ext: com.onlasdan.nox.ui.state.ExtendedFeaturesBundle) {
    NoxRowItem(
        title = stringResource(R.string.data_adblocking_title),
        subtitle = adBlockingSubtitle(settings.adBlockingEnabled, ext.state.blockedSessionCount),
        value = adBlockingValue(settings.adBlockingEnabled),
        leadingIcon = Icons.Outlined.Shield,
        onClick = ext.actions.onOpenAdBlocking,
        modifier = Modifier.testTag("tool_ad_blocking"),
    )
}

/** Returns the subtitle of the ad-blocking row. */
@Composable
private fun adBlockingSubtitle(adBlockingEnabled: Boolean, blockedCount: Int): String =
    if (adBlockingEnabled) {
        pluralStringResource(R.plurals.data_tools_adblocking_blocked, blockedCount, blockedCount)
    } else {
        stringResource(R.string.data_status_inactive)
    }

/** Returns the value of the ad-blocking row. */
@Composable
private fun adBlockingValue(adBlockingEnabled: Boolean): String =
    if (adBlockingEnabled) {
        stringResource(R.string.tabs_active_badge)
    } else {
        stringResource(R.string.data_status_inactive)
    }

/** Renders the save and saved-pages rows of the tools screen. */
@Composable
private fun ToolsRowsE() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = stringResource(R.string.action_save),
        subtitle = stringResource(R.string.data_tools_save_subtitle),
        leadingIcon = Icons.Outlined.Save,
        onClick = ext.actions.onSaveActivePageOffline,
        modifier = Modifier.testTag("tool_save_page"),
    )
    NoxRowItem(
        title = stringResource(R.string.data_saved_pages_title),
        value = countValueOrNull(ext.state.savedPages.size),
        leadingIcon = Icons.Outlined.Bookmarks,
        onClick = ext.actions.onOpenSavedPages,
        modifier = Modifier.testTag("tool_saved_pages"),
    )
}

/** Renders the user-agent and site-configuration rows of the tools screen. */
@Composable
private fun ToolsRowsF(
    settings: NoxSettings,
    onOpenUserAgent: () -> Unit,
    onOpenSiteConfig: () -> Unit,
) {
    NoxRowItem(
        title = stringResource(R.string.data_tools_user_agent),
        value = settings.userAgentName,
        leadingIcon = Icons.Outlined.Language,
        onClick = onOpenUserAgent,
        modifier = Modifier.testTag("tool_user_agent"),
    )
    NoxRowItem(
        title = stringResource(R.string.site_config_title),
        subtitle = stringResource(R.string.data_tools_site_config_subtitle),
        leadingIcon = Icons.Outlined.Tune,
        onClick = onOpenSiteConfig,
        modifier = Modifier.testTag("tool_site_config"),
    )
}
