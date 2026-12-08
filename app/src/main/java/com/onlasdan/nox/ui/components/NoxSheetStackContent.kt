package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay

/**
 * Animated content of the sheet stack: header plus the active sheet body.
 */
@Composable
private fun SheetStackAnimatedContent(
    targetState: Pair<NoxSheet, Int>,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = targetState,
        contentKey = { "${it.first::class.simpleName}_${it.second}" },
        transitionSpec = sheetStackTransitionSpec(motionScheme = motionScheme),
        label = "fallback_sheet_stack_content",
    ) { (activeSheet, _) ->
        SheetStackContentColumn(
            activeSheet = activeSheet,
            callbacks = callbacks,
            initialClearSelection = initialClearSelection,
        )
    }
}

/**
 * Scrollable column of the sheet stack content: header plus the active sheet body.
 */
@Composable
private fun SheetStackContentColumn(
    activeSheet: NoxSheet,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
    ) {
        SheetStackHeader(activeSheet = activeSheet, onDismissTop = callbacks.confirm.onDismissTop)
        Spacer(modifier = Modifier.height(8.dp))
        SheetContentBodyCall(sheet = activeSheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/**
 * Sheet content body with its callbacks grouped.
 */
@Composable
private fun ColumnScope.SheetContentBodyCall(
    sheet: NoxSheet,
    initialClearSelection: ClearDataSelection,
    callbacks: SheetContentCallbacks,
) {
    SheetContentSections(sheet = sheet, initialClearSelection = initialClearSelection, callbacks = callbacks)
}

/**
 * Surface and content of the displayed sheet.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanel(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val panelColors = rememberSheetStackPanelColors()
    SheetStackPanelSurface(state, callbacks, initialClearSelection, panelColors)
}

/** Colors of the displayed sheet panel. */
private data class SheetStackPanelColors(
    val colors: NoxColors,
    val sheetBaseColor: Color,
)

/** Remembers the colors of the displayed sheet panel. */
@Composable
private fun rememberSheetStackPanelColors(): SheetStackPanelColors {
    val colors = LocalNoxColors.current
    val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
    return SheetStackPanelColors(colors, sheetBaseColor(colors = colors, isTransparan = isTransparan))
}

/** Enter transition of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun sheetStackEnterTransition(): EnterTransition =
    slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 2 }

/** Exit transition of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun sheetStackExitTransition(): ExitTransition =
    slideOutVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) { it / 2 }

/** Border of the displayed sheet panel. */
private fun sheetStackPanelBorder(colors: NoxColors): BorderStroke? =
    if (colors.isNight) {
        BorderStroke(1.dp, NoxPalette.GlassBorder)
    } else {
        null
    }

/** Surface of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanelSurface(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
    panelColors: SheetStackPanelColors,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier =
            Modifier
                .animateEnterExit(enter = sheetStackEnterTransition(), exit = sheetStackExitTransition())
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    translationY = state.dragOffsetY.floatValue.coerceAtLeast(0f)
                    clip = true
                }.widthIn(max = 600.dp)
                .fillMaxWidth()
                .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                ) { /* consume click inside sheet */ },
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        color = panelColors.sheetBaseColor,
        contentColor = panelColors.colors.ink,
        border = sheetStackPanelBorder(panelColors.colors),
        tonalElevation = 0.dp,
    ) {
        SheetStackPanelTheme(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/** The expressive theme wrapper of the displayed sheet panel. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedVisibilityScope.SheetStackPanelTheme(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MaterialTheme.motionScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        SheetStackSheetBox(state = state, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}

/**
 * Frosted box of the displayed sheet: backdrop, drag handle and animated content.
 */
@Composable
private fun AnimatedVisibilityScope.SheetStackSheetBox(
    state: SheetStackSheetState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val colors = LocalNoxColors.current
    val isTransparan = LocalFrostedBackdropState.current?.backdropStyle == "Transparan"
    val sheetBaseColor = sheetBaseColor(colors = colors, isTransparan = isTransparan)
    val sheetGuardKey = state.sheet to state.depth
    val isDraggingSheet by remember(sheetGuardKey) {
        derivedStateOf { state.dragOffsetY.floatValue > SHEET_DRAG_EPSILON }
    }
    Box(modifier = Modifier.sheetStackSheetBoxModifier(sheetBaseColor = sheetBaseColor)) {
        SheetStackBackdrop(isDraggingSheet = isDraggingSheet, transitionRunning = transition.isRunning)
        Column(modifier = Modifier.sheetStackContentColumnModifier()) {
            SheetStackDragHandle(
                guardKey = sheetGuardKey,
                dragOffsetY = state.dragOffsetY,
                onDismissTop = callbacks.confirm.onDismissTop,
            )
            SheetStackAnimatedContent(
                targetState = sheetGuardKey,
                callbacks = callbacks,
                initialClearSelection = initialClearSelection,
            )
        }
    }
}

/**
 * Visible content of the sheet stack: scrim plus the displayed sheet panel.
 */
@Composable
internal fun AnimatedVisibilityScope.SheetStackContent(
    memory: SheetStackMemoryState,
    callbacks: SheetContentCallbacks,
    initialClearSelection: ClearDataSelection,
) {
    val displayedSheet = memory.topSheet ?: memory.lastSheet.value ?: return
    val displayDepth = sheetDisplayDepth(sheets = memory.sheets, lastDepth = memory.lastDepth.value)
    val sheetGuardKey = displayedSheet to displayDepth
    val dragOffsetY = remember(sheetGuardKey) { mutableFloatStateOf(0f) }
    var sheetAcceptsInput by remember(sheetGuardKey) { mutableStateOf(false) }
    LaunchedEffect(sheetGuardKey) {
        sheetAcceptsInput = false
        delay(SHEET_INPUT_DELAY_MS)
        sheetAcceptsInput = true
    }
    val sheetState = SheetStackSheetState(sheet = displayedSheet, depth = displayDepth, dragOffsetY = dragOffsetY)
    Box(
        modifier =
            Modifier.sheetStackScrimModifier(
                guardKey = sheetGuardKey,
                sheetAcceptsInput = sheetAcceptsInput,
                onDismissTop = callbacks.confirm.onDismissTop,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        SheetStackPanel(state = sheetState, callbacks = callbacks, initialClearSelection = initialClearSelection)
    }
}
