package com.onlasdan.nox.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val INDONESIAN_TAG = "id"
private const val ENGLISH_TAG = "en"
private const val INDONESIAN_VALUE = "Indonesian"
private const val ENGLISH_VALUE = "English"

/**
 * Tests the pure language resolver used by the locale wrapper and the recreate guard.
 */
public class AppLanguageTest {
    /** Verifies English values, codes and casing resolve to the English tag. */
    @Test
    public fun `english values resolve to english tag`() {
        val values = listOf(ENGLISH_VALUE, "english", "ENGLISH", "  english  ", ENGLISH_TAG, "EN", " en ")

        values.forEach { value ->
            assertEquals(ENGLISH_TAG, AppLanguage.tagFor(value))
        }
    }

    /** Verifies Indonesian values, codes and legacy codes resolve to the Indonesian tag. */
    @Test
    public fun `indonesian values resolve to indonesian tag`() {
        val values =
            listOf(
                INDONESIAN_VALUE,
                "indonesian",
                "INDONESIAN",
                "  indonesian  ",
                INDONESIAN_TAG,
                "ID",
                " id ",
                "in",
                "IN",
            )

        values.forEach { value ->
            assertEquals(INDONESIAN_TAG, AppLanguage.tagFor(value))
        }
    }

    /** Verifies null, empty, blank and unknown values fall back to Indonesian. */
    @Test
    public fun `missing and unknown values default to indonesian`() {
        val values = listOf(null, "", "   ", "unknown", "fr", "klingon")

        values.forEach { value ->
            assertEquals(INDONESIAN_TAG, AppLanguage.tagFor(value))
        }
    }

    /** Verifies the default locale is Indonesian for null and unknown settings. */
    @Test
    public fun `default locale is indonesian`() {
        assertEquals(INDONESIAN_TAG, AppLanguage.localeFor(null).language)
        assertEquals(INDONESIAN_TAG, AppLanguage.localeFor("unknown").language)
        assertEquals(INDONESIAN_TAG, AppLanguage.localeForTag(null).language)
        assertEquals(INDONESIAN_TAG, AppLanguage.localeForTag("unknown").language)
    }

    /** Verifies localeFor and localeForTag stay consistent for every accepted form. */
    @Test
    public fun `tag and locale mapping stay consistent`() {
        val values = listOf(ENGLISH_VALUE, ENGLISH_TAG, INDONESIAN_VALUE, INDONESIAN_TAG, "in", null, "unknown")

        values.forEach { value ->
            val tag = AppLanguage.tagFor(value)
            assertEquals(AppLanguage.localeForTag(tag), AppLanguage.localeFor(value))
        }
        assertEquals(ENGLISH_TAG, AppLanguage.localeFor(ENGLISH_VALUE).language)
        assertEquals(INDONESIAN_TAG, AppLanguage.localeFor(INDONESIAN_VALUE).language)
    }

    /** Verifies a recreate is only requested when the resolved tags differ. */
    @Test
    public fun `recreate is requested only when tags differ`() {
        assertFalse(AppLanguage.needsRecreate(INDONESIAN_VALUE, INDONESIAN_TAG))
        assertFalse(AppLanguage.needsRecreate(ENGLISH_VALUE, ENGLISH_TAG))
        assertFalse(AppLanguage.needsRecreate(ENGLISH_VALUE, ENGLISH_VALUE))
        assertFalse(AppLanguage.needsRecreate(null, null))
        assertTrue(AppLanguage.needsRecreate(ENGLISH_VALUE, INDONESIAN_TAG))
        assertTrue(AppLanguage.needsRecreate(INDONESIAN_VALUE, ENGLISH_TAG))
    }
}
