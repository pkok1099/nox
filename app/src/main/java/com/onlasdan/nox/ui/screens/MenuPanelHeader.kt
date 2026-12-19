@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxDefaults
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxSearchField
import com.onlasdan.nox.ui.components.StagedSheetBody
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import kotlinx.coroutines.isActive

/** Arguments of [MenuScreen]. */
internal data class MenuScreenArgs(
    val settings: NoxSettings,
    val isDesktopActive: Boolean,
    val isIncognitoNext: Boolean,
    val onMenuItemClick: (String) -> Unit,
    val onReorderMenuItems: (List<String>) -> Unit = {},
    val onCustomizeMenu: (() -> Unit)? = null,
    val onClose: () -> Unit,
)

/** Implementation of [MenuScreen]. */
@Composable
internal fun MenuScreenImpl(args: MenuScreenArgs) {
    BackHandler { args.onClose() }

    Column(
        modifier = Modifier.menuOuterModifier(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
        ) {
            MenuPanelContent(
                settings = args.settings,
                isDesktopActive = args.isDesktopActive,
                isIncognitoNext = args.isIncognitoNext,
                onMenuItemClick = args.onMenuItemClick,
                onReorderMenuItems = args.onReorderMenuItems,
                onCustomizeMenu = args.onCustomizeMenu,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            MenuCloseButton(args.onClose)
        }
    }
}

/** Arguments of [MenuPanelContent]. */
internal data class MenuPanelContentArgs(
    val settings: NoxSettings,
    val isDesktopActive: Boolean,
    val isIncognitoNext: Boolean,
    val onMenuItemClick: (String) -> Unit,
    val onReorderMenuItems: (List<String>) -> Unit = {},
    val onCustomizeMenu: (() -> Unit)? = null,
    val modifier: Modifier = Modifier,
    val stageKey: Any? = Unit,
)

/** Implementation of [MenuPanelContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MenuPanelContentImpl(args: MenuPanelContentArgs) {
    val state = rememberMenuPanelState(args.settings, args.onReorderMenuItems, args.onMenuItemClick)
    MenuPanelSyncEffect(state, args.settings)
    MenuAutoScrollEffect(state)
    val extendedState = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state
    val status =
        MenuGridStatus(
            settings = args.settings,
            isDesktopActive = args.isDesktopActive,
            isIncognitoNext = args.isIncognitoNext,
            isGameModeActive = extendedState.isGameMode,
            isReadAloudActive = extendedState.readAloudState.isActive,
        )
    Column(modifier = args.modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        MenuPanelHeaderRow(state, args.onCustomizeMenu)
        MenuPanelSearchField(state)
        StagedSheetBody(key = args.stageKey, modifier = Modifier.weight(1f)) {
            MenuPanelGrid(state, status)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/** Renders the title, dragged-item chip and customize button of the menu panel. */
@Composable
private fun MenuPanelHeaderRow(state: MenuPanelState, onCustomizeMenu: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.menu_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (state.draggedItemKey != null) {
            val draggedKey = state.draggedItemKey.orEmpty()
            MenuDraggedItemChip(state.menuLabels[draggedKey] ?: draggedKey)
        }
        if (onCustomizeMenu != null) {
            MenuCustomizeButton(state.orderedItems.size, onCustomizeMenu)
        }
    }
}

/** Renders the dragged-item chip of the menu panel header. */
@Composable
private fun MenuDraggedItemChip(label: String) {
    val colors = LocalNoxColors.current
    Surface(
        modifier = Modifier.padding(end = 8.dp),
        shape = RoundedCornerShape(999.dp),
        color = colors.accentDeep.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = label,
            color = colors.accentTextOnDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Renders the customize-menu button of the menu panel header. */
@Composable
private fun MenuCustomizeButton(itemCount: Int, onCustomizeMenu: () -> Unit) {
    Surface(
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onCustomizeMenu)
                .testTag("menu_customize_button"),
        shape = RoundedCornerShape(4.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        MenuCustomizeButtonContent(itemCount)
    }
}

/** Renders the content of the customize-menu button. */
@Composable
private fun MenuCustomizeButtonContent(itemCount: Int) {
    val label = stringResource(R.string.browser_menu_customize_count, itemCount, NoxDefaults.allCustomizeMenuItems.size)
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.DashboardCustomize,
            contentDescription = stringResource(R.string.customize_menu_title),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Renders the search field of the menu panel. */
@Composable
private fun MenuPanelSearchField(state: MenuPanelState) {
    val colors = LocalNoxColors.current
    NoxSearchField(
        query = state.searchQuery,
        onQueryChange = { state.searchQuery = it },
        placeholder = stringResource(R.string.browser_menu_search_hint, NoxDefaults.allCustomizeMenuItems.size),
        inputTestTag = "menu_search_input",
        clearTestTag = "menu_search_clear_button",
        clearContentDescription = stringResource(R.string.action_clear_search),
        containerColor = Color.White.copy(alpha = 0.08f),
        borderColor = colors.accent.copy(alpha = 0.55f).takeIf { state.isFiltering } ?: Color.White.copy(alpha = 0.14f),
        textColor = Color.White,
        mutedColor = NoxPalette.GlassMutedText,
        iconTint = colors.accentTextOnDark.takeIf { state.isFiltering } ?: NoxPalette.GlassMutedText,
        cursorColor = colors.accent,
        modifier = Modifier.padding(bottom = 12.dp),
        content =
            if (state.isFiltering) {
                { MenuSearchCountText(state.matchCount) }
            } else {
                null
            },
    )
}

/** Renders the match-count text of the menu search field. */
@Composable
private fun MenuSearchCountText(matchCount: Int) {
    val colors = LocalNoxColors.current
    Text(
        text =
            stringResource(
                R.string.browser_menu_search_count,
                matchCount,
                NoxDefaults.allCustomizeMenuItems.size,
            ),
        color = colors.accentTextOnDark.takeIf { matchCount > 0 } ?: NoxPalette.GlassMutedText,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
