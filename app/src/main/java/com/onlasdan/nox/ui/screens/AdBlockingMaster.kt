package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.components.switchToggle
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the icon, titles and toggle of the ad blocking master card. */
@Composable
internal fun AdBlockingMasterHeader(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .switchToggle(state.settings.adBlockingEnabled, actions.onToggleEnabled)
                .testTag("adblock_master_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = colors.accentLabel.takeIf { state.settings.adBlockingEnabled } ?: colors.muted,
            modifier = Modifier.size(24.dp),
        )
        AdBlockingMasterTitles(state)
        NoxToggleSwitch(
            checked = state.settings.adBlockingEnabled,
            onCheckedChange = null,
        )
    }
}

/** Renders the title and subtitle of the ad blocking master card. */
@Composable
private fun RowScope.AdBlockingMasterTitles(state: AdBlockingScreenState) {
    val colors = LocalNoxColors.current
    val titleRes =
        R.string.blocker_active_title.takeIf { state.settings.adBlockingEnabled } ?: R.string.blocker_inactive_title
    val count = state.activeRuleCount
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = stringResource(titleRes),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            text = pluralStringResource(R.plurals.blocker_interception_subtitle, count, count),
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the tab, session and total stat chips of the ad blocking screen. */
@Composable
internal fun AdBlockingStatsRow(state: AdBlockingScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BlockerStatChip(
            label = stringResource(R.string.blocker_stat_tab),
            value = state.activeTabBlockedCount.toString(),
            highlighted = state.settings.adBlockingEnabled && state.activeTabBlockedCount > 0,
            modifier = Modifier.weight(1f),
        )
        BlockerStatChip(
            label = stringResource(R.string.blocker_stat_session),
            value = state.blockedSessionCount.toString(),
            highlighted = state.settings.adBlockingEnabled && state.blockedSessionCount > 0,
            modifier = Modifier.weight(1f),
        )
        AdBlockingTotalChip(state)
    }
}

/** Renders the total blocked count chip of the ad blocking screen. */
@Composable
private fun RowScope.AdBlockingTotalChip(state: AdBlockingScreenState) {
    BlockerStatChip(
        label = stringResource(R.string.blocker_stat_total),
        value = state.totalAdsBlocked.toString(),
        highlighted = false,
        modifier = Modifier.weight(1f),
    )
}

/** Renders the built-in filters row of the ad blocking screen. */
@Composable
internal fun AdBlockingBuiltinRow(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val builtinRuleCount = AdBlockerEngine.BUILTIN_AD_HOSTS.size + AdBlockerEngine.BUILTIN_URL_PATTERNS.size
    NoxRowItem(
        title = stringResource(R.string.data_adblocking_builtin_title),
        subtitle =
            pluralStringResource(
                R.plurals.data_adblocking_builtin_subtitle,
                builtinRuleCount,
                builtinRuleCount,
            ),
        leadingIcon = Icons.Outlined.Block,
        showChevron = false,
        onClick = { actions.onToggleBuiltin() },
        toggleChecked = state.settings.adBlockBuiltinFilters,
        content = {
            NoxToggleSwitch(
                checked = state.settings.adBlockBuiltinFilters,
                onCheckedChange = null,
            )
        },
        modifier = Modifier.testTag("adblock_builtin_toggle"),
    )
}

/** Renders the mark-the-ad row of the ad blocking screen. */
@Composable
internal fun AdBlockingMarkAsAdRow(actions: AdBlockingScreenActions) {
    NoxRowItem(
        title = stringResource(R.string.data_adblocking_mark_as_ad_title),
        subtitle = stringResource(R.string.data_adblocking_mark_as_ad_subtitle),
        leadingIcon = Icons.Outlined.Edit,
        onClick = actions.onStartMarkAsAd,
        modifier = Modifier.testTag("adblock_mark_as_ad_row"),
    )
}

/** Renders the add-custom-filter row of the ad blocking screen. */
@Composable
internal fun AdBlockingAddRuleRow(filterInput: AdBlockingFilterInput, actions: AdBlockingScreenActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AdBlockingRuleInput(filterInput)
        AdBlockingAddRuleButton(filterInput, actions)
    }
}

/** Renders the custom-filter input of the ad blocking screen. */
@Composable
private fun RowScope.AdBlockingRuleInput(filterInput: AdBlockingFilterInput) {
    val colors = LocalNoxColors.current
    OutlinedTextField(
        value = filterInput.rule,
        onValueChange = filterInput.onRuleChange,
        placeholder = { Text(stringResource(R.string.adblock_rule_placeholder), fontSize = 12.sp) },
        singleLine = true,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = colors.ink),
        modifier = Modifier.weight(1f).testTag("adblock_custom_rule_input"),
    )
}

/** Renders the add-custom-filter button of the ad blocking screen. */
@Composable
private fun AdBlockingAddRuleButton(filterInput: AdBlockingFilterInput, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    Button(
        onClick = {
            if (filterInput.rule.isNotBlank()) {
                actions.onAddCustomFilter(filterInput.rule.trim())
                filterInput.onRuleChange("")
            }
        },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(48.dp).testTag("adblock_add_rule_button"),
    ) {
        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.adblock_add_rule))
    }
}
