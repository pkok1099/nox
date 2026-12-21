package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

private const val BUILTIN_SOURCE_ID = "builtin"

/** Renders the lightweight ad blocking diagnostics: rule sources and the last block. */
@Composable
internal fun AdBlockingDiagnosticsSection(state: AdBlockingScreenState) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("adblock_diagnostics_section"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AdBlockDiagnosticsHeader(activeRuleCount = state.activeRuleCount)
        AdBlockRuleSourceRows(state = state)
        AdBlockLastBlockedRow(hit = state.lastBlocked)
    }
}

/** Renders the diagnostics title and the total active rule count. */
@Composable
private fun AdBlockDiagnosticsHeader(activeRuleCount: Int) {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.adblock_diagnostics_title),
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
        fontWeight = FontWeight.SemiBold,
    )
    Text(
        text = stringResource(R.string.adblock_diagnostics_active_rules, activeRuleCount),
        fontSize = 12.sp,
        color = colors.muted,
    )
}

/** Renders every diagnostic rule source with its count and enabled state. */
@Composable
private fun AdBlockRuleSourceRows(state: AdBlockingScreenState) {
    val builtinName = stringResource(R.string.adblock_diagnostics_builtin_source)
    val builtinRuleCount = AdBlockerEngine.BUILTIN_AD_HOSTS.size + AdBlockerEngine.BUILTIN_URL_PATTERNS.size
    val sources =
        remember(builtinName, builtinRuleCount, state.settings.adBlockBuiltinFilters, state.subscriptions) {
            buildAdBlockRuleSources(
                builtin =
                    AdBlockRuleSource(
                        id = BUILTIN_SOURCE_ID,
                        name = builtinName,
                        ruleCount = builtinRuleCount,
                        enabled = state.settings.adBlockBuiltinFilters,
                    ),
                subscriptions = state.subscriptions,
            )
        }
    sources.forEach { source -> AdBlockRuleSourceRow(source = source) }
}

/** Renders one diagnostic rule source. */
@Composable
private fun AdBlockRuleSourceRow(source: AdBlockRuleSource) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag("adblock_diagnostics_source_${source.id}"),
    ) {
        Text(
            text = source.name,
            fontSize = 13.sp,
            color = colors.ink,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        AdBlockRuleSourceMeta(source = source)
    }
}

/** Renders the rule count and enabled state of one diagnostic source. */
@Composable
private fun AdBlockRuleSourceMeta(source: AdBlockRuleSource) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdBlockRuleCount(ruleCount = source.ruleCount)
        AdBlockStatusLabel(enabled = source.enabled)
    }
}

/** Renders the localized rule count of one diagnostic source. */
@Composable
private fun AdBlockRuleCount(ruleCount: Int) {
    Text(
        text =
            pluralStringResource(
                R.plurals.adblock_diagnostics_rule_count,
                ruleCount,
                ruleCount,
            ),
        fontSize = 12.sp,
        color = LocalNoxColors.current.muted,
    )
}

/** Renders the localized enabled/disabled label of one diagnostic source. */
@Composable
private fun AdBlockStatusLabel(enabled: Boolean) {
    val colors = LocalNoxColors.current
    val statusRes =
        if (enabled) {
            R.string.tabs_active_badge
        } else {
            R.string.browser_option_disabled
        }
    Text(
        text = stringResource(statusRes),
        fontSize = 12.sp,
        color =
            if (enabled) {
                colors.accentLabel
            } else {
                colors.muted
            },
    )
}

/** Renders the last blocked request of the current session, or an honest empty state. */
@Composable
private fun AdBlockLastBlockedRow(hit: AdBlockLastHit?) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.adblock_diagnostics_last_blocked_title),
            fontSize = 12.sp,
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
        if (hit == null) {
            Text(
                text = stringResource(R.string.adblock_diagnostics_last_blocked_empty),
                fontSize = 12.sp,
                color = colors.muted,
                modifier = Modifier.testTag("adblock_diagnostics_last_blocked_empty"),
            )
        } else {
            AdBlockLastBlockedValue(hit = hit)
        }
    }
}

/** Renders the safe target and time of the last blocked request. */
@Composable
private fun AdBlockLastBlockedValue(hit: AdBlockLastHit) {
    val colors = LocalNoxColors.current
    Text(
        text = hit.target.ifBlank { stringResource(R.string.adblock_diagnostics_unknown_target) },
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("adblock_diagnostics_last_blocked_target"),
    )
    if (hit.timestamp > 0L) {
        Text(text = formatTimestamp(hit.timestamp), fontSize = 12.sp, color = colors.muted)
    }
}
