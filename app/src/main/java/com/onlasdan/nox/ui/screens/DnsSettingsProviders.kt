package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays one DNS provider row.
 */
@Composable
internal fun DnsProviderRow(state: DnsSettingsState, mode: DnsProviderMode) {
    val colors = LocalNoxColors.current
    val isSelected = state.selectedProvider.value == mode
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .clickable { dnsSelectProvider(state, mode) }
                .testTag("dns_provider_${mode.id}"),
        shape = RoundedCornerShape(4.dp),
        color = dnsProviderRowColor(isSelected, colors),
        border = dnsProviderRowBorder(isSelected, colors),
    ) {
        DnsProviderRowContent(state, mode, isSelected)
    }
}

/**
 * Displays the content of one DNS provider row.
 */
@Composable
private fun DnsProviderRowContent(
    state: DnsSettingsState,
    mode: DnsProviderMode,
    isSelected: Boolean,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DnsProviderRadio(isSelected)
        Spacer(modifier = Modifier.width(4.dp))
        DnsProviderRowTexts(mode, isSelected)
        if (state.settings.dnsProvider == mode && mode != DnsProviderMode.SYSTEM) {
            DnsProviderActiveIcon()
        }
    }
}

/**
 * Displays the texts of one DNS provider row.
 */
@Composable
private fun RowScope.DnsProviderRowTexts(mode: DnsProviderMode, isSelected: Boolean) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = stringResource(SettingsOptionLabels.dnsProvider(mode)),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight =
                if (isSelected) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
            color = colors.ink,
        )
        Text(
            text = stringResource(SettingsOptionLabels.dnsProviderDescription(mode)),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/**
 * Displays the radio button of one DNS provider row.
 */
@Composable
private fun DnsProviderRadio(isSelected: Boolean) {
    val colors = LocalNoxColors.current
    RadioButton(
        selected = isSelected,
        onClick = null,
        colors =
            RadioButtonDefaults.colors(
                selectedColor = colors.accentLabel,
                unselectedColor = colors.muted,
            ),
    )
}

/**
 * Displays the active marker of one DNS provider row.
 */
@Composable
private fun DnsProviderActiveIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.CheckCircle,
        contentDescription = stringResource(R.string.tabs_active_badge),
        tint = colors.accentLabel,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Returns the DNS provider row color for the given selection state.
 */
private fun dnsProviderRowColor(isSelected: Boolean, colors: NoxColors): Color =
    if (isSelected) {
        colors.accentSoft
    } else {
        colors.surface
    }

/**
 * Returns the DNS provider row border for the given selection state.
 */
private fun dnsProviderRowBorder(isSelected: Boolean, colors: NoxColors): BorderStroke =
    BorderStroke(
        1.dp,
        if (isSelected) {
            colors.accent
        } else {
            colors.hairline
        },
    )

/**
 * Selects the given DNS provider, applying it immediately unless it is custom.
 */
private fun dnsSelectProvider(state: DnsSettingsState, mode: DnsProviderMode) {
    state.selectedProvider.value = mode
    if (mode != DnsProviderMode.CUSTOM) {
        state.onApplyDns(mode, state.customUrl.value)
    }
}
