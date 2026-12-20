package com.onlasdan.nox.data.repository

/** Longest imported bookmark title kept, in characters. */
private const val MAX_TITLE_CHARS = 1_024

/**
 * Reads, unescapes and bounds the text inside an anchor. Nested markup is removed before entity
 * decoding so escaped `<` characters survive as literal title text.
 */
internal fun readAnchorTitle(inner: String): String {
    val text =
        if ('<' in inner) {
            stripAnchorTags(inner)
        } else {
            inner
        }
    val decoded = decodeHtmlEntities(text).trim()
    return if (decoded.length > MAX_TITLE_CHARS) {
        decoded.substring(0, MAX_TITLE_CHARS)
    } else {
        decoded
    }
}

/** Removes nested markup from anchor text. */
private fun stripAnchorTags(raw: String): String {
    val result = StringBuilder(raw.length)
    var index = 0
    while (index < raw.length) {
        if (raw[index] == '<') {
            index = skipTag(raw = raw, openIndex = index)
        } else {
            result.append(raw[index])
            index++
        }
    }
    return result.toString()
}

/** Returns the index after the tag starting at [openIndex], or the text end when unclosed. */
private fun skipTag(raw: String, openIndex: Int): Int {
    val end = raw.indexOf('>', openIndex + 1)
    return if (end < 0) {
        raw.length
    } else {
        end + 1
    }
}
