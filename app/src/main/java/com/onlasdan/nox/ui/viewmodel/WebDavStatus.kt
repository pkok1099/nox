package com.onlasdan.nox.ui.viewmodel

import android.content.res.Resources
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.BackupImportCounts
import com.onlasdan.nox.ui.error.UserErrorSpec

private const val IMPORT_STATUS_ARG_COUNT = 11
private const val MAX_STATUS_ARGS = 32
private const val HTTP_CODE_PREFIX = "http_"
private const val HTTP_CODE_MIN = 0L
private const val HTTP_CODE_MAX = 999L
private const val HTTP_SERVER_CODE = "http_5xx"
private const val HTTP_SERVER_MIN = 500L
private const val HTTP_SERVER_MAX = 599L

/** Labels whose text embeds the validated HTTP status argument. */
private val HTTP_FORMATTED_LABELS: Set<Int> = setOf(R.string.error_http_server, R.string.error_http_generic)

/**
 * The structured last-sync status of WebDAV sync: a stable code, safe numeric
 * arguments and the localized legacy message kept for old readers.
 */
internal data class WebDavStatus(
    /** The stable code persisted in [WebDavSyncSettings.lastSyncStatusCode]. */
    val code: String,
    /** The safe numeric arguments persisted in [WebDavSyncSettings.lastSyncStatusArgs]. */
    val args: List<Long> = emptyList(),
    /** The message in the language active when the status was produced. */
    val message: String,
)

/** Stable status codes produced by the WebDAV sync handler outside the error mapper. */
internal object WebDavCode {
    /** A successful upload with the HTTP status as its first argument. */
    const val UPLOAD_SUCCESS: String = "webdav_upload_success"

    /** A successful import with the ten added counts and the settings flag. */
    const val IMPORT_SUCCESS: String = "webdav_import_success"

    /** A successful import that was also the first backup from its writer. */
    const val IMPORT_FIRST_FROM_WRITER: String = "webdav_import_first_from_writer"

    /** The user dismissed the pending backup without importing it. */
    const val IMPORT_CANCELLED: String = "webdav_import_cancelled"

    /** The downloaded payload could not be turned into a safe backup preview. */
    const val INVALID_FORMAT: String = "webdav_invalid_format"

    /** Another pending import already occupied the single restore slot. */
    const val PENDING_BUSY: String = "webdav_pending_busy"

    /** The backup is encrypted while encryption is disabled. */
    const val ENCRYPTION_REQUIRED: String = "webdav_encryption_required"

    /** The encryption passphrase has not been set. */
    const val PASSPHRASE_MISSING: String = "webdav_passphrase_missing"

    /** The server served a plaintext backup while encryption is enabled. */
    const val PLAINTEXT_MISMATCH: String = "webdav_plaintext_mismatch"

    /** The downloaded backup exceeded the size limit. */
    const val TOO_LARGE: String = "webdav_too_large"

    /** The backup envelope version is unknown. */
    const val UNKNOWN_VERSION: String = "webdav_unknown_version"
}

/** The code-to-label map for the statuses that render from one string resource. */
private val WEBDAV_STATUS_LABELS: Map<String, Int> =
    mapOf(
        WebDavCode.UPLOAD_SUCCESS to R.string.msg_upload_success,
        WebDavCode.IMPORT_CANCELLED to R.string.msg_backup_import_cancelled,
        WebDavCode.INVALID_FORMAT to R.string.msg_backup_invalid_format,
        WebDavCode.PENDING_BUSY to R.string.msg_backup_invalid_format,
        WebDavCode.ENCRYPTION_REQUIRED to R.string.msg_backup_encrypted_need_enable,
        WebDavCode.PASSPHRASE_MISSING to R.string.msg_backup_passphrase_missing,
        WebDavCode.PLAINTEXT_MISMATCH to R.string.msg_backup_plaintext_mismatch,
        WebDavCode.TOO_LARGE to R.string.msg_backup_too_large,
        WebDavCode.UNKNOWN_VERSION to R.string.msg_backup_unknown_version,
        "http_401" to R.string.error_http_unauthorized,
        "http_403" to R.string.error_http_forbidden,
        "http_404" to R.string.error_http_not_found,
        HTTP_SERVER_CODE to R.string.error_http_server,
        "crypto_wrong_passphrase" to R.string.msg_backup_wrong_passphrase,
        "crypto_tampered" to R.string.msg_backup_corrupted,
        "crypto_unknown_suite" to R.string.msg_backup_unknown_encryption,
        "crypto_unknown_version" to R.string.msg_backup_unknown_version,
        "crypto_too_large" to R.string.msg_backup_too_large,
        "webdav_insecure_url" to R.string.error_url_https_required,
        "webdav_empty_response" to R.string.error_webdav_empty_response,
        "webdav_redirect" to R.string.error_webdav_redirect,
        "webdav_weak_passphrase" to R.string.msg_backup_passphrase_too_weak,
        "webdav_encryption_failed" to R.string.error_webdav_encryption_failed,
        "network_timeout" to R.string.error_timeout,
        "network_host_not_found" to R.string.error_host_not_found,
        "network_ssl" to R.string.error_ssl,
        "invalid_url" to R.string.error_invalid_url,
        "network_unavailable" to R.string.error_network_unavailable,
        "network_io" to R.string.error_network_generic,
        "encryption_failed" to R.string.msg_encryption_failed,
        "unknown" to R.string.error_unknown,
    )

