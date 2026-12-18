package com.onlasdan.nox.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream

/**
 * Tests the write helper shared by backup and password CSV exports: a null
 * output stream or any write, flush or close failure must report a failed
 * export instead of a false success.
 */
public class BackupHandlerWriteTest {
    private companion object {
        private const val BACKUP_TEXT = "backup"
    }

    /** Fails on write or close so tests can simulate a provider stream error. */
    private class FailingOutputStream(
        private val failOnWrite: Boolean = false,
        private val failOnClose: Boolean = false,
    ) : OutputStream() {
        override fun write(b: Int) {
            if (failOnWrite) {
                throw IOException("write failed")
            }
            super.write(b)
        }

        override fun close() {
            if (failOnClose) {
                throw IOException("close failed")
            }
            super.close()
        }
    }

    /** Verifies a null stream, as returned by a broken provider, is a failure. */
    @Test
    public fun `null openOutputStream result reports failure`() {
        assertFalse(writeTextToUri(openOutputStream = { null }, text = BACKUP_TEXT))
    }

    /** Verifies an exception while opening the destination is a failure. */
    @Test
    public fun `openOutputStream throwing reports failure`() {
        val result =
            writeTextToUri(
                openOutputStream = { throw IOException("cannot open") },
                text = BACKUP_TEXT,
            )
        assertFalse(result)
    }

    /** Verifies an IOException during the write is a failure. */
    @Test
    public fun `write failure reports failure`() {
        assertFalse(
            writeTextToUri(
                openOutputStream = { FailingOutputStream(failOnWrite = true) },
                text = BACKUP_TEXT,
            ),
        )
    }

    /** Verifies an IOException while closing the stream is also a failure. */
    @Test
    public fun `close failure reports failure`() {
        assertFalse(
            writeTextToUri(
                openOutputStream = { FailingOutputStream(failOnClose = true) },
                text = BACKUP_TEXT,
            ),
        )
    }

    /** Verifies a healthy stream returns success and receives the UTF-8 content. */
    @Test
    public fun `successful write reports success and writes content`() {
        val output = ByteArrayOutputStream()
        val result = writeTextToUri(openOutputStream = { output }, text = "nama,kata sandi\n")
        assertTrue(result)
        assertEquals("nama,kata sandi\n", output.toString(Charsets.UTF_8.name()))
    }
}
