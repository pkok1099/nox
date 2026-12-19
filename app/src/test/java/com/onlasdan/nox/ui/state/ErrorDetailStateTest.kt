package com.onlasdan.nox.ui.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TEST_SDK = 34
private const val TAB_ID = 7L
private const val FRIENDLY_MESSAGE = "Pesan ramah"
private const val RAW_DETAIL = "raw technical detail"

/** Verifies page and DNS error details are separate fields and reset with their errors. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class ErrorDetailStateTest {
    /** Verifies a page error sets the friendly message and detail, and clearing resets both. */
    @Test
    public fun `page error helpers set and clear message and detail`() {
        val tab =
            BrowserTab(
                id = TAB_ID,
                title = "Example",
                url = "https://example.com",
                domain = "example.com",
                isHomepage = false,
            )
        val errored = tab.withPageError(message = FRIENDLY_MESSAGE, detail = RAW_DETAIL)
        assertEquals(FRIENDLY_MESSAGE, errored.errorMessage)
        assertEquals(RAW_DETAIL, errored.errorDetail)
        assertFalse(errored.isLoading)
        val cleared = errored.clearPageError()
        assertNull(cleared.errorMessage)
        assertNull(cleared.errorDetail)
    }

    /** Verifies a DNS error keeps its friendly message and detail separate, and a new error resets detail. */
    @Test
    public fun `dns test state keeps detail separate and resets it`() {
        val failed = DnsTestState(error = FRIENDLY_MESSAGE, errorDetail = RAW_DETAIL)
        assertEquals(FRIENDLY_MESSAGE, failed.error)
        assertEquals(RAW_DETAIL, failed.errorDetail)
        val replaced = failed.copy(error = "Pesan baru", errorDetail = null)
        assertEquals("Pesan baru", replaced.error)
        assertNull(replaced.errorDetail)
        assertNull(DnsTestState().errorDetail)
    }
}
