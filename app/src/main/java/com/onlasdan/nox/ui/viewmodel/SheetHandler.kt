package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Pushes and pops bottom sheets and morph sheets.
 */
internal class SheetHandler(
    private val state: BrowserState,
    private val sidebarHandler: SidebarHandler,
) {
    /**
     * Performs the push sheet operation.
     * @param sheet the sheet.
     */
    public fun pushSheet(sheet: NoxSheet) {
        if (state.routeSheetsToMorphStack) {
            pushMorph(MorphSheet.Picker(sheet))
            return
        }
        val top = state.sheetStackMutable.value.lastOrNull()
        if (top != null && top::class == sheet::class) {
            return
        }
        state.sheetStackMutable.value = state.sheetStackMutable.value + sheet
    }

    /**
     * Performs the pop sheet operation.
     */
    public fun popSheet() {
        if (state.sheetStackMutable.value.isNotEmpty()) {
            state.sheetStackMutable.value = state.sheetStackMutable.value.dropLast(1)
            return
        }
        if (state.morphStackMutable.value.lastOrNull() is MorphSheet.Picker) {
            popMorph()
        }
    }

    /**
     * Deletes the sheets.
     */
    public fun clearSheets() {
        state.sheetStackMutable.value = emptyList()
        if (state.morphStackMutable.value.any { it is MorphSheet.Picker }) {
            state.morphStackMutable.value = state.morphStackMutable.value.dropLastWhile { it is MorphSheet.Picker }
            state.isPillExpanded = state.morphStackMutable.value.isNotEmpty()
        }
    }

    /**
     * Performs the select morph root operation.
     * @param target the target.
     */
    public fun selectMorphRoot(target: MorphSheet) {
        if (target == MorphSheet.Tabs) {
            sidebarHandler.openRightSidebar(forceTabs = true)
            return
        }
        val current = state.morphStackMutable.value
        if (current.lastOrNull()?.stackKey == target.stackKey) {
            return
        }
        state.isEditingAddressMutable.value = false
        state.toolbarsHiddenMutable.value = false
        if (target == MorphSheet.Settings || target == MorphSheet.ClearData) {
            state.cacheHandler.refreshCacheSize()
        }
        state.morphStackMutable.value = state.morphSheetHandler.morphStackForTarget(target, current)
        val resetsMenuAnchor = target != MorphSheet.Menu && target != MorphSheet.Settings
        if (resetsMenuAnchor) {
            state.menuSheetAnchorMutable.value = MenuSheetAnchor.Half
        }
        state.isPillExpanded = true
    }

    /**
     * Performs the push morph operation.
     * @param sheet the sheet.
     */
    public fun pushMorph(sheet: MorphSheet) {
        val current = state.morphStackMutable.value
        if (current.lastOrNull()?.stackKey == sheet.stackKey) {
            return
        }

        state.isEditingAddressMutable.value = false
        state.toolbarsHiddenMutable.value = false
        val refreshesCache = sheet == MorphSheet.Settings || sheet == MorphSheet.Menu || sheet == MorphSheet.Tabs
        if (refreshesCache) {
            state.cacheHandler.refreshCacheSize()
        }
        state.morphStackMutable.value = current + sheet
        state.isPillExpanded = true
    }

    /**
     * Performs the pop morph operation.
     */
    public fun popMorph() {
        val current = state.morphStackMutable.value
        if (current.isEmpty()) {
            return
        }
        if (state.morphSheetHandler.handleTopMenuSheetDismiss(current)) {
            return
        }
        val next = current.dropLast(1)
        state.morphStackMutable.value = next
        state.isPillExpanded = next.isNotEmpty()
        if (next.isEmpty()) {
            state.menuSheetAnchorMutable.value = MenuSheetAnchor.Half
        }
    }

    /**
     * Sets the route sheets to morph stack.
     * @param enabled the enabled.
     */
    public fun setRouteSheetsToMorphStack(enabled: Boolean) {
        state.routeSheetsToMorphStack = enabled
    }

    /**
     * Performs the consume navigate event operation.
     */
    public fun consumeNavigateEvent() {
        state.navigateEventMutable.value = null
    }

    /**
     * Called when menu sheet anchor changed.
     * @param anchor the anchor.
     */
    public fun onMenuSheetAnchorChanged(anchor: MenuSheetAnchor) {
        if (anchor != MenuSheetAnchor.Dismissed) {
            state.menuSheetAnchorMutable.value = anchor
        }
    }
}
