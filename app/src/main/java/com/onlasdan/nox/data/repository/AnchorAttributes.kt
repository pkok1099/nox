package com.onlasdan.nox.data.repository

import java.util.Locale

/** Number of characters before the attribute list in an `<a ...>` tag (`<a`). */
private const val ATTRIBUTE_SCAN_OFFSET = 2

/** Anchor attribute names whose values are retained during import. */
private const val HREF_ATTRIBUTE = "href"
private const val ADD_DATE_ATTRIBUTE = "add_date"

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
 *
 * Values of every other attribute (for example the potentially large `ICON` or `LAST_CHARSET`
 * payloads) are skipped by index without being copied or entity-decoded, so they cannot fail or
 * bloat the parse.
 */
internal fun readAnchorAttributes(tag: String): AnchorAttributes {
    var href = ""
    var addDate = ""
    var index = ATTRIBUTE_SCAN_OFFSET
    while (index < tag.length) {
        val attribute = readAttributeAt(tag, index) ?: break
        index = attribute.nextIndex
        when (attribute.name) {
            HREF_ATTRIBUTE -> href = attribute.value
            ADD_DATE_ATTRIBUTE -> addDate = attribute.value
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
    val retainValue = name == HREF_ATTRIBUTE || name == ADD_DATE_ATTRIBUTE
    val value = readAttributeValue(tag = tag, start = nameEnd, retainValue = retainValue)
    return ParsedAttribute(
        name = name,
        value = decodeHtmlEntities(value.value),
        nextIndex = value.nextIndex,
    )
}

/**
 * Reads an optional `=` and its value starting after an attribute name. When [retainValue] is
 * false the value is bounded by index only and never copied into a new string.
 */
private fun readAttributeValue(
    tag: String,
    start: Int,
    retainValue: Boolean,
): ParsedValue {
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
        '"', '\'' -> readQuotedValue(tag = tag, quoteStart = valueStart, retainValue = retainValue)
        else -> readUnquotedValue(tag = tag, valueStart = valueStart, retainValue = retainValue)
    }
}

/** Reads a quoted attribute value, tolerating a missing closing quote. */
private fun readQuotedValue(
    tag: String,
    quoteStart: Int,
    retainValue: Boolean,
): ParsedValue {
    val quote = tag[quoteStart]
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
    val value =
        if (retainValue) {
            tag.substring(contentStart, contentEnd)
        } else {
            ""
        }
    return ParsedValue(value = value, nextIndex = nextIndex)
}

/** Reads an unquoted attribute value up to whitespace or the tag end. */
private fun readUnquotedValue(
    tag: String,
    valueStart: Int,
    retainValue: Boolean,
): ParsedValue {
    var index = valueStart
    while (index < tag.length && !isUnquotedValueStop(tag[index])) {
        index++
    }
    val value =
        if (retainValue) {
            tag.substring(valueStart, index)
        } else {
            ""
        }
    return ParsedValue(value = value, nextIndex = index)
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
