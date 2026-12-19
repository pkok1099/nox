package com.onlasdan.nox.ui.components

import com.onlasdan.nox.R

/**
 * Resolves the Indonesian accessibility state label resource for an expanded or collapsed control.
 */
internal fun expandedStateLabelRes(expanded: Boolean): Int =
    if (expanded) {
        R.string.a11y_expanded
    } else {
        R.string.a11y_collapsed
    }
