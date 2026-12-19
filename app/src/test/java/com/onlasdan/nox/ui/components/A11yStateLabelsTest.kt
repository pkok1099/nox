package com.onlasdan.nox.ui.components

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.onlasdan.nox.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies the Indonesian accessibility state labels and toggle labels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
public class A11yStateLabelsTest {
    /** Returns the application resources used to resolve the accessibility strings. */
    private fun resources(): Resources = ApplicationProvider.getApplicationContext<Context>().resources

    /** Verifies expanded and collapsed resolve to the matching Indonesian label resources. */
    @Test
    public fun `expanded state label resolves to the Indonesian resource`() {
        assertEquals(R.string.a11y_expanded, expandedStateLabelRes(expanded = true))
        assertEquals(R.string.a11y_collapsed, expandedStateLabelRes(expanded = false))
    }

    /** Verifies the state labels are Indonesian instead of Expanded and Collapsed. */
    @Test
    public fun `state labels are Indonesian`() {
        val resources = resources()
        assertEquals("Terbuka", resources.getString(R.string.a11y_expanded))
        assertEquals("Tertutup", resources.getString(R.string.a11y_collapsed))
    }

    /** Verifies the per-item activation label includes the item name. */
    @Test
    public fun `activate item label includes the item name`() {
        val resources = resources()
        assertEquals("Aktifkan EasyList", resources.getString(R.string.a11y_activate_item, "EasyList"))
    }
}
