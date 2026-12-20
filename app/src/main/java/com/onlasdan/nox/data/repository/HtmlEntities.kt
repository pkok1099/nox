package com.onlasdan.nox.data.repository

import java.util.Locale

/** Longest entity body (`&...;`) decoded, in characters. */
private const val MAX_ENTITY_BODY_CHARS = 12

/** Largest Unicode code point. */
private const val MAX_CODE_POINT = 0x10FFFF

/** Lowest and highest UTF-16 surrogate code units, which are not valid scalar values. */
private const val SURROGATE_MIN = 0xD800
private const val SURROGATE_MAX = 0xDFFF

/** Radix of decimal and hexadecimal numeric character references. */
private const val DECIMAL_RADIX = 10
private const val HEX_RADIX = 16

/** Named HTML entities handled in bookmark titles and URLs. */
private val NAMED_ENTITIES =
    mapOf(
        "amp" to "&",
        "lt" to "<",
        "gt" to ">",
        "quot" to "\"",
        "apos" to "'",
        "nbsp" to " ",
    )

/** One decoded entity and the index after its semicolon. */
private data class DecodedEntity(
    val text: String,
    val nextIndex: Int,
)

/**
 * Decodes the basic HTML entities and numeric character references used by bookmark exports.
 * Unknown, malformed and over-long references are preserved verbatim.
 */
internal fun decodeHtmlEntities(raw: String): String {
    if ('&' !in raw) {
        return raw
    }
    val decoded = StringBuilder(raw.length)
    var index = 0
    while (index < raw.length) {
        val entity = decodeEntityAt(raw = raw, ampersandIndex = index)
        if (entity == null) {
            decoded.append(raw[index])
            index++
        } else {
            decoded.append(entity.text)
            index = entity.nextIndex
        }
    }
    return decoded.toString()
}

/** Decodes one entity starting at [ampersandIndex], or null when it is not a known entity. */
private fun decodeEntityAt(raw: String, ampersandIndex: Int): DecodedEntity? {
    val semicolon = findEntitySemicolon(raw = raw, ampersandIndex = ampersandIndex)
    if (semicolon < 0) {
        return null
    }
    val body = raw.substring(ampersandIndex + 1, semicolon)
    return decodeEntityBody(body)?.let { replacement ->
        DecodedEntity(text = replacement, nextIndex = semicolon + 1)
    }
}

/** Finds the semicolon of an entity within the bounded entity body length. */
private fun findEntitySemicolon(raw: String, ampersandIndex: Int): Int {
    val start = ampersandIndex + 1
    val limit = minOf(raw.length, start + MAX_ENTITY_BODY_CHARS + 1)
    var index = start
    while (index < limit) {
        if (raw[index] == ';') {
            return index
        }
        index++
    }
    return -1
}

/** Decodes one entity body without its surrounding `&` and `;`. */
private fun decodeEntityBody(body: String): String? =
    if (body.isEmpty()) {
        null
    } else if (body[0] != '#') {
        NAMED_ENTITIES[body.lowercase(Locale.ROOT)]
    } else {
        decodeNumericEntity(body)
    }

/** Decodes a decimal or hexadecimal numeric character reference body. */
private fun decodeNumericEntity(body: String): String? {
    val isHex = isHexEntityBody(body)
    val digits =
        if (isHex) {
            body.substring(2)
        } else {
            body.substring(1)
        }
    val radix =
        if (isHex) {
            HEX_RADIX
        } else {
            DECIMAL_RADIX
        }
    val codePoint = parseEntityCode(digits = digits, radix = radix) ?: return null
    return if (isValidEntityCodePoint(codePoint)) {
        String(Character.toChars(codePoint))
    } else {
        null
    }
}

/** Returns whether [body] starts with the hexadecimal numeric-reference marker. */
private fun isHexEntityBody(body: String): Boolean {
    if (body.length <= 1) {
        return false
    }
    return body[1] == 'x' || body[1] == 'X'
}

/** Returns whether [codePoint] is a non-surrogate Unicode scalar value. */
private fun isValidEntityCodePoint(codePoint: Int): Boolean {
    val inRange = codePoint in 1..MAX_CODE_POINT
    val notSurrogate = codePoint !in SURROGATE_MIN..SURROGATE_MAX
    return inRange && notSurrogate
}

/** Parses bounded entity digits in [radix], returning null when they are empty or invalid. */
private fun parseEntityCode(digits: String, radix: Int): Int? {
    val bounded = digits.isNotEmpty() && digits.length <= MAX_ENTITY_BODY_CHARS
    return if (bounded) {
        digits.toIntOrNull(radix)
    } else {
        null
    }
}
