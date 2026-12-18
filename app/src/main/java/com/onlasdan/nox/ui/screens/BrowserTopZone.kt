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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.snapshotFlow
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
import com.onlasdan.nox.ui.motion.NoxMotion
import com.onlasdan.nox.ui.motion.noxMotion
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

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
internal fun topZoneEnterTransition(motion: NoxMotion): EnterTransition =
    fadeIn(motion.effectsDefault()) +
        slideInVertically(motion.spatialFast()) { -it }

/**
 * Exit transition of the top floating zone: fade plus slide upwards.
 */
internal fun topZoneExitTransition(motion: NoxMotion): ExitTransition =
    fadeOut(motion.effectsDefault()) +
        slideOutVertically(motion.spatialFast()) { -it }

/**
 * Minimum top padding of the floating address zone: one status-bar height.
 * The status-bar inset can read as 0 on some devices/configs, which left
 * the address bar flush to the top edge by default. Flooring the inset
 * guarantees the bar always sits below the top edge.
 */
private val TOP_ZONE_MIN_TOP_PADDING = 24.dp

/**
 * Delay before a measured top-zone height is published to the WebView.
 */
private const val TOP_ZONE_SETTLE_DELAY_MS = 120L

/**
 * Smallest change of the top-zone height that may move the WebView, in pixels.
 */
private const val TOP_ZONE_HEIGHT_DELTA_PX = 8

/**
 * Growth of the top-zone height, in pixels, that publishes without waiting for the settle delay.
 * A jump this size is a real layout change (home vs. page, toolbars coming back), not morph noise.
 */
private const val TOP_ZONE_HEIGHT_JUMP_PX = 24

/**
 * Publishes the height of the top floating zone to the WebView.
 *
 * Growth is the direction that needs debouncing: while the address bar morphs or the window insets
 * change during a page load, `onSizeChanged` fires every frame and immediately rewriting the page's
 * top clearance makes it breathe. A growth step big enough to be a real layout change (home vs.
 * page, toolbars coming back) still publishes before the next frame, so the page is never left
 * under the address bar; only small growth waits for the value to settle.
 *
 * Shrinking is never debounced. Keeping the old, larger clearance while the zone closes leaves a
 * blank band between the toolbar and the page for as long as the delay lasts (and `collectLatest`
 * re-arms that delay on every frame of a shrink animation). Publishing the smaller height
 * immediately lets the WebView offset follow the zone all the way down.
 */
@Composable
internal fun BrowserTopZoneHeightSettle(chrome: BrowserScreenChrome) {
    val pending = chrome.pendingTopZoneHeightPx
    val published = chrome.topFloatingZoneHeightPx
    // The two state holders are the keys: if the chrome is ever recreated, this effect must observe
    // the new pair instead of the dead one.
    LaunchedEffect(pending, published) {
        settleTopZoneHeight(snapshotFlow { pending.intValue }, published)
    }
}

/**
 * Applies the top-zone height-settle policy to a stream of measured heights:
 * small growth waits for [TOP_ZONE_SETTLE_DELAY_MS], while shrinking and large
 * growth publish immediately. Kept separate from the Compose effect so the
 * timing behaviour can be unit tested with a test dispatcher.
 */
internal suspend fun settleTopZoneHeight(
    heights: Flow<Int>,
    published: MutableIntState,
) {
    heights.collectLatest { height ->
        val delta = height - published.intValue
        if (abs(delta) >= TOP_ZONE_HEIGHT_DELTA_PX) {
            // Only small growth waits for the value to settle; shrink must reach the WebView at
            // once or the page keeps the old, larger clearance and shows a blank band.
            if (delta > 0 && delta < TOP_ZONE_HEIGHT_JUMP_PX) {
                delay(TOP_ZONE_SETTLE_DELAY_MS)
            }
            published.intValue = height
        }
    }
}

/**
 * Modifier of the top zone column: full width, reports its height for the
 * WebView top offset, and sits below the top edge with padding. The top
 * padding is the status-bar inset floored at [TOP_ZONE_MIN_TOP_PADDING],
 * so the address bar is never flush to the top edge even when the inset
 * is not delivered.
 */
internal fun Modifier.browserTopZoneColumnModifier(scope: BrowserTopZoneScope, topPadding: Dp): Modifier =
    fillMaxWidth()
        .onSizeChanged { size ->
            if (size.height > 0) {
                scope.chrome.pendingTopZoneHeightPx.intValue = size.height
            }
        }.padding(top = topPadding, bottom = 12.dp)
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
    val motion = noxMotion()
    BrowserTopZoneHeightSettle(chrome)
    // Morph progress of the address bar, mirroring the pill dock's
    // sheetProgress: one Animatable 0..1 driving the container's height,
    // radius and content crossfade on the same 220/1.0 spring.
    val addressMorphProgress = rememberMorphSheetProgress(state.isEditingAddress, motion)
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
                enter = topZoneEnterTransition(motion),
                exit = topZoneExitTransition(motion),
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
                                fadeIn(motion.effectsFast()) +
                                    expandVertically(animationSpec = motion.spatialFast()),
                            exit =
                                fadeOut(motion.effectsFast()) +
                                    shrinkVertically(animationSpec = motion.spatialFast()),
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
