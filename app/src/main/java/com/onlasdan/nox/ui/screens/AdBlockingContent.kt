package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Filter input state of the add-custom-filter row. */
internal data class AdBlockingFilterInput(
    val rule: String,
    val onRuleChange: (String) -> Unit,
)

/** Add-subscription dialog field values. */
internal data class AdBlockingSubFields(
    val name: String,
    val url: String,
)

/** Add-subscription dialog field values plus their change callback. */
internal data class AdBlockingSubDialogInput(
    val fields: AdBlockingSubFields,
    val onFieldsChange: (AdBlockingSubFields) -> Unit,
)

/** One preset subscription chip state. */
internal data class AdBlockingPreset(
    val name: String,
    val url: String,
    val alreadyAdded: Boolean,
    val isUpdatingFilters: Boolean,
)

/** Builds the outer modifier of the ad blocking screen. */
@Composable
private fun Modifier.adBlockingOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Arguments of [AdBlockingContentColumn]. */
private data class AdBlockingContentColumnArgs(
    val state: AdBlockingScreenState,
    val actions: AdBlockingScreenActions,
    val filterInput: AdBlockingFilterInput,
    val onShowAddSubDialog: () -> Unit,
    val onExportConfigClick: () -> Unit,
    val onImportConfigClick: () -> Unit,
)

/** Renders the body of the ad blocking screen. */
@Composable
internal fun AdBlockingContent(
    state: AdBlockingScreenState,
    actions: AdBlockingScreenActions,
    onShowAddSubDialog: () -> Unit,
    onExportConfigClick: () -> Unit = {},
    onImportConfigClick: () -> Unit = {},
) {
    var newFilterRule by remember { mutableStateOf("") }
    val filterInput = AdBlockingFilterInput(newFilterRule, { newFilterRule = it })
    Column(modifier = Modifier.adBlockingOuterModifier(state.inSheet)) {
        AdBlockingHeader(state, actions)
        AdBlockingContentColumn(
            AdBlockingContentColumnArgs(
                state = state,
                actions = actions,
                filterInput = filterInput,
                onShowAddSubDialog = onShowAddSubDialog,
                onExportConfigClick = onExportConfigClick,
                onImportConfigClick = onImportConfigClick,
            ),
        )
    }
}

/** Renders the scrollable column of the ad blocking screen. */
@Composable
private fun ColumnScope.AdBlockingContentColumn(args: AdBlockingContentColumnArgs) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { AdBlockingTopSections(args.state, args.actions) }
        item { AdBlockingCustomFiltersSection(args.state, args.actions, args.filterInput) }
        item {
            HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        }
        item { AdBlockingSubscriptionsHeader(args.state, args.onShowAddSubDialog) }
        item { AdBlockingPresetFlowRow(args.state, args.actions) }
        item { AdBlockingSubscriptionsList(args.state, args.actions) }
        item { AdBlockingDiagnosticsSection(args.state) }
        item { AdBlockingConfigSection(args.onExportConfigClick, args.onImportConfigClick) }
    }
}

/** Renders the header, interval, built-in and mark-as-ad rows of the ad blocking screen. */
@Composable
private fun AdBlockingTopSections(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdBlockingMasterCard(state, actions)
        AdBlockingFilterIntervalRow(state, actions)
        AdBlockingBuiltinRow(state, actions)
        AdBlockingMarkAsAdRow(actions)
        Spacer(modifier = Modifier.height(4.dp))
    }
}

/** Renders the header of the ad blocking screen. */
@Composable
private fun AdBlockingHeader(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    NoxAdaptiveHeader(
        inSheet = state.inSheet,
        title = stringResource(R.string.data_adblocking_title),
        onBack = actions.onBack,
        onCloseSheet = actions.onCloseSheet,
        content = {
            IconButton(
                onClick = actions.onUpdateAllSubscriptions,
                enabled = !state.isUpdatingFilters && state.subscriptions.isNotEmpty(),
            ) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.data_adblocking_refresh_filters),
                    tint = colors.ink,
                )
            }
        },
    )
}

/** Renders the master toggle card of the ad blocking screen. */
@Composable
private fun AdBlockingMasterCard(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentSoft.takeIf { state.settings.adBlockingEnabled } ?: colors.softSurface
    val borderColor = colors.accent.copy(alpha = 0.45f).takeIf { state.settings.adBlockingEnabled } ?: colors.hairline
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AdBlockingMasterHeader(state, actions)
            AdBlockingStatsRow(state)
        }
    }
}

/** Renders the independent filter auto-update interval row of the ad blocking screen. */
@Composable
private fun AdBlockingFilterIntervalRow(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val interval = state.settings.adFilterUpdateInterval
    val intervalRes = scriptsIntervalLabelRes(interval)
    val intervalLabel =
        if (intervalRes != null) {
            stringResource(intervalRes)
        } else {
            interval
        }
    NoxRowItem(
        title = stringResource(R.string.adblock_filter_interval_title),
        subtitle = stringResource(R.string.adblock_filter_interval_hint),
        value = intervalLabel,
        leadingIcon = Icons.Outlined.Refresh,
        onClick = actions.onCycleFilterUpdateInterval,
        modifier = Modifier.testTag("adblock_filter_interval_row"),
    )
}
