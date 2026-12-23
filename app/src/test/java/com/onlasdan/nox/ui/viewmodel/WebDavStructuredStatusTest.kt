package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.i18n.AppLanguage
import com.onlasdan.nox.network.WebDavSyncException
import com.onlasdan.nox.network.WebDavSyncReason
import com.onlasdan.nox.ui.error.NoxErrorMapper
import com.onlasdan.nox.ui.error.UserErrorSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException

private const val INDONESIAN = "Indonesian"
private const val ENGLISH = "English"
private const val HTTP_OK = 0L
private const val HTTP_CREATED = 201L
private const val HTTP_TEAPOT = 418L
private const val HTTP_MISMATCHED_CODE = 419L
private const val HTTP_UNAUTHORIZED = 401L
private const val HTTP_UNAVAILABLE = 503L
private const val HTTP_MAX = 999L
private const val HTTP_OUT_OF_RANGE = 1000L
private const val HTTP_SERVER_ERROR = 500
private const val HTTP_SERVER_LIMIT = 599
private const val BOOKMARK_COUNT = 2
private const val SCRIPT_COUNT = 1
private const val SECRET_PASSWORD = "hunter2-secret"
private const val SECRET_TOKEN = "token-secret-value"
private const val SECRET_URL = "https://alice:$SECRET_PASSWORD@example.invalid/dav?token=$SECRET_TOKEN"
private const val IMPORT_SUCCESS_ENGLISH =
    "Restored: 2 bookmarks, 1 script, 0 custom ad filters, 0 ad subscriptions, " +
        "0 history entries, 0 tabs, 0 downloads, 0 saved passwords, 0 saved pages, " +
        "0 search history entries. Settings imported."
private const val IMPORT_SUCCESS_INDONESIAN =
    "Dipulihkan: 2 bookmark, 1 skrip, 0 filter kustom, 0 langganan filter, 0 riwayat, " +
        "0 tab, 0 unduhan, 0 kata sandi, 0 halaman tersimpan, 0 pencarian. Pengaturan diimpor."

private data class StatusLabelCase(
    val code: String,
    val labelRes: Int,
)

private val STATUS_LABEL_CASES =
    listOf(
        StatusLabelCase(WebDavCode.IMPORT_CANCELLED, R.string.msg_backup_import_cancelled),
        StatusLabelCase(WebDavCode.INVALID_FORMAT, R.string.msg_backup_invalid_format),
        StatusLabelCase(WebDavCode.PENDING_BUSY, R.string.msg_backup_invalid_format),
        StatusLabelCase(WebDavCode.ENCRYPTION_REQUIRED, R.string.msg_backup_encrypted_need_enable),
        StatusLabelCase(WebDavCode.PASSPHRASE_MISSING, R.string.msg_backup_passphrase_missing),
        StatusLabelCase(WebDavCode.PLAINTEXT_MISMATCH, R.string.msg_backup_plaintext_mismatch),
        StatusLabelCase(WebDavCode.TOO_LARGE, R.string.msg_backup_too_large),
        StatusLabelCase(WebDavCode.UNKNOWN_VERSION, R.string.msg_backup_unknown_version),
        StatusLabelCase("http_401", R.string.error_http_unauthorized),
        StatusLabelCase("http_403", R.string.error_http_forbidden),
        StatusLabelCase("http_404", R.string.error_http_not_found),
        StatusLabelCase("crypto_wrong_passphrase", R.string.msg_backup_wrong_passphrase),
        StatusLabelCase("crypto_tampered", R.string.msg_backup_corrupted),
        StatusLabelCase("crypto_unknown_suite", R.string.msg_backup_unknown_encryption),
        StatusLabelCase("crypto_unknown_version", R.string.msg_backup_unknown_version),
        StatusLabelCase("crypto_too_large", R.string.msg_backup_too_large),
        StatusLabelCase("webdav_insecure_url", R.string.error_url_https_required),
        StatusLabelCase("webdav_empty_response", R.string.error_webdav_empty_response),
        StatusLabelCase("webdav_redirect", R.string.error_webdav_redirect),
        StatusLabelCase("webdav_weak_passphrase", R.string.msg_backup_passphrase_too_weak),
        StatusLabelCase("webdav_encryption_failed", R.string.error_webdav_encryption_failed),
        StatusLabelCase("network_timeout", R.string.error_timeout),
        StatusLabelCase("network_host_not_found", R.string.error_host_not_found),
        StatusLabelCase("network_ssl", R.string.error_ssl),
        StatusLabelCase("invalid_url", R.string.error_invalid_url),
        StatusLabelCase("network_unavailable", R.string.error_network_unavailable),
        StatusLabelCase("network_io", R.string.error_network_generic),
        StatusLabelCase("encryption_failed", R.string.msg_encryption_failed),
        StatusLabelCase("unknown", R.string.error_unknown),
    )

