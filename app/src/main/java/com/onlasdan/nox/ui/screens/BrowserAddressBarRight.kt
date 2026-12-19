package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.TabCountGlyphIcon
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Opens the right sidebar target of the address bar button: history or the
 * sidebar.
 */
internal fun openAddressBarRightTarget(ext: ExtendedFeaturesBundle, isHistory: Boolean) {
    if (isHistory) {
        ext.actions.onOpenRightSidebarHistory()
    } else {
        ext.actions.onOpenRightSidebar(true)
    }
}

/**
 * Content of the address bar right button: history icon or the tab count.
 */
@Composable
internal fun BrowserAddressBarRightContent(scope: BrowserTopZoneScope, isHistory: Boolean) {
    Box(contentAlignment = Alignment.Center) {
        GlassMenuBackdrop()
        if (isHistory) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = stringResource(R.string.history_title),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        } else {
            TabCountGlyphIcon(
                tabCount = scope.state.tabs.size,
                tint = Color.White,
            )
        }
    }
}

/**
 * Round button at the right of the address row: history or tab count.
 */
@Composable
internal fun BrowserAddressBarRightButton(scope: BrowserTopZoneScope) {
    val addrRightExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val addrIsHistory = scope.state.settings.addressBarButton == MENU_LABEL_HISTORY
    Surface(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .testTag("address_bar_right_button")
                .clickable(enabled = scope.topChromeEnabled) {
                    openAddressBarRightTarget(addrRightExt, addrIsHistory)
                },
        shape = CircleShape,
        color = topChromeColor(scope.chrome.backdropState),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        BrowserAddressBarRightContent(scope, addrIsHistory)
    }
}
