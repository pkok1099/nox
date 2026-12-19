package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.network.DnsDiagnosticsResult
import com.onlasdan.nox.network.DnsOverHttpsResolver
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxTransferErrorMapper
import com.onlasdan.nox.ui.error.localized
import com.onlasdan.nox.ui.state.DnsTestState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs DNS resolution diagnostics and owns the DNS test state.
 */
internal class DnsTestHandler(
    private val application: Application,
    private val language: () -> String,
    private val resolver: DnsOverHttpsResolver,
    private val scope: CoroutineScope,
) {
    private fun message(
        @StringRes resId: Int,
        vararg args: Any,
    ): String =
        AppLanguage.localizedString(
            base = application,
            value = language(),
            id = resId,
            args = args,
        )

    private val _dnsTestState = MutableStateFlow(DnsTestState())

    /**
     * The current dns test state as a flow.
     */
    public val dnsTestState: StateFlow<DnsTestState> = _dnsTestState.asStateFlow()

    /**
     * Builds the DNS test state for a successful lookup.
     * @param res the DNS lookup result.
     * @param domain the tested domain.
     * @param provider the DNS provider mode.
     */
    private fun dnsSuccessState(
        res: DnsDiagnosticsResult,
        domain: String,
        provider: DnsProviderMode,
    ): DnsTestState =
        DnsTestState(
            isLoading = false,
            domain = domain,
            addresses = res.addresses,
            latencyMs = res.latencyMs,
            endpointLabel = provider.displayName,
        )

    /**
     * Builds the DNS test state for a failed lookup.
     * @param err the lookup error.
     * @param domain the tested domain.
     * @param provider the DNS provider mode.
     */
    private fun dnsFailureState(
        err: Throwable,
        domain: String,
        provider: DnsProviderMode,
    ): DnsTestState {
        val spec = NoxTransferErrorMapper.mapDnsFailure(err)
        NoxErrorDiagnostics.record(area = NoxErrorArea.DNS, spec = spec)
        return DnsTestState(
            isLoading = false,
            domain = domain,
            endpointLabel = provider.displayName,
            error = spec.localized(context = application, language = language()),
            errorDetail = spec.technicalDetail,
        )
    }

    private fun applyDnsTestResult(
        result: Result<DnsDiagnosticsResult>,
        domain: String,
        provider: DnsProviderMode,
    ) {
        result
            .onSuccess { res ->
                _dnsTestState.value = dnsSuccessState(res, domain, provider)
            }.onFailure { err ->
                _dnsTestState.value = dnsFailureState(err, domain, provider)
            }
    }

    /**
     * Runs a DNS test for a domain and reports its result.
     * @param domain the domain to test.
     * @param provider the DNS provider mode.
     * @param endpoint the DoH endpoint.
     */
    private fun runDnsTest(
        domain: String,
        provider: DnsProviderMode,
        endpoint: String,
    ) {
        _dnsTestState.value =
            DnsTestState(
                isLoading = true,
                domain = domain,
                endpointLabel = provider.displayName,
            )
        scope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    runCatching {
                        resolver.lookupForDiagnostics(domain, endpoint)
                    }
                }
            applyDnsTestResult(result, domain, provider)
        }
    }

    /**
     * Normalizes a domain input for a DNS test.
     * @param domainInput the raw domain input.
     */
    private fun normalizedDnsDomain(domainInput: String): String =
        domainInput
            .trim()
            .removePrefix(HTTPS_SCHEME_PREFIX)
            .removePrefix(HTTP_SCHEME_PREFIX)
            .substringBefore("/")

    /**
     * Performs the test dns resolution operation.
     */
    public fun testDnsResolution(
        domainInput: String,
        provider: DnsProviderMode,
        customUrl: String,
    ) {
        val domain = normalizedDnsDomain(domainInput)
        if (domain.isEmpty()) {
            _dnsTestState.value = DnsTestState(error = message(R.string.msg_dns_domain_required))
            return
        }
        val endpoint = provider.resolveEndpoint(customUrl)
        if (provider == DnsProviderMode.CUSTOM && !endpoint.startsWith(HTTPS_SCHEME_PREFIX, ignoreCase = true)) {
            _dnsTestState.value =
                DnsTestState(
                    domain = domain,
                    error = message(R.string.msg_doh_url_invalid),
                )
            return
        }
        runDnsTest(domain, provider, endpoint)
    }
}
