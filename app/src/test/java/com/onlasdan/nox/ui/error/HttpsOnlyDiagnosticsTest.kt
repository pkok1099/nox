package com.onlasdan.nox.ui.error

import android.webkit.WebViewClient
import com.onlasdan.nox.network.WebDavSyncException
import com.onlasdan.nox.network.WebDavSyncReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Tests that page diagnostics redact path, query and userinfo at the mapper source. */
public class HttpsOnlyDiagnosticsTest {
    /** Clears the local diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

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

    /** Throwable messages and causes keep their class and safe text but never URL secrets. */
    @Test
    public fun `throwable detail redacts urls in messages and causes`() {
        val detail =
            NoxErrorMapper.throwableDetail(
                IOException(
                    "GET https://user:secret@example.com/dav/file?token=abc failed",
                    IllegalStateException("inner http://other.example/private?q=hidden"),
                ),
            )

        assertTrue(detail.contains("https://example.com"))
        assertTrue(detail.contains("http://other.example"))
        assertTrue(detail.contains("java.io.IOException"))
        assertTrue(detail.contains("failed"))
        assertTrue(detail.contains("IllegalStateException"))
        assertFalse(detail.contains("user"))
        assertFalse(detail.contains("secret"))
        assertFalse(detail.contains("dav/file"))
        assertFalse(detail.contains("token"))
        assertFalse(detail.contains("private"))
        assertFalse(detail.contains("hidden"))
    }

    /** Mapped WebDAV and backup details are redacted while harmless text is preserved. */
    @Test
    public fun `mapped technical details redact urls without over redacting`() {
        val webdav =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(
                    WebDavSyncReason.INSECURE_URL,
                    message = "server https://user:secret@dav.example/root?token=abc rejected after 3 retries",
                ),
            )
        val backup =
            NoxErrorMapper.mapBackupCryptoError(
                error = com.onlasdan.nox.data.local.BackupCryptoError.E_TAMPERED,
                technicalDetail = "envelope https://backup.example/list?key=leaked failed",
            )
        val safe = NoxErrorMapper.throwableDetail(IOException("timeout after 30s retry=3 host=example.com"))

        assertTrue(webdav.technicalDetail.orEmpty().contains("https://dav.example"))
        assertTrue(webdav.technicalDetail.orEmpty().contains("rejected after 3 retries"))
        assertFalse(webdav.technicalDetail.orEmpty().contains("secret"))
        assertFalse(webdav.technicalDetail.orEmpty().contains("root"))
        assertFalse(webdav.technicalDetail.orEmpty().contains("token"))
        assertTrue(backup.technicalDetail.orEmpty().contains("https://backup.example"))
        assertFalse(backup.technicalDetail.orEmpty().contains("list"))
        assertFalse(backup.technicalDetail.orEmpty().contains("leaked"))
        assertTrue(safe.contains("timeout after 30s retry=3 host=example.com"))
    }

    /** A mapped diagnostic spec stores the already redacted technical detail. */
    @Test
    public fun `mapped diagnostic spec stores redacted detail`() {
        val spec =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(
                    WebDavSyncReason.INSECURE_URL,
                    message = "failed https://user:secret@example.com/private?token=abc",
                ),
            )
        NoxErrorDiagnostics.record(area = NoxErrorArea.WEBDAV, spec = spec)

        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals("webdav_insecure_url", entry.code)
        assertTrue(entry.detail.contains("https://example.com"))
        assertFalse(entry.detail.contains("secret"))
        assertFalse(entry.detail.contains("private"))
        assertFalse(entry.detail.contains("token"))
    }

    /** Direct diagnostics redact HTTP URLs but keep local content URIs intact. */
    @Test
    public fun `diagnostics redact http urls and keep local content uris`() {
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.SAVED_PAGE,
            code = "save_web_archive_failed",
            detail = "failed https://user:secret@example.com/private?token=abc",
        )
        NoxErrorDiagnostics.record(
            area = NoxErrorArea.BACKUP,
            code = "password_csv_unreadable",
            detail = "Password CSV file was empty: content://nox/passwords.csv",
        )

        val entries = NoxErrorDiagnostics.snapshot()
        assertTrue(entries[0].detail.contains("https://example.com"))
        assertFalse(entries[0].detail.contains("secret"))
        assertFalse(entries[0].detail.contains("private"))
        assertFalse(entries[0].detail.contains("token"))
        assertTrue(entries[1].detail.contains("content://nox/passwords.csv"))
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
