package com.onlasdan.nox.data.local

private const val MAX_JSON_DEPTH = 2
private const val MAX_SAFE_INTEGER = 9_007_199_254_740_991L
private const val HEX_RADIX = 16
private const val UNICODE_ESCAPE_LENGTH = 4
private const val HIGH_SURROGATE_MIN = 0xD800
private const val HIGH_SURROGATE_MAX = 0xDBFF
private const val LOW_SURROGATE_MIN = 0xDC00
private const val LOW_SURROGATE_MAX = 0xDFFF
private const val CONTROL_CHAR_LIMIT = 0x20

/** A value in a backup envelope: only strings, integers and one nested object occur. */
internal sealed interface EnvelopeJsonValue

/** A string value in a backup envelope. */
internal data class EnvelopeJsonString(val value: String) : EnvelopeJsonValue

/** An integer value in a backup envelope. */
internal data class EnvelopeJsonNumber(val value: Long) : EnvelopeJsonValue

/** An object value in a backup envelope. */
internal data class EnvelopeJsonObject(val fields: Map<String, EnvelopeJsonValue>) : EnvelopeJsonValue

private class MalformedEnvelopeJson : Exception()

/**
 * Parses a backup envelope as a strict JSON object, or returns null when the text is
 * malformed. Duplicate keys are rejected at every level, numbers must be integers
 * within the exactly representable range, and values other than strings, integers
 * and one nested object do not occur in an envelope and are rejected.
 */
internal fun parseEnvelopeJson(text: String): EnvelopeJsonObject? =
    try {
        EnvelopeJsonParser(text).parse()
    } catch (_: MalformedEnvelopeJson) {
        null
    }

/**
 * Serializes envelope fields in RFC 8785 (JCS) canonical form: keys sorted by
 * UTF-16 code unit, no insignificant whitespace, minimal string escaping. Only
 * the value types an envelope carries are supported.
 */
internal fun canonicalEnvelopeJson(fields: Map<String, EnvelopeJsonValue>): String {
    val out = StringBuilder()
    appendCanonicalObject(out, fields)
    return out.toString()
}

private fun appendCanonicalObject(out: StringBuilder, fields: Map<String, EnvelopeJsonValue>) {
    out.append('{')
    var first = true
    for (key in fields.keys.sorted()) {
        if (!first) {
            out.append(',')
        }
        first = false
        appendCanonicalString(out, key)
        out.append(':')
        appendCanonicalValue(out, fields.getValue(key))
    }
    out.append('}')
}

private fun appendCanonicalValue(out: StringBuilder, value: EnvelopeJsonValue) {
    when (value) {
        is EnvelopeJsonString -> appendCanonicalString(out, value.value)
        is EnvelopeJsonNumber -> out.append(value.value)
        is EnvelopeJsonObject -> appendCanonicalObject(out, value.fields)
    }
}

private fun appendCanonicalString(out: StringBuilder, text: String) {
    out.append('"')
    for (char in text) {
        appendCanonicalChar(out, char)
    }
    out.append('"')
}

private fun appendCanonicalChar(out: StringBuilder, char: Char) {
    when (char) {
        '"' -> {
            out.append("\\\"")
        }

        '\\' -> {
            out.append("\\\\")
        }

        '\b' -> {
            out.append("\\b")
        }

        '\u000C' -> {
            out.append("\\f")
        }

        '\n' -> {
            out.append("\\n")
        }

        '\r' -> {
            out.append("\\r")
        }

        '\t' -> {
            out.append("\\t")
        }

        else -> {
            if (char.code < CONTROL_CHAR_LIMIT) {
                out.append("\\u")
                out.append(char.code.toString(HEX_RADIX).padStart(UNICODE_ESCAPE_LENGTH, '0'))
            } else {
                out.append(char)
            }
        }
    }
}

private class EnvelopeJsonParser(private val text: String) {
    private var index = 0

    fun parse(): EnvelopeJsonObject {
        skipWhitespace()
        val result = parseObject(depth = 0)
        skipWhitespace()
        if (index != text.length) {
            fail()
        }
        return result
    }

