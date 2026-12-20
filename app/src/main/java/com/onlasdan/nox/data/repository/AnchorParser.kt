package com.onlasdan.nox.data.repository

/** Most bookmark anchors parsed from one HTML document. */
internal const val MAX_IMPORTED_BOOKMARKS = 10_000

/** Anchors and counters collected while scanning a bookmark HTML document. */
internal data class ScannedAnchors(
    val bookmarks: List<ExportedBookmark>,
    val anchorsSeen: Int,
    val truncated: Boolean,
)

/** A parsed anchor and the index where scanning continues. */
private data class ParsedAnchor(
    val bookmark: ExportedBookmark?,
    val nextIndex: Int,
)

/**
 * Scans every anchor of [document], returning the parsed bookmarks and whether the entry limit
 * was hit. Folders and non-anchor tags are ignored.
 */
internal fun scanBookmarkAnchors(document: String): ScannedAnchors {
    val bookmarks = mutableListOf<ExportedBookmark>()
    var anchorsSeen = 0
    var anchorStart = findAnchorStart(text = document, from = 0)
    while (anchorStart >= 0 && anchorsSeen < MAX_IMPORTED_BOOKMARKS) {
        anchorsSeen++
        anchorStart = scanAnchor(document = document, anchorStart = anchorStart, bookmarks = bookmarks)
    }
    val truncated = anchorStart >= 0
    if (truncated) {
        anchorsSeen++
    }
    return ScannedAnchors(bookmarks = bookmarks, anchorsSeen = anchorsSeen, truncated = truncated)
}

/** Parses the anchor at [anchorStart], records it and returns the next anchor start, or -1. */
private fun scanAnchor(
    document: String,
    anchorStart: Int,
    bookmarks: MutableList<ExportedBookmark>,
): Int {
    val parsedAnchor = parseAnchorAt(document = document, start = anchorStart) ?: return -1
    parsedAnchor.bookmark?.let { bookmarks.add(it) }
    return findAnchorStart(text = document, from = parsedAnchor.nextIndex)
}

/** Parses one anchor, or null when its opening tag cannot be bounded. */
private fun parseAnchorAt(document: String, start: Int): ParsedAnchor? {
    val tagEnd = findAnchorTagEnd(text = document, from = start + ANCHOR_NAME_OFFSET)
    if (tagEnd < 0) {
        return null
    }
    val attributes = readAnchorAttributes(document.substring(start, tagEnd + 1))
    val closeStart = findAnchorClose(text = document, from = tagEnd + 1)
    val titleEnd =
        if (closeStart < 0) {
            document.length
        } else {
            closeStart
        }
    val title = readAnchorTitle(document.substring(tagEnd + 1, titleEnd))
    return ParsedAnchor(
        bookmark = bookmarkFromAnchor(href = attributes.href.trim(), title = title, addDate = attributes.addDate),
        nextIndex = anchorNextIndex(document = document, closeStart = closeStart),
    )
}

/** Builds an export-shaped bookmark when the anchor has an href, or null otherwise. */
private fun bookmarkFromAnchor(
    href: String,
    title: String,
    addDate: String,
): ExportedBookmark? {
    if (href.isEmpty()) {
        return null
    }
    return ExportedBookmark(
        title = title,
        url = href,
        domain = "",
        isFavorite = false,
        tags = emptyList(),
        createdAt = parseBookmarkAddDate(addDate),
    )
}

/** Returns the index after the closing anchor tag, or the document end. */
private fun anchorNextIndex(document: String, closeStart: Int): Int {
    if (closeStart < 0) {
        return document.length
    }
    val closeTagEnd = findAnchorTagEnd(text = document, from = closeStart + ANCHOR_NAME_OFFSET)
    return if (closeTagEnd < 0) {
        document.length
    } else {
        closeTagEnd + 1
    }
}
