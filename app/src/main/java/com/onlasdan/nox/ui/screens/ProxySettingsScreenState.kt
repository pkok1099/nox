@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Holds the proxy settings screen state.
 */
internal data class ProxySettingsScreenState(
    val colors: NoxColors,
    val enabled: MutableState<Boolean>,
    val host: MutableState<String>,
    val portText: MutableState<String>,
    val onBack: () -> Unit,
    val onApplyProxy: (Boolean, String, Int) -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the proxy settings screen content.
 */
@Composable
internal fun ProxySettingsContent(state: ProxySettingsScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.proxy_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        ProxySettingsFields(state)
    }
}

/**
 * Displays the proxy settings fields.
 */
@Composable
private fun ColumnScope.ProxySettingsFields(state: ProxySettingsScreenState) {
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ProxySettingsIntroText() }
        item { ProxySettingsEnableRow(state) }
        item { ProxySettingsHostField(state) }
        item { ProxySettingsPortField(state) }
        item { ProxySettingsApplyButton(state) }
    }
}

/**
 * Displays the proxy settings intro text.
 */
@Composable
private fun ProxySettingsIntroText() {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.prefs_proxy_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
    )
}

/**
 * Displays the proxy enable row.
 */
@Composable
private fun ProxySettingsEnableRow(state: ProxySettingsScreenState) {
    NoxRowItem(
        title = stringResource(R.string.prefs_title_enable_in_app_proxy),
        showChevron = false,
        onClick = { state.enabled.value = !state.enabled.value },
        toggleChecked = state.enabled.value,
        content = {
            NoxToggleSwitch(
                checked = state.enabled.value,
                onCheckedChange = null,
            )
        },
    )
}

/**
 * Returns the proxy text field colors.
 */
@Composable
private fun proxyTextFieldColors(colors: NoxColors): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accentLabel,
        unfocusedLabelColor = colors.muted,
        focusedContainerColor = colors.softSurface,
        unfocusedContainerColor = colors.softSurface,
        cursorColor = colors.accent,
    )

/**
 * Returns the proxy port to apply from the port text.
 */
private fun proxyPortToApply(portText: String): Int =
    portText.toIntOrNull()?.coerceIn(1, MAX_PROXY_PORT) ?: DEFAULT_PROXY_PORT

/**
 * Displays the proxy host field.
 */
@Composable
private fun ProxySettingsHostField(state: ProxySettingsScreenState) {
    OutlinedTextField(
        value = state.host.value,
        onValueChange = { state.host.value = it },
        label = { Text(stringResource(R.string.prefs_proxy_host_label)) },
        singleLine = true,
        colors = proxyTextFieldColors(state.colors),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("proxy_host_input"),
    )
}

/**
 * Displays the proxy port field.
 */
@Composable
private fun ProxySettingsPortField(state: ProxySettingsScreenState) {
    OutlinedTextField(
        value = state.portText.value,
        onValueChange = { state.portText.value = it.filter { ch -> ch.isDigit() } },
        label = { Text(stringResource(R.string.prefs_proxy_port_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = proxyTextFieldColors(state.colors),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("proxy_port_input"),
    )
}

/**
 * Displays the proxy apply button.
 */
@Composable
private fun ProxySettingsApplyButton(state: ProxySettingsScreenState) {
    val colors = state.colors
    Button(
        onClick = {
            state.onApplyProxy(state.enabled.value, state.host.value, proxyPortToApply(state.portText.value))
        },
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
                .testTag("proxy_save_button"),
    ) {
        Text(stringResource(R.string.prefs_proxy_apply), fontWeight = FontWeight.Bold)
    }
}
