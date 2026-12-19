package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.UrlFieldContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifies that stored settings values map to string resources without changing the stored values.
 */
public class PrefsDisplayLabelsTest {
    /** Verifies every homepage, URL field and reader theme value maps to a string resource. */
    @Test
    public fun `homepage url field and reader theme mappings resolve`() {
        HomepageMode.entries.forEach { mode ->
            assertNotNull(SettingsDisplayLabels.homepageMode(mode))
        }
        UrlFieldContent.entries.forEach { content ->
            assertNotNull(SettingsDisplayLabels.urlFieldContent(content))
        }
        ReaderTheme.entries.forEach { theme ->
            assertNotNull(SettingsDisplayLabels.readerTheme(theme))
        }
        assertEquals("Default", HomepageMode.DEFAULT.label)
        assertEquals("Terang", ReaderTheme.TERANG.displayName)
    }

    /** Verifies orientation and font family mappings cover every offered value. */
    @Test
    public fun `orientation and font family mappings resolve`() {
        listOf("System", "Portrait", "Landscape").forEach { orientation ->
            assertNotNull(SettingsDisplayLabels.orientation(orientation))
        }
        listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default").forEach { font ->
            assertNotNull(SettingsDisplayLabels.fontFamily(font))
        }
    }

    /** Verifies browser display option mappings cover tab, sidebar and address bar values. */
    @Test
    public fun `browser option mappings resolve`() {
        listOf("List", "Grid", "Tab Switcher", "History", "Tab").forEach { value ->
            assertNotNull(SettingsDisplayLabels.browserOption(value))
        }
    }

    /** Verifies download location, external video player and toolbar mode mappings resolve. */
    @Test
    public fun `download video and toolbar mappings resolve`() {
        assertNotNull(SettingsDisplayLabels.downloadLocation("Default location"))
        assertNotNull(SettingsDisplayLabels.downloadLocation("Lokasi default"))
        listOf("Berbagi sistem", "Pemutar Video", "1DM", "Perambaan 1DM", "VLC").forEach { player ->
            assertNotNull(SettingsDisplayLabels.externalVideoPlayer(player))
        }
        assertNotNull(SettingsOptionLabels.toolbarUiMode("Sandwich"))
    }

    /** Verifies site config modes and DNS providers map to their display resources. */
    @Test
    public fun `site config and dns provider mappings resolve`() {
        listOf("Allowed", "Blocked", "Ask first", "Allowed, except third party").forEach { mode ->
            assertNotNull(SettingsOptionLabels.siteConfigMode(mode))
        }
        DnsProviderMode.entries.forEach { mode ->
            assertNotNull(SettingsOptionLabels.dnsProvider(mode))
            assertNotNull(SettingsOptionLabels.dnsProviderDescription(mode))
            assertNotNull(SettingsOptionLabels.dnsProviderName(mode.displayName))
        }
        assertEquals("Allowed, except third party", SiteConfig().cookiesMode)
    }

    /** Verifies customization option mappings cover the stored option values. */
    @Test
    public fun `customization option mappings resolve`() {
        val first = listOf("Adaptive", "Fixed", "Line", "Filled", "Light", "Dark", "Top", "Center")
        val second = listOf("Blur", "Solid", "Transparan", "Text", "Transparent", "Show", "Hide", "Custom", "None")
        (first + second).forEach { option ->
            assertNotNull(SettingsOptionLabels.customizationOption(option))
        }
    }

    /** Verifies boolean labels and the stored language value map to resources. */
    @Test
    public fun `boolean and language labels resolve`() {
        assertEquals(R.string.tabs_active_badge, SettingsOptionLabels.onOff(checked = true))
        assertEquals(R.string.prefs_value_off, SettingsOptionLabels.onOff(checked = false))
        assertEquals(R.string.prefs_value_allowed, SettingsOptionLabels.allowed(allowed = true))
        assertEquals(R.string.prefs_value_blocked, SettingsOptionLabels.allowed(allowed = false))
        assertEquals(R.string.prefs_value_dark, SettingsOptionLabels.themeMode(dark = true))
        assertEquals(R.string.prefs_value_light, SettingsOptionLabels.themeMode(dark = false))
        assertEquals(R.string.prefs_language_indonesian, SettingsDisplayLabels.language("Indonesian"))
        assertEquals(R.string.prefs_language_english, SettingsDisplayLabels.language("English"))
    }

    /** Verifies unknown stored values fall back to the raw value instead of guessing a resource. */
    @Test
    public fun `unknown stored values fall back to null`() {
        assertNull(SettingsDisplayLabels.orientation("Unknown"))
        assertNull(SettingsDisplayLabels.fontFamily("Unknown"))
        assertNull(SettingsDisplayLabels.browserOption("Unknown"))
        assertNull(SettingsDisplayLabels.downloadLocation("/custom/folder"))
        assertNull(SettingsDisplayLabels.externalVideoPlayer("Unknown"))
        assertNull(SettingsOptionLabels.siteConfigMode("Unknown"))
        assertNull(SettingsOptionLabels.dnsProviderName("Unknown"))
        assertNull(SettingsOptionLabels.toolbarUiMode("Unknown"))
        assertNull(SettingsOptionLabels.customizationOption("Unknown"))
    }
}
