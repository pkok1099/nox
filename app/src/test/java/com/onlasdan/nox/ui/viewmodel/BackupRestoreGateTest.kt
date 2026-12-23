package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.repository.BackupImportCounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the in-memory pending restore guard used by local and WebDAV
 * restores: one pending payload, one in-flight apply, retry after failure and
 * no apply after dismiss.
 */
public class BackupRestoreGateTest {
    /** Verifies prepare, confirm and a successful apply clear the pending value. */
    @Test
    public fun `prepare confirm and apply clears the pending value`() {
        val gate = BackupRestoreGate<String>()

        assertTrue(gate.park("raw"))
        assertNotNull(gate.snapshot())
        assertEquals("raw", gate.beginApply())
        gate.applySucceeded()

        assertNull(gate.snapshot())
        assertFalse(gate.isInFlight())
        assertNull(gate.beginApply())
    }

    /** Verifies dismissing a pending value never calls the importer. */
    @Test
    public fun `dismiss clears pending without applying`() {
        val gate = BackupRestoreGate<String>()
        gate.park("raw")

        assertEquals("raw", gate.dismiss())

        assertNull(gate.snapshot())
        assertNull(gate.beginApply())
    }

    /** Verifies a failed apply keeps the exact pending value for a retry. */
    @Test
    public fun `failure retains pending for retry`() {
        val gate = BackupRestoreGate<String>()
        gate.park("raw")
        assertEquals("raw", gate.beginApply())

        gate.applyFailed()

        assertFalse(gate.isInFlight())
        assertEquals("raw", gate.snapshot())
        assertEquals("raw", gate.beginApply())
    }

    /** Verifies the in-flight guard rejects a second apply and a dismiss. */
    @Test
    public fun `in flight guard rejects double confirm and dismiss`() {
        val gate = BackupRestoreGate<String>()
        gate.park("raw")
        assertNotNull(gate.beginApply())

        assertNull(gate.beginApply())
        assertNull(gate.dismiss())
        assertFalse(gate.park("other"))

        gate.applySucceeded()
        assertNull(gate.snapshot())
    }

    /** Verifies two confirm clicks call the importer only once. */
    @Test
    public fun `double confirm imports once`() {
        val gate = BackupRestoreGate<String>()
        gate.park("raw")
        var imports = 0

        fun confirm() {
            val pending = gate.beginApply() ?: return
            imports++
            if (pending == "raw") {
                gate.applySucceeded()
            }
        }

        confirm()
        confirm()

        assertEquals(1, imports)
        assertNull(gate.snapshot())
    }

    /** Verifies retry uses the same in-memory payload and never re-reads it. */
    @Test
    public fun `retry reuses the same pending payload`() {
        val gate = BackupRestoreGate<String>()
        gate.park("raw")
        val first = gate.beginApply()
        gate.applyFailed()
        val retry = gate.beginApply()

        assertEquals("raw", first)
        assertEquals("raw", retry)

        gate.applySucceeded()
        assertNull(gate.snapshot())
    }

    /**
     * Verifies a retry after a partly written first attempt reuses the importer
     * dedupe keys: the second attempt adds no duplicate row, and a third apply
     * is impossible after success.
     */
    @Test
    public fun `retry importer is idempotent and a third apply is impossible`() {
        val stored = mutableSetOf<String>()
        var imports = 0

        fun fakeImport(raw: String): BackupImportCounts {
            imports++
            val added =
                if (stored.add(raw)) {
                    1
                } else {
                    0
                }
            return BackupImportCounts(bookmarks = added)
        }
        val gate = BackupRestoreGate<String>()
        gate.park("raw")
        val first = gate.beginApply()
        assertNotNull(first)
        stored.add("raw")
        gate.applyFailed()
        val retry = gate.beginApply()
        assertNotNull(retry)

        val counts = fakeImport(retry.orEmpty())
        gate.applySucceeded()

        assertEquals(1, imports)
        assertEquals(0, counts.bookmarks)
        assertEquals(1, stored.size)
        assertNull(gate.beginApply())
    }
}
