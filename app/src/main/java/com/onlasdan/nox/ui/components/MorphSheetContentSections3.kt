@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Customize context menu sheet content.
 */
@Composable
internal fun MorphSheetCustomizeContextMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizeContextMenuScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleItem = actions.onToggleContextMenuItem,
        onReset = actions.onResetContextMenuItems,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Proxy settings sheet content.
 */
@Composable
internal fun MorphSheetProxySettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ProxySettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onApplyProxy = actions.onApplyProxy,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * DNS settings sheet content.
 */
@Composable
internal fun MorphSheetDnsSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    DnsSettingsScreen(
        settings = state.settings,
        dnsTestState = state.dnsTestState,
        onBack = actions.onPopMorph,
        onApplyDns = actions.onApplyDns,
        onTestDns = actions.onTestDns,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Font settings sheet content.
 */
@Composable
internal fun MorphSheetFontSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    FontSettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onSelectFontFamily = actions.onSelectFontFamily,
        onUiFontScaleChange = actions.onUiFontScaleChange,
        onWebpageTextSizeChange = actions.onWebpageTextSizeChange,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Theme settings sheet content.
 */
@Composable
internal fun MorphSheetThemeSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ThemeSettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleNightMode = actions.onToggleNightMode,
        onToggleDynamicColor = actions.onToggleDynamicColor,
        onToggleBlurEffect = actions.onToggleBlurEffect,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * About sheet content.
 */
@Composable
internal fun MorphSheetAboutContent(actions: MorphSheetContentActions) {
    AboutScreen(
        onBack = actions.onPopMorph,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Header of a picker sheet.
 */
@Composable
private fun MorphSheetPickerHeader(
    sheet: NoxSheet,
    stackDepth: Int,
    onPopMorph: () -> Unit,
    onCollapseAll: () -> Unit,
) {
    NoxSheetPanelHeader(
        title = sheet.title,
        subtitle = sheet.subtitle,
        onBack =
            if (stackDepth > 1) {
                onPopMorph
            } else {
                null
            },
        onClose =
            if (stackDepth > 1) {
                onCollapseAll
            } else {
                onPopMorph
            },
    )
}

/**
 * Body of a picker sheet.
 */
@Composable
private fun ColumnScope.MorphSheetPickerBody(
    sheet: NoxSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
): Unit =
    NoxSheetContentBody(
        sheet = sheet,
        initialClearSelection = state.settings.clearDataSelection,
        onDismissTop = actions.onPopMorph,
        onConfirmPadam = actions.onConfirmPadam,
        onConfirmClearOnExit = actions.onConfirmClearOnExit,
        onPickUserAgent = actions.onPickUserAgent,
        onOpenCustomUserAgent = actions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = actions.onSaveCustomUserAgent,
        onPickSearchEngine = actions.onPickSearchEngine,
        onOpenCustomSearchEngine = actions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = actions.onSaveCustomSearchEngine,
        onPickHomepage = actions.onPickHomepage,
        onSaveCustomHomepageUrl = actions.onSaveCustomHomepageUrl,
        onPickDownloadManager = actions.onPickDownloadManager,
        onPickDownloadLocation = actions.onPickDownloadLocation,
        onPickVideoPlayer = actions.onPickVideoPlayer,
        onPickAdBlock = actions.onPickAdBlock,
        onPickTextSize = actions.onPickTextSize,
        onPickOrientation = actions.onPickOrientation,
        onPickLanguage = actions.onPickLanguage,
        onPickFont = actions.onPickFont,
    )

/**
 * Picker sheet content.
 */
@Composable
internal fun MorphSheetPickerContent(
    sheet: NoxSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MorphSheetPickerHeader(
            sheet = sheet,
            stackDepth = state.stackDepth,
            onPopMorph = actions.onPopMorph,
            onCollapseAll = actions.onCollapseAll,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            MorphSheetPickerBody(sheet = sheet, state = state, actions = actions)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
