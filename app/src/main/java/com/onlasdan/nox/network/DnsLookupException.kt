package com.onlasdan.nox.network

/** Why a DNS lookup failed. */
public enum class DnsLookupReason {
    /** The domain is empty. */
    EMPTY_DOMAIN,

    /** The DoH endpoint is not an https URL. */
    INSECURE_ENDPOINT,

    /** The DoH server answered with a non-2xx status. */
    HTTP_ERROR,

    /** The DoH server returned no addresses. */
    NO_ADDRESSES,
}

/**
 * A typed DNS lookup failure. The reason classifies the failure without
 * parsing the message, [httpCode] keeps the DoH server status when one exists,
 * and [cause] keeps the original exception when there is one.
 */
public class DnsLookupException(
    /** The failure reason. */
    public val reason: DnsLookupReason,
    /** The HTTP status, when the failure came from a DoH response. */
    public val httpCode: Int? = null,
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)
