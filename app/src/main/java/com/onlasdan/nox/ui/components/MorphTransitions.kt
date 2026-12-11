package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import com.onlasdan.nox.ui.motion.NoxMotion
import com.onlasdan.nox.ui.motion.contentTransform
import com.onlasdan.nox.ui.motion.noxPatternFor
import com.onlasdan.nox.ui.state.MorphSheet

/**
 * Transition spec of the submenu AnimatedContent inside the pill.
 *
 * The pill does not hand-write transforms any more: it asks the motion system which pattern the
 * step is (hierarchy or top level) and then asks that pattern for its transform. One place
 * decides how the pill moves, so two steps of the same kind always look the same.
 */
internal fun morphSubmenuTransitionSpec(
    motion: NoxMotion,
): AnimatedContentTransitionScope<Pair<MorphSheet, Int>>.() -> ContentTransform =
    {
        motion.contentTransform(
            pattern = noxPatternFor(from = initialState.first, to = targetState.first),
            push = targetState.second >= initialState.second,
        )
    }
