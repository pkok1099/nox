package com.onlasdan.nox.webview

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings

/** Applies proxy and DNS-over-HTTPS network settings. */
internal class WebViewNetworkConfigurator(private val state: WebViewPoolState) {
    /**
     * Applies the network settings.
     * @param settings the settings.
     */
    internal fun applyNetworkSettings(settings: NoxSettings) {
        state.currentSettings = settings
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            state.dohProxyServer.stop()
            return
        }
        val isManualProxy =
            settings.proxyEnabled && settings.proxyHost.isNotBlank() && settings.proxyPort in 1..MAX_PROXY_PORT
        if (isManualProxy) {
            applyManualProxy(settings)
        } else {
            applyDohOrClearProxy(settings)
        }
    }

    /** Applies a manual HTTP proxy override. */
    private fun applyManualProxy(settings: NoxSettings) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            return
        }
        state.dohProxyServer.stop()
        val config =
            ProxyConfig
                .Builder()
                .addProxyRule("${settings.proxyHost}:${settings.proxyPort}")
                .addDirect()
                .build()
        ProxyController.getInstance().setProxyOverride(config, state.mainExecutor) {}
    }

    /** Applies the DNS-over-HTTPS proxy, or clears the proxy override. */
    private fun applyDohOrClearProxy(settings: NoxSettings) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            state.dohProxyServer.stop()
            return
        }
        val dohEndpoint = settings.dnsProvider.resolveEndpoint(settings.customDohUrl)
        val useDoh =
            settings.dnsProvider != DnsProviderMode.SYSTEM &&
                dohEndpoint.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)
        if (useDoh) {
            state.dohProxyServer.startOrUpdate(dohEndpoint) { localPort ->
                state.mainHandler.post {
                    setLocalProxyOverride(localPort)
                }
            }
        } else {
            state.dohProxyServer.stop()
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                ProxyController.getInstance().clearProxyOverride(state.mainExecutor) {}
            }
        }
    }

    /** Overrides the proxy with the local DNS-over-HTTPS proxy on the given port. */
    private fun setLocalProxyOverride(localPort: Int) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            return
        }
        val config =
            ProxyConfig
                .Builder()
                .addProxyRule("127.0.0.1:$localPort")
                .addDirect()
                .build()
        ProxyController.getInstance().setProxyOverride(config, state.mainExecutor) {}
    }
}
