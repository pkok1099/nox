package com.onlasdan.nox.data.repository

/**
 * Longest single opening tag inspected, in characters. Real exports can carry large ignored
 * attributes such as base64 `ICON` payloads, so this is deliberately much larger than the
 * 8 KiB URL limit; tags that still exceed it are treated as malformed and skipped without
 * stopping the scan of the rest of the document.
 */
internal const val MAX_TAG_CHARS = 256 * 1024

/** Character offset from `<` to the character after an element name. */
internal const val ANCHOR_NAME_OFFSET = 2

/** Sentinel for "not inside a quoted attribute value". */
private const val NO_QUOTE = '\u0000'

/** Finds the next `<a ...>` opening tag at or after [from]. */
internal fun findAnchorStart(text: String, from: Int): Int {
    var index = from
    var result = -1
    while (result < 0 && index < text.length) {
        val open = text.indexOf('<', index)
        if (open < 0) {
            index = text.length
        } else if (isAnchorOpenAt(text = text, open = open)) {
            result = open
        } else {
            index = open + 1
        }
    }
    return result
}

/** Returns whether [open] starts an `<a ...>` tag. */
private fun isAnchorOpenAt(text: String, open: Int): Boolean {
    val nameIndex = open + 1
    val afterIndex = open + ANCHOR_NAME_OFFSET
    if (afterIndex >= text.length) {
        return false
    }
    val name = text[nameIndex]
    val after = text[afterIndex]
    val nameMatches = name == 'a' || name == 'A'
    val afterMatches = after.isWhitespace() || after == '>'
    return nameMatches && afterMatches
}

/**
 * Finds the next `</a>` closing tag at or after [from] and before [end], defaulting to the
 * document end. Limiting the end keeps a title scan bounded by the next anchor opening.
 */
internal fun findAnchorClose(
    text: String,
    from: Int,
    end: Int = text.length,
): Int {
    var index = from
    var result = -1
    while (result < 0 && index < end) {
        val open = text.indexOf('<', index)
        if (open < 0 || open >= end) {
            index = end
        } else if (isAnchorCloseAt(text = text, open = open)) {
            result = open
        } else {
            index = open + 1
        }
    }
    return result
}

/** Returns whether [open] starts a `</a>` closing tag. */
private fun isAnchorCloseAt(text: String, open: Int): Boolean {
    val nameIndex = open + ANCHOR_NAME_OFFSET
    if (nameIndex >= text.length) {
        return false
    }
    val afterIndex = nameIndex + 1
    val after =
        if (afterIndex < text.length) {
            text[afterIndex]
        } else {
            '>'
        }
    val hasSlash = text[open + 1] == '/'
    val name = text[nameIndex]
    val nameMatches = hasSlash && (name == 'a' || name == 'A')
    val afterMatches = after.isWhitespace() || after == '>'
    return nameMatches && afterMatches
}

/**
 * Finds the `>` ending a tag while respecting quoted attribute values. Returns -1 when the tag
 * is not bounded within [MAX_TAG_CHARS] characters; callers skip such malformed tags instead of
 * stopping the document scan.
 */
internal fun findAnchorTagEnd(text: String, from: Int): Int {
    var quote = NO_QUOTE
    var index = from
    val limit = minOf(text.length, from + MAX_TAG_CHARS)
    while (index < limit) {
        val current = text[index]
        if (isTagEndCharacter(current = current, quote = quote)) {
            return index
        }
        quote = nextQuoteState(current = current, quote = quote)
        index++
    }
    return -1
}

/** Returns whether [current] closes the tag while no quote is open. */
private fun isTagEndCharacter(current: Char, quote: Char): Boolean = quote == NO_QUOTE && current == '>'

/** Advances the quote state after reading [current]. */
private fun nextQuoteState(current: Char, quote: Char): Char {
    val quoteOpen = quote != NO_QUOTE
    val quoteClosing = quoteOpen && current == quote
    val isQuoteCharacter = current == '"' || current == '\''
    val quoteStarting = !quoteOpen && isQuoteCharacter
    return when {
        quoteClosing -> NO_QUOTE
        quoteStarting -> current
        else -> quote
    }
}
