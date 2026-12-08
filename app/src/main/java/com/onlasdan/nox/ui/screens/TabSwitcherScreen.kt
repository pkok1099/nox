@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.FloatingActionButtonMenuScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.components.NoxScreenHeader
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxStandardMotionTheme

/** Duplicated string literals extracted as constants. */
private const val NEW_TAB_BUTTON_TEXT = "Tab baru"

private const val DASH_LENGTH_PX = 14f
private const val DASH_GAP_PX = 10f
private const val CHECKED_PROGRESS_HALF = 0.5f
private const val PROGRESS_COMPLETE = 100
private const val PERCENT_MAX_FLOAT = 100f

/**
 * Displays the tab switcher screen.
 */
@Composable
public fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onReloadActive: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val columnModifier = Modifier.fillMaxSize().background(colors.background).navigationBarsPadding()
    BackHandler { onDone() }
    NoxStandardMotionTheme {
        Column(modifier = columnModifier) {
            TabSwitcherScreenHeader(tabs, activeTabId, TabSwitcherHeaderActions(onDone, onReloadActive))
            TabSwitcherScreenList(tabs, activeTabId, TabListActions(onSelectTab, onCloseTab, onNewTab))
        }
    }
}

/** Renders the header of the tab switcher screen. */
@Composable
private fun TabSwitcherScreenHeader(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabSwitcherHeaderActions,
) {
    NoxScreenHeader(
        title = stringResource(R.string.tabs_title),
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TabCountPill(count = tabs.size)
                if (tabs.isNotEmpty()) {
                    TabsCloseAllButton()
                }
                TabsDoneButton(onDone = actions.onDone)
                TabReloadIconButton(activeTabId = activeTabId, onReloadActive = actions.onReloadActive)
            }
        },
    )
}

/** Renders the scrolling tab list of the tab switcher screen. */
@Composable
private fun ColumnScope.TabSwitcherScreenList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    TabSwitcherListBody(
        tabs = tabs,
        activeTabId = activeTabId,
        actions = actions,
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
    )
}

/**
 * Displays the tab switcher panel content.
 */
@Composable
public fun TabSwitcherPanelContent(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onReloadActive: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TabSwitcherPanelHeader(tabs, activeTabId, TabSwitcherHeaderActions(onDone, onReloadActive))
        TabSwitcherPanelList(tabs, activeTabId, TabListActions(onSelectTab, onCloseTab, onNewTab))
    }
}

/** Renders the header row of the tab switcher panel. */
@Composable
private fun TabSwitcherPanelHeader(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabSwitcherHeaderActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabSwitcherPanelTitle(tabs)
        if (tabs.isNotEmpty()) {
            TabsCloseAllButton()
        }
        TabsDoneButton(onDone = actions.onDone)
        TabReloadIconButton(activeTabId = activeTabId, onReloadActive = actions.onReloadActive)
    }
}

/** Renders the title and count badge of the tab switcher panel header. */
@Composable
private fun RowScope.TabSwitcherPanelTitle(tabs: List<BrowserTab>) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.tabs_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
        )
        TabCountPill(count = tabs.size)
    }
}

/** Renders the scrolling tab list of the tab switcher panel. */
@Composable
private fun ColumnScope.TabSwitcherPanelList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    TabSwitcherListBody(
        tabs = tabs,
        activeTabId = activeTabId,
        actions = actions,
        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
    )
}

