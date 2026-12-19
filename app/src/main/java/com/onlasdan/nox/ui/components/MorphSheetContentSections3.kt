@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.sheetSubtitleRes
import com.onlasdan.nox.ui.state.sheetTitleRes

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
    actions: MorphSheetContentActions,
) {
    val subtitleRes = sheetSubtitleRes(sheet = sheet)
    NoxSheetPanelHeader(
        title = stringResource(sheetTitleRes(sheet = sheet)),
        subtitle = subtitleRes?.let { resource -> stringResource(resource) },
        onBack =
            if (stackDepth > 1) {
                actions.onPopMorph
            } else {
                null
            },
        onClose =
            if (stackDepth > 1) {
                actions.onCollapseAll
            } else {
                actions.onPopMorph
            },
    )
}

/**
 * Body of a picker sheet.
 */
@Composable
private fun MorphSheetPickerBody(
    sheet: NoxSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
): Unit =
    NoxSheetContentBody(
        sheet = sheet,
        initialClearSelection = state.settings.clearDataSelection,
        callbacks =
            with(actions) {
                SheetContentCallbacks(
                    confirm = SheetConfirmCallbacks(onPopMorph, onConfirmPadam, onConfirmClearOnExit),
                    userAgent = SheetUserAgentCallbacks(onPickUserAgent, onOpenCustomUserAgent, onSaveCustomUserAgent),
                    searchEngine = SheetSearchEngineCallbacks(onPickSearchEngine, onOpenCustomSearchEngine),
                    inputs = SheetInputCallbacks(onSaveCustomSearchEngine, onSaveCustomHomepageUrl, onPickHomepage),
                    options =
                        SheetOptionCallbacks(
                            onPickDownloadLocation,
                            onPickVideoPlayer,
                            onPickAdBlock,
                            onPickTextSize,
                        ),
                    display = SheetDisplayCallbacks(onPickOrientation, onPickLanguage, onPickFont),
                )
            },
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
            actions = actions,
        )
        StagedSheetBody(key = sheet, modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                item {
                    MorphSheetPickerBody(sheet = sheet, state = state, actions = actions)
                }
            }
        }
    }
}
