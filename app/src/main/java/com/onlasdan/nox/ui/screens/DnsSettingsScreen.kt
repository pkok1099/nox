package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    val colors = LocalNoxColors.current
    var selectedProvider by remember(settings.dnsProvider) { mutableStateOf(settings.dnsProvider) }
    var customUrl by remember(settings.customDohUrl) { mutableStateOf(settings.customDohUrl) }
    var testDomain by remember { mutableStateOf("example.com") }

    if (!inSheet) {
        BackHandler { onBack() }
    }

    val activeEndpoint = settings.dnsProvider.resolveEndpoint(settings.customDohUrl)
    val isProxyBlockingDoh = settings.proxyEnabled && settings.proxyHost.isNotBlank()

    Column(
        modifier =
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
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = stringResource(R.string.dns_title),
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )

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
            // Active DNS Status Card
            Surface(
                shape = RoundedCornerShape(4.dp),
                color =
                    if (settings.dnsProvider != DnsProviderMode.SYSTEM && !isProxyBlockingDoh) {
                        colors.accentSoft
                    } else {
                        colors.softSurface
                    },
                border =
                    BorderStroke(
                        1.dp,
                        if (settings.dnsProvider != DnsProviderMode.SYSTEM && !isProxyBlockingDoh) {
                            colors.accent.copy(alpha = 0.5f)
                        } else {
                            colors.hairline
                        },
                    ),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector =
                            if (settings.dnsProvider != DnsProviderMode.SYSTEM) {
                                Icons.Outlined.Lock
                            } else {
                                Icons.Outlined.Dns
                            },
                        contentDescription = null,
                        tint =
                            if (settings.dnsProvider != DnsProviderMode.SYSTEM && !isProxyBlockingDoh) {
                                colors.accentLabel
                            } else {
                                colors.muted
                            },
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text =
                                when {
                                    isProxyBlockingDoh -> "In-app proxy sedang aktif"
                                    settings.dnsProvider == DnsProviderMode.SYSTEM -> "DNS Sistem Bawaan"
                                    else -> "DoH Aktif · ${settings.dnsProvider.displayName}"
                                },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text =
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
                                        activeEndpoint.ifBlank { "Menunggu URL DoH kustom…" }
                                    }
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp,
                            color = colors.muted,
                            maxLines = 2,
                        )
                    }
                }
            }

            Text(
                text = "PILIH PENYEDIA DNS",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentLabel,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )

            DnsProviderMode.entries.forEach { mode ->
                val isSelected = selectedProvider == mode
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                selectedProvider = mode
                                if (mode != DnsProviderMode.CUSTOM) {
                                    onApplyDns(mode, customUrl)
                                }
                            }.testTag("dns_provider_${mode.id}"),
                    shape = RoundedCornerShape(4.dp),
                    color =
                        if (isSelected) {
                            colors.accentSoft
                        } else {
                            colors.surface
                        },
                    border =
                        BorderStroke(
                            1.dp,
                            if (isSelected) {
                                colors.accent
                            } else {
                                colors.hairline
                            },
                        ),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors =
                                RadioButtonDefaults.colors(
                                    selectedColor = colors.accentLabel,
                                    unselectedColor = colors.muted,
                                ),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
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
                        if (settings.dnsProvider == mode && mode != DnsProviderMode.SYSTEM) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Aktif",
                                tint = colors.accentLabel,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedProvider == DnsProviderMode.CUSTOM) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        label = { Text("Endpoint DoH (https://…)") },
                        placeholder = { Text("https://dns.quad9.net/dns-query") },
                        singleLine = true,
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.ink,
                                unfocusedTextColor = colors.ink,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.hairline,
                                focusedLabelColor = colors.accentLabel,
                                unfocusedLabelColor = colors.muted,
                                cursorColor = colors.accent,
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("dns_custom_url_input"),
                    )
                    Button(
                        onClick = { onApplyDns(DnsProviderMode.CUSTOM, customUrl) },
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
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "UJI RESOLUSI DNS LANGSUNG",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentLabel,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
            )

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = testDomain,
                            onValueChange = { testDomain = it },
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
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = colors.ink,
                                    unfocusedTextColor = colors.ink,
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.hairline,
                                    focusedLabelColor = colors.accentLabel,
                                    unfocusedLabelColor = colors.muted,
                                    cursorColor = colors.accent,
                                ),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("dns_test_domain_input"),
                        )
                        OutlinedButton(
                            onClick = { onTestDns(testDomain, selectedProvider, customUrl) },
                            enabled = !dnsTestState.isLoading,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, colors.accentLabel),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentLabel),
                            modifier =
                                Modifier
                                    .height(48.dp)
                                    .testTag("dns_test_button"),
                        ) {
                            if (dnsTestState.isLoading) {
                                LoadingIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = colors.accentLabel,
                                )
                            } else {
                                Text("Uji DNS", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (dnsTestState.error != null) {
                        Text(
                            text = dnsTestState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentLabel,
                        )
                    } else if (dnsTestState.addresses.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                        "${dnsTestState.domain} · " +
                                            "${dnsTestState.endpointLabel} (${dnsTestState.latencyMs} ms)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 13.sp,
                                    color = colors.ink,
                                )
                            }
                            Text(
                                text = dnsTestState.addresses.joinToString(", "),
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = colors.muted,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