@Composable
private fun TabCountPill(count: Int) {
    val colors = LocalNoxColors.current
    val hasTabs = count > 0
    val containerColor = colors.accentSoft.takeIf { hasTabs } ?: colors.softSurface
    val borderColor = colors.accentLabel.copy(alpha = 0.4f).takeIf { hasTabs } ?: colors.hairline
    val contentColor = colors.accentLabel.takeIf { hasTabs } ?: colors.muted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = Modifier.testTag("tabs_count_badge"),
    ) {
        Text(
            text = count.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Callbacks for the tab switcher header buttons. */
private data class TabSwitcherHeaderActions(
    val onDone: () -> Unit,
    val onReloadActive: () -> Unit,
)

/** Renders the close-all-tabs button of the tab switcher header. */
@Composable
private fun TabsCloseAllButton() {
    val colors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    TextButton(
        onClick = ext.actions.onCloseAllTabs,
        modifier = Modifier.testTag("tabs_close_all_button"),
    ) {
        Text(
            text = stringResource(R.string.tabs_close_all),
            color = colors.muted,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Renders the done button of the tab switcher header. */
@Composable
private fun TabsDoneButton(onDone: () -> Unit) {
    val colors = LocalNoxColors.current
    TextButton(
        onClick = onDone,
        modifier = Modifier.testTag("tabs_done_button"),
    ) {
        Text(
            text = stringResource(R.string.action_done),
            color = colors.accentLabel,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Renders the reload-active-tab button of the tab switcher header. */
@Composable
private fun TabReloadIconButton(activeTabId: Long?, onReloadActive: () -> Unit) {
    val colors = LocalNoxColors.current
    val iconTint = colors.ink.takeIf { activeTabId != null } ?: colors.muted.copy(alpha = 0.4f)
    IconButton(
        onClick = onReloadActive,
        enabled = activeTabId != null,
        modifier = Modifier.size(48.dp).testTag("tabs_reload_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Muat ulang tab aktif",
            tint = iconTint,
        )
    }
}

/** Callbacks shared by the tab switcher list and its cards. */
private data class TabListActions(
    val onSelectTab: (Long) -> Unit,
    val onCloseTab: (Long) -> Unit,
    val onNewTab: () -> Unit,
)

@Composable
private fun TabSwitcherListBody(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
    modifier: Modifier = Modifier,
) {
    val incognitoCount = remember(tabs) { tabs.count { it.isIncognito } }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabSwitcherListHeader(incognitoCount = incognitoCount)
            TabSwitcherLazyList(tabs = tabs, activeTabId = activeTabId, actions = actions)
        }
        TabsFabMenu(
            expanded = fabMenuExpanded,
            onExpandedChange = { fabMenuExpanded = it },
            onNewTab = actions.onNewTab,
        )
    }
}

/** Renders the incognito toggle card at the top of the tab switcher list. */
@Composable
private fun TabSwitcherListHeader(incognitoCount: Int) {
    val ext = LocalExtendedFeatures.current
    IncognitoModeToggleCard(
        isIncognitoMode = ext.state.isIncognitoMode,
        incognitoCount = incognitoCount,
        actions =
            IncognitoToggleActions(
                onToggleIncognito = ext.actions.onToggleIncognitoMode,
                onCloseAllIncognito = ext.actions.onCloseAllIncognitoTabs,
            ),
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

/** Renders the scrolling list of tabs with its empty state and new-tab footer. */
@Composable
private fun ColumnScope.TabSwitcherLazyList(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    val isIncognitoMode = LocalExtendedFeatures.current.state.isIncognitoMode
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tabs.isEmpty()) {
            tabsEmptyItem(isIncognitoMode = isIncognitoMode, onNewTab = actions.onNewTab)
        } else {
            tabsItems(tabs = tabs, activeTabId = activeTabId, actions = actions)
        }
        tabsFooterItem(tabCount = tabs.size, isIncognitoMode = isIncognitoMode, onNewTab = actions.onNewTab)
    }
}

/** Adds the empty-state item to the tab switcher list. */
private fun LazyListScope.tabsEmptyItem(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
    item(key = "tabs_empty_state", contentType = "tabs_empty") {
        TabsEmptyState(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    }
}

/** Adds one dismissible card per tab to the tab switcher list. */
private fun LazyListScope.tabsItems(
    tabs: List<BrowserTab>,
    activeTabId: Long?,
    actions: TabListActions,
) {
    items(tabs, key = { it.id }, contentType = { "tab_card" }) { tab ->
        TabDismissibleCard(
            tab = tab,
            isActive = tab.id == activeTabId,
            actions = actions,
        )
    }
}

/** Adds the new-tab footer item to the tab switcher list. */
private fun LazyListScope.tabsFooterItem(
    tabCount: Int,
    isIncognitoMode: Boolean,
    onNewTab: () -> Unit,
) {
    item(key = "tabs_new_footer") {
        TabsListFooter(tabCount = tabCount, isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    }
}

/** Renders the empty state shown when no tabs are open. */
@Composable
private fun TabsEmptyState(isIncognitoMode: Boolean, onNewTab: () -> Unit) {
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
    val buttonText = stringResource(R.string.tabs_new_incognito).takeIf { isIncognitoMode } ?: NEW_TAB_BUTTON_TEXT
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
        Text("Tab Incognito", color = colors.ink, fontWeight = FontWeight.Medium)
    }
}

/** Renders one tab card that can be swiped away to close the tab. */
@Composable
private fun TabDismissibleCard(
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
            text = "Tutup tab",
            style = MaterialTheme.typography.labelLarge,
            color = colors.accentLabel,
        )
    }
}

/** Renders the new-tab button and hint at the bottom of the tab switcher list. */
@Composable
private fun TabsListFooter(
    tabCount: Int,
    isIncognitoMode: Boolean,
    onNewTab: () -> Unit,
) {
    Spacer(modifier = Modifier.height(4.dp))
    NewTabDashedButton(isIncognitoMode = isIncognitoMode, onNewTab = onNewTab)
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = "$tabCount tab terbuka · Geser tab atau ketuk × untuk menutup.",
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
    val label = stringResource(R.string.tabs_new_incognito).takeIf { isIncognitoMode } ?: NEW_TAB_BUTTON_TEXT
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

/** Renders the floating new-tab menu of the tab switcher list. */
@Composable
private fun BoxScope.TabsFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onNewTab: () -> Unit,
) {
    FloatingActionButtonMenu(
        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp),
        expanded = expanded,
        button = {
            TabsFabToggleButton(expanded = expanded, onExpandedChange = onExpandedChange)
        },
    ) {
        TabsFabMenuItems(onCollapse = { onExpandedChange(false) }, onNewTab = onNewTab)
    }
}

/** Renders the toggle button of the floating new-tab menu. */
@Composable
private fun TabsFabToggleButton(expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val colors = LocalNoxColors.current
    ToggleFloatingActionButton(
        checked = expanded,
        onCheckedChange = { onExpandedChange(!expanded) },
        containerColor = { colors.accentDeep },
        modifier =
            Modifier
                .semantics {
                    traversalIndex = -1f
                    stateDescription = "Expanded".takeIf { expanded } ?: "Collapsed"
                    contentDescription = "Menu tab baru"
                }.testTag("tabs_fab_menu_toggle"),
    ) {
        FabMenuToggleIcon(checkedProgress = checkedProgress)
    }
}

/** Renders the animated add/close icon of the floating new-tab menu toggle. */
@Composable
private fun FabMenuToggleIcon(checkedProgress: Float) {
    val iconVector by remember {
        derivedStateOf {
            if (checkedProgress > CHECKED_PROGRESS_HALF) {
                Icons.Default.Close
            } else {
                Icons.Default.Add
            }
        }
    }
    Icon(
        imageVector = iconVector,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.animateIcon({ checkedProgress }),
    )
}

/** Renders the new-tab entries of the floating new-tab menu. */
@Composable
private fun FloatingActionButtonMenuScope.TabsFabMenuItems(onCollapse: () -> Unit, onNewTab: () -> Unit) {
    val ext = LocalExtendedFeatures.current
    FloatingActionButtonMenuItem(
        onClick = {
            onCollapse()
            onNewTab()
        },
        icon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = null) },
        text = { Text(NEW_TAB_BUTTON_TEXT) },
        modifier = Modifier.testTag("tabs_fab_new_normal"),
    )
    FloatingActionButtonMenuItem(
        onClick = {
            onCollapse()
            ext.actions.onOpenIncognitoTab()
        },
        icon = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
        text = { Text("Tab Incognito") },
        modifier = Modifier.testTag("tabs_fab_new_incognito"),
    )
}

@Composable
private fun TabSwitcherCard(
    tab: BrowserTab,
    isActive: Boolean,
    callbacks: TabCardCallbacks,
    colors: NoxColors = LocalNoxColors.current,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("tab_row_${tab.id}")
                .clickable(onClick = callbacks.onSelect),
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        border = BorderStroke(width = 1.dp, color = colors.accent.takeIf { isActive } ?: colors.divider),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TabCardMainRow(tab = tab, isActive = isActive, onClose = callbacks.onClose, colors = colors)
            TabCardLoadingIndicator(tab = tab)
        }
    }
}

