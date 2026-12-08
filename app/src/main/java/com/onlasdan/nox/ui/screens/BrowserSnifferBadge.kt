package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle

/**
 * Reports whether the media sniffer badge is visible: the setting is on,
 * media was sniffed, and no sheet, editor or fullscreen hides it.
 */
internal fun isSnifferBadgeVisible(state: BrowserScreenState, mediaCount: Int): Boolean =
    state.settings.advanced.showSnifferButton &&
        mediaCount > 0 &&
        !state.morphStack.isNotEmpty() &&
        !state.isEditingAddress &&
        !state.isFullScreen &&
        state.activeTab?.isHomepage == false

/**
 * Counts the sniffed audio and video resources.
 */
@Composable
internal fun rememberSnifferMediaCount(ext: ExtendedFeaturesBundle): Int =
    remember(ext.state.sniffedResources) {
        ext.state.sniffedResources.count {
            it.category == com.onlasdan.nox.ui.state.SniffedCategory.VIDEO ||
                it.category == com.onlasdan.nox.ui.state.SniffedCategory.AUDIO
        }
    }

/**
 * Modifier of the sniffer badge: bottom end, above the navigation bar, and
 * higher while the read-aloud bar is shown.
 */
internal fun BoxScope.snifferBadgeModifier(isReadAloudActive: Boolean): Modifier =
    Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(
            end = 16.dp,
            bottom =
                if (isReadAloudActive) {
                    152.dp
                } else {
                    88.dp
                },
        )

/**
 * Floating badge for sniffed media, opening the resource sniffer.
 */
@Composable
internal fun BoxScope.BrowserSnifferBadge(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val mediaCount = rememberSnifferMediaCount(ext)
    if (isSnifferBadgeVisible(state, mediaCount)) {
        com.onlasdan.nox.ui.components.SnifferFloatingBadge(
            mediaCount = mediaCount,
            onClick = ext.actions.onOpenResourceSniffer,
            modifier = snifferBadgeModifier(ext.state.readAloudState.isActive),
        )
    }
}
