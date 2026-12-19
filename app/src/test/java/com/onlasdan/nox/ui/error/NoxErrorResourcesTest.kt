package com.onlasdan.nox.ui.error

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException

private const val TEST_SDK = 34
private const val INDONESIAN = "Indonesian"
private const val ENGLISH = "English"
private const val HTTP_SERVER_ERROR = 503
private const val PROXY_HOST = "127.0.0.1"
private const val PROXY_PORT = 8080

/** Verifies the new error resources and mapped specs localize in Indonesian and English. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class NoxErrorResourcesTest {
    /** Verifies sample error and detail labels resolve differently per stored language. */
    @Test
    public fun `error resources follow the stored language`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            "Koneksi terlalu lama. Periksa jaringan lalu coba lagi.",
            AppLanguage.localizedString(context, INDONESIAN, R.string.error_timeout),
        )
        assertEquals(
            "The connection timed out. Check your network and try again.",
            AppLanguage.localizedString(context, ENGLISH, R.string.error_timeout),
        )
        assertEquals("Detail teknis", AppLanguage.localizedString(context, INDONESIAN, R.string.error_show_detail))
        assertEquals("Technical details", AppLanguage.localizedString(context, ENGLISH, R.string.error_show_detail))
    }

    /** Verifies mapped specs resolve their placeholders in both languages. */
    @Test
    public fun `mapped specs localize their arguments`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val http = NoxErrorMapper.mapHttpStatus(HTTP_SERVER_ERROR)
        assertEquals(
            "Server sedang bermasalah (HTTP 503). Coba lagi nanti.",
            http.localized(context = context, language = INDONESIAN),
        )
        assertEquals(
            "The server is having problems (HTTP 503). Try again later.",
            http.localized(context = context, language = ENGLISH),
        )
        val timeout = NoxErrorMapper.mapNetworkFailure(SocketTimeoutException("raw detail"))
        assertEquals(
            "The connection timed out. Check your network and try again.",
            timeout.localized(context = context, language = ENGLISH),
        )
    }

    /** Verifies a spec with no format arguments localizes safely. */
    @Test
    public fun `spec with no format arguments localizes safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val noArgs =
            UserErrorSpec(messageRes = R.string.error_timeout)
                .localized(context = context, language = ENGLISH)
        assertEquals(
            "The connection timed out. Check your network and try again.",
            noArgs,
        )
    }

    /** Verifies a spec with one format argument localizes in both languages. */
    @Test
    public fun `spec with one format argument localizes in both languages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oneArg =
            UserErrorSpec(
                messageRes = R.string.error_http_server,
                formatArgs = listOf(HTTP_SERVER_ERROR),
            )
        assertEquals(
            "Server sedang bermasalah (HTTP 503). Coba lagi nanti.",
            oneArg.localized(context = context, language = INDONESIAN),
        )
        assertEquals(
            "The server is having problems (HTTP 503). Try again later.",
            oneArg.localized(context = context, language = ENGLISH),
        )
    }

    /** Verifies a spec with two format arguments localizes in both languages. */
    @Test
    public fun `spec with two format arguments localizes in both languages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val twoArgs =
            UserErrorSpec(
                messageRes = R.string.msg_proxy_enabled,
                formatArgs = listOf(PROXY_HOST, PROXY_PORT),
            )
        assertEquals(
            "Proxy diaktifkan ($PROXY_HOST:$PROXY_PORT).",
            twoArgs.localized(context = context, language = INDONESIAN),
        )
        assertEquals(
            "Proxy enabled ($PROXY_HOST:$PROXY_PORT).",
            twoArgs.localized(context = context, language = ENGLISH),
        )
    }
}
