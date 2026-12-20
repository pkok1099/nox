package com.onlasdan.nox.data.repository

/** Most bookmark anchors parsed from one HTML document. */
internal const val MAX_IMPORTED_BOOKMARKS = 10_000

/** Tag-scan work allowed per document, relative to its length. */
private const val TAG_SCAN_WORK_FACTOR = 8L

/** Minimum tag-scan work budget for small documents. */
private const val MIN_TAG_SCAN_WORK = 2L * MAX_TAG_CHARS

/**
 * Anchors and counters collected while scanning a bookmark HTML document.
 *
 * [anchorsSeen] is the number of `<a ...>` opening tags examined, including anchors without an
 * `HREF` and malformed or oversized anchors that were skipped. It is capped at
 * [MAX_IMPORTED_BOOKMARKS]. [truncated] is true only when scanning stopped because that limit
 * (or the malformed-tag work bound) left at least one more anchor opening unexamined; skipping
 * a malformed anchor by itself never sets it. [hasHrefAnchor] records whether at least one
 * bounded anchor tag carried a non-empty `HREF`, which recognises bookmark HTML without a
 * Netscape doctype.
 */
internal data class ScannedAnchors(
    val bookmarks: List<ExportedBookmark>,
    val anchorsSeen: Int,
    val truncated: Boolean,
    val hasHrefAnchor: Boolean = bookmarks.isNotEmpty(),
)

/** A parsed anchor and the index where scanning continues. */
private data class ParsedAnchor(
    val bookmark: ExportedBookmark?,
    val nextIndex: Int,
)

/** Where an anchor's title ends and where scanning resumes after it. */
private data class AnchorBoundary(
    val titleEnd: Int,
    val nextIndex: Int,
)

/** Result of examining one anchor opening tag. */
private data class AnchorScan(
    val bookmark: ExportedBookmark?,
    val nextSearchFrom: Int,
    val workChars: Int,
)

/**
 * Scans every anchor opening tag of [document], returning parsed bookmarks, the counters
 * described on [ScannedAnchors] and whether the anchor limit was hit. Folders, non-anchor tags
 * and malformed or oversized anchor tags are skipped without stopping the scan of later
 * anchors. An opening tag that is not bounded within [MAX_TAG_CHARS] characters is skipped and
 * the next `<a ...>` opening is tried, while the total tag-scan work stays bounded.
 */
internal fun scanBookmarkAnchors(document: String): ScannedAnchors {
    val bookmarks = mutableListOf<ExportedBookmark>()
    var anchorsSeen = 0
    var hasHrefAnchor = false
    var anchorStart = findAnchorStart(text = document, from = 0)
    var workBudget = maxOf(MIN_TAG_SCAN_WORK, document.length * TAG_SCAN_WORK_FACTOR)
    while (withinScanLimits(anchorStart = anchorStart, anchorsSeen = anchorsSeen) && workBudget > 0L) {
        anchorsSeen++
        val scan = scanAnchor(document = document, anchorStart = anchorStart)
        val bookmark = scan.bookmark
        if (bookmark != null) {
            bookmarks.add(bookmark)
            hasHrefAnchor = true
        }
        workBudget -= scan.workChars
        anchorStart = findAnchorStart(text = document, from = scan.nextSearchFrom)
    }
    return ScannedAnchors(bookmarks, anchorsSeen, anchorStart >= 0, hasHrefAnchor)
}

/** Returns whether the entry limit and remaining document still allow another anchor scan. */
private fun withinScanLimits(anchorStart: Int, anchorsSeen: Int): Boolean =
    anchorStart >= 0 && anchorsSeen < MAX_IMPORTED_BOOKMARKS

/** Examines one anchor opening tag and reports where to continue and the work it cost. */
private fun scanAnchor(document: String, anchorStart: Int): AnchorScan {
    val parsedAnchor = parseAnchorAt(document = document, start = anchorStart)
    if (parsedAnchor == null) {
        val workChars = failedTagWorkChars(document = document, anchorStart = anchorStart)
        return AnchorScan(bookmark = null, nextSearchFrom = anchorStart + 1, workChars = workChars)
    }
    return AnchorScan(
        bookmark = parsedAnchor.bookmark,
        nextSearchFrom = parsedAnchor.nextIndex,
        workChars = parsedAnchor.nextIndex - anchorStart,
    )
}

/** Work charged for an opening tag that could not be bounded within [MAX_TAG_CHARS]. */
private fun failedTagWorkChars(document: String, anchorStart: Int): Int =
    minOf(MAX_TAG_CHARS + ANCHOR_NAME_OFFSET, document.length - anchorStart)

/** Parses one anchor, or null when its opening tag cannot be bounded. */
private fun parseAnchorAt(document: String, start: Int): ParsedAnchor? {
    val tagEnd = findAnchorTagEnd(text = document, from = start + ANCHOR_NAME_OFFSET)
    if (tagEnd < 0) {
        return null
    }
    val attributes = readAnchorAttributes(document.substring(start, tagEnd + 1))
    val boundary = findAnchorBoundary(document = document, from = tagEnd + 1)
    val title = readAnchorTitle(document.substring(tagEnd + 1, boundary.titleEnd))
    return ParsedAnchor(
        bookmark = bookmarkFromAnchor(attributes.href.trim(), title, attributes.addDate),
        nextIndex = boundary.nextIndex,
    )
}

/**
 * Finds where an anchor title ends. A closing `</a>` normally ends it, but a malformed or
 * unclosed anchor also yields to the next `<a ...>` opening so later anchors are not swallowed.
 */
private fun findAnchorBoundary(document: String, from: Int): AnchorBoundary {
    val closeStart = findAnchorClose(text = document, from = from)
    val nextAnchor = findAnchorStart(text = document, from = from)
    return when {
        nextAnchorBeforeClose(nextAnchor = nextAnchor, closeStart = closeStart) -> {
            AnchorBoundary(titleEnd = nextAnchor, nextIndex = nextAnchor)
        }

        closeStart < 0 -> {
            AnchorBoundary(titleEnd = document.length, nextIndex = document.length)
        }

        else -> {
            AnchorBoundary(
                titleEnd = closeStart,
                nextIndex = anchorNextIndex(document = document, closeStart = closeStart),
            )
        }
    }
}

/** Returns whether [nextAnchor] is a usable title boundary before [closeStart]. */
private fun nextAnchorBeforeClose(nextAnchor: Int, closeStart: Int): Boolean =
    if (closeStart < 0) {
        nextAnchor >= 0
    } else {
        nextAnchor in 0 until closeStart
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

/** Returns the index after the closing anchor tag, or past an unbounded closing tag. */
private fun anchorNextIndex(document: String, closeStart: Int): Int {
    val closeTagEnd = findAnchorTagEnd(text = document, from = closeStart + ANCHOR_NAME_OFFSET)
    return if (closeTagEnd < 0) {
        closeStart + ANCHOR_NAME_OFFSET
    } else {
        closeTagEnd + 1
    }
}
