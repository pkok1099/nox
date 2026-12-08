@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme

/**
 * Outer modifier of a settings screen: full size, with background only outside a sheet.
 */
private fun Modifier.settingsScreenOuterModifier(inSheet: Boolean, background: Color): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(background)
                    .navigationBarsPadding()
            },
        )

/**
 * Shared scaffold of the settings screens: back handling, header, scrollable content.
 */
@Composable
internal fun SettingsScreenScaffold(
    inSheet: Boolean = false,
    title: String,
    onBack: () -> Unit,
    onCloseSheet: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }
    Column(modifier = Modifier.settingsScreenOuterModifier(inSheet, colors.background)) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = title,
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )
        SettingsScreenScaffoldContent(content)
    }
}

/** Renders the scrollable content column of the settings scaffold. */
@Composable
private fun ColumnScope.SettingsScreenScaffoldContent(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
    ) {
        content()
    }
}

/**
 * On/off label for a boolean site config value.
 */
internal fun onOffLabel(checked: Boolean): String =
    if (checked) {
        "On"
    } else {
        "Off"
    }

/**
 * Allowed/blocked label for a boolean site config value.
 */
internal fun allowedLabel(checked: Boolean): String =
    if (checked) {
        PERMISSION_LABEL_ALLOWED
    } else {
        PERMISSION_LABEL_BLOCKED
    }

/**
 * Next value when cycling a string through a list of modes.
 */
internal fun nextMode(current: String, modes: List<String>): String = modes[(modes.indexOf(current) + 1) % modes.size]

/**
 * Displays the settings panel content.
 */
@Composable
public fun SettingsPanelContent(
    state: SettingsScreenState,
    actions: SettingsScreenActions,
    showBackButton: Boolean,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    SettingsPanelContentImpl(
        SettingsPanelContentArgs(
            state = state,
            actions = actions,
            showBackButton = showBackButton,
            onBack = onBack,
            modifier = modifier,
        ),
    )
}

/** Arguments of [SettingsPanelContent]. */
internal data class SettingsPanelContentArgs(
    val state: SettingsScreenState,
    val actions: SettingsScreenActions,
    val showBackButton: Boolean,
    val onBack: () -> Unit,
    val modifier: Modifier = Modifier,
)

/** Implementation of [SettingsPanelContent]. */
@Composable
internal fun SettingsPanelContentImpl(args: SettingsPanelContentArgs) {
    Column(modifier = args.modifier.fillMaxSize()) {
        SettingsPanelHeader(showBackButton = args.showBackButton, onBack = args.onBack)

        SettingsPanelBody(
            state = args.state,
            actions = args.actions,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
        )
    }
}

internal data class SettingEntry(
    /**
     * The id of the setting entry.
     */
    val id: String,
    /**
     * The section of the setting entry.
     */
    val section: String = "",
    /**
     * The icon of the setting entry.
     */
    val icon: ImageVector,
    /**
     * The title of the setting entry.
     */
    val title: String,
    /**
     * The value of the setting entry.
     */
    val value: String? = null,
    /**
     * The subtitle of the setting entry.
     */
    val subtitle: String? = null,
    /**
     * The keywords of the setting entry.
     */
    val keywords: String = "",
    /**
     * The test tag of the setting entry.
     */
    val testTag: String,
    /**
     * The on click of the setting entry.
     */
    val onClick: (() -> Unit)? = null,
    /**
     * The toggle checked of the setting entry.
     */
    val toggleChecked: Boolean? = null,
    /**
     * The on toggle of the setting entry.
     */
    val onToggle: (() -> Unit)? = null,
)

@Composable
internal fun SettingsPanelBody(
    state: SettingsScreenState,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val panelActions = settingsPanelActions(actions = actions)
    val entries =
        preferenceThemeEntries(state.settings, panelActions.preference) +
            preferenceDataEntries(state.settings, panelActions.preference, panelActions.storage) +
            storageCacheEntries(state.settings, state.cacheSizeMb, panelActions.storage) +
            storageSecurityEntries(state.settings, panelActions.storage) +
            browserSearchEntries(state.settings, panelActions.browser) +
            browserCustomizeEntries(state.settings, panelActions.interfaceActions) +
            browserMenuEntries(state.settings, panelActions.interfaceActions) +
            systemDownloadEntries(state.settings, panelActions.system) +
            systemGeneralEntries(state.settings, panelActions.systemMore) +
            aboutEntries(panelActions.systemMore)
    val filtered = rememberFilteredEntries(entries = entries, query = query)
    val groupedSections = rememberGroupedSections(filtered = filtered, query = query)
    NoxStandardMotionTheme {
        Column(modifier = modifier) {
            val searchState = SettingsSearchState(query = query, filtered = filtered, entries = entries)
            SettingsSearchField(state = searchState, onQueryChange = { query = it })
            SettingsEntriesList(filtered = filtered, groupedSections = groupedSections)
        }
    }
}
