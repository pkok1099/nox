package com.onlasdan.nox.ui.viewmodel

import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import com.onlasdan.nox.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val INDONESIAN_VALUE = "Indonesian"
private const val ENGLISH_VALUE = "English"
private const val TEST_SDK = 34

/** Formats the default group name through the in-app language helper. */
private fun localizedGroupName(language: String, index: Int): String =
    AppLanguage.localizedString(
        ApplicationProvider.getApplicationContext(),
        language,
        R.string.sidebar_new_group_default,
        index,
    )

/**
 * Verifies the default tab group name helper avoids duplicates and follows the stored locale.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class TabGroupNamingTest {
    /** An Indonesian default skips the names already used and follows the Indonesian format. */
    @Test
    public fun `indonesian default skips existing names`() {
        val result =
            uniqueDefaultTabGroupName(listOf("Grup 1", "Grup 3")) { index ->
                localizedGroupName(INDONESIAN_VALUE, index)
            }

        assertEquals("Grup 4", result)
    }

    /** An English default skips the names already used and follows the English format. */
    @Test
    public fun `english default skips existing names`() {
        val result =
            uniqueDefaultTabGroupName(listOf("Group 1", "Group 3")) { index ->
                localizedGroupName(ENGLISH_VALUE, index)
            }

        assertEquals("Group 4", result)
    }

    /** Custom names that look numeric are treated as real collisions. */
    @Test
    public fun `custom numeric names are skipped`() {
        val result =
            uniqueDefaultTabGroupName(listOf("Grup 1", "Grup 3", "Grup 4")) { index ->
                localizedGroupName(INDONESIAN_VALUE, index)
            }

        assertEquals("Grup 5", result)
    }

    /** Matching trims and ignores case so a customized spelling cannot be duplicated. */
    @Test
    public fun `matching is trimmed and case insensitive`() {
        val result =
            uniqueDefaultTabGroupName(listOf(" grup 2 ")) { index ->
                localizedGroupName(INDONESIAN_VALUE, index)
            }

        assertEquals("Grup 3", result)
    }

    /** The first default starts at one in both locales. */
    @Test
    public fun `empty list starts at one in both locales`() {
        val indonesian =
            uniqueDefaultTabGroupName(emptyList()) { index -> localizedGroupName(INDONESIAN_VALUE, index) }
        val english =
            uniqueDefaultTabGroupName(emptyList()) { index -> localizedGroupName(ENGLISH_VALUE, index) }

        assertEquals("Grup 1", indonesian)
        assertEquals("Group 1", english)
    }
}
