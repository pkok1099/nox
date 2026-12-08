@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.FrostedGlassBackdrop
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Frosted glass layer shared by the top chrome controls.
 */
@Composable
internal fun BoxScope.GlassMenuBackdrop() {
    FrostedGlassBackdrop(
        tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
        blurRadius = 26.dp,
        noiseAlpha = 0.015f,
        preferFullViewport = true,
        modifier = Modifier.matchParentSize(),
    )
}

/**
 * Bookmarks icon inside the drawer button.
 */
@Composable
internal fun BrowserDrawerButtonIcon() {
    Box(contentAlignment = Alignment.Center) {
        GlassMenuBackdrop()
        Icon(
            imageVector = Icons.Outlined.Bookmarks,
            contentDescription = stringResource(R.string.drawer_open_description),
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Round drawer button at the left of the address row.
 */
@Composable
internal fun BrowserDrawerButton(scope: BrowserTopZoneScope) {
    Surface(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .testTag("browser_drawer_button")
                .clickable(enabled = scope.topChromeEnabled) {
                    scope.chrome.leftDrawerOpen.value = true
                },
        shape = CircleShape,
        color = topChromeColor(scope.chrome.backdropState),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        BrowserDrawerButtonIcon()
    }
}

/**
 * Animated loading progress of the address bar pill.
 */
@Composable
internal fun rememberAddressBarProgress(activeTab: BrowserTab, motionScheme: MotionScheme): Float {
    val animatedProgress by animateFloatAsState(
        targetValue = (
            activeTab.progress.coerceIn(0, PROGRESS_COMPLETE) /
                PERCENT_MAX_FLOAT
        ),
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "address_bar_loading_progress",
    )
    return animatedProgress
}

/**
 * Address bar pill: shield button, address text, reload button and the
 * loading progress at the bottom.
 */
@Composable
internal fun RowScope.BrowserAddressBarPill(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    val motionScheme = MaterialTheme.motionScheme
    val isPageLoading = activeTab.isLoading && activeTab.progress < PROGRESS_COMPLETE
    val animatedProgress = rememberAddressBarProgress(activeTab, motionScheme)
    Surface(
        modifier =
            Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("address_bar_pill")
                .clickable(
                    enabled = scope.topChromeEnabled,
                    onClick = scope.actions.onBeginEditAddress,
                ),
        shape = RoundedCornerShape(999.dp),
        color = topChromeColor(scope.chrome.backdropState),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        BrowserAddressBarPillBox(BrowserAddressBarPillBoxArgs(scope, activeTab, animatedProgress, isPageLoading))
    }
}

/** Arguments of [BrowserAddressBarPillBox]. */
private data class BrowserAddressBarPillBoxArgs(
    val scope: BrowserTopZoneScope,
    val activeTab: BrowserTab,
    val animatedProgress: Float,
    val isPageLoading: Boolean,
)

/**
 * Content box of the address bar pill: backdrop, content row and loading progress.
 */
@Composable
private fun BrowserAddressBarPillBox(args: BrowserAddressBarPillBoxArgs) {
    val (scope, activeTab, animatedProgress, isPageLoading) = args
    Box(modifier = Modifier.fillMaxWidth()) {
        GlassMenuBackdrop()
        BrowserAddressBarPillContent(scope, activeTab)
        BrowserAddressBarProgress(animatedProgress, isPageLoading)
    }
}

/**
 * Address text of the address bar pill.
 */
@Composable
internal fun RowScope.BrowserAddressBarPillText(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    Text(
        text = addressDisplayText(scope.state, activeTab),
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Modifier of the address bar pill content row.
 */
internal fun Modifier.addressBarPillContentRowModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .height(48.dp)
        .padding(start = 8.dp, end = 4.dp)

/**
 * Content row of the address bar pill: shield button, address text and the
 * reload button.
 */
@Composable
internal fun BrowserAddressBarPillContent(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    Row(
        modifier = Modifier.addressBarPillContentRowModifier(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrowserAddressShieldButton(scope, activeTab)
        BrowserAddressBarPillText(scope, activeTab)
        IconButton(
            onClick = scope.actions.onReload,
            enabled = scope.topChromeEnabled,
            modifier =
                Modifier
                    .size(44.dp)
                    .testTag("address_reload_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.action_reload),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
