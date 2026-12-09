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
 * Scale of the sheet below the top sheet in a Settings stack push.
 */
private const val STACK_BELOW_SCALE = 0.96f

/**
 * Content transform of pushing a Settings sub-sheet (stack): the new sheet
 * slides up opaque over the Settings sheet below, which scales down slightly.
 */
private fun morphSettingsStackTransform(motionScheme: MotionScheme, isPush: Boolean): ContentTransform =
    if (isPush) {
        slideInVertically(
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } togetherWith
            scaleOut(targetScale = STACK_BELOW_SCALE, animationSpec = motionScheme.fastSpatialSpec())
    } else {
        scaleIn(
            initialScale = STACK_BELOW_SCALE,
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) togetherWith
            slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
            ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() }
    }

/**
 * Whether the transition is a Settings stack step: pushing from Settings to a
 * sub-sheet, or popping from a sub-sheet back to Settings.
 */
private fun isSettingsStackTransition(
    initialState: Pair<MorphSheet, Int>,
    targetState: Pair<MorphSheet, Int>,
): Boolean {
    val isPush = initialState.first == MorphSheet.Settings &&
        targetState.second > initialState.second &&
        !targetState.first.isRootDockTab
    val isPop = targetState.first == MorphSheet.Settings &&
        initialState.second > targetState.second &&
        !initialState.first.isRootDockTab
    return isPush || isPop
}

/**
 * Whether the transition is between the Menu and Settings root tabs.
 */
private fun isMenuSettingsPair(initial: MorphSheet, target: MorphSheet): Boolean =
    (initial == MorphSheet.Menu && target == MorphSheet.Settings) ||
        (initial == MorphSheet.Settings && target == MorphSheet.Menu)

/**
 * Transition spec of a depth change inside the pill: Settings stack steps use
 * the stack transform, everything else uses the default push/pop transforms.
 */
private fun morphDepthTransitionSpec(
    initialState: Pair<MorphSheet, Int>,
    targetState: Pair<MorphSheet, Int>,
    motionScheme: MotionScheme,
): ContentTransform {
    val isStack = isSettingsStackTransition(initialState, targetState)
    val depthGrew = targetState.second >= initialState.second
    return when {
        isStack && depthGrew -> morphSettingsStackTransform(motionScheme, true)
        isStack -> morphSettingsStackTransform(motionScheme, false)
        depthGrew -> morphSubmenuPushTransform(motionScheme)
        else -> morphSubmenuPopTransform(motionScheme)
    }
}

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
            isMenuSettingsPair(initialState.first, targetState.first) ->
                fadeIn(motionScheme.fastEffectsSpec()) togetherWith
                    fadeOut(motionScheme.fastEffectsSpec())
            else -> morphDepthTransitionSpec(initialState, targetState, motionScheme)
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