/** Select and close callbacks of a tab card. */
private data class TabCardCallbacks(
    val onSelect: () -> Unit,
    val onClose: () -> Unit,
)

/** Returns the subtitle shown under a tab title: the bare URL, or empty for the homepage. */
private fun tabSubtitleText(tab: BrowserTab): String {
    if (tab.isHomepage || tab.url.isBlank()) {
        return ""
    }
    return tab.url
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
}

/** Renders the main row of a tab card: active stripe, favicon, titles, and close button. */
@Composable
private fun TabCardMainRow(
    tab: BrowserTab,
    isActive: Boolean,
    onClose: () -> Unit,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isActive) {
            Box(
                modifier = Modifier.width(4.dp).fillMaxHeight().background(colors.accent),
            )
        }
        TabCardContentRow(tab = tab, isActive = isActive, colors = colors)
        TabCardCloseButton(tabId = tab.id, onClose = onClose)
    }
}

/** Renders the favicon and title column of a tab card. */
@Composable
private fun RowScope.TabCardContentRow(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxFaviconLetter(
            letter = tab.title.firstOrNull()?.toString() ?: "N",
            highlighted = isActive,
        )
        TabCardTitleColumn(tab = tab, isActive = isActive, colors = colors)
    }
}

/** Renders the title row and subtitle of a tab card. */
@Composable
private fun RowScope.TabCardTitleColumn(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    val subtitle = remember(tab.url, tab.domain, tab.isHomepage) { tabSubtitleText(tab) }
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TabCardTitleRow(tab = tab, isActive = isActive, colors = colors)
        Text(
            text = subtitle.ifBlank { stringResource(R.string.tabs_homepage_label) },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Renders a tab title with its active, incognito, and desktop badges. */
@Composable
private fun TabCardTitleRow(
    tab: BrowserTab,
    isActive: Boolean,
    colors: NoxColors = LocalNoxColors.current,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = tab.title.ifBlank { tab.domain },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        TabCardBadges(tab = tab, isActive = isActive)
    }
}

/** Renders the active, incognito, and desktop badges of a tab card. */
@Composable
private fun TabCardBadges(tab: BrowserTab, isActive: Boolean) {
    if (isActive) {
        TabMetaChip(label = stringResource(R.string.tabs_active_badge), highlighted = true)
    }
    if (tab.isIncognito) {
        TabMetaChip(
            label = stringResource(R.string.tabs_incognito_badge),
            highlighted = false,
            leadingIcon = Icons.Outlined.VisibilityOff,
        )
    }
    if (tab.isDesktopSite) {
        TabMetaChip(
            label = stringResource(R.string.tabs_desktop_badge),
            highlighted = false,
            leadingIcon = Icons.Outlined.DesktopWindows,
        )
    }
}

/** Renders the close button of a tab card. */
@Composable
private fun TabCardCloseButton(tabId: Long, onClose: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = onClose,
        modifier = Modifier.size(48.dp).testTag("tab_close_$tabId"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup tab",
            tint = colors.muted,
        )
    }
}

