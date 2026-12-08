@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState

/**
 * Enter transition of the address edit overlay: fade, expand from the top
 * and scale in.
 */
internal fun addressEditEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        ) +
        scaleIn(
            initialScale = 0.96f,
            transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the address edit overlay: fade, shrink towards the top
 * and scale out.
 */
internal fun addressEditExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        ) +
        scaleOut(
            targetScale = 0.96f,
            transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Dim background of the address edit overlay: tapping outside cancels the
 * edit and hides the keyboard.
 */
@Composable
internal fun AddressEditDimBackground(actions: BrowserScreenActions) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        actions.onCancelEditAddress()
                    },
                ),
    )
}

/**
 * Column of the address edit overlay: the edit overlay below the status bar.
 */
@Composable
internal fun AddressEditOverlayColumn(state: BrowserScreenState, actions: BrowserScreenActions) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        AddressEditOverlay(state, actions)
    }
}

/**
 * Address edit overlay of [BrowserScreen] (M3E expressive spatial morph
 * matching the bottom sheet).
 */
@Composable
internal fun BrowserScreenAddressEditOverlay(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = state.isEditingAddress,
        enter = addressEditEnterTransition(motionScheme),
        exit = addressEditExitTransition(motionScheme),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalFrostedBackdropState provides chrome.backdropState,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AddressEditDimBackground(actions)
                AddressEditOverlayColumn(state, actions)
            }
        }
    }
}
