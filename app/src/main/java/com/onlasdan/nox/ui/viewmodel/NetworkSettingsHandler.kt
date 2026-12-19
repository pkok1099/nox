package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.launch

/**
 * Applies proxy and dns settings.
 */
internal class NetworkSettingsHandler(private val state: BrowserState) {
    /**
     * Applies the proxy settings.
     */
    public fun applyProxySettings(
        enabled: Boolean,
        host: String,
        port: Int,
    ) {
        val trimmedHost = host.trim()
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(proxyEnabled = enabled, proxyHost = trimmedHost, proxyPort = port)
            }
        }
        state.webViewPool?.applyNetworkSettings(
            state.settings.value.copy(proxyEnabled = enabled, proxyHost = trimmedHost, proxyPort = port),
        )
        state.showToast(
            if (enabled) {
                state.localizedString(R.string.msg_proxy_enabled, trimmedHost, port)
            } else {
                state.localizedString(R.string.msg_proxy_disabled)
            },
        )
    }

    /**
     * Builds the toast message for applied DNS settings.
     * @param provider the DNS provider mode.
     * @param updated the updated settings.
     */
    private fun dnsSettingsMessage(provider: DnsProviderMode, updated: NoxSettings): String =
        when {
            provider == DnsProviderMode.SYSTEM -> {
                state.localizedString(R.string.msg_dns_system)
            }

            updated.proxyEnabled && updated.proxyHost.isNotBlank() -> {
                state.localizedString(R.string.msg_dns_saved_proxy_active, provider.displayName)
            }

            else -> {
                state.localizedString(R.string.msg_private_dns_active, provider.displayName)
            }
        }

    /**
     * Applies the dns settings.
     * @param provider the provider.
     * @param customUrl the custom url.
     */
    public fun applyDnsSettings(provider: DnsProviderMode, customUrl: String) {
        val cleanUrl = customUrl.trim()
        if (provider == DnsProviderMode.CUSTOM && !cleanUrl.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)) {
            state.showToast(state.localizedString(R.string.msg_doh_url_invalid))
            return
        }
        state.diagnosticsDohResolver.clearCache()
        val updated = state.settings.value.copy(dnsProvider = provider, customDohUrl = cleanUrl)
        state.scope.launch {
            state.repository.updateSettings {
                it.copy(dnsProvider = provider, customDohUrl = cleanUrl)
            }
        }
        state.webViewPool?.applyNetworkSettings(updated)
        state.showToast(dnsSettingsMessage(provider, updated))
    }
}