/** Renders the loading bar under a tab card while the tab is loading. */
@Composable
private fun TabCardLoadingIndicator(tab: BrowserTab) {
    val colors = LocalNoxColors.current
    if (tab.isLoading) {
        LinearProgressIndicator(
            progress = { (tab.progress.coerceIn(0, PROGRESS_COMPLETE) / PERCENT_MAX_FLOAT) },
            color = colors.accent,
            trackColor = colors.divider,
            modifier = Modifier.fillMaxWidth().height(2.dp),
        )
    }
}

@Composable
private fun TabMetaChip(
    label: String,
    highlighted: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = LocalNoxColors.current
    val containerColor = colors.accentSoft.takeIf { highlighted } ?: colors.softSurface
    val borderColor = colors.accentLabel.copy(alpha = 0.35f).takeIf { highlighted } ?: colors.hairline
    val contentColor = colors.accentLabel.takeIf { highlighted } ?: colors.muted
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
    ) {
        TabMetaChipContent(label = label, leadingIcon = leadingIcon, contentColor = contentColor)
    }
}

/** Renders the icon and label inside a tab meta chip. */
@Composable
private fun TabMetaChipContent(
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    contentColor: Color,
) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun IncognitoModeToggleCard(
    isIncognitoMode: Boolean,
    incognitoCount: Int,
    actions: IncognitoToggleActions,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentSoft.takeIf { isIncognitoMode } ?: colors.surface
    val borderColor = colors.accent.copy(alpha = 0.55f).takeIf { isIncognitoMode } ?: colors.divider
    Surface(
        modifier = modifier.fillMaxWidth().testTag("tabs_incognito_toggle_card"),
        shape = RoundedCornerShape(4.dp),
        color = surfaceColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            IncognitoToggleMainRow(isIncognitoMode, incognitoCount, actions.onToggleIncognito)
            IncognitoCloseAllSection(incognitoCount, actions.onCloseAllIncognito)
        }
    }
}

