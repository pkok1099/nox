package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [DnsSettingsScreen]. */
internal data class DnsSettingsScreenArgs(
    val settings: NoxSettings,
    val dnsTestState: DnsTestState,
    val onBack: () -> Unit,
    val onApplyDns: (DnsProviderMode, String) -> Unit,
    val onTestDns: (String, DnsProviderMode, String) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [DnsSettingsScreen]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DnsSettingsScreenImpl(args: DnsSettingsScreenArgs) {
    val selectedProviderState = remember(args.settings.dnsProvider) { mutableStateOf(args.settings.dnsProvider) }
    val customUrlState = remember(args.settings.customDohUrl) { mutableStateOf(args.settings.customDohUrl) }
    val testDomainState = remember { mutableStateOf("example.com") }
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    val isProxyBlockingDoh = args.settings.proxyEnabled && args.settings.proxyHost.isNotBlank()
    val state =
        DnsSettingsState(
            settings = args.settings,
            dnsTestState = args.dnsTestState,
            selectedProvider = selectedProviderState,
            customUrl = customUrlState,
            testDomain = testDomainState,
            isProxyBlockingDoh = isProxyBlockingDoh,
            onBack = args.onBack,
            onApplyDns = args.onApplyDns,
            onTestDns = args.onTestDns,
            inSheet = args.inSheet,
            onCloseSheet = args.onCloseSheet,
        )
    DnsSettingsContent(state)
}

/**
 * Displays the custom DoH endpoint section.
 */
@Composable
internal fun DnsCustomSection(state: DnsSettingsState) {
    AnimatedVisibility(visible = state.selectedProvider.value == DnsProviderMode.CUSTOM) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DnsCustomUrlField(state)
            DnsCustomApplyButton(state)
        }
    }
}

/**
 * Displays the custom DoH endpoint input field.
 */
@Composable
private fun DnsCustomUrlField(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    OutlinedTextField(
        value = state.customUrl.value,
        onValueChange = { state.customUrl.value = it },
        label = { Text(stringResource(R.string.prefs_dns_custom_endpoint_label)) },
        placeholder = { Text("https://dns.quad9.net/dns-query") },
        singleLine = true,
        colors = dnsTextFieldColors(colors),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("dns_custom_url_input"),
    )
}

/**
 * Displays the custom DoH apply button.
 */
@Composable
private fun DnsCustomApplyButton(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Button(
        onClick = { state.onApplyDns(DnsProviderMode.CUSTOM, state.customUrl.value) },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dns_custom_save_button"),
    ) {
        Text(stringResource(R.string.prefs_dns_custom_apply), fontWeight = FontWeight.Bold)
    }
}

/**
 * Displays the DNS test section.
 */
@Composable
internal fun DnsTestSection(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DnsTestRow(state)

            DnsTestResult(state)
        }
    }
}
