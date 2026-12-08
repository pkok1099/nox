package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.theme.JetBrainsMono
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
    onApplyDns: (DnsProviderMode, String) -> Unit,
    onTestDns: (String, DnsProviderMode, String) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val selectedProviderState = remember(settings.dnsProvider) { mutableStateOf(settings.dnsProvider) }
    val customUrlState = remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
    val testDomainState = remember { mutableStateOf("example.com") }
    if (!inSheet) {
        BackHandler { onBack() }
    }
    val isProxyBlockingDoh = settings.proxyEnabled && settings.proxyHost.isNotBlank()
    val state =
        DnsSettingsState(
            settings = settings,
            dnsTestState = dnsTestState,
            selectedProvider = selectedProviderState,
            customUrl = customUrlState,
            testDomain = testDomainState,
            isProxyBlockingDoh = isProxyBlockingDoh,
            onBack = onBack,
            onApplyDns = onApplyDns,
            onTestDns = onTestDns,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        )
    DnsSettingsContent(state)
}

/**
 * State shared by the DNS settings sections.
 */
private data class DnsSettingsState(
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
private fun DnsSettingsContent(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Column(
        modifier = dnsSettingsColumnModifier(state.inSheet, colors),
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
private fun dnsSettingsColumnModifier(inSheet: Boolean, colors: NoxColors): Modifier =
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

/**
 * Displays the active DNS status card.
 */
@Composable
private fun DnsStatusCard(state: DnsSettingsState) {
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
private fun dnsStatusTitle(settings: NoxSettings, isProxyBlockingDoh: Boolean): String =
    when {
        isProxyBlockingDoh -> "In-app proxy sedang aktif"
        settings.dnsProvider == DnsProviderMode.SYSTEM -> "DNS Sistem Bawaan"
        else -> "DoH Aktif · ${settings.dnsProvider.displayName}"
    }

/**
 * Returns the active DNS status subtitle for the given settings.
 */
private fun dnsStatusSubtitle(settings: NoxSettings, isProxyBlockingDoh: Boolean): String =
    when {
        isProxyBlockingDoh -> {
            "Matikan In-app proxy agar " +
                "tunnel DNS-over-HTTPS WebView dapat mengambil alih trafik."
        }

        settings.dnsProvider == DnsProviderMode.SYSTEM -> {
            "Resolusi nama " +
                "domain mengikuti DNS jaringan atau Private DNS OS."
        }

        else -> {
            dnsStatusActiveEndpoint(settings).ifBlank { "Menunggu URL DoH kustom…" }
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

/**
 * Displays one DNS provider row.
 */
@Composable
private fun DnsProviderRow(state: DnsSettingsState, mode: DnsProviderMode) {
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
            text = mode.displayName,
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
            text = mode.description,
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
        contentDescription = "Aktif",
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

/**
 * Displays the custom DoH endpoint section.
 */
@Composable
private fun DnsCustomSection(state: DnsSettingsState) {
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
        label = { Text("Endpoint DoH (https://…)") },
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
        Text("Terapkan Custom DoH", fontWeight = FontWeight.Bold)
    }
}

/**
 * Displays the DNS test section.
 */
@Composable
private fun DnsTestSection(state: DnsSettingsState) {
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

/**
 * Displays the DNS test input row.
 */
@Composable
private fun DnsTestRow(state: DnsSettingsState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DnsTestDomainField(state)
        DnsTestButton(state)
    }
}

/**
 * Displays the DNS test domain input field.
 */
@Composable
private fun RowScope.DnsTestDomainField(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    OutlinedTextField(
        value = state.testDomain.value,
        onValueChange = { state.testDomain.value = it },
        label = { Text("Domain") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(18.dp),
            )
        },
        singleLine = true,
        colors = dnsTextFieldColors(colors),
        modifier =
            Modifier
                .weight(1f)
                .testTag("dns_test_domain_input"),
    )
}

/**
 * Displays the DNS test button.
 */
@Composable
private fun DnsTestButton(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    OutlinedButton(
        onClick = { state.onTestDns(state.testDomain.value, state.selectedProvider.value, state.customUrl.value) },
        enabled = !state.dnsTestState.isLoading,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, colors.accentLabel),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentLabel),
        modifier =
            Modifier
                .height(48.dp)
                .testTag("dns_test_button"),
    ) {
        if (state.dnsTestState.isLoading) {
            LoadingIndicator(
                modifier = Modifier.size(22.dp),
                color = colors.accentLabel,
            )
        } else {
            Text("Uji DNS", fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Displays the DNS test result.
 */
@Composable
private fun DnsTestResult(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    if (state.dnsTestState.error != null) {
        Text(
            text = state.dnsTestState.error,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.accentLabel,
        )
    } else if (state.dnsTestState.addresses.isNotEmpty()) {
        DnsTestAddresses(state)
    }
}

/**
 * Displays the resolved DNS addresses.
 */
@Composable
private fun DnsTestAddresses(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DnsTestAddressesHeader(state)
        Text(
            text = state.dnsTestState.addresses.joinToString(", "),
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/**
 * Displays the DNS test result header.
 */
@Composable
private fun DnsTestAddressesHeader(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Speed,
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text =
                "${state.dnsTestState.domain} · " +
                    "${state.dnsTestState.endpointLabel} (${state.dnsTestState.latencyMs} ms)",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.sp,
            color = colors.ink,
        )
    }
}

/**
 * Returns the shared DNS text field colors.
 */
@Composable
private fun dnsTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent,
    )