/** Toggle and close-all callbacks of the incognito toggle card. */
private data class IncognitoToggleActions(
    val onToggleIncognito: () -> Unit,
    val onCloseAllIncognito: () -> Unit,
)

/** Renders the main row of the incognito toggle card. */
@Composable
private fun IncognitoToggleMainRow(
    isIncognitoMode: Boolean,
    incognitoCount: Int,
    onToggleIncognito: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onToggleIncognito)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IncognitoToggleIcon(isIncognitoMode)
        IncognitoToggleTexts(isIncognitoMode, incognitoCount)
        IncognitoToggleSwitch(isIncognitoMode, onToggleIncognito)
    }
}

/** Renders the incognito icon badge of the incognito toggle card. */
@Composable
private fun IncognitoToggleIcon(isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    val iconBackground = colors.accentDeep.takeIf { isIncognitoMode } ?: colors.softSurface
    val iconTint = Color.White.takeIf { isIncognitoMode } ?: colors.muted
    Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(iconBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the title and subtitle of the incognito toggle card. */
@Composable
private fun RowScope.IncognitoToggleTexts(isIncognitoMode: Boolean, incognitoCount: Int) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IncognitoToggleTitle(incognitoCount, isIncognitoMode)
        IncognitoToggleSubtitle(isIncognitoMode)
    }
}

/** Renders the title row of the incognito toggle card. */
@Composable
private fun IncognitoToggleTitle(incognitoCount: Int, isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.tabs_incognito_toggle_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (incognitoCount > 0) {
            TabMetaChip(label = "$incognitoCount aktif", highlighted = isIncognitoMode)
        }
    }
}

/** Renders the subtitle of the incognito toggle card. */
@Composable
private fun IncognitoToggleSubtitle(isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    val labelRes =
        if (isIncognitoMode) {
            R.string.tabs_incognito_toggle_on
        } else {
            R.string.tabs_incognito_toggle_off
        }
    val subtitleColor = colors.accentLabel.takeIf { isIncognitoMode } ?: colors.muted
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.bodySmall,
        color = subtitleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Renders the on/off switch of the incognito toggle card. */
@Composable
private fun IncognitoToggleSwitch(isIncognitoMode: Boolean, onToggleIncognito: () -> Unit) {
    NoxToggleSwitch(
        checked = isIncognitoMode,
        onCheckedChange = { onToggleIncognito() },
        modifier =
            Modifier
                .semantics {
                    contentDescription = "Mode Incognito"
                    stateDescription =
                        if (isIncognitoMode) {
                            "Aktif"
                        } else {
                            "Nonaktif"
                        }
                }.testTag("tabs_incognito_toggle"),
    )
}

/** Renders the close-all-incognito row of the incognito toggle card, when any exist. */
@Composable
private fun IncognitoCloseAllSection(incognitoCount: Int, onCloseAllIncognito: () -> Unit) {
    val colors = LocalNoxColors.current
    if (incognitoCount > 0) {
        HorizontalDivider(
            thickness = 1.dp,
            color = colors.divider.copy(alpha = 0.7f),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tabs_close_incognito_button")
                    .clickable(onClick = onCloseAllIncognito)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IncognitoCloseAllContent(incognitoCount)
        }
    }
}

/** Renders the icon and label of the close-all-incognito row. */
@Composable
private fun IncognitoCloseAllContent(incognitoCount: Int) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.DeleteOutline,
        contentDescription = null,
        tint = colors.accentLabel,
        modifier = Modifier.size(18.dp),
    )
    Text(
        text = stringResource(R.string.tabs_incognito_close_all, incognitoCount),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.accentLabel,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
