package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.StringReader

private const val WHAT = "File"
private const val SMALL_LIMIT = 5
private const val TWO_KB_LIMIT = 2048
private const val CHARS_PER_KB = 1024
private const val READ_CHUNK_CHARS = 8192
private const val MULTI_CHUNK_CHARS = 12_000
private const val MULTI_CHUNK_LIMIT = 20_000

/** Tests the bounded character read shared by import and download paths. */
public class BoundedReadTest {
    /** Verifies text shorter than or equal to the limit is returned unchanged. */
    @Test
    public fun `text at or below limit is returned unchanged`() {
        val reader = StringReader("hello")

        val result = readTextLimited(reader = reader, maxChars = SMALL_LIMIT, what = WHAT)

        assertEquals("hello", result)
    }

    /** Verifies an empty reader yields an empty string. */
    @Test
    public fun `empty reader returns empty string`() {
        val reader = StringReader("")

        val result = readTextLimited(reader = reader, maxChars = SMALL_LIMIT, what = WHAT)

        assertEquals("", result)
    }

    /** Verifies one character over the limit throws with the size and label message. */
    @Test
    public fun `text one character over limit throws body too large`() {
        val text = "a".repeat(TWO_KB_LIMIT + 1)
        val reader = StringReader(text)

        val error =
            assertThrows(BodyTooLargeException::class.java) {
                readTextLimited(reader = reader, maxChars = TWO_KB_LIMIT, what = WHAT)
            }

        assertEquals("$WHAT melebihi batas ${TWO_KB_LIMIT / CHARS_PER_KB} KB", error.message)
    }

    /** Verifies text spanning multiple read chunks is returned in full under the limit. */
    @Test
    public fun `multi chunk text under limit is read fully`() {
        val text = "x".repeat(MULTI_CHUNK_CHARS)
        val reader = StringReader(text)

        val result =
            readTextLimited(reader = reader, maxChars = MULTI_CHUNK_LIMIT, what = WHAT)

        assertEquals(text, result)
    }

    /** Verifies a read crossing a chunk boundary over the limit is rejected. */
    @Test
    public fun `limit exceeded across chunk boundary throws body too large`() {
        val text = "y".repeat(READ_CHUNK_CHARS + 1)
        val reader = StringReader(text)

        val error =
            assertThrows(BodyTooLargeException::class.java) {
                readTextLimited(reader = reader, maxChars = READ_CHUNK_CHARS, what = WHAT)
            }

        assertEquals(
            "$WHAT melebihi batas ${READ_CHUNK_CHARS / CHARS_PER_KB} KB",
            error.message,
        )
    }
}
