package com.onlasdan.nox.data.repository

/** Longest bookmark HTML document accepted, in characters. */
internal const val MAX_BOOKMARK_HTML_CHARS = 4 * 1024 * 1024

/** Longest `ADD_DATE` value accepted, in digits. */
private const val MAX_ADD_DATE_DIGITS = 13

/** Seconds per millisecond, for `ADD_DATE` (seconds) to `createdAt` (millis). */
private const val SECONDS_TO_MILLIS = 1_000L

/** Largest plausible epoch timestamp in seconds (year 9999). */
private const val MAX_EPOCH_SECONDS = 253_402_300_799L

/** Shared Netscape bookmark document marker. */
private const val NETSCAPE_DOCTYPE = "<!DOCTYPE NETSCAPE-Bookmark-file-1>"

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
 */
internal object NetscapeBookmarkHtmlParser {
    /**
     * Parses [raw] as bookmark HTML. Returns null when the text is not bookmark HTML, and a
     * result with [ParsedHtmlBookmarks.tooLarge] set when it exceeds [MAX_BOOKMARK_HTML_CHARS].
     * At most [MAX_IMPORTED_BOOKMARKS] anchors are read; the rest is reported as truncated.
     */
    internal fun parse(raw: String): ParsedHtmlBookmarks? {
        val document = raw.trim()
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
        val netscapeDocument = hasNetscapeMarkers(document)
        val scanned = scanBookmarkAnchors(document)
        val recognised = netscapeDocument || scanned.anchorsSeen > 0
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

    /** Returns whether the document carries Netscape bookmark markers. */
    private fun hasNetscapeMarkers(document: String): Boolean =
        document.contains(NETSCAPE_DOCTYPE, ignoreCase = true) || document.contains("<DL", ignoreCase = true)
}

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
