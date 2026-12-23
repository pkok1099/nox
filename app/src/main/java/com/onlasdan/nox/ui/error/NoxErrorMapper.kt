package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BackupCryptoError
import com.onlasdan.nox.data.local.BackupCryptoException
import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.network.WebDavSyncException
import com.onlasdan.nox.network.WebDavSyncReason
import java.io.FileNotFoundException
import java.io.IOException
import java.net.ConnectException
import java.net.MalformedURLException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_5XX_MIN = 500
private const val HTTP_5XX_MAX = 599
private const val MAX_CAUSE_DEPTH = 4
private const val ERROR_CODE_UNKNOWN = "unknown"
private const val CODE_WEBDAV_REDIRECT = "webdav_redirect"

private val NETWORK_UNAVAILABLE_TYPES = setOf(ConnectException::class, NoRouteToHostException::class)

private val WEBDAV_STATIC_ERRORS: Map<WebDavSyncReason, Pair<Int, String>> =
    mapOf(
        WebDavSyncReason.INSECURE_URL to (R.string.error_url_https_required to "webdav_insecure_url"),
        WebDavSyncReason.EMPTY_RESPONSE to (R.string.error_webdav_empty_response to "webdav_empty_response"),
        WebDavSyncReason.TOO_LARGE to (R.string.msg_backup_too_large to "webdav_too_large"),
        WebDavSyncReason.REDIRECT_LOOP to (R.string.error_webdav_redirect to CODE_WEBDAV_REDIRECT),
        WebDavSyncReason.REDIRECT_MISSING_LOCATION to (R.string.error_webdav_redirect to CODE_WEBDAV_REDIRECT),
        WebDavSyncReason.REDIRECT_INVALID to (R.string.error_webdav_redirect to CODE_WEBDAV_REDIRECT),
        WebDavSyncReason.REDIRECT_CROSS_ORIGIN to (R.string.error_webdav_redirect to CODE_WEBDAV_REDIRECT),
        WebDavSyncReason.REDIRECT_METHOD_NOT_ALLOWED to (R.string.error_webdav_redirect to CODE_WEBDAV_REDIRECT),
        WebDavSyncReason.WEAK_PASSPHRASE to
            (R.string.msg_backup_passphrase_too_weak to "webdav_weak_passphrase"),
        WebDavSyncReason.ENCRYPTION_FAILED to
            (R.string.error_webdav_encryption_failed to "webdav_encryption_failed"),
    )

/**
 * Maps failures to friendly messages by type or code, never by parsing the
 * exception message. The returned [UserErrorSpec.technicalDetail] keeps a
 * redacted detail for [NoxErrorDiagnostics].
 */
public object NoxErrorMapper {
    /**
     * Maps an HTTP status to a friendly message.
     * @param code the HTTP status code.
     */
    public fun mapHttpStatus(code: Int): UserErrorSpec {
        val (messageRes, formatArgs, errorCode) =
            when (code) {
                HTTP_UNAUTHORIZED -> {
                    Triple(R.string.error_http_unauthorized, emptyList<Any>(), "http_401")
                }

                HTTP_FORBIDDEN -> {
                    Triple(R.string.error_http_forbidden, emptyList<Any>(), "http_403")
                }

                HTTP_NOT_FOUND -> {
                    Triple(R.string.error_http_not_found, emptyList<Any>(), "http_404")
                }

                in HTTP_5XX_MIN..HTTP_5XX_MAX -> {
                    Triple(R.string.error_http_server, listOf<Any>(code), "http_5xx")
                }

                else -> {
                    Triple(R.string.error_http_generic, listOf<Any>(code), "http_$code")
                }
            }
        return UserErrorSpec(messageRes = messageRes, formatArgs = formatArgs, code = errorCode)
    }

    /**
     * Maps a backup crypto failure code to a friendly message.
     * @param error the crypto failure code.
     * @param technicalDetail the original technical detail, redacted before use.
     */
    public fun mapBackupCryptoError(error: BackupCryptoError, technicalDetail: String? = null): UserErrorSpec {
        val (messageRes, code) =
            when (error) {
                BackupCryptoError.E_WRONG_PASSPHRASE -> {
                    R.string.msg_backup_wrong_passphrase to
                        "crypto_wrong_passphrase"
                }

                BackupCryptoError.E_TAMPERED -> {
                    R.string.msg_backup_corrupted to "crypto_tampered"
                }

                BackupCryptoError.E_UNKNOWN_SUITE -> {
                    R.string.msg_backup_unknown_encryption to "crypto_unknown_suite"
                }

                BackupCryptoError.E_UNKNOWN_VERSION -> {
                    R.string.msg_backup_unknown_version to "crypto_unknown_version"
                }

                BackupCryptoError.E_TOO_LARGE -> {
                    R.string.msg_backup_too_large to "crypto_too_large"
                }
            }
        return userErrorSpec(messageRes = messageRes, code = code, technicalDetail = technicalDetail)
    }

    /**
     * Maps a network-style throwable to a friendly message.
     * @param error the original failure.
     */
    public fun mapNetworkFailure(error: Throwable): UserErrorSpec {
        val detail = throwableDetail(error)
        val mapped = mapNetworkError(error)
        return if (mapped == null) {
            userErrorSpec(R.string.error_unknown, ERROR_CODE_UNKNOWN, detail)
        } else {
            userErrorSpec(messageRes = mapped.first, code = mapped.second, technicalDetail = detail)
        }
    }

