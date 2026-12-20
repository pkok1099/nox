package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.BookmarkEntity

/** Output of the standalone Netscape bookmark document header. */
private const val NETSCAPE_HEADER =
    "<!DOCTYPE NETSCAPE-Bookmark-file-1>\n" +
        "<!-- This is an automatically generated file. It will be read and overwritten. -->\n" +
        "<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n" +
        "<TITLE>Bookmarks</TITLE>\n" +
        "<H1>Bookmarks</H1>\n" +
        "<DL><p>\n"

/** Output of the standalone Netscape bookmark document footer. */
private const val NETSCAPE_FOOTER = "</DL><p>\n"

/** Milliseconds per second, for converting `createdAt` back to `ADD_DATE`. */
private const val MILLIS_PER_SECOND = 1_000L

/** Extra capacity reserved for escaped characters. */
private const val ESCAPE_HEADROOM = 32

/** Replacements for every HTML metacharacter, including line breaks. */
private val HTML_ESCAPES: Map<Char, String> =
    mapOf(
        '&' to "&amp;",
        '<' to "&lt;",
        '>' to "&gt;",
        '"' to "&quot;",
        '\'' to "&#39;",
        '\n' to "&#10;",
        '\r' to "&#13;",
        '\t' to "&#9;",
    )

/**
 * Escapes text and attribute values for Netscape bookmark HTML, including line breaks so each
 * exported bookmark stays on a single line. The parser decodes every entity produced here.
 */
internal fun escapeNetscapeBookmarkHtml(raw: String): String =
    buildString(raw.length + ESCAPE_HEADROOM) {
        raw.forEach { character ->
            append(HTML_ESCAPES[character] ?: character)
        }
    }

/**
 * Builds a standalone Netscape bookmark HTML document (Chrome, Firefox, Safari compatible) from
 * [bookmarks], flattened without folders. Titles and URLs are escaped; `ADD_DATE` uses
 * `createdAt / 1000` when positive and `0` otherwise.
 */
internal fun buildNetscapeBookmarkHtml(bookmarks: List<BookmarkEntity>): String =
    buildString {
        append(NETSCAPE_HEADER)
        bookmarks.forEach { bookmark ->
            appendBookmarkAnchor(bookmark)
        }
        append(NETSCAPE_FOOTER)
    }

/** Appends one `<DT><A ...>` line for [bookmark]. */
private fun StringBuilder.appendBookmarkAnchor(bookmark: BookmarkEntity) {
    val title = escapeNetscapeBookmarkHtml(bookmark.title.ifBlank { bookmark.url })
    val href = escapeNetscapeBookmarkHtml(bookmark.url)
    val addDate =
        if (bookmark.createdAt > 0L) {
            bookmark.createdAt / MILLIS_PER_SECOND
        } else {
            0L
        }
    append("    <DT><A HREF=\"")
    append(href)
    append("\" ADD_DATE=\"")
    append(addDate)
    append("\">")
    append(title)
    append("</A>\n")
}
