package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.UserAgentPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

private const val EMPTY_BYTES = "—"
private const val BYTES_HALF_KB = 512L
private const val BYTES_JUST_UNDER_KB = 1023L
private const val BYTES_ONE_KB = 1024L
private const val BYTES_TWO_KB = 2048L
private const val BYTES_UNDER_ONE_MB = 1_047_552L
private const val BYTES_ONE_MB = 1_048_576L
private const val BYTES_ONE_AND_HALF_MB = 1_572_864L
private const val BYTES_ONE_GB = 1_073_741_824L
private const val MORNING_HOUR = 9
private const val MORNING_MINUTE = 5
private const val MORNING_TIME_TEXT = "09:05"
private const val OLDER_YEAR = 2000
private const val OLDER_DAY = 4
private const val OLDER_DATE_TEXT = "04 Jul"
private const val FUTURE_YEAR = 2999
private const val FUTURE_DAY = 5
private const val FUTURE_DATE_TEXT = "05 Aug"
private const val OLDER_LABEL = "Kemarin"
private const val CUSTOM_UA = "Custom/1.0 (SAMSUNG SM-G900F)"
private const val CUSTOM_REDUCED_UA = "Custom/1.0 (Android 14)"
private const val SAMSUNG_DEVICE = "SAMSUNG SM-S928B"
private const val ANDROID_RELEASE = "Android 14"

/** Runs [block] with the default locale temporarily set to US. */
private fun <T> withUsLocale(block: () -> T): T {
    val previous = Locale.getDefault()
    Locale.setDefault(Locale.US)
    return try {
        block()
    } finally {
        Locale.setDefault(previous)
    }
}

/** Tests [UrlHelper] domain fallbacks, URL guards, formatting and user agent resolution. */
public class UrlHelperMiscTest {
    /** Verifies domain extraction falls back for blank, about, hostless and IPv6 inputs. */
    @Test
    public fun `extract domain falls back for blank about and hostless inputs`() {
        val cases =
            listOf(
                "" to "nox.",
                "   " to "nox.",
                "about:blank" to "nox.",
                "about:config" to "about:config",
                "mailto:user@example.com" to "mailto:user@example.com",
                "file:///sdcard/index.html" to "file:///sdcard/index.html",
                "example.com/path" to "example.com/path",
                "https://" to "https://",
                "//www.example.com/a" to "//www.example.com/a",
                "http://[::1]:8080/x" to "http://[::1]:8080/x",
                "https://[2001:db8::1]/" to "https://[2001:db8::1]/",
            )
        cases.forEach { (url, expected) -> assertEquals(url, expected, UrlHelper.extractDomain(url)) }
    }

    /** Verifies the https URL guard accepts only https URLs with a non-blank host. */
    @Test
    public fun `https url guard accepts only https urls with host`() {
        val accepted =
            listOf(
                "https://example.com",
                "HTTPS://Example.com/path?q=1",
                "  https://example.com:8443/x  ",
                "https://[::1]:8443/x",
            )
        val rejected =
            listOf(
                "",
                "   ",
                "http://example.com",
                "ftp://example.com",
                "javascript:alert(1)",
                "about:blank",
                "https://",
                "https:///path",
                "https://exa mple.com",
            )
        accepted.forEach { url -> assertTrue(url, isHttpsUrlWithHost(url)) }
        rejected.forEach { url -> assertFalse(url, isHttpsUrlWithHost(url)) }
    }

    /** Verifies non-positive byte counts render the em dash placeholder. */
    @Test
    public fun `format bytes returns placeholder for non positive sizes`() {
        withUsLocale {
            assertEquals(EMPTY_BYTES, UrlHelper.formatBytes(0L))
            assertEquals(EMPTY_BYTES, UrlHelper.formatBytes(-BYTES_HALF_KB))
        }
    }

    /** Verifies byte formatting selects bytes, kilobytes and megabytes units. */
    @Test
    public fun `format bytes selects kb and mb units`() {
        val cases =
            listOf(
                BYTES_HALF_KB to "512 B",
                BYTES_JUST_UNDER_KB to "1023 B",
                BYTES_ONE_KB to "1 KB",
                BYTES_TWO_KB to "2 KB",
                BYTES_UNDER_ONE_MB to "1023 KB",
                BYTES_ONE_MB to "1.0 MB",
                BYTES_ONE_AND_HALF_MB to "1.5 MB",
                BYTES_ONE_GB to "1024.0 MB",
            )
        withUsLocale {
            cases.forEach { (bytes, expected) -> assertEquals(expected, UrlHelper.formatBytes(bytes)) }
        }
    }