    /**
     * Maps a WebDAV failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapWebDavFailure(error: Throwable): UserErrorSpec {
        val detail = throwableDetail(error)
        return when (error) {
            is WebDavSyncException -> {
                mapWebDavReason(error = error, detail = detail)
            }

            is BackupCryptoException -> {
                mapBackupCryptoError(error = error.error, technicalDetail = detail)
            }

            is BodyTooLargeException -> {
                userErrorSpec(R.string.msg_backup_too_large, "webdav_too_large", detail)
            }

            else -> {
                mapNetworkFailure(error)
            }
        }
    }

    /**
     * Maps a local backup import failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapBackupFailure(error: Throwable): UserErrorSpec {
        val detail = throwableDetail(error)
        if (error is BackupCryptoException) {
            return mapBackupCryptoError(error = error.error, technicalDetail = detail)
        }
        return mapStorageOrIoFailure(error = error, detail = detail)
            ?: userErrorSpec(R.string.error_unknown, ERROR_CODE_UNKNOWN, detail)
    }

    /**
     * Maps a local backup export failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapBackupExportFailure(error: Throwable): UserErrorSpec =
        if (error is IOException) {
            userErrorSpec(R.string.error_file_write_failed, "file_write_failed", throwableDetail(error))
        } else {
            mapBackupFailure(error)
        }

    /**
     * Maps an encryption failure that is not a backup envelope classification.
     * @param error the original failure.
     */
    public fun mapEncryptionFailure(error: Throwable): UserErrorSpec =
        userErrorSpec(R.string.msg_encryption_failed, "encryption_failed", throwableDetail(error))

    /**
     * Maps a classified storage failure to a friendly message.
     * @param reason the storage failure reason.
     * @param technicalDetail the original technical detail, redacted before use.
     */
    public fun mapStorageFailure(reason: StorageFailureReason, technicalDetail: String? = null): UserErrorSpec {
        val (messageRes, code) =
            when (reason) {
                StorageFailureReason.FULL -> R.string.error_storage_full to "storage_full"
                StorageFailureReason.PERMISSION -> R.string.error_storage_permission to "storage_permission"
                StorageFailureReason.NOT_FOUND -> R.string.error_file_not_found to "file_not_found"
                StorageFailureReason.WRITE_FAILED -> R.string.error_storage_write_failed to "storage_write_failed"
                StorageFailureReason.READ_FAILED -> R.string.error_file_read_failed to "file_read_failed"
            }
        return userErrorSpec(messageRes = messageRes, code = code, technicalDetail = technicalDetail)
    }

    /**
     * Returns the failure class and redacted message, including its causes.
     * @param error the original failure.
     */
    public fun throwableDetail(error: Throwable): String {
        val builder = StringBuilder()
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < MAX_CAUSE_DEPTH) {
            if (builder.isNotEmpty()) {
                builder.append(" <- ")
            }
            builder
                .append(current.javaClass.name)
                .append(": ")
                .append(redactUrlsInText(current.message.orEmpty()))
            current = current.cause
            depth++
        }
        return builder.toString()
    }
}

/** Returns the resource and code of a network failure, or null for an unknown error. */
internal fun mapNetworkError(error: Throwable): Pair<Int, String>? =
    when (error) {
        is SocketTimeoutException -> {
            R.string.error_timeout to "network_timeout"
        }

        is UnknownHostException -> {
            R.string.error_host_not_found to "network_host_not_found"
        }

        is SSLException -> {
            R.string.error_ssl to "network_ssl"
        }

        is MalformedURLException -> {
            R.string.error_invalid_url to "invalid_url"
        }

        is IOException -> {
            mapGenericNetworkError(error)
        }

        else -> {
            null
        }
    }

/** Maps a typed WebDAV reason while keeping the redacted detail. */
internal fun mapWebDavReason(error: WebDavSyncException, detail: String): UserErrorSpec {
    if (error.reason == WebDavSyncReason.HTTP_ERROR) {
        return NoxErrorMapper.mapHttpStatus(error.httpCode ?: 0).copy(technicalDetail = detail)
    }
    val mapped = WEBDAV_STATIC_ERRORS[error.reason] ?: (R.string.error_unknown to ERROR_CODE_UNKNOWN)
    return userErrorSpec(messageRes = mapped.first, code = mapped.second, technicalDetail = detail)
}

/** Maps a backup storage or file failure while keeping the redacted detail. */
internal fun mapStorageOrIoFailure(error: Throwable, detail: String): UserErrorSpec? =
    when (error) {
        is NoxStorageException -> NoxErrorMapper.mapStorageFailure(reason = error.reason, technicalDetail = detail)
        is BodyTooLargeException -> userErrorSpec(R.string.error_backup_too_large, "backup_too_large", detail)
        is FileNotFoundException -> userErrorSpec(R.string.error_file_not_found, "file_not_found", detail)
        is SecurityException -> userErrorSpec(R.string.error_storage_permission, "storage_permission", detail)
        is IOException -> userErrorSpec(R.string.error_file_read_failed, "file_read_failed", detail)
        else -> null
    }

/** Maps a generic IO failure to the unavailable or generic network message. */
private fun mapGenericNetworkError(error: Throwable): Pair<Int, String> =
    if (error::class in NETWORK_UNAVAILABLE_TYPES) {
        R.string.error_network_unavailable to "network_unavailable"
    } else {
        R.string.error_network_generic to "network_io"
    }
