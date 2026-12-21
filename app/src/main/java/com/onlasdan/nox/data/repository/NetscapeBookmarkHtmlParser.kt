package com.onlasdan.nox.data.repository

/** Longest bookmark HTML document accepted, in characters. */
internal const val MAX_BOOKMARK_HTML_CHARS = 4 * 1024 * 1024

/** Longest `ADD_DATE` value accepted, in digits. */
private const val MAX_ADD_DATE_DIGITS = 13

/** Seconds per millisecond, for `ADD_DATE` (seconds) to `createdAt` (millis). */
private const val SECONDS_TO_MILLIS = 1_000L

/** Largest plausible epoch timestamp in seconds (year 9999). */
private const val MAX_EPOCH_SECONDS = 253_402_300_799L

/** Netscape bookmark document marker that uniquely identifies an exported bookmark file. */
private const val NETSCAPE_DOCTYPE = "<!DOCTYPE NETSCAPE-Bookmark-file-1>"

/** Opening markers of the Netscape list structure accepted without a doctype. */
private const val LIST_OPEN = "<dl"
private const val ITEM_OPEN = "<dt"

/** Parsed result of a Netscape bookmark HTML document. */
internal data class ParsedHtmlBookmarks(
    val bookmarks: List<ExportedBookmark>,
    val truncated: Boolean,
    val tooLarge: Boolean,
)

/**
 * Tolerant scanner for Netscape bookmark HTML (Chrome, Firefox, Safari). It is a pure string
 * scanner: no DOM, no WebView, no external resources and no network access. Folder headings
 * (`<H3>`/`<DL>`) and attributes such as `ICON`/`LAST_CHARSET` are ignored while every anchor
 * inside them is still parsed.
 *
 * A document is recognized as bookmark HTML only when it carries the Netscape doctype or has a
 * bounded Netscape list structure: a `<DL` opening followed by a `<DT` item marker and an
 * anchor carrying a non-empty `HREF`. A plain HTML page with `<A HREF>` anchors alone, or a
 * `<DL>` wrapper without `<DT>` items, is not enough, so such text falls through to the
 * JSON/invalid-format path.
 */
internal object NetscapeBookmarkHtmlParser {
    /**
     * Parses [raw] as bookmark HTML. Returns null when the text is not bookmark HTML, and a
     * result with [ParsedHtmlBookmarks.tooLarge] set when it exceeds [MAX_BOOKMARK_HTML_CHARS].
     * At most [MAX_IMPORTED_BOOKMARKS] anchors are read; the rest is reported as truncated.
     */
    internal fun parse(raw: String): ParsedHtmlBookmarks? {
        val document = stripUtf8Bom(raw).trim()
        return when {
            document.length > MAX_BOOKMARK_HTML_CHARS -> {
                ParsedHtmlBookmarks(bookmarks = emptyList(), truncated = false, tooLarge = true)
            }

            document.isEmpty() || '<' !in document -> {
                null
            }

            else -> {
                parseDocument(document)
            }
        }
    }

    /** Scans a recognised or candidate document. */
    private fun parseDocument(document: String): ParsedHtmlBookmarks? {
        val hasDoctype = hasNetscapeDoctype(document)
        val scanned = scanBookmarkAnchors(document)
        val recognised = hasDoctype || (hasNetscapeListStructure(document) && scanned.hasHrefAnchor)
        return if (recognised) {
            ParsedHtmlBookmarks(
                bookmarks = scanned.bookmarks,
                truncated = scanned.truncated,
                tooLarge = false,
            )
        } else {
            null
        }
    }

    /** Returns whether the document carries the Netscape bookmark doctype. */
    private fun hasNetscapeDoctype(document: String): Boolean = document.contains(NETSCAPE_DOCTYPE, ignoreCase = true)

    /**
     * Returns whether [document] has the Netscape list structure needed without a doctype: a
     * `<DL` opening, a `<DT` item after it, and the document's first anchor at or after that
     * item. The anchor must still carry a valid `HREF` according to [scanBookmarkAnchors].
     */
    private fun hasNetscapeListStructure(document: String): Boolean {
        val listStart = document.indexOf(LIST_OPEN, ignoreCase = true)
        val itemStart =
            if (listStart < 0) {
                -1
            } else {
                document.indexOf(ITEM_OPEN, ignoreCase = true, startIndex = listStart)
            }
        return itemStart >= 0 && findAnchorStart(text = document, from = 0) >= itemStart
    }
}

/** Removes a leading UTF-8 byte-order mark so format detection sees the first real character. */
internal fun stripUtf8Bom(raw: String): String = raw.removePrefix("\uFEFF")

/** Converts an `ADD_DATE` epoch-seconds value into millis, or 0 when it is unusable. */
internal fun parseBookmarkAddDate(raw: String): Long {
    val trimmed = raw.trim()
    val digitsOnly = trimmed.isNotEmpty() && trimmed.length <= MAX_ADD_DATE_DIGITS && trimmed.all { it.isDigit() }
    val seconds =
        if (digitsOnly) {
            trimmed.toLongOrNull()
        } else {
            null
        }
    return if (seconds != null && seconds in 1..MAX_EPOCH_SECONDS) {
        seconds * SECONDS_TO_MILLIS
    } else {
        0L
    }
}