/** Builds a structured status from a mapped error and its localized message. */
internal fun webDavStatusFromSpec(spec: UserErrorSpec, message: String): WebDavStatus =
    WebDavStatus(
        code = spec.code,
        args = spec.formatArgs.mapNotNull { (it as? Number)?.toLong() }.take(MAX_STATUS_ARGS),
        message = message,
    )

/** Returns the status arguments that carry [this] import counts and the settings flag. */
internal fun BackupImportCounts.toWebDavStatusArgs(): List<Long> =
    listOf(
        bookmarks.toLong(),
        scripts.toLong(),
        adFilters.toLong(),
        adSubscriptions.toLong(),
        history.toLong(),
        tabs.toLong(),
        downloads.toLong(),
        savedPasswords.toLong(),
        savedPages.toLong(),
        searchHistory.toLong(),
        if (settingsImported) {
            1L
        } else {
            0L
        },
    )

/** Restores the import counts from safe status arguments, or null when they are malformed. */
internal fun webDavStatusCounts(args: List<Long>): BackupImportCounts? {
    if (args.size != IMPORT_STATUS_ARG_COUNT) {
        return null
    }
    if (args.any { it !in 0L..Int.MAX_VALUE.toLong() } || args.last() !in 0L..1L) {
        return null
    }
    val values = args.map { it.toInt() }
    return BackupImportCounts(
        bookmarks = values[0],
        scripts = values[1],
        adFilters = values[2],
        adSubscriptions = values[3],
        history = values[4],
        tabs = values[5],
        downloads = values[6],
        savedPasswords = values[7],
        savedPages = values[8],
        searchHistory = values[9],
        settingsImported = values[10] == 1,
    )
}

/**
 * Returns the string resource of a status code, or null for an unknown code.
 * Generic HTTP codes (`http_<digits>`, 0..999) share [R.string.error_http_generic].
 */
@StringRes
internal fun webDavStatusLabelRes(code: String): Int? =
    WEBDAV_STATUS_LABELS[code]
        ?: if (code.httpStatusCode != null) {
            R.string.error_http_generic
        } else {
            null
        }

/** Parsed HTTP status of a generic `http_<digits>` code, or null when malformed. */
private val String.httpStatusCode: Int?
    get() =
        takeIf { startsWith(HTTP_CODE_PREFIX) }
            ?.removePrefix(HTTP_CODE_PREFIX)
            ?.takeIf { suffix -> suffix.isNotEmpty() && suffix.all { it in '0'..'9' } }
            ?.toLongOrNull()
            ?.takeIf { it in HTTP_CODE_MIN..HTTP_CODE_MAX }
            ?.toInt()

/**
 * Builds the structured status for a successful import: its counts and flags
 * become numeric arguments, so the summary is re-rendered in the active language.
 */
internal fun webDavImportStatus(
    counts: BackupImportCounts,
    firstFromWriter: Boolean,
    message: String,
): WebDavStatus =
    WebDavStatus(
        code =
            if (firstFromWriter) {
                WebDavCode.IMPORT_FIRST_FROM_WRITER
            } else {
                WebDavCode.IMPORT_SUCCESS
            },
        args = counts.toWebDavStatusArgs(),
        message = message,
    )

/**
 * Renders a structured status in the language of [resources], or returns null
 * when the code is empty, unknown, or its numeric arguments are malformed so
 * the caller can fall back to the legacy [com.onlasdan.nox.data.model.WebDavSyncSettings.lastSyncStatus].
 */
internal fun webDavStatusText(
    code: String,
    args: List<Long>,
    resources: Resources,
): String? =
    when (code) {
        WebDavCode.UPLOAD_SUCCESS -> {
            val httpCode = args.firstOrNull()?.takeIf { it in HTTP_CODE_MIN..HTTP_CODE_MAX }?.toInt()
            httpCode?.let { resources.getString(R.string.msg_upload_success, it) }
        }

        WebDavCode.IMPORT_SUCCESS -> {
            importSummaryText(args = args, resources = resources)
        }

        WebDavCode.IMPORT_FIRST_FROM_WRITER -> {
            importSummaryText(args = args, resources = resources)?.let { summary ->
                resources.getString(R.string.msg_backup_first_from_writer, summary)
            }
        }

        else -> {
            labelText(code = code, args = args, resources = resources)
        }
    }

/** Renders the import summary from its count arguments. */
private fun importSummaryText(args: List<Long>, resources: Resources): String? =
    webDavStatusCounts(args)?.let { counts -> formatBackupImportSummary(counts, resources) }

/** Returns the single HTTP argument, or null when its arity or value does not match [code]. */
private fun httpStatusArg(code: String, args: List<Long>): Int? {
    val arg = args.singleOrNull()?.takeIf { it in HTTP_CODE_MIN..HTTP_CODE_MAX }?.toInt() ?: return null
    val httpCode = code.httpStatusCode
    return when {
        httpCode != null -> arg.takeIf { it == httpCode }
        code == HTTP_SERVER_CODE -> arg.takeIf { it in HTTP_SERVER_MIN..HTTP_SERVER_MAX }
        else -> null
    }
}

/** Renders a status whose label is a single string resource. */
private fun labelText(
    code: String,
    args: List<Long>,
    resources: Resources,
): String? {
    val labelRes = webDavStatusLabelRes(code) ?: return null
    val httpArg = httpStatusArg(code, args)
    if (code.startsWith(HTTP_CODE_PREFIX) && args.isNotEmpty()) {
        if (httpArg == null) {
            return null
        }
    }
    return if (labelRes in HTTP_FORMATTED_LABELS) {
        httpArg?.let { httpCode -> resources.getString(labelRes, httpCode) }
    } else {
        resources.getString(labelRes)
    }
}
