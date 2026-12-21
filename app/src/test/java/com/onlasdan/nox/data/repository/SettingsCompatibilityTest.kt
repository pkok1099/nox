package com.onlasdan.nox.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.onlasdan.nox.data.model.NoxSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the NoxSettings defaults and the compatibility of deprecated fields
 * persisted by older backups.
 */
public class SettingsCompatibilityTest {
    /** Data store stub used only to construct [SettingsState] for decode tests. */
    private class EmptyDataStore : DataStore<Preferences> {
        public override val data: Flow<Preferences> = flowOf(emptyPreferences())

        public override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(emptyPreferences())
    }

    private val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val legacyPayload: String =
        """
        {
          "language": "English",
          "downloadManager": "Sistem",
          "colorModeAutoAdjust": false,
          "advanced": {"disablePredictiveBackGesture": false, "disableCustomTabs": true},
          "siteConfig": {"clipboardAllowed": false, "vibrateAllowed": true},
          "customization": {"customCss": "body { color: red; }"},
          "activeMenuItems": ["History", "AI", "Settings"],
          "futureUnknownField": true
        }
        """.trimIndent()

    /**
     * Verifies new settings default to the Indonesian language.
     */
    @Test
    public fun `new settings default to Indonesian language`() {
        assertEquals("Indonesian", NoxSettings().language)
    }

    /**
     * Verifies English, Indonesian, language codes and unknown values decode and
     * re-encode unchanged, so backup round trips keep the selected language.
     */
    @Test
    public fun `language values round trip unchanged`() {
        val values = listOf("English", "Indonesian", "id", "en", "unknown")

        values.forEach { language ->
            val payload = """{"language": "$language"}"""
            val decoded = json.decodeFromString<NoxSettings>(payload)
            assertEquals(language, decoded.language)

            val encoded = json.encodeToString(NoxSettings.serializer(), decoded)
            val redecoded = json.decodeFromString<NoxSettings>(encoded)
            assertEquals(language, redecoded.language)
        }
    }

    /**
     * Verifies old JSON with deprecated fields decodes and re-encodes without
     * losing any field value.
     */
    @Test
    public fun `legacy JSON keeps deprecated fields through a round trip`() {
        val decoded = json.decodeFromString<NoxSettings>(legacyPayload)
        assertLegacyFields(decoded)

        val encoded = json.encodeToString(NoxSettings.serializer(), decoded)
        val redecoded = json.decodeFromString<NoxSettings>(encoded)
        assertLegacyFields(redecoded)
    }

    /**
     * Verifies decoding old settings removes the unavailable AI menu item while
     * keeping the remaining items in order.
     */
    @Test
    public fun `decoding legacy settings drops the AI menu item`() {
        val prefs = preferencesOf(SettingsRepository.Keys.SETTINGS_JSON to legacyPayload)
        val state = SettingsState(EmptyDataStore())

        val decoded = state.decodeSettings(prefs = prefs, resolvedDynamicColor = false)

        assertEquals(listOf("History", "Settings"), decoded.activeMenuItems)
    }

    /**
     * Verifies old stored settings without the filter interval field fall back to
     * the daily default, independently from the scripts interval.
     */
    @Test
    public fun `legacy settings without ad filter interval use the daily default`() {
        val prefs = preferencesOf(SettingsRepository.Keys.SETTINGS_JSON to legacyPayload)
        val state = SettingsState(EmptyDataStore())

        val decoded = state.decodeSettings(prefs = prefs, resolvedDynamicColor = false)

        assertEquals("Every day", decoded.adFilterUpdateInterval)
        assertEquals("Every day", decoded.scriptsUpdateInterval)
    }

    /**
     * Verifies the new filter interval and the existing scripts interval round trip
     * through JSON without changing each other.
     */
    @Test
    public fun `filter and scripts intervals round trip independently`() {
        val stored =
            NoxSettings(
                adFilterUpdateInterval = "Every week",
                scriptsUpdateInterval = "Manual",
            )

        val encoded = json.encodeToString(NoxSettings.serializer(), stored)
        val decoded = json.decodeFromString<NoxSettings>(encoded)

        assertEquals("Every week", decoded.adFilterUpdateInterval)
        assertEquals("Manual", decoded.scriptsUpdateInterval)

        val unknown = NoxSettings(adFilterUpdateInterval = "Fortnightly")
        val redecoded =
            json.decodeFromString<NoxSettings>(
                json.encodeToString(NoxSettings.serializer(), unknown),
            )
        assertEquals("Fortnightly", redecoded.adFilterUpdateInterval)
    }

    /** Asserts every deprecated field still carries its legacy value. */
    private fun assertLegacyFields(settings: NoxSettings) {
        assertEquals("English", settings.language)
        assertEquals("Sistem", settings.downloadManager)
        assertFalse(settings.colorModeAutoAdjust)
        assertFalse(settings.advanced.disablePredictiveBackGesture)
        assertTrue(settings.advanced.disableCustomTabs)
        assertFalse(settings.siteConfig.clipboardAllowed)
        assertTrue(settings.siteConfig.vibrateAllowed)
        assertEquals("body { color: red; }", settings.customization.customCss)
    }
}
