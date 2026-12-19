package com.onlasdan.nox.ui.error

import android.webkit.WebViewClient
import com.onlasdan.nox.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RAW_DESCRIPTION = "net::ERR_NAME_NOT_RESOLVED"
private const val FALLBACK_CODE = 12_345
private const val SSL_PRIMARY_ERROR = 3
private const val SAMPLE_HOST = "https://example.com"

/** Verifies WebView error codes and SSL failures map to friendly resources with raw detail. */
public class PageErrorMapperTest {
    /** Verifies common main-frame error codes select their friendly resource and category. */
    @Test
    public fun `common webview codes map to friendly messages`() {
        val cases =
            listOf(
                Triple(WebViewClient.ERROR_HOST_LOOKUP, R.string.error_page_host_lookup, "webview_host_lookup"),
                Triple(WebViewClient.ERROR_CONNECT, R.string.error_page_connect, "webview_connect"),
                Triple(WebViewClient.ERROR_TIMEOUT, R.string.error_timeout, "webview_timeout"),
                Triple(WebViewClient.ERROR_FAILED_SSL_HANDSHAKE, R.string.error_ssl, "webview_ssl"),
                Triple(WebViewClient.ERROR_BAD_URL, R.string.error_invalid_url, "webview_bad_url"),
            )
        cases.forEach { (errorCode, resId, expectedCode) ->
            val spec = NoxPageErrorMapper.mapWebViewError(errorCode, RAW_DESCRIPTION)
            assertEquals(resId, spec.messageRes)
            assertEquals(expectedCode, spec.code)
            assertTrue(spec.technicalDetail.orEmpty().contains(RAW_DESCRIPTION))
        }
    }

    /** Verifies redirect-loop and proxy-auth codes select their dedicated resources. */
    @Test
    public fun `redirect and proxy codes map to friendly messages`() {
        val redirect = NoxPageErrorMapper.mapWebViewError(WebViewClient.ERROR_REDIRECT_LOOP, RAW_DESCRIPTION)
        val proxy = NoxPageErrorMapper.mapWebViewError(WebViewClient.ERROR_PROXY_AUTHENTICATION, RAW_DESCRIPTION)
        assertEquals(R.string.error_page_redirect_loop, redirect.messageRes)
        assertEquals("webview_redirect_loop", redirect.code)
        assertEquals(R.string.error_page_proxy_auth, proxy.messageRes)
        assertEquals("webview_proxy_auth", proxy.code)
        assertTrue(redirect.technicalDetail.orEmpty().contains(RAW_DESCRIPTION))
        assertTrue(proxy.technicalDetail.orEmpty().contains(RAW_DESCRIPTION))
    }

    /** Verifies an unknown WebView code falls back without exposing its raw description as text. */
    @Test
    public fun `unknown webview code falls back with detail only`() {
        val spec = NoxPageErrorMapper.mapWebViewError(FALLBACK_CODE, RAW_DESCRIPTION)
        assertEquals(R.string.error_page_unknown, spec.messageRes)
        assertEquals("webview_$FALLBACK_CODE", spec.code)
        assertTrue(spec.technicalDetail.orEmpty().contains("WebView error $FALLBACK_CODE"))
        assertTrue(spec.technicalDetail.orEmpty().contains(RAW_DESCRIPTION))
    }

    /** Verifies SSL failures keep the primary error and URL in the technical detail. */
    @Test
    public fun `ssl failures keep detail separate`() {
        val spec = NoxPageErrorMapper.mapSslError(SSL_PRIMARY_ERROR, SAMPLE_HOST)
        assertEquals(R.string.error_ssl, spec.messageRes)
        assertEquals("ssl_$SSL_PRIMARY_ERROR", spec.code)
        assertTrue(spec.technicalDetail.orEmpty().contains(SAMPLE_HOST))
    }
}