    private fun parseObject(depth: Int): EnvelopeJsonObject {
        expect('{')
        val fields = LinkedHashMap<String, EnvelopeJsonValue>()
        skipWhitespace()
        if (consume('}')) {
            return EnvelopeJsonObject(fields)
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            if (fields.containsKey(key)) {
                fail()
            }
            skipWhitespace()
            expect(':')
            skipWhitespace()
            fields[key] = parseValue(depth + 1)
            skipWhitespace()
            if (consume('}')) {
                return EnvelopeJsonObject(fields)
            }
            expect(',')
        }
    }

    private fun parseValue(depth: Int): EnvelopeJsonValue =
        when (peek()) {
            '"' -> {
                EnvelopeJsonString(parseString())
            }

            '{' -> {
                if (depth >= MAX_JSON_DEPTH) {
                    fail()
                }
                parseObject(depth)
            }

            else -> {
                EnvelopeJsonNumber(parseNumber())
            }
        }

    private fun parseString(): String {
        expect('"')
        val out = StringBuilder()
        while (true) {
            val char = next() ?: fail()
            when {
                char == '"' -> return out.toString()
                char == '\\' -> out.append(parseEscape())
                char.code < CONTROL_CHAR_LIMIT -> fail()
                char.isHighSurrogate() -> appendSurrogatePair(out, char)
                char.isLowSurrogate() -> fail()
                else -> out.append(char)
            }
        }
    }

    private fun appendSurrogatePair(out: StringBuilder, high: Char) {
        val low = next() ?: fail()
        if (!low.isLowSurrogate()) {
            fail()
        }
        out.append(high)
        out.append(low)
    }

    private fun parseEscape(): String =
        when (next() ?: fail()) {
            '"' -> "\""
            '\\' -> "\\"
            '/' -> "/"
            'b' -> "\b"
            'f' -> "\u000C"
            'n' -> "\n"
            'r' -> "\r"
            't' -> "\t"
            'u' -> parseUnicodeEscape()
            else -> fail()
        }

    private fun parseUnicodeEscape(): String {
        val first = parseHexQuad()
        if (first !in HIGH_SURROGATE_MIN..HIGH_SURROGATE_MAX) {
            if (first in LOW_SURROGATE_MIN..LOW_SURROGATE_MAX) {
                fail()
            }
            return first.toChar().toString()
        }
        if (next() != '\\' || next() != 'u') {
            fail()
        }
        val second = parseHexQuad()
        if (second !in LOW_SURROGATE_MIN..LOW_SURROGATE_MAX) {
            fail()
        }
        return String(charArrayOf(first.toChar(), second.toChar()))
    }

    private fun parseHexQuad(): Int {
        var value = 0
        repeat(UNICODE_ESCAPE_LENGTH) {
            val digit = (next() ?: fail()).digitToIntOrNull(HEX_RADIX) ?: fail()
            value = value * HEX_RADIX + digit
        }
        return value
    }

    private fun parseNumber(): Long {
        val start = index
        consume('-')
        when {
            consume('0') -> {
                Unit
            }

            peek()?.isDigit() == true -> {
                while (peek()?.isDigit() == true) {
                    index++
                }
            }

            else -> {
                fail()
            }
        }
        val nextChar = peek()
        if (nextChar == '.' || nextChar == 'e' || nextChar == 'E') {
            fail()
        }
        val value = text.substring(start, index).toLongOrNull() ?: fail()
        if (value > MAX_SAFE_INTEGER || value < -MAX_SAFE_INTEGER) {
            fail()
        }
        return value
    }

    private fun skipWhitespace() {
        while (peek() == ' ' || peek() == '\t' || peek() == '\n' || peek() == '\r') {
            index++
        }
    }

    private fun peek(): Char? = text.getOrNull(index)

    private fun next(): Char? = text.getOrNull(index++)

    private fun consume(char: Char): Boolean {
        if (peek() != char) {
            return false
        }
        index++
        return true
    }

    private fun expect(char: Char) {
        if (!consume(char)) {
            fail()
        }
    }

    private fun fail(): Nothing = throw MalformedEnvelopeJson()
}
