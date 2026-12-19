package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.network.DnsLookupException
import com.onlasdan.nox.network.DnsLookupReason
import com.onlasdan.nox.network.FilterDownloadException
import com.onlasdan.nox.network.FilterDownloadReason
import java.io.FileNotFoundException
import java.io.IOException
import java.net.UnknownHostException

/**
 * Maps download, filter, DNS and local-refresh failures to friendly messages
 * by type or code. The original detail is kept in
 * [UserErrorSpec.technicalDetail].
 */
public object NoxTransferErrorMapper {
    /**
     * Maps a file download failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapDownloadFailure(error: Throwable): UserErrorSpec {
        val detail = NoxErrorMapper.throwableDetail(error)
        return when {
            error is NoxDownloadException -> {
                mapDownloadReason(error = error, detail = detail)
            }

            error is NoxStorageException -> {
                NoxErrorMapper.mapStorageFailure(reason = error.reason, technicalDetail = detail)
            }

            error is IOException && error !is FileNotFoundException -> {
                NoxErrorMapper.mapNetworkFailure(error)
            }

            else -> {
                mapDownloadFallback(error = error, detail = detail)
                    ?: userErrorSpec(R.string.error_unknown, "unknown", detail)
            }
        }
    }

    /**
     * Maps a filter-list download failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapFilterDownloadFailure(error: Throwable): UserErrorSpec {
        val detail = NoxErrorMapper.throwableDetail(error)
        return when {
            error is FilterDownloadException -> {
                mapFilterReason(error = error, detail = detail)
            }

            error is BodyTooLargeException -> {
                userErrorSpec(R.string.error_filter_too_large, "filter_too_large", detail)
            }

            error is IOException -> {
                NoxErrorMapper.mapNetworkFailure(error)
            }

            else -> {
                userErrorSpec(R.string.error_filter_failed, "filter_failed", detail)
            }
        }
    }

    /**
     * Maps a DNS test or DoH lookup failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapDnsFailure(error: Throwable): UserErrorSpec {
        val detail = NoxErrorMapper.throwableDetail(error)
        return when (error) {
            is DnsLookupException -> mapDnsReason(error = error, detail = detail)
            is UnknownHostException -> userErrorSpec(R.string.error_dns_not_found, "dns_not_found", detail)
            is IOException -> NoxErrorMapper.mapNetworkFailure(error)
            else -> userErrorSpec(R.string.msg_dns_resolution_failed, "dns_failed", detail)
        }
    }

    /**
     * Maps a local data refresh failure to a friendly message.
     * @param error the original failure.
     */
    public fun mapLocalRefreshFailure(error: Throwable): UserErrorSpec =
        if (error is IOException) {
            NoxErrorMapper.mapNetworkFailure(error)
        } else {
            userErrorSpec(R.string.error_unknown, "local_refresh_failed", NoxErrorMapper.throwableDetail(error))
        }

    /** Maps a typed download reason while keeping the original detail. */
    private fun mapDownloadReason(error: NoxDownloadException, detail: String): UserErrorSpec =
        when (error.reason) {
            DownloadFailureReason.HTTP_ERROR -> {
                NoxErrorMapper.mapHttpStatus(error.httpCode ?: 0).copy(technicalDetail = detail)
            }

            DownloadFailureReason.TOO_LARGE -> {
                userErrorSpec(R.string.error_download_too_large, "download_too_large", detail)
            }

            DownloadFailureReason.CANCELLED -> {
                userErrorSpec(R.string.error_download_failed, "download_cancelled", detail)
            }
        }

    /** Maps a typed filter reason while keeping the original detail. */
    private fun mapFilterReason(error: FilterDownloadException, detail: String): UserErrorSpec =
        when (error.reason) {
            FilterDownloadReason.INSECURE_URL -> {
                userErrorSpec(R.string.error_filter_url_https, "filter_insecure_url", detail)
            }

            FilterDownloadReason.HTTP_ERROR -> {
                NoxErrorMapper.mapHttpStatus(error.httpCode ?: 0).copy(technicalDetail = detail)
            }
        }

    /** Maps a typed DNS reason while keeping the original detail. */
    private fun mapDnsReason(error: DnsLookupException, detail: String): UserErrorSpec =
        when (error.reason) {
            DnsLookupReason.EMPTY_DOMAIN -> {
                userErrorSpec(R.string.msg_dns_domain_required, "dns_domain_required", detail)
            }

            DnsLookupReason.INSECURE_ENDPOINT -> {
                userErrorSpec(R.string.msg_doh_url_invalid, "dns_insecure_endpoint", detail)
            }

            DnsLookupReason.HTTP_ERROR -> {
                NoxErrorMapper.mapHttpStatus(error.httpCode ?: 0).copy(technicalDetail = detail)
            }

            DnsLookupReason.NO_ADDRESSES -> {
                userErrorSpec(R.string.error_dns_no_answer, "dns_no_answer", detail)
            }
        }
}

/** Maps the remaining download failure types, or null for an unknown error. */
internal fun mapDownloadFallback(error: Throwable, detail: String): UserErrorSpec? =
    when (error) {
        is BodyTooLargeException -> userErrorSpec(R.string.error_download_too_large, "download_too_large", detail)
        is SecurityException -> userErrorSpec(R.string.error_storage_permission, "storage_permission", detail)
        is FileNotFoundException -> userErrorSpec(R.string.error_file_not_found, "file_not_found", detail)
        else -> null
    }
