package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BackupCryptoError
import com.onlasdan.nox.data.local.BackupCryptoException
import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.network.WebDavSyncException
import com.onlasdan.nox.network.WebDavSyncReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.io.IOException
import java.net.ConnectException
import java.net.MalformedURLException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val RAW_DETAIL = "raw technical detail"
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_TEAPOT = 418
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

/**
 * Verifies the type-based mappings of [NoxErrorMapper] and the preserved raw
 * technical detail for diagnostics.
 */
public class NoxErrorMapperTest {
    /** Verifies network exceptions map by type without parsing their message. */
    @Test
    public fun `network failures map by type`() {
        val host = NoxErrorMapper.mapNetworkFailure(UnknownHostException(RAW_DETAIL))
        val timeout = NoxErrorMapper.mapNetworkFailure(SocketTimeoutException(RAW_DETAIL))
        val connect = NoxErrorMapper.mapNetworkFailure(ConnectException(RAW_DETAIL))
        val io = NoxErrorMapper.mapNetworkFailure(IOException(RAW_DETAIL))
        val url = NoxErrorMapper.mapNetworkFailure(MalformedURLException(RAW_DETAIL))
        assertMapped(host, R.string.error_host_not_found, "network_host_not_found")
        assertMapped(timeout, R.string.error_timeout, "network_timeout")
        assertMapped(connect, R.string.error_network_unavailable, "network_unavailable")
        assertMapped(io, R.string.error_network_generic, "network_io")
        assertMapped(url, R.string.error_invalid_url, "invalid_url")
    }

    /** Verifies HTTP statuses select the friendly message and keep the code as an argument. */
    @Test
    public fun `http statuses map with arguments`() {
        val unauthorized = NoxErrorMapper.mapHttpStatus(HTTP_UNAUTHORIZED)
        val forbidden = NoxErrorMapper.mapHttpStatus(HTTP_FORBIDDEN)
        val missing = NoxErrorMapper.mapHttpStatus(HTTP_NOT_FOUND)
        val server = NoxErrorMapper.mapHttpStatus(HTTP_SERVER_ERROR)
        val generic = NoxErrorMapper.mapHttpStatus(HTTP_TEAPOT)
        assertEquals(R.string.error_http_unauthorized, unauthorized.messageRes)
        assertEquals("http_401", unauthorized.code)
        assertEquals(R.string.error_http_forbidden, forbidden.messageRes)
        assertEquals("http_403", forbidden.code)
        assertEquals(R.string.error_http_not_found, missing.messageRes)
        assertEquals("http_404", missing.code)
        assertEquals(R.string.error_http_server, server.messageRes)
        assertEquals(listOf<Any>(HTTP_SERVER_ERROR), server.formatArgs)
        assertEquals("http_5xx", server.code)
        assertEquals(R.string.error_http_generic, generic.messageRes)
        assertEquals(listOf<Any>(HTTP_TEAPOT), generic.formatArgs)
    }