    /** Verifies today's timestamp is formatted as a 24-hour time. */
    @Test
    public fun `format timestamp renders today as time`() {
        val today =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, MORNING_HOUR)
                set(Calendar.MINUTE, MORNING_MINUTE)
                set(Calendar.SECOND, 0)
            }
        val formatted = withUsLocale { UrlHelper.formatTimestamp(today.timeInMillis, OLDER_LABEL) }
        assertEquals(MORNING_TIME_TEXT, formatted)
    }

    /** Verifies timestamps from other days render as day and month names. */
    @Test
    public fun `format timestamp renders older and future dates with month name`() {
        val older =
            Calendar.getInstance().apply {
                set(Calendar.YEAR, OLDER_YEAR)
                set(Calendar.MONTH, Calendar.JULY)
                set(Calendar.DAY_OF_MONTH, OLDER_DAY)
            }
        val future =
            Calendar.getInstance().apply {
                set(Calendar.YEAR, FUTURE_YEAR)
                set(Calendar.MONTH, Calendar.AUGUST)
                set(Calendar.DAY_OF_MONTH, FUTURE_DAY)
            }
        withUsLocale {
            assertEquals(OLDER_DATE_TEXT, UrlHelper.formatTimestamp(older.timeInMillis, OLDER_LABEL))
            assertEquals(FUTURE_DATE_TEXT, UrlHelper.formatTimestamp(future.timeInMillis, OLDER_LABEL))
        }
    }

    /** Verifies desktop, default and unknown or blank user agent names resolve as designed. */
    @Test
    public fun `resolve user agent handles desktop default unknown and blank names`() {
        val desktopUa = NoxDefaults.builtinUserAgents.first { it.name == "desktop" }.userAgentString
        val defaultUa = NoxDefaults.builtinUserAgents.first { it.name == "Default" }.userAgentString
        assertEquals(desktopUa, UrlHelper.resolveUserAgentString(NoxSettings(), desktopSite = true))
        assertNull(UrlHelper.resolveUserAgentString(NoxSettings(), desktopSite = false))
        val unknownUa = UrlHelper.resolveUserAgentString(NoxSettings(userAgentName = "Unknown"), desktopSite = false)
        assertEquals(defaultUa, unknownUa)
        val blankCustom = UserAgentPreset(name = "Blank", userAgentString = "   ", isCustom = true)
        val blankSettings =
            NoxSettings(
                userAgentName = blankCustom.name,
                userAgentReduction = false,
                customUserAgents = listOf(blankCustom),
            )
        assertEquals(defaultUa, UrlHelper.resolveUserAgentString(blankSettings, desktopSite = false))
    }

    /** Verifies custom user agents resolve and user agent reduction rewrites Samsung models. */
    @Test
    public fun `resolve user agent selects custom presets and reduces samsung ua`() {
        val custom = UserAgentPreset(name = "Custom", userAgentString = CUSTOM_UA, isCustom = true)
        val customSettings =
            NoxSettings(
                userAgentName = custom.name,
                userAgentReduction = false,
                customUserAgents = listOf(custom),
            )
        assertEquals(CUSTOM_UA, UrlHelper.resolveUserAgentString(customSettings, desktopSite = false))
        val reducedCustom =
            UrlHelper.resolveUserAgentString(customSettings.copy(userAgentReduction = true), desktopSite = false)
        assertEquals(CUSTOM_REDUCED_UA, reducedCustom)
        val samsung = NoxDefaults.builtinUserAgents.first { it.name == "samsung" }.userAgentString
        val samsungSettings = NoxSettings(userAgentName = "samsung", userAgentReduction = false)
        assertEquals(samsung, UrlHelper.resolveUserAgentString(samsungSettings, desktopSite = false))
        val reducedSamsung =
            UrlHelper.resolveUserAgentString(samsungSettings.copy(userAgentReduction = true), desktopSite = false)
        assertEquals(samsung.replace(SAMSUNG_DEVICE, ANDROID_RELEASE), reducedSamsung)
    }
}
