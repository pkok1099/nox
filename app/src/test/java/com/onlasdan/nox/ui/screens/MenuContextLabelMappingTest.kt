package com.onlasdan.nox.ui.screens

import com.onlasdan.nox.data.model.DEFAULT_CONTEXT_MENU_ITEMS
import com.onlasdan.nox.data.model.DEFAULT_MVP_MENU_ITEMS
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.ui.components.contextCopyLabelRes
import com.onlasdan.nox.ui.components.contextMenuLabelRes
import com.onlasdan.nox.ui.components.hitTypeLabelRes
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the stored menu and context-menu keys resolve to display resources without changing
 * the stored keys.
 */
public class MenuContextLabelMappingTest {
    /** Verifies every customizable menu key has a display resource. */
    @Test
    public fun `every customize menu key has a display resource`() {
        NoxDefaults.allCustomizeMenuItems.forEach { key ->
            assertNotNull("missing label mapping for $key", menuLabelRes(key = key))
        }
        DEFAULT_MVP_MENU_ITEMS.forEach { key ->
            assertNotNull("missing default label mapping for $key", menuLabelRes(key = key))
        }
    }

    /** Verifies every default context-menu item id has a display resource. */
    @Test
    public fun `every default context menu item has a display resource`() {
        DEFAULT_CONTEXT_MENU_ITEMS.forEach { item ->
            assertNotNull("missing context label mapping for ${item.id}", contextMenuLabelRes(id = item.id))
        }
    }

    /** Verifies unknown keys and ids fall back to the raw stored value instead of a mapping. */
    @Test
    public fun `unknown menu and context keys have no mapping`() {
        assertNull(menuLabelRes(key = "Unknown menu item"))
        assertNull(contextMenuLabelRes(id = "unknown_context_id"))
        assertNull(hitTypeLabelRes(hitTypeLabel = "Unknown hit type"))
    }

    /** Verifies the stored menu catalog still uses the unchanged canonical keys. */
    @Test
    public fun `menu catalog keeps the stored keys`() {
        assertTrue(NoxDefaults.allCustomizeMenuItems.contains("Add bookmark"))
        assertTrue(NoxDefaults.allCustomizeMenuItems.contains("Site configuration"))
        assertTrue(DEFAULT_CONTEXT_MENU_ITEMS.any { item -> item.id == "bookmark_page" })
        assertTrue(DEFAULT_CONTEXT_MENU_ITEMS.any { item -> item.id == "reader_mode" })
    }

    /** Verifies special-scheme copy actions and hit types map to their display resources. */
    @Test
    public fun `hit type and copy labels resolve to resources`() {
        assertNotNull(hitTypeLabelRes(hitTypeLabel = "Email"))
        assertNotNull(hitTypeLabelRes(hitTypeLabel = "Halaman"))
        assertTrue(contextCopyLabelRes(hitTypeLabel = "Email") != contextCopyLabelRes(hitTypeLabel = "Telepon"))
    }
}
