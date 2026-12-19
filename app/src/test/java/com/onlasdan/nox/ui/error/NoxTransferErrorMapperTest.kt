package com.onlasdan.nox.ui.error

import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.BodyTooLargeException
import com.onlasdan.nox.network.FilterDownloadException
import com.onlasdan.nox.network.FilterDownloadReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

private const val RAW_DETAIL = "raw technical detail"
private const val HTTP_NOT_FOUND = 404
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

/** Verifies download and filter mappings keep typed failures distinct. */
public class NoxTransferErrorMapperTest {
    /** Verifies HTTP, size, cancellation, storage and network download failures map by type. */
    @Test
    public fun `download failures map by type`() {
        val http =
            NoxTransferErrorMapper.mapDownloadFailure(
                NoxDownloadException(DownloadFailureReason.HTTP_ERROR, HTTP_NOT_FOUND, RAW_DETAIL),
            )
        val tooLarge =
            NoxTransferErrorMapper.mapDownloadFailure(
                NoxDownloadException(DownloadFailureReason.TOO_LARGE, message = RAW_DETAIL),
            )
        val cancelled =
            NoxTransferErrorMapper.mapDownloadFailure(
                NoxDownloadException(DownloadFailureReason.CANCELLED, message = RAW_DETAIL),
            )
        val full = NoxTransferErrorMapper.mapDownloadFailure(NoxStorageException(StorageFailureReason.FULL, RAW_DETAIL))
        val timeout = NoxTransferErrorMapper.mapDownloadFailure(SocketTimeoutException(RAW_DETAIL))
        assertMapped(http, R.string.error_http_not_found, "http_404")
        assertMapped(tooLarge, R.string.error_download_too_large, "download_too_large")
        assertMapped(cancelled, R.string.error_download_failed, "download_cancelled")
        assertMapped(full, R.string.error_storage_full, "storage_full")
        assertMapped(timeout, R.string.error_timeout, "network_timeout")
    }

    /** Verifies filter-list URL, HTTP and size failures map to friendly messages. */
    @Test
    public fun `filter download failures map`() {
        val insecure =
            NoxTransferErrorMapper.mapFilterDownloadFailure(
                FilterDownloadException(FilterDownloadReason.INSECURE_URL, message = RAW_DETAIL),
            )
        val http =
            NoxTransferErrorMapper.mapFilterDownloadFailure(
                FilterDownloadException(
                    FilterDownloadReason.HTTP_ERROR,
                    httpCode = HTTP_SERVER_ERROR,
                    message = RAW_DETAIL,
                ),
            )
        val tooLarge = NoxTransferErrorMapper.mapFilterDownloadFailure(BodyTooLargeException(RAW_DETAIL))
        val io = NoxTransferErrorMapper.mapFilterDownloadFailure(IOException(RAW_DETAIL))
        assertMapped(insecure, R.string.error_filter_url_https, "filter_insecure_url")
        assertMapped(http, R.string.error_http_server, "http_5xx")
        assertEquals(listOf<Any>(HTTP_SERVER_ERROR), http.formatArgs)
        assertMapped(tooLarge, R.string.error_filter_too_large, "filter_too_large")
        assertMapped(io, R.string.error_network_generic, "network_io")
    }
}
