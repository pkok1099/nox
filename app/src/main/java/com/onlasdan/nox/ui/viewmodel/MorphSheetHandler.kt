package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Computes morph sheet stack transitions and menu sheet dismissals.
 */
internal class MorphSheetHandler(
    private val menuSheetAnchor: MutableStateFlow<MenuSheetAnchor>,
    private val menuLowerToHalfTrigger: MutableStateFlow<Int>,
    private val menuDismissTrigger: MutableStateFlow<Int>,
) {
    /**
     * Computes the morph stack for a newly selected morph root.
     * @param target the target sheet.
     * @param current the current morph stack.
     */
    public fun morphStackForTarget(target: MorphSheet, current: List<MorphSheet>): List<MorphSheet> =
        when {
            target == MorphSheet.Settings && current.lastOrNull() == MorphSheet.Menu -> {
                listOf(MorphSheet.Menu, MorphSheet.Settings)
            }

            target == MorphSheet.Settings && current.contains(MorphSheet.Settings) -> {
                current.dropLastWhile { it != MorphSheet.Settings }
            }

            else -> {
                listOf(target)
            }
        }

    /**
     * Handles a menu sheet on top of the morph stack, true when it consumed the pop.
     * @param current the current morph stack.
     */
    public fun handleTopMenuSheetDismiss(current: List<MorphSheet>): Boolean =
        when {
            current.lastOrNull() != MorphSheet.Menu && current.lastOrNull() != MorphSheet.Settings -> {
                false
            }

            menuSheetAnchor.value == MenuSheetAnchor.Expanded -> {
                menuLowerToHalfTrigger.value += 1
                true
            }

            current.size == 1 -> {
                menuDismissTrigger.value += 1
                true
            }

            else -> {
                false
            }
        }
}
