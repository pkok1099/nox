package com.onlasdan.nox.ui.error

import android.webkit.WebViewClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests that page diagnostics redact path, query and userinfo at the mapper source. */
public class HttpsOnlyDiagnosticsTest {
    /** SSL details keep only the origin of the failing URL. */
    @Test
    public fun `ssl detail drops userinfo path and query`() {
        val spec =
            NoxPageErrorMapper.mapSslError(
                primaryError = 3,
                url = "https://user:pass@example.com/secret/path?token=abc",
            )

        assertTrue(spec.technicalDetail.orEmpty().contains("https://example.com"))
        assertFalse(spec.technicalDetail.orEmpty().contains("user"))
        assertFalse(spec.technicalDetail.orEmpty().contains("pass"))
        assertFalse(spec.technicalDetail.orEmpty().contains("secret"))
        assertFalse(spec.technicalDetail.orEmpty().contains("token"))
    }

    /** WebView error descriptions containing URLs are reduced to their origins. */
    @Test
    public fun `webview error detail redacts embedded urls`() {
        val spec =
            NoxPageErrorMapper.mapWebViewError(
                errorCode = WebViewClient.ERROR_CONNECT,
                description = "failed https://example.com/private?token=abc and http://user:pass@other.example/x",
            )

        assertTrue(spec.technicalDetail.orEmpty().contains("https://example.com"))
        assertFalse(spec.technicalDetail.orEmpty().contains("private"))
        assertFalse(spec.technicalDetail.orEmpty().contains("token"))
        assertFalse(spec.technicalDetail.orEmpty().contains("pass"))
        assertFalse(spec.technicalDetail.orEmpty().contains("/x"))
    }

    /** The shared text redactor replaces unparseable URLs with a safe placeholder. */
    @Test
    public fun `text redactor never keeps secret substring`() {
        val redacted = redactUrlsInText("boom https://user:secret@example.com/a?q=token more")

        assertTrue(redacted.contains("https://example.com"))
        assertFalse(redacted.contains("secret"))
        assertFalse(redacted.contains("token"))
        assertTrue(redacted.contains("more"))
    }
}
