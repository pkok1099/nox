package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.model.NoxSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val THREE_DAY_MILLIS = 3L * DAY_MILLIS
private const val WEEK_MILLIS = 7L * DAY_MILLIS

/**
 * Verifies the independent ad filter interval mapping, its manual/unknown fallback and
 * the default stored value, without touching the scripts interval.
 */
public class AdFilterUpdateIntervalTest {
    /** Verifies each stored daily, three-day and weekly label maps to its period. */
    @Test
    public fun `filter intervals map to their millis`() {
        assertEquals(DAY_MILLIS, adFilterUpdateIntervalMillis("Every day"))
        assertEquals(THREE_DAY_MILLIS, adFilterUpdateIntervalMillis("Every 3 days"))
        assertEquals(WEEK_MILLIS, adFilterUpdateIntervalMillis("Every week"))
        assertEquals(DAY_MILLIS, adFilterUpdateIntervalMillis("every day"))
    }

    /** Verifies Manual and unknown stored labels never auto-refresh filters. */
    @Test
    public fun `manual and unknown filter intervals return null`() {
        assertNull(adFilterUpdateIntervalMillis("Manual"))
        assertNull(adFilterUpdateIntervalMillis("Setiap hari"))
        assertNull(adFilterUpdateIntervalMillis(""))
    }

    /** Verifies the interval cycle walks every option and wraps back to daily. */
    @Test
    public fun `next interval cycles and wraps`() {
        assertEquals("Every 3 days", nextUpdateInterval("Every day"))
        assertEquals("Every week", nextUpdateInterval("Every 3 days"))
        assertEquals("Manual", nextUpdateInterval("Every week"))
        assertEquals("Every day", nextUpdateInterval("Manual"))
        assertEquals("Every 3 days", nextUpdateInterval("unknown"))
    }

    /** Verifies the filter interval defaults to daily and stays independent from scripts. */
    @Test
    public fun `filter interval default is daily and independent from scripts`() {
        val defaults = NoxSettings()
        assertEquals("Every day", defaults.adFilterUpdateInterval)
        assertEquals("Every day", defaults.scriptsUpdateInterval)

        val changed = defaults.copy(adFilterUpdateInterval = "Every week")
        assertEquals("Every week", changed.adFilterUpdateInterval)
        assertEquals("Every day", changed.scriptsUpdateInterval)
    }
}
