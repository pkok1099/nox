package com.onlasdan.nox.network

/** Why one WebDAV sync request failed. */
public enum class WebDavSyncReason {
    /** The server address is not an absolute https URL. */
    INSECURE_URL,

    /** The server answered with a non-2xx status. */
    HTTP_ERROR,

    /** A successful response carried no backup body. */
    EMPTY_RESPONSE,

    /** The downloaded backup is above the size limit. */
    TOO_LARGE,

    /** The request was redirected too many times. */
    REDIRECT_LOOP,

    /** A redirect response did not carry a Location header. */
    REDIRECT_MISSING_LOCATION,

    /** The redirect Location could not be resolved as a URL. */
    REDIRECT_INVALID,

    /** The redirect pointed at a different origin. */
    REDIRECT_CROSS_ORIGIN,

    /** The method must not follow a 303 redirect. */
    REDIRECT_METHOD_NOT_ALLOWED,

    /** The upload passphrase is below the entropy floor. */
    WEAK_PASSPHRASE,

    /** Sealing the backup payload failed. */
    ENCRYPTION_FAILED,
}

/**
 * A typed WebDAV failure. The reason classifies the failure without parsing
 * the message, [httpCode] keeps the server status when one exists, and
 * [cause] keeps the original exception when there is one.
 */
public class WebDavSyncException(
    /** The failure reason. */
    public val reason: WebDavSyncReason,
    /** The HTTP status, when the failure came from a response. */
    public val httpCode: Int? = null,
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)
