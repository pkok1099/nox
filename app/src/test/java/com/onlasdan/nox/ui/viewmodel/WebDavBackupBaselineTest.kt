package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.DecryptedBackup
import com.onlasdan.nox.data.model.WebDavSyncSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * Regression tests for WebDAV baseline persistence: a successful upload
 * seeds the replay baseline, and only a successful import advances it.
 */
public class WebDavBackupBaselineTest {
    private companion object {
        private const val DEVICE_A = "device-a"
        private const val INITIAL_COUNTER = 4L
        private const val UPLOADED_COUNTER = 5L
        private const val NEWER_COUNTER = 6L
        private const val HIGHER_BASELINE = 9L
        private const val CREATED_AT = "2026-01-02T03:04:05Z"
    }

    /** Verifies a successful upload seeds the replay baseline. */
    @Test
    public fun `successful upload seeds the replay baseline`() {
        val draft = draft(counter = INITIAL_COUNTER, lastSeen = mapOf(DEVICE_A to INITIAL_COUNTER))
        val updated = draftAfterBackupUpload(draft, DEVICE_A, UPLOADED_COUNTER)
        assertEquals(DEVICE_A, updated.backupDeviceId)
        assertEquals(UPLOADED_COUNTER, updated.backupCounter)
        assertEquals(mapOf(DEVICE_A to UPLOADED_COUNTER), updated.lastSeenBackupCounters)
    }

    /** Verifies uploading never lowers an existing replay baseline. */
    @Test
    public fun `successful upload keeps a higher baseline`() {
        val draft = draft(counter = INITIAL_COUNTER, lastSeen = mapOf(DEVICE_A to HIGHER_BASELINE))
        val updated = draftAfterBackupUpload(draft, DEVICE_A, UPLOADED_COUNTER)
        assertEquals(UPLOADED_COUNTER, updated.backupCounter)
        assertEquals(mapOf(DEVICE_A to HIGHER_BASELINE), updated.lastSeenBackupCounters)
    }

    /** Verifies a plaintext upload has no envelope and seeds no counter. */
    @Test
    public fun `plaintext upload seeds nothing`() {
        val draft = draft(deviceId = "", encryptBackup = false)
        val updated = draftAfterBackupUpload(draft, "", 0L)
        assertEquals(emptyMap<String, Long>(), updated.lastSeenBackupCounters)
    }

    /** Verifies a failed import leaves the high-water mark untouched. */
    @Test
    public fun `failed import does not advance the baseline`() {
        val draft = draft(lastSeen = mapOf(DEVICE_A to UPLOADED_COUNTER))
        val updated =
            draftAfterBackupImport(
                draft = draft,
                decrypted = envelope(DEVICE_A, NEWER_COUNTER),
                imported = false,
            )
        assertSame(draft, updated)
        assertEquals(mapOf(DEVICE_A to UPLOADED_COUNTER), updated.lastSeenBackupCounters)
    }

    /** Verifies a successful import records the new high-water mark. */
    @Test
    public fun `successful import advances the baseline`() {
        val draft = draft(lastSeen = mapOf(DEVICE_A to UPLOADED_COUNTER))
        val updated =
            draftAfterBackupImport(
                draft = draft,
                decrypted = envelope(DEVICE_A, NEWER_COUNTER),
                imported = true,
            )
        assertEquals(mapOf(DEVICE_A to NEWER_COUNTER), updated.lastSeenBackupCounters)
    }

    private fun draft(
        deviceId: String = DEVICE_A,
        counter: Long = 0L,
        lastSeen: Map<String, Long> = emptyMap(),
        encryptBackup: Boolean = true,
    ): WebDavSyncSettings =
        WebDavSyncSettings(
            encryptBackup = encryptBackup,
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
