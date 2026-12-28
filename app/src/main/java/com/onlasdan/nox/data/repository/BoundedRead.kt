package com.onlasdan.nox.data.repository

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.Reader

/**
 * Reads at most [maxChars] characters from [reader].
 *
 * SECURITY: every body imported by this app used to be buffered whole, so a hostile provider or
 * server could exhaust the app heap. This is the single bounded read the backup, bookmark,
 * filter-list and search-suggestion paths share.
 */
internal fun readTextLimited(
    reader: Reader,
    maxChars: Int,
    what: String,
): String {
    val buffer = StringBuilder()
    val chunk = CharArray(READ_CHUNK)
    while (true) {
        val read = reader.read(chunk)
        if (read < 0) {
            break
        }
        buffer.append(chunk, 0, read)
        if (buffer.length > maxChars) {
            throw BodyTooLargeException("$what melebihi batas ${maxChars / CHARS_PER_KB} KB")
        }
    }
    return buffer.toString()
}

/** Size of one read chunk. */
private const val READ_CHUNK = 8192

/** Characters per kilobyte, for the message only. */
private const val CHARS_PER_KB = 1024

/** Size of one megabyte, for the message only. */
private const val BYTES_PER_MB = 1024 * 1024

/**
 * Reads at most [maxBytes] bytes from [input], throwing [BodyTooLargeException] as soon as the
 * cap is exceeded. Used to reject oversized import files before decoding them.
 */
internal fun readBytesLimited(
    input: InputStream,
    maxBytes: Int,
    what: String,
): ByteArray {
    val out = ByteArrayOutputStream()
    val chunk = ByteArray(READ_CHUNK)
    while (true) {
        val read = input.read(chunk)
        if (read < 0) {
            break
        }
        if (out.size() + read > maxBytes) {
            throw BodyTooLargeException("$what melebihi batas ${maxBytes / BYTES_PER_MB} MB")
        }
        out.write(chunk, 0, read)
    }
    return out.toByteArray()
}
