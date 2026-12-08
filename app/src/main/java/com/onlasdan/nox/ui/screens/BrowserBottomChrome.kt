@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet

/**
 * Floating bottom chrome of [BrowserScreen]: the morphing navbar pill and
 * the top-anchored page info sheet. Also latches the last shown page info
 * sheet so its exit animation keeps content.
 */
@Composable
internal fun BoxScope.BrowserScreenBottomChrome(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val motionScheme = MaterialTheme.motionScheme
    val isPillExpanded = state.morphStack.isNotEmpty()
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    SideEffect {
        if (activePageInfo != null) {
            chrome.lastPageInfo.value = activePageInfo
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalFrostedBackdropState provides chrome.backdropState,
    ) {
        BrowserMorphingNavbarPill(state, actions, isPillExpanded)
        BrowserPageInfoSheet(PageInfoSheetScope(state, actions, chrome, activePageInfo, motionScheme))
    }
}
