package com.onlasdan.nox.ui.screens

import android.content.res.Resources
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
private const val ONE_RULE = 1
private const val THREE_RULES = 3
private const val ACTIVE_RULES = 812

/** Resolves a string resource through the shared non-Compose locale helper. */
private fun localized(
    value: String,
    resId: Int,
    vararg args: Any,
): String =
    AppLanguage.localizedString(
        base = ApplicationProvider.getApplicationContext(),
        value = value,
        id = resId,
        args = args,
    )

/** Returns the resources wrapped for [value]. */
private fun resources(value: String): Resources =
    AppLanguage
        .wrap(
            base = ApplicationProvider.getApplicationContext(),
            value = value,
        ).resources

/** Verifies the new ad blocking labels, diagnostics formats and config messages in both locales. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [TEST_SDK])
public class AdBlockStringsTest {
    /** Verifies the interval, diagnostics and config actions follow the stored language. */
    @Test
    public fun `adblock labels follow the stored language`() {
        assertEquals("Interval pembaruan filter", localized(INDONESIAN_VALUE, R.string.adblock_filter_interval_title))
        assertEquals("Filter update interval", localized(ENGLISH_VALUE, R.string.adblock_filter_interval_title))
        assertEquals("Ekspor konfigurasi", localized(INDONESIAN_VALUE, R.string.adblock_config_export))
        assertEquals("Export configuration", localized(ENGLISH_VALUE, R.string.adblock_config_export))
        assertEquals("Konfigurasi diimpor.", localized(INDONESIAN_VALUE, R.string.adblock_config_imported))
        assertEquals("Configuration imported.", localized(ENGLISH_VALUE, R.string.adblock_config_imported))
        assertEquals(
            "Script kosong dari URL tidak disimpan.",
            localized(INDONESIAN_VALUE, R.string.adblock_msg_script_empty),
        )
    }

    /** Verifies diagnostic rule counts pluralize and the active-rule line interpolates. */
    @Test
    public fun `diagnostics counts follow quantity and language`() {
        val indonesian = resources(INDONESIAN_VALUE)
        val english = resources(ENGLISH_VALUE)
        val plural = R.plurals.adblock_diagnostics_rule_count

        assertEquals("1 aturan", indonesian.getQuantityString(plural, ONE_RULE, ONE_RULE))
        assertEquals("3 aturan", indonesian.getQuantityString(plural, THREE_RULES, THREE_RULES))
        assertEquals("1 rule", english.getQuantityString(plural, ONE_RULE, ONE_RULE))
        assertEquals("3 rules", english.getQuantityString(plural, THREE_RULES, THREE_RULES))
        assertEquals(
            "Total rule aktif: $ACTIVE_RULES",
            localized(INDONESIAN_VALUE, R.string.adblock_diagnostics_active_rules, ACTIVE_RULES),
        )
        assertEquals(
            "Active rules: $ACTIVE_RULES",
            localized(ENGLISH_VALUE, R.string.adblock_diagnostics_active_rules, ACTIVE_RULES),
        )
    }
}
