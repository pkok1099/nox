package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R
import com.onlasdan.nox.network.DnsLookupException
import com.onlasdan.nox.network.DnsLookupReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val RAW_DETAIL = "raw technical detail"
private const val HTTP_SERVER_ERROR = 503

/** Asserts the resource, diagnostic code and preserved technical detail of [spec]. */
private fun assertMapped(
    spec: UserErrorSpec,
    resId: Int,
    code: String,
) {
    assertEquals(resId, spec.messageRes)
    assertEquals(code, spec.code)
    assertTrue(spec.technicalDetail.orEmpty().contains(RAW_DETAIL))
}

/** Verifies DNS and local-refresh failures map by type without raw exception messages. */
public class DnsErrorMappingTest {
    /** Verifies typed DNS lookup reasons select their friendly resources. */
    @Test
    public fun `dns lookup reasons map`() {
        val empty =
            NoxTransferErrorMapper.mapDnsFailure(
                DnsLookupException(DnsLookupReason.EMPTY_DOMAIN, message = RAW_DETAIL),
            )
        val endpoint =
            NoxTransferErrorMapper.mapDnsFailure(
                DnsLookupException(DnsLookupReason.INSECURE_ENDPOINT, message = RAW_DETAIL),
            )
        val noAnswer =
            NoxTransferErrorMapper.mapDnsFailure(
                DnsLookupException(DnsLookupReason.NO_ADDRESSES, message = RAW_DETAIL),
            )
        assertMapped(empty, R.string.msg_dns_domain_required, "dns_domain_required")
        assertMapped(endpoint, R.string.msg_doh_url_invalid, "dns_insecure_endpoint")
        assertMapped(noAnswer, R.string.error_dns_no_answer, "dns_no_answer")
    }

    /** Verifies resolver and network failures map to DNS-specific or network messages. */
    @Test
    public fun `dns resolver errors map by type`() {
        val missing = NoxTransferErrorMapper.mapDnsFailure(UnknownHostException(RAW_DETAIL))
        val timeout = NoxTransferErrorMapper.mapDnsFailure(SocketTimeoutException(RAW_DETAIL))
        val io = NoxTransferErrorMapper.mapDnsFailure(IOException(RAW_DETAIL))
        val fallback = NoxTransferErrorMapper.mapDnsFailure(IllegalStateException(RAW_DETAIL))
        assertMapped(missing, R.string.error_dns_not_found, "dns_not_found")
        assertMapped(timeout, R.string.error_timeout, "network_timeout")
        assertMapped(io, R.string.error_network_generic, "network_io")
        assertMapped(fallback, R.string.msg_dns_resolution_failed, "dns_failed")
    }

    /** Verifies a DoH HTTP failure keeps the status as a format argument. */
    @Test
    public fun `dns http failure keeps status argument`() {
        val http =
            NoxTransferErrorMapper.mapDnsFailure(
                DnsLookupException(
                    DnsLookupReason.HTTP_ERROR,
                    httpCode = HTTP_SERVER_ERROR,
                    message = RAW_DETAIL,
                ),
            )
        assertEquals(R.string.error_http_server, http.messageRes)
        assertEquals("http_5xx", http.code)
        assertEquals(listOf<Any>(HTTP_SERVER_ERROR), http.formatArgs)
        assertTrue(http.technicalDetail.orEmpty().contains(RAW_DETAIL))
    }

    /** Verifies local refresh failures map IO and unknown errors with detail retained. */
    @Test
    public fun `local refresh failures map`() {
        val io = NoxTransferErrorMapper.mapLocalRefreshFailure(IOException(RAW_DETAIL))
        val unknown = NoxTransferErrorMapper.mapLocalRefreshFailure(IllegalStateException(RAW_DETAIL))
        assertMapped(io, R.string.error_network_generic, "network_io")
        assertMapped(unknown, R.string.error_unknown, "local_refresh_failed")
    }
}
