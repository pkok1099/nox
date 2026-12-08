@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.FrostedGlassBackdrop
import com.onlasdan.nox.ui.components.NoxSheetPanelHeader
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme

/**
 * Dim background of the page info sheet: tapping outside pops the sheet.
 */
@Composable
internal fun BrowserPageInfoDim(
    activePageInfo: NoxSheet.PageInfoSheet?,
    actions: BrowserScreenActions,
    motionScheme: MotionScheme,
) {
    AnimatedVisibility(
        visible = activePageInfo != null,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = actions.onPopMorph,
                    ),
        )
    }
}

/**
 * Enter transition of the page info sheet: fade plus scale from the shield
 * pivot.
 */
internal fun pageInfoSheetEnterTransition(motionScheme: MotionScheme, shieldPivotX: Float): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        scaleIn(
            initialScale = 0.14f,
            transformOrigin = TransformOrigin(shieldPivotX, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the page info sheet: fade plus scale back to the shield
 * pivot.
 */
internal fun pageInfoSheetExitTransition(motionScheme: MotionScheme, shieldPivotX: Float): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        scaleOut(
            targetScale = 0.14f,
            transformOrigin = TransformOrigin(shieldPivotX, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Scrollable body column of the page info sheet.
 */
@Composable
internal fun BrowserPageInfoSheetBody(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    infoSheet: NoxSheet.PageInfoSheet,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        PageInfoSheetContentBody(PageInfoSheetBodyScope(infoSheet, state, actions))
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Panel of the page info sheet: header and scrollable body in the pill
 * glass theme.
 */
@Composable
internal fun BrowserPageInfoSheetPanel(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    infoSheet: NoxSheet.PageInfoSheet,
) {
    NoxPillGlassTheme {
        Column(modifier = Modifier.fillMaxWidth()) {
            NoxSheetPanelHeader(
                title = infoSheet.title,
                subtitle = infoSheet.subtitle,
                onBack = null,
                onClose = actions.onPopMorph,
            )
            BrowserPageInfoSheetBody(state, actions, infoSheet)
        }
    }
}

/**
 * Values shared by the page info sheet helpers, grouped so they take a
 * single parameter instead of a long parameter list.
 */
internal data class PageInfoSheetScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val activePageInfo: NoxSheet.PageInfoSheet?,
    val motionScheme: MotionScheme,
)

/**
 * Modifier of the page info sheet surface: consumes clicks.
 */
@Composable
internal fun Modifier.pageInfoSheetSurfaceModifier(): Modifier =
    Modifier
        .widthIn(max = 540.dp)
        .fillMaxWidth()
        .heightIn(max = 460.dp)
        .testTag("page_info_top_morph_sheet")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* consume clicks */ }

/**
 * Frosted backdrop of the page info sheet, disabled while its enter/exit
 * transition runs.
 */
@Composable
internal fun BoxScope.PageInfoSheetBackdrop(isTransitionRunning: Boolean) {
    FrostedGlassBackdrop(
        tintColor = NoxPalette.GlassFrostedSheet,
        blurRadius = 30.dp,
        noiseAlpha = 0.015f,
        preferFullViewport = true,
        blurEnabled = !isTransitionRunning,
        modifier = Modifier.matchParentSize(),
    )
}

/**
 * Content of the page info sheet: frosted surface with the panel, kept
 * while the exit animation runs via the last shown sheet.
 */
@Composable
internal fun BrowserPageInfoSheetContent(scope: PageInfoSheetScope, isTransitionRunning: Boolean) {
    val infoSheet = scope.activePageInfo ?: scope.chrome.lastPageInfo.value
    if (infoSheet != null) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = NoxPalette.Glass,
            border = BorderStroke(1.dp, NoxPalette.GlassBorder),
            shadowElevation = 16.dp,
            modifier = Modifier.pageInfoSheetSurfaceModifier(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                PageInfoSheetBackdrop(isTransitionRunning)
                BrowserPageInfoSheetPanel(scope.state, scope.actions, infoSheet)
            }
        }
    }
}

/**
 * Top-anchored page info sheet morphing directly out of the shield icon,
 * with its dim background.
 */
@Composable
internal fun BoxScope.BrowserPageInfoSheet(scope: PageInfoSheetScope) {
    BrowserPageInfoDim(scope.activePageInfo, scope.actions, scope.motionScheme)
    AnimatedVisibility(
        visible = scope.activePageInfo != null,
        enter = pageInfoSheetEnterTransition(scope.motionScheme, scope.chrome.shieldPivotX.floatValue),
        exit = pageInfoSheetExitTransition(scope.motionScheme, scope.chrome.shieldPivotX.floatValue),
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp, end = 16.dp),
    ) {
        BrowserPageInfoSheetContent(scope, transition.isRunning)
    }
}
