package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.launch
import java.net.URL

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
                "Proxy diaktifkan ($trimmedHost:$port)."
            } else {
                "Proxy dimatikan."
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
                "Menggunakan DNS sistem."
            }

            updated.proxyEnabled && updated.proxyHost.isNotBlank() -> {
                "DNS ${provider.displayName} disimpan (In-app proxy masih aktif)."
            }

            else -> {
                "Private DNS (${provider.displayName}) aktif."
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
            state.showToast("URL DoH kustom harus diawali https://")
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
