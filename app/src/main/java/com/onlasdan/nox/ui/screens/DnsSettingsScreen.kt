package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DnsStatusCard(state)
        DnsSectionLabel("PILIH PENYEDIA DNS", Modifier.padding(top = 4.dp))
        DnsProviderMode.entries.forEach { mode ->
            DnsProviderRow(state, mode)
        }
        DnsCustomSection(state)
        Spacer(modifier = Modifier.height(4.dp))
        DnsSectionLabel("UJI RESOLUSI DNS LANGSUNG")
        DnsTestSection(state)
        Spacer(modifier = Modifier.height(16.dp))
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
    Modifier
        .fillMaxSize()
        .then(
            if (inSheet) {
                Modifier
            } else {
                Modifier
                    .background(colors.background)
                    .navigationBarsPadding()
            },
        )
