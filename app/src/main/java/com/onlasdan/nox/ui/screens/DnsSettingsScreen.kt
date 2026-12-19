package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the dns settings screen.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun DnsSettingsScreen(
    settings: NoxSettings,
    dnsTestState: DnsTestState,
    onBack: () -> Unit,
    onApplyDns: (DnsProviderMode, String) -> Unit = { _, _ -> },
    onTestDns: (String, DnsProviderMode, String) -> Unit = { _, _, _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    DnsSettingsScreenImpl(
        DnsSettingsScreenArgs(
            settings = settings,
            dnsTestState = dnsTestState,
            onBack = onBack,
            onApplyDns = onApplyDns,
            onTestDns = onTestDns,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/**
 * State shared by the DNS settings sections.
 */
internal data class DnsSettingsState(
    val settings: NoxSettings,
    val dnsTestState: DnsTestState,
    val selectedProvider: MutableState<DnsProviderMode>,
    val customUrl: MutableState<String>,
    val testDomain: MutableState<String>,
    val isProxyBlockingDoh: Boolean,
    val onBack: () -> Unit,
    val onApplyDns: (DnsProviderMode, String) -> Unit,
    val onTestDns: (String, DnsProviderMode, String) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the DNS settings content.
 */
@Composable
internal fun DnsSettingsContent(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.dnsSettingsColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.dns_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        DnsSettingsSections(state)
    }
}

/**
 * Displays the DNS settings sections.
 */
@Composable
private fun ColumnScope.DnsSettingsSections(state: DnsSettingsState) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item { DnsStatusCard(state) }
        item { DnsSectionLabel(stringResource(R.string.prefs_dns_section_choose), Modifier.padding(top = 4.dp)) }
        items(DnsProviderMode.entries) { mode ->
            DnsProviderRow(state, mode)
        }
        item { DnsCustomSection(state) }
        item { Spacer(modifier = Modifier.height(4.dp)) }
        item { DnsSectionLabel(stringResource(R.string.prefs_dns_section_test)) }
        item { DnsTestSection(state) }
    }
}

/**
 * Displays a DNS settings section label.
 */
@Composable
private fun DnsSectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = LocalNoxColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = colors.accentLabel,
        letterSpacing = 0.8.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

/**
 * Builds the DNS settings outer column modifier.
 */
private fun Modifier.dnsSettingsColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
    if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