/**
 * Tests the code plus numeric arguments to render path of the structured WebDAV
 * last-sync statuses, including both app languages and redaction of failures.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class WebDavStructuredStatusTest {
    /** Returns the Robolectric application context. */
    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    /** Returns resources for [language]. */
    private fun resources(language: String): Resources =
        AppLanguage.wrap(base = appContext(), value = language).resources

    /** Verifies every handler label code maps to its resource and renders in both languages. */
    @Test
    public fun `every handler status code maps and renders in both languages`() {
        val indonesian = resources(INDONESIAN)
        val english = resources(ENGLISH)

        STATUS_LABEL_CASES.forEach { case ->
            assertEquals("label of ${case.code}", case.labelRes, webDavStatusLabelRes(case.code))
            assertEquals(
                "indonesian text of ${case.code}",
                indonesian.getString(case.labelRes),
                webDavStatusText(code = case.code, args = emptyList(), resources = indonesian),
            )
            assertEquals(
                "english text of ${case.code}",
                english.getString(case.labelRes),
                webDavStatusText(code = case.code, args = emptyList(), resources = english),
            )
        }
    }

    /** Verifies upload success keeps its numeric HTTP argument in both languages. */
    @Test
    public fun `upload success renders its numeric argument`() {
        val indonesian = resources(INDONESIAN)
        val english = resources(ENGLISH)

        assertEquals(R.string.msg_upload_success, webDavStatusLabelRes(WebDavCode.UPLOAD_SUCCESS))
        assertEquals(
            indonesian.getString(R.string.msg_upload_success, HTTP_CREATED.toInt()),
            webDavStatusText(WebDavCode.UPLOAD_SUCCESS, listOf(HTTP_CREATED), indonesian),
        )
        assertEquals(
            english.getString(R.string.msg_upload_success, HTTP_CREATED.toInt()),
            webDavStatusText(WebDavCode.UPLOAD_SUCCESS, listOf(HTTP_CREATED), english),
        )
    }

    /** Verifies HTTP server and generic statuses keep their numeric argument in both languages. */
    @Test
    public fun `http statuses render their numeric arguments`() {
        val indonesian = resources(INDONESIAN)
        val english = resources(ENGLISH)

        assertEquals(R.string.error_http_server, webDavStatusLabelRes("http_5xx"))
        assertEquals(
            english.getString(R.string.error_http_server, HTTP_UNAVAILABLE.toInt()),
            webDavStatusText("http_5xx", listOf(HTTP_UNAVAILABLE), english),
        )
        assertEquals(
            indonesian.getString(R.string.error_http_server, HTTP_UNAVAILABLE.toInt()),
            webDavStatusText("http_5xx", listOf(HTTP_UNAVAILABLE), indonesian),
        )

        assertEquals(R.string.error_http_generic, webDavStatusLabelRes("http_418"))
        assertEquals(
            english.getString(R.string.error_http_generic, HTTP_TEAPOT.toInt()),
            webDavStatusText("http_418", listOf(HTTP_TEAPOT), english),
        )
        assertEquals(
            indonesian.getString(R.string.error_http_generic, HTTP_TEAPOT.toInt()),
            webDavStatusText("http_418", listOf(HTTP_TEAPOT), indonesian),
        )
    }

    /** Verifies malformed HTTP codes are never labelled or rendered. */
    @Test
    public fun `malformed http codes are never labelled or rendered`() {
        val english = resources(ENGLISH)

        listOf("http_1000", "http_-1", "http_+80", "http_abc", "http_", "http_1_000").forEach { code ->
            assertNull("label of $code", webDavStatusLabelRes(code))
            assertNull("text of $code", webDavStatusText(code, listOf(HTTP_OUT_OF_RANGE), english))
            assertNull("empty args text of $code", webDavStatusText(code, emptyList(), english))
        }
    }

    /** Verifies valid HTTP boundaries render in both generic and server forms. */
    @Test
    public fun `valid http boundaries render`() {
        val english = resources(ENGLISH)

        listOf(HTTP_OK, HTTP_TEAPOT, HTTP_MAX).forEach { code ->
            val statusCode = "http_$code"
            assertEquals(R.string.error_http_generic, webDavStatusLabelRes(statusCode))
            assertEquals(
                english.getString(R.string.error_http_generic, code.toInt()),
                webDavStatusText(statusCode, listOf(code), english),
            )
        }
        assertEquals(R.string.error_http_server, webDavStatusLabelRes("http_5xx"))
        assertEquals(
            english.getString(R.string.error_http_server, HTTP_SERVER_ERROR),
            webDavStatusText("http_5xx", listOf(HTTP_SERVER_ERROR.toLong()), english),
        )
        assertEquals(
            english.getString(R.string.error_http_server, HTTP_SERVER_LIMIT),
            webDavStatusText("http_5xx", listOf(HTTP_SERVER_LIMIT.toLong()), english),
        )
        assertEquals(
            english.getString(R.string.error_http_unauthorized),
            webDavStatusText("http_401", listOf(HTTP_UNAUTHORIZED), english),
        )
    }

    /** Verifies HTTP arguments must match their code, arity and range. */
    @Test
    public fun `http arguments must match their code`() {
        val english = resources(ENGLISH)

        assertNull(webDavStatusText("http_418", emptyList(), english))
        assertNull(webDavStatusText("http_418", listOf(HTTP_OUT_OF_RANGE), english))
        assertNull(webDavStatusText("http_418", listOf(HTTP_MISMATCHED_CODE), english))
        assertNull(webDavStatusText("http_418", listOf(HTTP_TEAPOT, HTTP_TEAPOT), english))
        assertNull(webDavStatusText("http_418", listOf(-1L), english))
        assertNull(webDavStatusText("http_5xx", emptyList(), english))
        assertNull(webDavStatusText("http_5xx", listOf(HTTP_OUT_OF_RANGE), english))
        assertNull(webDavStatusText("http_5xx", listOf(HTTP_TEAPOT), english))
        assertNull(webDavStatusText("http_401", listOf(HTTP_OUT_OF_RANGE), english))
        assertNull(webDavStatusText("http_401", listOf(HTTP_TEAPOT), english))
        assertNull(webDavStatusText("http_401", listOf(HTTP_UNAUTHORIZED, HTTP_UNAUTHORIZED), english))
    }

    /** Verifies the import summary is rebuilt from counts and the settings flag in both languages. */
    @Test
    public fun `import success renders counts and settings flag in both languages`() {
        val indonesian = resources(INDONESIAN)
        val english = resources(ENGLISH)
        val counts = BackupImportCounts(bookmarks = BOOKMARK_COUNT, scripts = SCRIPT_COUNT, settingsImported = true)
        val args = counts.toWebDavStatusArgs()
        val status = webDavImportStatus(counts = counts, firstFromWriter = false, message = "legacy")

        assertEquals(WebDavCode.IMPORT_SUCCESS, status.code)
        assertEquals(args, status.args)
        assertEquals(counts, webDavStatusCounts(args))
        assertEquals(IMPORT_SUCCESS_ENGLISH, webDavStatusText(status.code, args, english))
        assertEquals(IMPORT_SUCCESS_INDONESIAN, webDavStatusText(status.code, args, indonesian))
    }

    /** Verifies the first-from-writer import adds its suffix in the active language. */
    @Test
    public fun `first from writer import adds the localized suffix`() {
        val counts = BackupImportCounts(bookmarks = BOOKMARK_COUNT, scripts = SCRIPT_COUNT, settingsImported = true)
        val args = counts.toWebDavStatusArgs()
        val status = webDavImportStatus(counts = counts, firstFromWriter = true, message = "legacy")

        assertEquals(WebDavCode.IMPORT_FIRST_FROM_WRITER, status.code)
        val english = webDavStatusText(status.code, args, resources(ENGLISH))
        val indonesian = webDavStatusText(status.code, args, resources(INDONESIAN))
        assertNotNull(english)
        assertNotNull(indonesian)
        assertTrue(english.orEmpty().startsWith("Restored: 2 bookmarks"))
        assertTrue(english.orEmpty().endsWith("(first backup from this writer’s device)"))
        assertTrue(indonesian.orEmpty().endsWith("(backup pertama dari perangkat penulis ini)"))
    }

    /** Verifies malformed import arguments are rejected instead of rendered. */
    @Test
    public fun `malformed import arguments are rejected`() {
        val english = resources(ENGLISH)

        assertNull(webDavStatusCounts(emptyList()))
        assertNull(webDavStatusCounts(listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L)))
        assertNull(webDavStatusCounts(listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 2L)))
        assertNull(webDavStatusCounts(listOf(-1L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L)))
        assertNull(webDavStatusText(WebDavCode.IMPORT_SUCCESS, listOf(1L), english))
        assertNull(webDavStatusText(WebDavCode.UPLOAD_SUCCESS, emptyList(), english))
        assertNull(webDavStatusText("webdav_future_status", emptyList(), english))
    }

    /** Verifies a mapped HTTP failure keeps its stable code and numeric argument. */
    @Test
    public fun `mapped http failure keeps code and numeric argument`() {
        val english = resources(ENGLISH)
        val httpSpec =
            redactBackupSpec(
                NoxErrorMapper.mapWebDavFailure(
                    WebDavSyncException(
                        reason = WebDavSyncReason.HTTP_ERROR,
                        httpCode = HTTP_SERVER_ERROR,
                        message = "failed",
                    ),
                ),
            )
        val status = webDavStatusFromSpec(httpSpec, message = "")

        assertEquals("http_5xx", status.code)
        assertEquals(listOf(HTTP_SERVER_ERROR.toLong()), status.args)
        assertEquals(
            english.getString(R.string.error_http_server, HTTP_SERVER_ERROR),
            webDavStatusText(status.code, status.args, english),
        )
    }

    /** Verifies a mapped network timeout keeps its stable code without arguments. */
    @Test
    public fun `mapped network failure keeps code without arguments`() {
        val english = resources(ENGLISH)
        val timeout = redactBackupSpec(NoxErrorMapper.mapWebDavFailure(SocketTimeoutException("timed out")))
        val status = webDavStatusFromSpec(timeout, message = "")

        assertEquals("network_timeout", status.code)
        assertTrue(status.args.isEmpty())
        assertEquals(
            english.getString(R.string.error_timeout),
            webDavStatusText(status.code, status.args, english),
        )
    }

    /** Verifies secrets in exception text or URLs stay out of statuses, arguments and diagnostics. */
    @Test
    public fun `statuses arguments and diagnostics never keep secret text`() {
        val english = resources(ENGLISH)
        val failure =
            WebDavSyncException(
                reason = WebDavSyncReason.INSECURE_URL,
                message = "password=$SECRET_PASSWORD at $SECRET_URL",
            )
        val spec = redactBackupSpec(NoxErrorMapper.mapWebDavFailure(failure))
        val status = webDavStatusFromSpec(spec, message = "")
        val rendered = webDavStatusText(status.code, status.args, english).orEmpty()

        assertEquals("webdav_insecure_url", status.code)
        assertTrue(status.args.isEmpty())
        assertFalse(status.code.contains(SECRET_PASSWORD))
        assertFalse(rendered.contains(SECRET_PASSWORD))
        assertFalse(rendered.contains(SECRET_TOKEN))
        assertFalse(rendered.contains("example.invalid"))
        val detail = spec.technicalDetail.orEmpty()
        assertFalse(detail.contains(SECRET_PASSWORD))
        assertFalse(detail.contains(SECRET_TOKEN))
        assertFalse(detail.contains("example.invalid"))
    }

    /** Verifies only numeric format arguments are captured into a persisted status. */
    @Test
    public fun `non numeric spec arguments are never persisted`() {
        val spec =
            UserErrorSpec(
                messageRes = R.string.error_unknown,
                formatArgs = listOf(SECRET_URL, SECRET_PASSWORD),
                technicalDetail = SECRET_URL,
                code = "unknown",
            )

        val status = webDavStatusFromSpec(spec, message = "")

        assertEquals("unknown", status.code)
        assertTrue(status.args.isEmpty())
    }
}
