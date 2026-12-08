package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Remembered stack memory: the last shown sheet and its depth.
 */
internal class SheetStackMemoryState(
    val sheets: List<NoxSheet>,
    val topSheet: NoxSheet?,
    val lastSheet: MutableState<NoxSheet?>,
    val lastDepth: MutableState<Int>,
)

/**
 * Displayed sheet and its drag state inside the sheet stack.
 */
internal data class SheetStackSheetState(
    val sheet: NoxSheet,
    val depth: Int,
    val dragOffsetY: MutableFloatState,
)

/**
 * Tracks the last shown sheet and clears focus when the stack size changes.
 */
@Composable
internal fun rememberSheetStackMemory(sheets: List<NoxSheet>): SheetStackMemoryState {
    val focusManager = LocalFocusManager.current
    val topSheet = sheets.lastOrNull()
    val lastNonNullSheet = remember { mutableStateOf<NoxSheet?>(null) }
    val lastDepth = remember { mutableIntStateOf(0) }
    val lastSheetSize = remember { intArrayOf(sheets.size) }
    SideEffect {
        if (topSheet != null) {
            lastNonNullSheet.value = topSheet
            lastDepth.value = sheets.size
        }
        if (sheets.isNotEmpty() && lastSheetSize[0] != sheets.size) {
            focusManager.clearFocus()
        }
        lastSheetSize[0] = sheets.size
    }
    return SheetStackMemoryState(
        sheets = sheets,
        topSheet = topSheet,
        lastSheet = lastNonNullSheet,
        lastDepth = lastDepth,
    )
}

/**
 * Depth shown for the displayed sheet: the stack size, or the last depth when empty.
 */
internal fun sheetDisplayDepth(sheets: List<NoxSheet>, lastDepth: Int): Int =
    if (sheets.isNotEmpty()) {
        sheets.size
    } else {
        lastDepth
    }

/**
 * Base color of a sheet: transparent, night glass, or the surface color.
 */
internal fun sheetBaseColor(colors: NoxColors, isTransparan: Boolean): Color =
    when {
        isTransparan -> Color.Transparent
        colors.isNight -> NoxPalette.Glass
        else -> colors.surface
    }

/**
 * Tint color of the frosted sheet backdrop.
 */
internal fun sheetBackdropTintColor(colors: NoxColors): Color =
    if (colors.isNight) {
        NoxPalette.GlassFrostedSheet
    } else {
        colors.surface.copy(alpha = 0.88f)
    }

/**
 * Noise alpha of the frosted sheet backdrop.
 */
internal fun sheetBackdropNoiseAlpha(colors: NoxColors): Float =
    if (colors.isNight) {
        NOISE_ALPHA_NIGHT
    } else {
        NOISE_ALPHA_DAY
    }

/**
 * Modifier that swallows all touches while the sheet is not accepting input yet.
 */
internal fun Modifier.sheetInputBlockModifier(
    sheetGuardKey: Pair<NoxSheet, Int>,
    sheetAcceptsInput: Boolean,
): Modifier =
    if (!sheetAcceptsInput) {
        Modifier.pointerInput(sheetGuardKey) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    } else {
        Modifier
    }
