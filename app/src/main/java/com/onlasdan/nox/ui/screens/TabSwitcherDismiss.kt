@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders one tab card that can be swiped away to close the tab. */
@Composable
internal fun TabDismissibleCard(
    tab: BrowserTab,
    isActive: Boolean,
    actions: TabListActions,
) {
    val colors = LocalNoxColors.current
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            actions.onCloseTab(tab.id)
        }
    }
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { TabDismissBackground(dismissState.dismissDirection) },
    ) {
        TabSwitcherCard(
            tab = tab,
            isActive = isActive,
            callbacks =
                TabCardCallbacks(
                    onSelect = { actions.onSelectTab(tab.id) },
                    onClose = { actions.onCloseTab(tab.id) },
                ),
            colors = colors,
        )
    }
}

/** Renders the delete background revealed while swiping a tab card away. */
@Composable
private fun TabDismissBackground(dismissDirection: SwipeToDismissBoxValue) {
    val colors = LocalNoxColors.current
    val alignment =
        if (dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
            Alignment.CenterStart
        } else {
            Alignment.CenterEnd
        }
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(4.dp),
        color = colors.accentSoft,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentAlignment = alignment,
        ) {
            TabDismissBackgroundContent()
        }
    }
}

/** Renders the delete icon and label of the swipe-to-dismiss background. */
@Composable
private fun TabDismissBackgroundContent() {
    val colors = LocalNoxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = null,
            tint = colors.accentLabel,
        )
        Text(
            text = stringResource(R.string.sidebar_close_tab),
            style = MaterialTheme.typography.labelLarge,
            color = colors.accentLabel,
        )
    }
}

/** Renders the new-tab button and hint at the bottom of the tab switcher list. */
@Composable
internal fun TabsListFooter(
    tabCount: Int,
    isIncognitoMode: Boolean,
    onNewTab: () -> Unit,
) {
    Spacer(modifier = Modifier.height(4.dp))
    NewTabDashedButton(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = pluralStringResource(R.plurals.browser_tabs_open_hint, tabCount, tabCount),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalNoxColors.current.muted,
    )
    Spacer(modifier = Modifier.height(84.dp))
}

/** Renders the dashed new-tab button at the bottom of the tab switcher list. */
@Composable
private fun NewTabDashedButton(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    val colors = LocalNoxColors.current
    val dashedBorderColor = colors.accentLabel.copy(alpha = 0.65f).takeIf { isIncognitoMode } ?: colors.hairline
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .dashedTabBorder(dashedBorderColor)
                .testTag("new_tab_button")
                .clickable(onClick = onNewTab),
        contentAlignment = Alignment.Center,
    ) {
        NewTabButtonContent(isIncognitoMode = isIncognitoMode)
    }
}

/** Returns a dashed rounded-rectangle border modifier for the new-tab button. */
private fun Modifier.dashedTabBorder(color: Color): Modifier =
    drawWithCache {
        val stroke =
            Stroke(
                width = 1.5.dp.toPx(),
                pathEffect =
                    PathEffect.dashPathEffect(
                        floatArrayOf(DASH_LENGTH_PX, DASH_GAP_PX),
                        0f,
                    ),
            )
        val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        onDrawBehind {
            drawRoundRect(
                color = color,
                cornerRadius = cornerRadius,
                style = stroke,
            )
        }
    }

/** Renders the icon and label of the dashed new-tab button. */
@Composable
private fun NewTabButtonContent(isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    val icon = Icons.Outlined.VisibilityOff.takeIf { isIncognitoMode } ?: Icons.Default.Add
    val iconTint = colors.accentLabel.takeIf { isIncognitoMode } ?: colors.ink
    val label =
        stringResource(R.string.tabs_new_incognito).takeIf { isIncognitoMode }
            ?: stringResource(R.string.sidebar_new_tab)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = iconTint,
        )
    }
}
