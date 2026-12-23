package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.model.WebDavSyncSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ENVELOPE_DEVICE = "device-a"
private const val ENVELOPE_CREATED_AT = "2026-01-02T03:04:05Z"
private const val STORED_COUNTER = 7L
private const val REPLAY_COUNTER = 7L
private const val NEWER_COUNTER = 8L
private val ENVELOPE_PAYLOAD =
    """
    {
      "version": 2,
      "exportedAt": 1234567890,
      "bookmarks": [{"title": "B", "url": "https://example.invalid/b", "domain": "example.invalid"}],
      "savedPasswords": [{"title": "P", "domain": "example.invalid", "url": "https://example.invalid/p", "username": "u", "encryptedPassword": "enc_v1:fake"}],
      "settings": {}
    }
    """.trimIndent()

/**
 * Tests the WebDAV side of the pre-restore summary: a pending confirmation
 * carries the envelope device/creation labels and payload counts, and every
 * freshness verdict still parks for explicit confirmation.
 */
public class WebDavPendingPreviewTest {
    /** Verifies a decrypted envelope preview carries its device, timestamp and counts. */
    @Test
    public fun `envelope preview carries device creation time and payload counts`() {
        val preview =
            backupPreviewFromEnvelope(
                decrypted = envelope(counter = NEWER_COUNTER),
            ).getOrThrow()

        assertEquals(ENVELOPE_DEVICE, preview.deviceLabel)
        assertEquals(ENVELOPE_CREATED_AT, preview.createdAt)
        assertEquals(2, preview.version)
        assertEquals(1, preview.bookmarkCount)
        assertEquals(1, preview.savedPasswordCount)
        assertTrue(preview.hasSettings)
        assertTrue(preview.hasSensitiveData)
    }

    /** Verifies a legacy envelope leaves the missing identity labels null. */
    @Test
    public fun `legacy envelope preview invents no device or creation time`() {
        val legacy =
            DecryptedBackup(
                payload = ENVELOPE_PAYLOAD,
                isLegacy = true,
                deviceId = "",
                counter = 0L,
                createdAt = "",
            )
        val preview = backupPreviewFromEnvelope(decrypted = legacy).getOrThrow()

        assertNull(preview.deviceLabel)
        assertNull(preview.createdAt)
        assertEquals(1, preview.bookmarkCount)
    }

    /** Verifies anti replay decisions stay intact while newer backups still need confirm. */
    @Test
    public fun `every freshness verdict still requires confirmation`() {
        val draft =
            WebDavSyncSettings(
                encryptBackup = true,
                backupDeviceId = ENVELOPE_DEVICE,
                backupCounter = STORED_COUNTER,
                lastSeenBackupCounters = mapOf(ENVELOPE_DEVICE to STORED_COUNTER),
            )
        val replay = envelope(counter = REPLAY_COUNTER)
        val replayFreshness = evaluateBackupFreshness(draft = draft, decrypted = replay)
        assertTrue(replayFreshness.isReplay)
        assertEquals(
            WebDavConfirmationReason.REPLAY,
            webDavConfirmationReason(decrypted = replay, freshness = replayFreshness),
        )

        val newer = envelope(counter = NEWER_COUNTER)
        val newerFreshness = evaluateBackupFreshness(draft = draft, decrypted = newer)
        assertTrue(!newerFreshness.isReplay)
        assertEquals(
            WebDavConfirmationReason.READY,
            webDavConfirmationReason(decrypted = newer, freshness = newerFreshness),
        )
    }

    /** Verifies a legacy backup is always classified as its own confirmation reason. */
    @Test
    public fun `legacy envelope uses the legacy confirmation reason`() {
        val legacy =
            DecryptedBackup(
                payload = ENVELOPE_PAYLOAD,
                isLegacy = true,
                deviceId = "",
                counter = 0L,
                createdAt = "",
            )

        assertEquals(
            WebDavConfirmationReason.LEGACY,
            webDavConfirmationReason(decrypted = legacy, freshness = null),
        )
    }

    private fun envelope(counter: Long): DecryptedBackup =
        DecryptedBackup(
            payload = ENVELOPE_PAYLOAD,
            isLegacy = false,
            deviceId = ENVELOPE_DEVICE,
            counter = counter,
            createdAt = ENVELOPE_CREATED_AT,
        )
}
