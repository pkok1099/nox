@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme

/** Arguments of [TabSwitcherScreen]. */
internal data class TabSwitcherScreenArgs(
    val tabs: List<BrowserTab>,
    val activeTabId: Long?,
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
    val onReloadActive: () -> Unit,
    val onDone: () -> Unit,
)

/** Implementation of [TabSwitcherScreen]. */
@Composable
internal fun TabSwitcherScreenImpl(args: TabSwitcherScreenArgs) {
    val colors = LocalNoxColors.current
    val columnModifier = Modifier.fillMaxSize().background(colors.background).navigationBarsPadding()
    BackHandler { args.onDone() }
    NoxStandardMotionTheme {
        Column(modifier = columnModifier) {
            TabSwitcherScreenHeader(
                args.tabs,
                args.activeTabId,
                TabSwitcherHeaderActions(args.onDone, args.onReloadActive),
            )
            TabSwitcherScreenList(
                args.tabs,
                args.activeTabId,
                TabListActions(args.onSelectTab, args.onCloseTab, args.onNewTab),
            )
        }
    }
}

/** Arguments of [TabSwitcherPanelContent]. */
internal data class TabSwitcherPanelContentArgs(
    val tabs: List<BrowserTab>,
    val activeTabId: Long?,
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
    val onReloadActive: () -> Unit,
    val onDone: () -> Unit,
    val modifier: Modifier = Modifier,
)

/** Implementation of [TabSwitcherPanelContent]. */
@Composable
internal fun TabSwitcherPanelContentImpl(args: TabSwitcherPanelContentArgs) {
    Column(modifier = args.modifier.fillMaxSize()) {
        TabSwitcherPanelHeader(args.tabs, args.activeTabId, TabSwitcherHeaderActions(args.onDone, args.onReloadActive))
        TabSwitcherPanelList(
            args.tabs,
            args.activeTabId,
            TabListActions(args.onSelectTab, args.onCloseTab, args.onNewTab),
        )
    }
}

/** Renders the empty state shown when no tabs are open. */
@Composable
internal fun TabsEmptyState(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EmptyStateIcon()
        EmptyStateTexts()
        Spacer(modifier = Modifier.height(4.dp))
        EmptyStateActionsRow(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    }
}

/** Renders the layered-tabs icon of the empty state. */
@Composable
private fun EmptyStateIcon() {
    val colors = LocalNoxColors.current
    Box(
        modifier = Modifier.size(56.dp).clip(CircleShape).background(colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Layers,
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Renders the title and subtitle of the empty state. */
@Composable
private fun EmptyStateTexts() {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.tabs_empty_title),
        style = MaterialTheme.typography.titleMedium,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    Text(
        text = stringResource(R.string.tabs_empty_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
}

/** Renders the new-tab actions of the empty state. */
@Composable
private fun EmptyStateActionsRow(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmptyStateNewTabButton(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
        if (!isIncognitoMode) {
            EmptyStateNewIncognitoButton()
        }
    }
}

/** Renders the new-tab button of the empty state. */
@Composable
private fun EmptyStateNewTabButton(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    val colors = LocalNoxColors.current
    val buttonIcon = Icons.Outlined.VisibilityOff.takeIf { isIncognitoMode } ?: Icons.Default.Add
    val buttonText =
        stringResource(R.string.tabs_new_incognito).takeIf { isIncognitoMode }
            ?: stringResource(R.string.sidebar_new_tab)
    Button(
        onClick = onNewTab,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accentDeep, contentColor = Color.White),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.testTag("empty_new_tab_button"),
    ) {
        Icon(imageVector = buttonIcon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = buttonText, fontWeight = FontWeight.SemiBold)
    }
}

/** Renders the new-incognito-tab button of the empty state. */
@Composable
private fun EmptyStateNewIncognitoButton() {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    OutlinedButton(
        onClick = ext.actions.onOpenIncognitoTab,
        border = BorderStroke(1.dp, colors.hairline),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.testTag("empty_new_incognito_button"),
    ) {
        Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.browser_incognito_tab), color = colors.ink, fontWeight = FontWeight.Medium)
    }
}
