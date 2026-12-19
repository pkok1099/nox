package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.model.WebDavSyncSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the WebDAV replay gate: a counter equal to the stored
 * high-water mark is a replay, and the local upload counter seeds the
 * baseline for envelopes from this device.
 */
public class WebDavBackupFreshnessTest {
    private companion object {
        private const val DEVICE_A = "device-a"
        private const val DEVICE_B = "device-b"
        private const val STORED_COUNTER = 5L
        private const val OLDER_COUNTER = 4L
        private const val NEWER_COUNTER = 6L
        private const val CREATED_AT = "2026-01-02T03:04:05Z"
    }

    /** Verifies a repeat of the last imported counter is parked as a replay. */
    @Test
    public fun `equal counter is treated as replay`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER, lastSeen = mapOf(DEVICE_A to STORED_COUNTER)),
                envelope(DEVICE_A, STORED_COUNTER),
            )
        assertTrue(freshness.isReplay)
        assertEquals(STORED_COUNTER, freshness.baseline)
        assertEquals(STORED_COUNTER, freshness.stored)
    }

    /** Verifies an older counter is parked as a replay. */
    @Test
    public fun `older counter is treated as replay`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER, lastSeen = mapOf(DEVICE_A to STORED_COUNTER)),
                envelope(DEVICE_A, OLDER_COUNTER),
            )
        assertTrue(freshness.isReplay)
        assertEquals(STORED_COUNTER, freshness.baseline)
    }

    /** Verifies only a strictly greater counter imports without confirmation. */
    @Test
    public fun `newer counter imports`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER, lastSeen = mapOf(DEVICE_A to STORED_COUNTER)),
                envelope(DEVICE_A, NEWER_COUNTER),
            )
        assertFalse(freshness.isReplay)
        assertFalse(freshness.isFirstFromWriter)
        assertEquals(STORED_COUNTER, freshness.baseline)
    }

    /**
     * Verifies an envelope from this device below its upload counter is a
     * replay even when the per-writer map was never populated.
     */
    @Test
    public fun `local upload counter seeds a missing baseline`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER),
                envelope(DEVICE_A, 1L),
            )
        assertTrue(freshness.isReplay)
        assertFalse(freshness.isFirstFromWriter)
        assertNull(freshness.stored)
        assertEquals(STORED_COUNTER, freshness.baseline)
    }

    /** Verifies an envelope above the local upload counter imports. */
    @Test
    public fun `counter above the local upload baseline imports`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER),
                envelope(DEVICE_A, NEWER_COUNTER),
            )
        assertFalse(freshness.isReplay)
        assertFalse(freshness.isFirstFromWriter)
        assertEquals(STORED_COUNTER, freshness.baseline)
    }

    /** Verifies the local upload counter only governs the local writer. */
    @Test
    public fun `other writer is not checked against the local upload counter`() {
        val freshness =
            evaluateBackupFreshness(
                draft(counter = STORED_COUNTER),
                envelope(DEVICE_B, 1L),
            )
        assertFalse(freshness.isReplay)
        assertTrue(freshness.isFirstFromWriter)
        assertEquals(0L, freshness.baseline)
    }

    private fun draft(
        deviceId: String = DEVICE_A,
        counter: Long = 0L,
        lastSeen: Map<String, Long> = emptyMap(),
    ): WebDavSyncSettings =
        WebDavSyncSettings(
            encryptBackup = true,
            backupDeviceId = deviceId,
            backupCounter = counter,
            lastSeenBackupCounters = lastSeen,
        )

    private fun envelope(deviceId: String, counter: Long): DecryptedBackup =
        DecryptedBackup(
            payload = "{}",
            isLegacy = false,
            deviceId = deviceId,
            counter = counter,
            createdAt = CREATED_AT,
        )
}
