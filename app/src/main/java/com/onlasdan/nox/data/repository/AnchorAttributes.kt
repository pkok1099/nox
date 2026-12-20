package com.onlasdan.nox.data.repository

import java.util.Locale

/** Number of characters before the attribute list in an `<a ...>` tag (`<a`). */
private const val ATTRIBUTE_SCAN_OFFSET = 2

/** The anchor attributes used by bookmark import; every other attribute is ignored. */
internal data class AnchorAttributes(
    val href: String,
    val addDate: String,
)

/** One parsed tag attribute and the index after it. */
private data class ParsedAttribute(
    val name: String,
    val value: String,
    val nextIndex: Int,
)

/** One parsed attribute value and the index after it. */
private data class ParsedValue(
    val value: String,
    val nextIndex: Int,
)

/**
 * Reads `HREF` and `ADD_DATE` from an `<A ...>` tag, tolerating either quote style, optional
 * whitespace around `=`, attribute case differences and all other attributes.
 */
internal fun readAnchorAttributes(tag: String): AnchorAttributes {
    var href = ""
    var addDate = ""
    var index = ATTRIBUTE_SCAN_OFFSET
    while (index < tag.length) {
        val attribute = readAttributeAt(tag, index) ?: break
        index = attribute.nextIndex
        when (attribute.name) {
            "href" -> href = attribute.value
            "add_date" -> addDate = attribute.value
        }
    }
    return AnchorAttributes(href = href, addDate = addDate)
}

/** Reads one attribute starting at [start], or null when the tag ends. */
private fun readAttributeAt(tag: String, start: Int): ParsedAttribute? {
    val atAttributeStop = start >= tag.length || tag[start] == '>' || tag[start] == '/'
    if (atAttributeStop) {
        return null
    }
    val nameEnd = scanAttributeName(tag, start)
    val name = tag.substring(start, nameEnd).lowercase(Locale.ROOT)
    val value = readAttributeValue(tag, nameEnd)
    return ParsedAttribute(
        name = name,
        value = decodeHtmlEntities(value.value),
        nextIndex = value.nextIndex,
    )
}

/** Reads an optional `=` and its value starting after an attribute name. */
private fun readAttributeValue(tag: String, start: Int): ParsedValue {
    val afterWhitespace = skipAttributeWhitespace(tag, start)
    val hasEquals = afterWhitespace < tag.length && tag[afterWhitespace] == '='
    if (!hasEquals) {
        return ParsedValue(value = "", nextIndex = afterWhitespace)
    }
    val valueStart = skipAttributeWhitespace(tag, afterWhitespace + 1)
    val quote =
        if (valueStart < tag.length) {
            tag[valueStart]
        } else {
            NO_QUOTE
        }
    return when (quote) {
        '"', '\'' -> readQuotedValue(tag = tag, quoteStart = valueStart, quote = quote)
        else -> readUnquotedValue(tag = tag, valueStart = valueStart)
    }
}

/** Reads a quoted attribute value, tolerating a missing closing quote. */
private fun readQuotedValue(
    tag: String,
    quoteStart: Int,
    quote: Char,
): ParsedValue {
    val contentStart = quoteStart + 1
    val closing = tag.indexOf(quote, contentStart)
    val contentEnd =
        if (closing < 0) {
            tag.length
        } else {
            closing
        }
    val nextIndex =
        if (closing < 0) {
            tag.length
        } else {
            closing + 1
        }
    return ParsedValue(value = tag.substring(contentStart, contentEnd), nextIndex = nextIndex)
}

/** Reads an unquoted attribute value up to whitespace or the tag end. */
private fun readUnquotedValue(tag: String, valueStart: Int): ParsedValue {
    var index = valueStart
    while (index < tag.length && !isUnquotedValueStop(tag[index])) {
        index++
    }
    return ParsedValue(value = tag.substring(valueStart, index), nextIndex = index)
}

/** Returns whether [current] ends an unquoted attribute value. */
private fun isUnquotedValueStop(current: Char): Boolean = current.isWhitespace() || current == '>'

/** Scans the name of an attribute, stopping before `=`, whitespace, `/` or `>`. */
private fun scanAttributeName(tag: String, start: Int): Int {
    var index = start
    while (index < tag.length && !isAttributeNameStop(tag[index])) {
        index++
    }
    return index
}

/** Returns whether [current] ends an attribute name. */
private fun isAttributeNameStop(current: Char): Boolean =
    current.isWhitespace() || current == '=' || current == '>' || current == '/'

/** Advances past attribute whitespace. */
private fun skipAttributeWhitespace(tag: String, start: Int): Int {
    var index = start
    while (index < tag.length && tag[index].isWhitespace()) {
        index++
    }
    return index
}

/** Sentinel used when an `=` is not followed by a character. */
private const val NO_QUOTE = '\u0000'
