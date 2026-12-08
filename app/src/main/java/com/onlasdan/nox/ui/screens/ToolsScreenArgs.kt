@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
    ) {
        ToolsRowsA(args.settings, args.onFindInPage, args.onViewSource)
        ToolsRowsB(args.settings, args.onReaderMode, args.onToggleShowImages)
        ToolsRowsC()
        ToolsRowsD(args.settings)
        ToolsRowsE()
        ToolsRowsF(args.settings, args.onOpenUserAgent, args.onOpenSiteConfig)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** Renders the scripts, ad-blocking and mark-as-ad rows of the tools screen. */
@Composable
private fun ToolsRowsD(settings: NoxSettings) {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Scripts",
        subtitle = scriptsSubtitle(settings.scriptsEnabled, ext.state.userScripts.count { it.enabled }),
        leadingIcon = Icons.Outlined.Code,
        onClick = ext.actions.onOpenScripts,
        modifier = Modifier.testTag("tool_scripts"),
    )
    ToolsAdBlockingRow(settings, ext)
    NoxRowItem(
        title = "Mark as ad",
        subtitle = "Pilih elemen di halaman untuk disembunyikan",
        leadingIcon = Icons.Outlined.Block,
        onClick = ext.actions.onStartMarkAsAd,
        modifier = Modifier.testTag("tool_mark_as_ad"),
    )
}

/** Returns the subtitle of the scripts row. */
private fun scriptsSubtitle(scriptsEnabled: Boolean, activeCount: Int): String =
    "$activeCount aktif".takeIf { scriptsEnabled } ?: "Nonaktif"

/** Renders the ad-blocking row of the tools screen. */
@Composable
private fun ToolsAdBlockingRow(settings: NoxSettings, ext: com.onlasdan.nox.ui.state.ExtendedFeaturesBundle) {
    NoxRowItem(
        title = TOGGLE_LABEL_AD_BLOCKING,
        subtitle = adBlockingSubtitle(settings.adBlockingEnabled, ext.state.blockedSessionCount),
        value = adBlockingValue(settings.adBlockingEnabled),
        leadingIcon = Icons.Outlined.Shield,
        onClick = ext.actions.onOpenAdBlocking,
        modifier = Modifier.testTag("tool_ad_blocking"),
    )
}

/** Returns the subtitle of the ad-blocking row. */
private fun adBlockingSubtitle(adBlockingEnabled: Boolean, blockedCount: Int): String =
    "$blockedCount diblokir sesi ini".takeIf { adBlockingEnabled } ?: "Nonaktif"

/** Returns the value of the ad-blocking row. */
private fun adBlockingValue(adBlockingEnabled: Boolean): String = "ON".takeIf { adBlockingEnabled } ?: "OFF"

/** Renders the save and saved-pages rows of the tools screen. */
@Composable
private fun ToolsRowsE() {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxRowItem(
        title = "Save",
        subtitle = "Simpan halaman untuk dibaca offline",
        leadingIcon = Icons.Outlined.Save,
        onClick = ext.actions.onSaveActivePageOffline,
        modifier = Modifier.testTag("tool_save_page"),
    )
    NoxRowItem(
        title = "Saved pages",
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
        title = "User-agent",
        value = settings.userAgentName,
        leadingIcon = Icons.Outlined.Language,
        onClick = onOpenUserAgent,
        modifier = Modifier.testTag("tool_user_agent"),
    )
    NoxRowItem(
        title = MENU_ITEM_SITE_CONFIGURATION,
        subtitle = "All sites & per-situs",
        leadingIcon = Icons.Outlined.Tune,
        onClick = onOpenSiteConfig,
        modifier = Modifier.testTag("tool_site_config"),
    )
}
