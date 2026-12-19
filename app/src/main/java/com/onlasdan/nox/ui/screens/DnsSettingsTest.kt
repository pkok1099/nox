package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Displays the DNS test input row.
 */
@Composable
internal fun DnsTestRow(state: DnsSettingsState) {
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
        label = { Text(stringResource(R.string.prefs_value_domain)) },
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
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
            Text(stringResource(R.string.prefs_title_test_dns), fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Displays the DNS test result.
 */
@Composable
internal fun DnsTestResult(state: DnsSettingsState) {
    val colors = LocalNoxColors.current
    val error = state.dnsTestState.error
    if (error != null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accentLabel,
            )
            NoxTechnicalDetails(detail = state.dnsTestState.errorDetail.orEmpty())
        }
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
 * Returns the localized text of the DNS test result header.
 */
@Composable
private fun dnsTestAddressesHeaderText(state: DnsSettingsState): String =
    stringResource(
        R.string.prefs_dns_test_result,
        state.dnsTestState.domain,
        localizedValue(
            state.dnsTestState.endpointLabel,
            SettingsOptionLabels.dnsProviderName(state.dnsTestState.endpointLabel),
        ),
        state.dnsTestState.latencyMs,
    )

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
            text = dnsTestAddressesHeaderText(state),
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
internal fun dnsTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent,
    )
