package com.onlasdan.nox.network

/** Why a filter-list download failed. */
public enum class FilterDownloadReason {
    /** The subscription URL is not an absolute https URL. */
    INSECURE_URL,

    /** The server answered with a non-2xx status. */
    HTTP_ERROR,
}

/**
 * A typed filter-list download failure. The reason classifies the failure
 * without parsing the message, [httpCode] keeps the server status when one
 * exists, and [cause] keeps the original exception when there is one.
 */
public class FilterDownloadException(
    /** The failure reason. */
    public val reason: FilterDownloadReason,
    /** The HTTP status, when the failure came from a response. */
    public val httpCode: Int? = null,
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)
