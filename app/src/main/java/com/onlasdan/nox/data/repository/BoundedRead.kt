package com.onlasdan.nox.data.repository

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
