@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.ui.components.FrostedBackdropState
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.rememberMorphSheetProgress
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Reports whether the top chrome controls may be interacted with: disabled
 * while editing, during the post-edit cooldown, while a sheet is open, while
 * the view source or reader overlay is shown, or while a drawer is open.
 */
internal fun isTopChromeEnabled(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean =
    !state.isEditingAddress &&
        !chrome.postEditCooldown.value &&
        !state.morphStack.isNotEmpty() &&
        state.viewSourceHtml == null &&
        state.readerContent == null &&
        !chrome.leftDrawerOpen.value &&
        !chrome.rightExt.state.isRightSidebarOpen

/**
 * Values shared by the top zone helpers (address bar, tab strip, find bar),
 * so they take a single parameter.
 */
internal data class BrowserTopZoneScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val topChromeEnabled: Boolean,
)

/**
 * Enter transition of the top floating zone: fade plus slide from above.
 */
internal fun topZoneEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        slideInVertically(motionScheme.fastSpatialSpec()) { -it }

/**
 * Exit transition of the top floating zone: fade plus slide upwards.
 */
internal fun topZoneExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        slideOutVertically(motionScheme.fastSpatialSpec()) { -it }

/**
 * Minimum top padding of the floating address zone: one status-bar height.
 * The status-bar inset can read as 0 on some devices/configs, which left
 * the address bar flush to the top edge by default. Flooring the inset
 * guarantees the bar always sits below the top edge.
 */
private val TOP_ZONE_MIN_TOP_PADDING = 24.dp

/**
 * Modifier of the top zone column: full width, reports its height for the
 * WebView top offset, and sits below the top edge with padding. The top
 * padding is the status-bar inset floored at [TOP_ZONE_MIN_TOP_PADDING],
 * so the address bar is never flush to the top edge even when the inset
 * is not delivered.
 */
internal fun Modifier.browserTopZoneColumnModifier(
    scope: BrowserTopZoneScope,
    topPadding: Dp,
): Modifier =
    fillMaxWidth()
        .onSizeChanged { size ->
            if (size.height > 0) {
                scope.chrome.topFloatingZoneHeightPx.intValue = size.height
            }
        }
        .padding(top = topPadding, bottom = 12.dp)
        .padding(horizontal = 16.dp)

/**
 * Section 2 of [BrowserScreen]: the floating address zone with the optional
 * tab strip and find bar. Scroll-to-hide like the nav bar. The address bar
 * morphs like the pill dock: one container driven by the morph progress,
 * expanding from the 48dp pill into the edit field with its suggestion
 * dropdown, and morphing back on close.
 */
@Composable
internal fun BrowserScreenTopZone(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val scope = BrowserTopZoneScope(state, actions, chrome, isTopChromeEnabled(state, chrome))
    val motionScheme = MaterialTheme.motionScheme
    // Morph progress of the address bar, mirroring the pill dock's
    // sheetProgress: one Animatable 0..1 driving the container's height,
    // radius and content crossfade on the same 220/1.0 spring.
    val addressMorphProgress = rememberMorphSheetProgress(state.isEditingAddress, motionScheme)
    // The status-bar inset floored at one status-bar height: the inset can
    // read as 0, which used to leave the address bar flush to the top edge
    // by default. Reading it here subscribes to inset changes, so the zone
    // re-lays out (and the WebView offset re-syncs via onSizeChanged) once
    // the real inset arrives.
    val topPadding =
        maxOf(
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            TOP_ZONE_MIN_TOP_PADDING,
        )
    if (!state.isFullScreen) {
        // The dim sits behind the morphing address container and covers the
        // whole screen, so a tap outside the container cancels the edit.
        Box(modifier = Modifier.fillMaxSize()) {
            BrowserScreenAddressMorph(state, actions, addressMorphProgress)
            AnimatedVisibility(
                visible = !state.toolbarsHidden,
                enter = topZoneEnterTransition(motionScheme),
                exit = topZoneExitTransition(motionScheme),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFrostedBackdropState provides chrome.backdropState,
                ) {
                    Column(modifier = Modifier.browserTopZoneColumnModifier(scope, topPadding)) {
                        AddressMorphRow(scope, addressMorphProgress)
                        // The tab strip and find bar leave while editing so
                        // the morphing container has the column to itself.
                        AnimatedVisibility(
                            visible = !state.isEditingAddress,
                            enter =
                                fadeIn(motionScheme.fastEffectsSpec()) +
                                    expandVertically(animationSpec = motionScheme.fastSpatialSpec()),
                            exit =
                                fadeOut(motionScheme.fastEffectsSpec()) +
                                    shrinkVertically(animationSpec = motionScheme.fastSpatialSpec()),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                BrowserTabStrip(scope)
                                BrowserFindBar(scope)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Text shown in the address bar: the full URL or the domain, depending on
 * the url field content setting.
 */
internal fun addressDisplayText(state: BrowserScreenState, activeTab: BrowserTab): String =
    if (state.settings.urlFieldContent == UrlFieldContent.FULL_URL) {
        activeTab.url.ifBlank { activeTab.domain }
    } else {
        activeTab.domain.ifBlank {
            com.onlasdan.nox.data.repository.UrlHelper
                .extractDomain(activeTab.url)
        }
    }

/**
 * Background color of the top chrome controls: transparent on a transparent
 * backdrop, glass otherwise.
 */
internal fun topChromeColor(backdropState: FrostedBackdropState): Color =
    if (backdropState.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.GlassMenu
    }

/**
 * Address row: drawer button, address pill and the right button.
 */
@Composable
internal fun BrowserTopZoneAddressRow(scope: BrowserTopZoneScope) {
    val state = scope.state
    val activeTab = state.activeTab
    if (activeTab != null && !activeTab.isHomepage) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrowserDrawerButton(scope)
            BrowserAddressBarPill(scope, activeTab)
            BrowserAddressBarRightButton(scope)
        }
    }
}
