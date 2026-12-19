package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Opens the page info sheet from the shield button, anchoring its enter
 * pivot to the shield position.
 */
internal fun openPageInfoFromShield(scope: BrowserTopZoneScope) {
    val shieldCenterX = scope.chrome.shieldCenterXInWindowPx[0]
    if (shieldCenterX > 0f && scope.chrome.rootWidthPx[0] > 0f) {
        scope.chrome.shieldPivotX.floatValue =
            (shieldCenterX / scope.chrome.rootWidthPx[0])
                .coerceIn(MIN_SHIELD_PIVOT_X, MAX_SHIELD_PIVOT_X)
    }
    scope.chrome.rightExt.actions
        .onOpenPageInfo()
}

/**
 * Icon of the shield button: incognito, shield with a blocked count, or lock.
 */
internal fun shieldIconForTab(activeTab: BrowserTab, showShieldBadge: Boolean): ImageVector =
    when {
        activeTab.isIncognito -> Icons.Default.VisibilityOff
        showShieldBadge -> Icons.Outlined.Shield
        else -> Icons.Default.Lock
    }

/**
 * Tint of the shield button icon.
 */
internal fun shieldIconTintForTab(
    activeTab: BrowserTab,
    showShieldBadge: Boolean,
    colors: NoxColors,
): Color =
    when {
        activeTab.isIncognito -> colors.accentTextOnDark
        showShieldBadge -> colors.accent
        else -> Color.White
    }

/**
 * Shield icon of the address bar pill.
 */
@Composable
internal fun BrowserShieldIcon(
    activeTab: BrowserTab,
    showShieldBadge: Boolean,
    tabBlockedCount: Int,
) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = shieldIconForTab(activeTab, showShieldBadge),
        contentDescription =
            if (activeTab.isIncognito) {
                stringResource(R.string.tabs_incognito_badge)
            } else {
                pluralStringResource(R.plurals.blocker_shield_description, tabBlockedCount, tabBlockedCount)
            },
        tint = shieldIconTintForTab(activeTab, showShieldBadge, colors),
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Blocked tracker count badge next to the shield icon.
 */
@Composable
internal fun BrowserShieldBadgeText(tabBlockedCount: Int) {
    Text(
        text =
            if (tabBlockedCount > MAX_BLOCKED_COUNT_DISPLAY) {
                "99+"
            } else {
                tabBlockedCount.toString()
            },
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = com.onlasdan.nox.ui.theme.JetBrainsMono,
    )
}

/**
 * Icon row of the shield button: shield icon and the blocked count badge.
 */
@Composable
internal fun BrowserShieldIconRow(state: BrowserScreenState, activeTab: BrowserTab) {
    val tabBlockedCount = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state.activeTabBlockedCount
    val showShieldBadge =
        !activeTab.isHomepage &&
            state.settings.adBlockingEnabled &&
            tabBlockedCount > 0
    Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(
                4.dp,
                Alignment.CenterHorizontally,
            ),
    ) {
        BrowserShieldIcon(activeTab, showShieldBadge, tabBlockedCount)
        if (showShieldBadge) {
            BrowserShieldBadgeText(tabBlockedCount)
        }
    }
}

/**
 * Shield button at the left of the address bar pill, opening the page info
 * sheet.
 */
@Composable
internal fun BrowserAddressShieldButton(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    Surface(
        modifier =
            Modifier
                .onPlaced { coords ->
                    scope.chrome.shieldCenterXInWindowPx[0] =
                        coords.boundsInWindow().center.x
                }.clip(RoundedCornerShape(999.dp))
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .testTag("address_shield_button")
                .clickable(enabled = scope.topChromeEnabled) {
                    openPageInfoFromShield(scope)
                },
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = null,
    ) {
        BrowserShieldIconRow(scope.state, activeTab)
    }
}
