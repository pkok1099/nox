package com.onlasdan.nox.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.Calendar

private const val YESTERDAY_LABEL_ID = "Kemarin"
private const val YESTERDAY_LABEL_EN = "Yesterday"

/**
 * Tests the localized "yesterday" label passed to [UrlHelper.formatTimestamp].
 */
public class UrlHelperFormatTimestampTest {
    /** Verifies the supplied Indonesian and English yesterday labels are used. */
    @Test
    public fun `yesterday uses the supplied locale label`() {
        val yesterday = yesterdayMillis()
        assumeTrue("yesterday crosses the year boundary", yesterday != null)
        val timestamp = yesterday ?: return

        assertEquals(
            YESTERDAY_LABEL_ID,
            UrlHelper.formatTimestamp(millis = timestamp, yesterdayLabel = YESTERDAY_LABEL_ID),
        )
        assertEquals(YESTERDAY_LABEL_EN, UrlHelper.formatTimestamp(timestamp, YESTERDAY_LABEL_EN))
    }

    /** Verifies today and older timestamps do not use the yesterday label. */
    @Test
    public fun `today and older timestamps ignore the yesterday label`() {
        val today = Calendar.getInstance().timeInMillis
        assertNotEquals(YESTERDAY_LABEL_EN, UrlHelper.formatTimestamp(today, YESTERDAY_LABEL_EN))

        val older = Calendar.getInstance()
        older.add(Calendar.DAY_OF_YEAR, -3)
        assertNotEquals(YESTERDAY_LABEL_EN, UrlHelper.formatTimestamp(older.timeInMillis, YESTERDAY_LABEL_EN))
    }

    /** Returns a timestamp from the previous calendar day, or null on New Year's Day. */
    private fun yesterdayMillis(): Long? {
        val calendar = Calendar.getInstance()
        if (calendar.get(Calendar.DAY_OF_YEAR) == 1) {
            return null
        }
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        return calendar.timeInMillis
    }
}
