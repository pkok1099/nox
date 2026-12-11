package com.onlasdan.nox.ui.motion

import com.onlasdan.nox.ui.state.MorphSheet

/**
 * The kinds of motion the pill can play. Every step inside the pill is one of these; nothing in
 * the pill hand-writes a transform of its own, which is what made each transition look and feel
 * different from the next one.
 */
internal enum class NoxMotionPattern {
    /**
     * An element is connected to its expanded state (the pill becomes the sheet). Driven by the
     * sheet progress animatable and the panel geometry, not by a content transform.
     */
    CONTAINER_TRANSFORM,

    /**
     * Hierarchical navigation: a sheet and its child (push) or a child and its parent (pop).
     * Material asks for the forward/backward pattern here, and explicitly *not* for an
     * enter/exit pattern.
     */
    FORWARD_BACKWARD,

    /**
     * Peer destinations: the root tabs, and Menu <-> Settings. They are not related to each
     * other, so they fade through instead of moving.
     */
    FADE_THROUGH,
}

/**
 * Pattern of a step inside the pill, from the sheet it leaves to the sheet it enters.
 *
 * Two root destinations are peers whatever the depth they sit at: Menu -> Settings does push
 * Settings onto the stack, but the user is moving between two top-level screens, so the root pair
 * is resolved first. Every other step is hierarchy.
 */
internal fun noxPatternFor(from: MorphSheet, to: MorphSheet): NoxMotionPattern =
    if (from.isRootDockTab && to.isRootDockTab) {
        NoxMotionPattern.FADE_THROUGH
    } else {
        NoxMotionPattern.FORWARD_BACKWARD
    }
