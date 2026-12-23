package com.onlasdan.nox.ui.error

import android.webkit.WebViewClient
import com.onlasdan.nox.R

private val WEBVIEW_ERRORS: Map<Int, Pair<Int, String>> =
    mapOf(
        WebViewClient.ERROR_HOST_LOOKUP to (R.string.error_page_host_lookup to "webview_host_lookup"),
        WebViewClient.ERROR_CONNECT to (R.string.error_page_connect to "webview_connect"),
        WebViewClient.ERROR_TIMEOUT to (R.string.error_timeout to "webview_timeout"),
        WebViewClient.ERROR_FAILED_SSL_HANDSHAKE to (R.string.error_ssl to "webview_ssl"),
        WebViewClient.ERROR_BAD_URL to (R.string.error_invalid_url to "webview_bad_url"),
        WebViewClient.ERROR_REDIRECT_LOOP to (R.string.error_page_redirect_loop to "webview_redirect_loop"),
        WebViewClient.ERROR_PROXY_AUTHENTICATION to (R.string.error_page_proxy_auth to "webview_proxy_auth"),
    )

/**
 * Maps WebView main-frame and TLS failures to friendly messages by error code.
 * The raw WebView description or certificate status is kept only in
 * [UserErrorSpec.technicalDetail].
 */
public object NoxPageErrorMapper {
    /**
     * Maps a main-frame WebView error code to a friendly message.
     * @param errorCode the WebView error code.
     * @param description the raw WebView description, if available.
     */
    public fun mapWebViewError(errorCode: Int, description: String?): UserErrorSpec {
        val detail = "WebView error $errorCode: ${redactUrlsInText(description.orEmpty())}"
        val mapped = WEBVIEW_ERRORS[errorCode]
        return if (mapped == null) {
            userErrorSpec(R.string.error_page_unknown, "webview_$errorCode", detail)
        } else {
            userErrorSpec(messageRes = mapped.first, code = mapped.second, technicalDetail = detail)
        }
    }

    /**
     * Maps a TLS certificate failure to a friendly message.
     * @param primaryError the platform SSL error code, if available.
     * @param url the URL whose certificate failed, if available.
     */
    public fun mapSslError(primaryError: Int?, url: String?): UserErrorSpec =
        userErrorSpec(
            messageRes = R.string.error_ssl,
            code = "ssl_${primaryError ?: 0}",
            technicalDetail = "SSL error ${primaryError ?: 0}: ${redactUrlForDiagnostic(url.orEmpty()).orEmpty()}",
        )
}
