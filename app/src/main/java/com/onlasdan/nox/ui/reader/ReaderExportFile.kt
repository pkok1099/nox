package com.onlasdan.nox.ui.reader

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Returns the safe export file name for [timeMillis], formatted in UTC.
 */
internal fun readerExportFileName(timeMillis: Long): String {
    val formatter =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    return "nox-reader-${formatter.format(Date(timeMillis))}.html"
}
