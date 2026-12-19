package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the active DNS status card.
 */
@Composable
internal fun DnsStatusCard(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    val isDohActive = state.settings.dnsProvider != DnsProviderMode.SYSTEM && !state.isProxyBlockingDoh
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = dnsStatusCardColor(isDohActive, colors),
        border = dnsStatusCardBorder(isDohActive, colors),
    ) {
        DnsStatusCardRow(state)
    }
}

/**
 * Displays the active DNS status card row.
 */
@Composable
private fun DnsStatusCardRow(state: DnsSettingsState) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DnsStatusCardIcon(state)
        DnsStatusCardTexts(state)
    }
}

/**
 * Displays the active DNS status card title and subtitle.
 */
@Composable
private fun RowScope.DnsStatusCardTexts(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text =
                dnsStatusTitle(state.settings, state.isProxyBlockingDoh),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text =
                dnsStatusSubtitle(state.settings, state.isProxyBlockingDoh),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 12.sp,
            color = colors.muted,
            maxLines = 2,
        )
    }
}

/**
 * Displays the active DNS status card icon.
 */
@Composable
private fun DnsStatusCardIcon(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    val isDohActive = state.settings.dnsProvider != DnsProviderMode.SYSTEM && !state.isProxyBlockingDoh
    Icon(
        imageVector =
            if (state.settings.dnsProvider != DnsProviderMode.SYSTEM) {
                Icons.Outlined.Lock
            } else {
                Icons.Outlined.Dns
            },
        contentDescription = null,
        tint =
            if (isDohActive) {
                colors.accentLabel
            } else {
                colors.muted
            },
        modifier = Modifier.size(24.dp),
    )
}

/**
 * Returns the active DNS status title for the given settings.
 */
@Composable
private fun dnsStatusTitle(settings: NoxSettings, isProxyBlockingDoh: Boolean): String =
    when {
        isProxyBlockingDoh -> {
            stringResource(R.string.prefs_dns_status_proxy_title)
        }

        settings.dnsProvider == DnsProviderMode.SYSTEM -> {
            stringResource(R.string.prefs_dns_status_system_title)
        }

        else -> {
            stringResource(
                R.string.prefs_dns_status_doh_title,
                stringResource(SettingsOptionLabels.dnsProvider(settings.dnsProvider)),
            )
        }
    }

/**
 * Returns the active DNS status subtitle for the given settings.
 */
@Composable
private fun dnsStatusSubtitle(settings: NoxSettings, isProxyBlockingDoh: Boolean): String =
    when {
        isProxyBlockingDoh -> {
            stringResource(R.string.prefs_dns_status_proxy_subtitle)
        }

        settings.dnsProvider == DnsProviderMode.SYSTEM -> {
            stringResource(R.string.prefs_dns_status_system_subtitle)
        }

        else -> {
            dnsStatusActiveEndpoint(settings).ifBlank { stringResource(R.string.prefs_dns_status_waiting) }
        }
    }

/**
 * Returns the active DoH endpoint for the given settings.
 */
private fun dnsStatusActiveEndpoint(settings: NoxSettings): String =
    settings.dnsProvider.resolveEndpoint(settings.customDohUrl)

/**
 * Returns the active DNS status card color for the given DoH state.
 */
private fun dnsStatusCardColor(isDohActive: Boolean, colors: NoxColors): Color =
    if (isDohActive) {
        colors.accentSoft
    } else {
        colors.softSurface
    }

/**
 * Returns the active DNS status card border for the given DoH state.
 */
private fun dnsStatusCardBorder(isDohActive: Boolean, colors: NoxColors): BorderStroke =
    BorderStroke(
        1.dp,
        if (isDohActive) {
            colors.accent.copy(alpha = 0.5f)
        } else {
            colors.hairline
        },
    )
