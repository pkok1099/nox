package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private const val SECRET_PASSWORD = "hunter2-secret-password"
private const val SECRET_USERNAME = "alice@example.com"
private const val SECRET_URL = "https://example.com/private/login"
private const val SENSITIVE_MESSAGE =
    "password=$SECRET_PASSWORD user=$SECRET_USERNAME url=$SECRET_URL"
private const val SAFE_DETAIL = "IOException"
private const val FALLBACK_DETAIL = "unknown_failure"
private const val SAVE_FAILED_CODE = "password_save_failed"

/**
 * Tests that a failed password save records exactly one diagnostic whose
 * detail never carries the exception message, password, username or URL.
 */
public class PasswordSaveDiagnosticTest {
    /** Clears the shared diagnostics buffer before every test. */
    @Before
    public fun clearDiagnostics() {
        NoxErrorDiagnostics.clear()
    }

    /** Verifies the helper keeps only the exception class name. */
    @Test
    public fun `failure detail keeps only the exception class name`() {
        val detail = passwordSaveFailureDetail(IOException(SENSITIVE_MESSAGE))
        assertEquals(SAFE_DETAIL, detail)
        assertFalse(detail.contains(SECRET_PASSWORD))
        assertFalse(detail.contains(SECRET_USERNAME))
        assertFalse(detail.contains(SECRET_URL))
    }

    /** Verifies a failure without a simple class name uses the fixed safe detail. */
    @Test
    public fun `anonymous failure uses the fixed safe fallback`() {
        val failure = object : IllegalStateException(SENSITIVE_MESSAGE) {}
        assertEquals(FALLBACK_DETAIL, passwordSaveFailureDetail(failure))
    }

    /** Verifies a successful save result leaves the diagnostic buffer empty. */
    @Test
    public fun `successful save result records no diagnostic`() {
        recordPasswordSaveFailureIfFailed(Result.success(Unit))
        assertTrue(NoxErrorDiagnostics.snapshot().isEmpty())
    }

    /** Verifies a failed save records one PASSWORD diagnostic without secrets. */
    @Test
    public fun `failed save result records exactly one safe diagnostic`() {
        recordPasswordSaveFailureIfFailed(Result.failure(IOException(SENSITIVE_MESSAGE)))
        val entry = NoxErrorDiagnostics.snapshot().single()
        assertEquals(NoxErrorArea.PASSWORD, entry.area)
        assertEquals(SAVE_FAILED_CODE, entry.code)
        assertEquals(SAFE_DETAIL, entry.detail)
        assertFalse(entry.detail.contains(SECRET_PASSWORD))
        assertFalse(entry.detail.contains(SECRET_USERNAME))
        assertFalse(entry.detail.contains(SECRET_URL))
    }
}