    /** Verifies typed WebDAV reasons map to HTTPS, HTTP, redirect and passphrase messages. */
    @Test
    public fun `webdav failures map by typed reason`() {
        val insecure =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(WebDavSyncReason.INSECURE_URL, message = RAW_DETAIL),
            )
        val unauthorized =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(WebDavSyncReason.HTTP_ERROR, HTTP_UNAUTHORIZED, RAW_DETAIL),
            )
        val redirect =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(WebDavSyncReason.REDIRECT_CROSS_ORIGIN, message = RAW_DETAIL),
            )
        val weak =
            NoxErrorMapper.mapWebDavFailure(
                WebDavSyncException(WebDavSyncReason.WEAK_PASSPHRASE, message = RAW_DETAIL),
            )
        assertMapped(insecure, R.string.error_url_https_required, "webdav_insecure_url")
        assertMapped(unauthorized, R.string.error_http_unauthorized, "http_401")
        assertMapped(redirect, R.string.error_webdav_redirect, "webdav_redirect")
        assertMapped(weak, R.string.msg_backup_passphrase_too_weak, "webdav_weak_passphrase")
    }

    /** Verifies every backup crypto code keeps its existing message classification. */
    @Test
    public fun `backup crypto errors map for every code`() {
        val expected =
            mapOf(
                BackupCryptoError.E_WRONG_PASSPHRASE to R.string.msg_backup_wrong_passphrase,
                BackupCryptoError.E_TAMPERED to R.string.msg_backup_corrupted,
                BackupCryptoError.E_UNKNOWN_SUITE to R.string.msg_backup_unknown_encryption,
                BackupCryptoError.E_UNKNOWN_VERSION to R.string.msg_backup_unknown_version,
                BackupCryptoError.E_TOO_LARGE to R.string.msg_backup_too_large,
            )
        expected.forEach { (error, resId) ->
            val spec = NoxErrorMapper.mapBackupCryptoError(error = error, technicalDetail = RAW_DETAIL)
            assertEquals(resId, spec.messageRes)
            assertEquals(RAW_DETAIL, spec.technicalDetail)
            assertTrue(spec.code.startsWith("crypto_"))
        }
        val viaException =
            NoxErrorMapper.mapWebDavFailure(
                BackupCryptoException(BackupCryptoError.E_TAMPERED, RAW_DETAIL),
            )
        assertMapped(viaException, R.string.msg_backup_corrupted, "crypto_tampered")
    }

    /** Verifies classified storage failures map without parsing their message. */
    @Test
    public fun `storage failures map by reason`() {
        val full = NoxErrorMapper.mapBackupFailure(NoxStorageException(StorageFailureReason.FULL, RAW_DETAIL))
        val permission =
            NoxErrorMapper.mapBackupFailure(NoxStorageException(StorageFailureReason.PERMISSION, RAW_DETAIL))
        val missing =
            NoxErrorMapper.mapBackupFailure(NoxStorageException(StorageFailureReason.NOT_FOUND, RAW_DETAIL))
        val write =
            NoxErrorMapper.mapBackupFailure(NoxStorageException(StorageFailureReason.WRITE_FAILED, RAW_DETAIL))
        val read =
            NoxErrorMapper.mapBackupFailure(NoxStorageException(StorageFailureReason.READ_FAILED, RAW_DETAIL))
        assertMapped(full, R.string.error_storage_full, "storage_full")
        assertMapped(permission, R.string.error_storage_permission, "storage_permission")
        assertMapped(missing, R.string.error_file_not_found, "file_not_found")
        assertMapped(write, R.string.error_storage_write_failed, "storage_write_failed")
        assertMapped(read, R.string.error_file_read_failed, "file_read_failed")
    }

    /** Verifies backup file and size failures map to friendly storage messages. */
    @Test
    public fun `backup file errors map`() {
        val tooLarge = NoxErrorMapper.mapBackupFailure(BodyTooLargeException(RAW_DETAIL))
        val missing = NoxErrorMapper.mapBackupFailure(FileNotFoundException(RAW_DETAIL))
        val denied = NoxErrorMapper.mapBackupFailure(SecurityException(RAW_DETAIL))
        val io = NoxErrorMapper.mapBackupFailure(IOException(RAW_DETAIL))
        val export = NoxErrorMapper.mapBackupExportFailure(IOException(RAW_DETAIL))
        assertMapped(tooLarge, R.string.error_backup_too_large, "backup_too_large")
        assertMapped(missing, R.string.error_file_not_found, "file_not_found")
        assertMapped(denied, R.string.error_storage_permission, "storage_permission")
        assertMapped(io, R.string.error_file_read_failed, "file_read_failed")
        assertMapped(export, R.string.error_file_write_failed, "file_write_failed")
    }

    /** Verifies unknown failures fall back to a friendly message with the class and message kept. */
    @Test
    public fun `unknown failures keep technical detail`() {
        val network = NoxErrorMapper.mapNetworkFailure(IllegalStateException(RAW_DETAIL))
        assertEquals(R.string.error_unknown, network.messageRes)
        assertEquals("unknown", network.code)
        assertTrue(network.technicalDetail.orEmpty().contains("IllegalStateException"))
        assertTrue(network.technicalDetail.orEmpty().contains(RAW_DETAIL))

        val encryption = NoxErrorMapper.mapEncryptionFailure(IllegalStateException(RAW_DETAIL))
        assertMapped(encryption, R.string.msg_encryption_failed, "encryption_failed")

        val nested = NoxErrorMapper.throwableDetail(IllegalStateException("outer", IOException("inner")))
        assertTrue(nested.contains("IllegalStateException: outer"))
        assertTrue(nested.contains("java.io.IOException: inner"))
    }
}
