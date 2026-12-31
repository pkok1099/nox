package com.onlasdan.nox.ui.error

import androidx.annotation.StringRes

/** The feature area that produced a user-facing error. */
public enum class NoxErrorArea {
    /** WebDAV upload, download and backup import. */
    WEBDAV,

    /** Local data refresh and local entity sync. */
    LOCAL_REFRESH,

    /** DNS test and DoH resolution. */
    DNS,

    /** Ad filter subscription download. */
    AD_FILTER,

    /** File downloads through DownloadManager or SAF. */
    DOWNLOAD,

    /** Full backup and password CSV files. */
    BACKUP,

    /** Bookmark import and export files. */
    BOOKMARK,

    /** Saved offline pages. */
    SAVED_PAGE,

    /** Userscript downloads and refreshes. */
    USER_SCRIPT,

    /** Reader mode extraction. */
    READER,

    /** Main-frame page load failures. */
    PAGE_LOAD,

    /** TLS certificate failures. */
    PAGE_SSL,

    /** File read and write operations. */
    FILE_IO,

    /** Copy and other UI-only actions. */
    UI_ACTION,

    /** Homepage background file operations. */
    BACKGROUND,

    /** Saving passwords through the password store. */
    PASSWORD,

    /** The opt-in next-launch cache cleanup. */
    NEXT_LAUNCH_CLEANUP,
}

/**
 * A user-facing error message plus the technical detail kept out of the
 * primary message. The message resource and arguments are localized by the
 * caller; [technicalDetail] retains the original exception, HTTP or WebView
 * description for diagnostics.
 */
public data class UserErrorSpec(
    /** The string resource of the friendly message. */
    @StringRes public val messageRes: Int,
    /** The format arguments of [messageRes]. */
    public val formatArgs: List<Any> = emptyList(),
    /** The redacted technical detail, when one is available. */
    public val technicalDetail: String? = null,
    /** The stable diagnostic category of this error. */
    public val code: String = "unknown",
)

/**
 * Builds a [UserErrorSpec] with positional arguments for concise mapper branches.
 * @param messageRes the message resource.
 * @param code the stable diagnostic category.
 * @param technicalDetail the original technical detail, redacted before use.
 * @param formatArgs the format arguments of [messageRes].
 */
internal fun userErrorSpec(
    @StringRes messageRes: Int,
    code: String,
    technicalDetail: String? = null,
    formatArgs: List<Any> = emptyList(),
): UserErrorSpec =
    UserErrorSpec(
        messageRes = messageRes,
        formatArgs = formatArgs,
        technicalDetail = technicalDetail?.let(::redactUrlsInText),
        code = code,
    )

/** Why a local storage operation failed. */
public enum class StorageFailureReason {
    /** The destination ran out of space. */
    FULL,

    /** The app may not write to the destination. */
    PERMISSION,

    /** The destination file or document does not exist. */
    NOT_FOUND,

    /** Writing or creating the destination failed for another reason. */
    WRITE_FAILED,

    /** Reading the source failed. */
    READ_FAILED,
}

/**
 * A storage failure classified by [reason], so the mapper never has to parse
 * the message. The original [cause] is preserved.
 */
public class NoxStorageException(
    /** The storage failure reason. */
    public val reason: StorageFailureReason,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Why a file download failed. */
public enum class DownloadFailureReason {
    /** The server answered with a non-2xx status. */
    HTTP_ERROR,

    /** The file is above the download size bound. */
    TOO_LARGE,

    /** The download was cancelled before it completed. */
    CANCELLED,
}

/**
 * A download failure carrying its [reason], optional [httpCode] and the
 * original [cause].
 */
public class NoxDownloadException(
    /** The download failure reason. */
    public val reason: DownloadFailureReason,
    /** The HTTP status, when the failure came from a response. */
    public val httpCode: Int? = null,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
