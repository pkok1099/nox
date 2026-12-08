@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import com.onlasdan.nox.ui.state.MorphSheet
import kotlin.math.roundToInt

/**
 * Content transform of a root-tab switch inside the pill.
 */
private fun morphRootSwitchTransform(motionScheme: MotionScheme): ContentTransform =
    (
        fadeIn(motionScheme.fastEffectsSpec()) +
            scaleIn(initialScale = 0.985f, animationSpec = motionScheme.fastSpatialSpec())
    ) togetherWith
        fadeOut(motionScheme.fastEffectsSpec())

/**
 * Content transform of pushing a submenu sheet.
 */
private fun morphSubmenuPushTransform(motionScheme: MotionScheme): ContentTransform =
    (
        slideInVertically(
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            scaleOut(targetScale = 0.96f, animationSpec = motionScheme.fastSpatialSpec()) +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Content transform of popping back to a parent sheet.
 */
private fun morphSubmenuPopTransform(motionScheme: MotionScheme): ContentTransform =
    (
        scaleIn(
            initialScale = 0.96f,
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
            ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Transition spec of the submenu AnimatedContent inside the pill.
 */
internal fun morphSubmenuTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Pair<MorphSheet, Int>>.() -> ContentTransform =
    {
        val isRootSwitch =
            initialState.first.isRootDockTab &&
                targetState.first.isRootDockTab &&
                initialState.second == targetState.second
        when {
            isRootSwitch -> morphRootSwitchTransform(motionScheme)
            targetState.second >= initialState.second -> morphSubmenuPushTransform(motionScheme)
            else -> morphSubmenuPopTransform(motionScheme)
        }
    }

/**
 * Transition spec of the expand/collapse AnimatedContent of the pill.
 */
internal fun morphExpandCollapseTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Boolean>.() -> ContentTransform =
    {
        if (targetState) {
            fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec())
        } else {
            // Collapsing sheet -> pill: keep entering pill opaque immediately
            // so SharedElement morph never dips alpha or flickers
            androidx.compose.animation.EnterTransition.None togetherWith
                androidx.compose.animation.ExitTransition.None
        }
    }
