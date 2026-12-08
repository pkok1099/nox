@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.AdBlockingScreen
import com.onlasdan.nox.ui.screens.AdBlockingScreenActions
import com.onlasdan.nox.ui.screens.AdBlockingScreenState
import com.onlasdan.nox.ui.screens.AdvancedScreen
import com.onlasdan.nox.ui.screens.BookmarksScreen
import com.onlasdan.nox.ui.screens.ClearDataScreen
import com.onlasdan.nox.ui.screens.CustomizationScreen
import com.onlasdan.nox.ui.screens.CustomizeContextMenuScreen
import com.onlasdan.nox.ui.screens.CustomizeMenuScreen
import com.onlasdan.nox.ui.screens.DnsSettingsScreen
import com.onlasdan.nox.ui.screens.DownloadsScreen
import com.onlasdan.nox.ui.screens.FontSettingsScreen
import com.onlasdan.nox.ui.screens.HistoryScreen
import com.onlasdan.nox.ui.screens.MenuPanelContent
import com.onlasdan.nox.ui.screens.NetworkLogScreen
import com.onlasdan.nox.ui.screens.PasswordManagerScreen
import com.onlasdan.nox.ui.screens.PrivacyScreen
import com.onlasdan.nox.ui.screens.ProxySettingsScreen
import com.onlasdan.nox.ui.screens.ReaderModeScreen
import com.onlasdan.nox.ui.screens.ResourceSnifferScreen
import com.onlasdan.nox.ui.screens.SavedPagesScreen
import com.onlasdan.nox.ui.screens.ScriptsScreen
import com.onlasdan.nox.ui.screens.SettingsPanelContent
import com.onlasdan.nox.ui.screens.SettingsScreenActions
import com.onlasdan.nox.ui.screens.SettingsScreenState
import com.onlasdan.nox.ui.screens.SiteConfigScreen
import com.onlasdan.nox.ui.screens.TabSwitcherPanelContent
import com.onlasdan.nox.ui.screens.ThemeSettingsScreen
import com.onlasdan.nox.ui.screens.ToolbarsScreen
import com.onlasdan.nox.ui.screens.ToolsScreen
import com.onlasdan.nox.ui.screens.WebDavSyncScreen
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Duplicated string literals extracted as constants. */
private const val BACKDROP_STYLE_TRANSPARENT_LABEL = "Transparan"

private const val SCRIM_ALPHA = 0.62f
private const val SCRIM_ALPHA_EPSILON = 0.001f
private const val SCRIM_INPUT_DELAY_MS = 140L
private const val SLIDE_OFFSET_FRACTION = 0.28f
private const val MIN_UI_FONT_SCALE_PERCENT = 85
private const val MAX_UI_FONT_SCALE_PERCENT = 130
private const val MIN_TEXT_SIZE_PERCENT = 90
private const val MAX_TEXT_SIZE_PERCENT = 125
private const val TABS_SHEET_HEIGHT_FRACTION = 0.72f
private const val MENU_SHEET_HEIGHT_FRACTION = 0.68f
private const val SETTINGS_SHEET_HEIGHT_FRACTION = 0.84f
private const val TOOLS_SHEET_HEIGHT_FRACTION = 0.80f
private const val SMALL_SHEET_HEIGHT_FRACTION = 0.66f
private const val PICKER_SHEET_HEIGHT_FRACTION = 0.64f
private const val CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION = 0.72f
private const val MENU_COLUMNS = 4
private const val MENU_BASE_HEIGHT_DP = 192
private const val MENU_ROW_HEIGHT_DP = 82
private const val MENU_EXTRA_PADDING_DP = 12
private const val MIN_AVAIL_HEIGHT_PX = 180f
private const val MIN_HALF_HEIGHT_PX = 60f
private const val DISMISS_FRACTION = 0.22f
private const val MIN_DISMISS_THRESHOLD_PX = 48f
private const val DRAG_NUDGE_PX = 12f
private const val FLING_DISMISS_VELOCITY = 900f
private const val FLING_EXPAND_VELOCITY = -600f
private const val EXPAND_FRACTION = 0.35f
private const val FLING_COLLAPSE_VELOCITY = 600f
private const val HALF = 0.5f
private const val MIN_PANEL_CORNER_RADIUS_DP = 8
private const val MAX_PANEL_CORNER_RADIUS_DP = 32
private const val MENU_DISMISS_SCALE_FACTOR = 0.2f
private const val MENU_MIN_SCALE = 0.8f
private const val OPAQUE_ALPHA_THRESHOLD = 0.999f
private const val BACK_SCALE_FACTOR = 0.08f
private const val BACK_TRANSLATION_FACTOR = 44f
private const val NON_MENU_DISMISS_THRESHOLD_PX = 110f
private const val MENU_SCRIM_ALPHA = 0.48f
private const val NON_MENU_SCRIM_ALPHA = 0.32f
private const val DOCK_SETTINGS_WEIGHT = 1.25f

private enum class PillSharedElementKey {
    Container,
}

/**
 * Height of the menu sheet from the number of menu rows.
 */
private fun menuSheetHeight(availHeight: Dp, activeMenuCount: Int): Dp {
    val menuRows = ((activeMenuCount + MENU_COLUMNS - 1) / MENU_COLUMNS).coerceAtLeast(1)
    val targetMenuHeight = (MENU_BASE_HEIGHT_DP + menuRows * MENU_ROW_HEIGHT_DP + MENU_EXTRA_PADDING_DP).dp
    return targetMenuHeight.coerceIn(320.dp, (availHeight * MENU_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 540.dp))
}

/**
 * Height of a settings-like sheet.
 */
private fun settingsSheetHeight(availHeight: Dp): Dp =
    (availHeight * SETTINGS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 700.dp)

/**
 * Height of the tools sheet.
 */
private fun toolsSheetHeight(availHeight: Dp): Dp = (availHeight * TOOLS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 640.dp)

/**
 * Height of a small sheet.
 */
private fun smallSheetHeight(availHeight: Dp): Dp = (availHeight * SMALL_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 540.dp)

/**
 * Height of a picker sheet by the picked sheet type.
 */
private fun pickerSheetHeight(sheet: NoxSheet, availHeight: Dp): Dp =
    when (sheet) {
        is NoxSheet.UserAgentPicker,
        is NoxSheet.SearchEnginePicker,
        is NoxSheet.TranslatePicker,
        -> (availHeight * PICKER_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 520.dp)

        is NoxSheet.ClearOnExit -> (availHeight * CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION).coerceIn(360.dp, 560.dp)

        is NoxSheet.CustomSearchEngineInput,
        is NoxSheet.PageInfoSheet,
        is NoxSheet.ReportAbuseSheet,
        -> 390.dp

        is NoxSheet.HomepagePicker, is NoxSheet.DownloadManagerPicker, is NoxSheet.DownloadLocationPicker,
        is NoxSheet.RightSidebarPicker, is NoxSheet.AddressBarButtonPicker, is NoxSheet.TabDisplayFormPicker,
        is NoxSheet.VideoPlayerPicker, is NoxSheet.OrientationPicker, is NoxSheet.LanguagePicker,
        is NoxSheet.FontPicker, is NoxSheet.TextSizeQuickPicker,
        -> 360.dp

        is NoxSheet.CustomUserAgentInput,
        is NoxSheet.CustomHomepageUrlInput,
        is NoxSheet.PadamConfirm,
        is NoxSheet.AdBlockingPreview,
        -> 290.dp
    }

/**
 * Height of a non-picker sheet that is neither tabs nor menu.
 */
private fun morphSheetHeightFor(sheet: MorphSheet, availHeight: Dp): Dp =
    when (sheet) {
        MorphSheet.Settings, MorphSheet.Bookmarks, MorphSheet.History, MorphSheet.Downloads,
        MorphSheet.SavedPages, MorphSheet.ResourceSniffer, MorphSheet.NetworkLog, MorphSheet.AdBlocking,
        MorphSheet.Scripts, MorphSheet.WebDavSync, MorphSheet.SiteConfig, MorphSheet.ReaderMode,
        MorphSheet.Customization, MorphSheet.CustomizeMenu, MorphSheet.CustomizeContextMenu,
        MorphSheet.DnsSettings, MorphSheet.ClearData, MorphSheet.Advanced, MorphSheet.PasswordManager,
        -> settingsSheetHeight(availHeight)

        MorphSheet.Tools -> toolsSheetHeight(availHeight)

        MorphSheet.Toolbars, MorphSheet.Privacy, MorphSheet.ProxySettings,
        MorphSheet.FontSettings, MorphSheet.ThemeSettings, MorphSheet.About,
        -> smallSheetHeight(availHeight)

        else -> settingsSheetHeight(availHeight)
    }

/**
 * Content color of a dock tab chip.
 */
@Composable
private fun pillDockTabChipColor(selected: Boolean): Color =
    if (selected) {
        LocalNoxColors.current.accent
    } else {
        Color.White.copy(alpha = 0.78f)
    }

/**
 * Label of a dock tab chip.
 */
@Composable
private fun PillDockTabChipLabel(
    label: String,
    chipContentColor: Color,
    selected: Boolean,
) {
    Text(
        text = label,
        color = chipContentColor,
        fontSize = 12.sp,
        fontWeight =
            if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Content of a dock tab chip: icon plus label.
 */
@Composable
private fun PillDockTabChipContent(
    config: PillDockTabChipConfig,
    chipContentColor: Color,
    selected: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = config.icon,
            contentDescription = null,
            tint = chipContentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        PillDockTabChipLabel(label = config.label, chipContentColor = chipContentColor, selected = selected)
    }
}

/**
 * Label and icon of a dock tab chip.
 */
private data class PillDockTabChipConfig(
    val label: String,
    val icon: ImageVector,
)

/**
 * Selects a dock root tab unless it is already active.
 */
private fun selectDockRootTab(
    activeRootTab: MorphSheet?,
    root: MorphSheet,
    onSelect: (MorphSheet) -> Unit,
) {
    if (activeRootTab != root) {
        onSelect(root)
    }
}

/**
 * State of the expanded pill dock bar.
 */
private data class PillDockBarState(
    val activeRootTab: MorphSheet? = null,
    val tabCount: Int = 0,
    val bottomDockIsHistory: Boolean = false,
)

/**
 * Actions of the expanded pill dock bar.
 */
private data class PillDockBarActions(
    val onSelectMorphRoot: (MorphSheet) -> Unit = {},
    val onCollapsePill: () -> Unit = {},
)

/**
 * Label of the tabs dock chip.
 */
private fun pillDockTabsLabel(tabCount: Int, bottomDockIsHistory: Boolean): String =
    if (bottomDockIsHistory) {
        "History"
    } else {
        "Tab ($tabCount)"
    }

/**
 * Icon of the tabs dock chip.
 */
private fun pillDockTabsIcon(bottomDockIsHistory: Boolean): ImageVector =
    if (bottomDockIsHistory) {
        Icons.Outlined.History
    } else {
        Icons.Outlined.Layers
    }

/**
 * Click action of the tabs dock chip: collapse, then open the right sidebar.
 */
private fun onDockTabsClick(
    bottomDockIsHistory: Boolean,
    onCollapsePill: () -> Unit,
    onOpenRightSidebarHistory: () -> Unit,
    onOpenRightSidebar: (Boolean) -> Unit,
) {
    onCollapsePill()
    if (bottomDockIsHistory) {
        onOpenRightSidebarHistory()
    } else {
        onOpenRightSidebar(true)
    }
}

/**
 * Collapse button of the expanded pill dock bar.
 */
@Composable
private fun PillDockCollapseButton(onCollapsePill: () -> Unit) {
    IconButton(
        onClick = onCollapsePill,
        modifier = Modifier.size(48.dp).testTag("pill_dock_collapse"),
    ) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Tutup panel",
            tint = Color.White,
        )
    }
}

/**
 * Navigation actions of the collapsed navbar pill row.
 */
private data class CollapsedNavActions(
    val onBack: () -> Unit = {},
    val onForward: () -> Unit = {},
    val onHome: () -> Unit = {},
    val onMenuClick: () -> Unit = {},
)

/**
 * Tabs actions of the collapsed navbar pill row.
 */
private data class TabsButtonActions(
    val onTabsClick: () -> Unit = {},
    val onTabsLongClick: () -> Unit = {},
)

/**
 * One navigation button of the collapsed navbar pill row.
 */
@Composable
private fun PillNavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(48.dp)
                .then(
                    if (testTag != null) {
                        Modifier.testTag(testTag)
                    } else {
                        Modifier
                    },
                ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
        )
    }
}

/**
 * Icon of the collapsed tabs button: history icon or tab count glyph.
 */
@Composable
private fun CollapsedTabsButtonIcon(tabCount: Int, bottomIsHistory: Boolean) {
    if (bottomIsHistory) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = "History",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    } else {
        TabCountGlyphIcon(
            tabCount = tabCount,
            tint = Color.White,
        )
    }
}

/**
 * Tabs button of the collapsed navbar pill row: history icon or tab count glyph.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollapsedTabsButton(
    tabCount: Int,
    bottomIsHistory: Boolean,
    actions: TabsButtonActions,
    enabled: Boolean = true,
) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = actions.onTabsClick,
                    onLongClick = actions.onTabsLongClick,
                ).testTag("toolbar_tabs_button"),
        contentAlignment = Alignment.Center,
    ) {
        CollapsedTabsButtonIcon(tabCount = tabCount, bottomIsHistory = bottomIsHistory)
    }
}

/**
 * Drag geometry of an expanded pill sheet: animatable plus the half/avail offsets.
 */
private data class MenuSheetDragState(
    val topOffsetAnim: Animatable<Float, AnimationVector1D>,
    val isMenuSheet: Boolean,
    val halfTopOffsetPx: Float,
    val availHeightPx: Float,
)

/**
 * Bottom padding and half height of an expanded pill sheet.
 */
private data class PillSheetPads(
    val defaultBottomPadPx: Float,
    val halfHeightPx: Float,
)

// K-02/K-03/K-07: drag-derived geometry. These are plain functions — NOT Composition
// reads. They are only ever called from a Layout/Draw lambda, from a derivedStateOf
// calculation, or from the dismiss provider, so the drag offset is evaluated in the
// Layout/Draw phase and never recomposes the calling scope. Never call them to
// compute a Modifier argument in a composable body.

/**
 * Current top offset of the sheet in px.
 */
private fun dragTopOffsetPx(dragState: MenuSheetDragState): Float =
    if (dragState.isMenuSheet) {
        dragState.topOffsetAnim.value.coerceIn(0f, dragState.availHeightPx)
    } else {
        dragState.halfTopOffsetPx
    }

/**
 * Expand fraction of the sheet: 0 at half, 1 at the top.
 */
private fun dragExpandFraction(dragState: MenuSheetDragState): Float {
    if (!dragState.isMenuSheet || dragState.halfTopOffsetPx <= 0f) {
        return 0f
    }
    return ((dragState.halfTopOffsetPx - dragTopOffsetPx(dragState)) / dragState.halfTopOffsetPx).coerceIn(0f, 1f)
}

/**
 * Dismiss fraction of the sheet: 0 at half, 1 at the bottom.
 */
private fun dragDismissFraction(dragState: MenuSheetDragState): Float {
    if (!dragState.isMenuSheet || dragState.availHeightPx <= dragState.halfTopOffsetPx) {
        return 0f
    }
    return (
        (dragTopOffsetPx(dragState) - dragState.halfTopOffsetPx) /
            (dragState.availHeightPx - dragState.halfTopOffsetPx)
    ).coerceIn(0f, 1f)
}

/**
 * Pre-scroll handling of the menu sheet nested scroll connection.
 */
private fun menuSheetOnPreScroll(
    dragState: MenuSheetDragState,
    onDragDelta: (Float) -> Float,
    available: Offset,
    source: NestedScrollSource,
): Offset {
    if (!dragState.isMenuSheet || source != NestedScrollSource.UserInput) {
        return Offset.Zero
    }
    val current = dragState.topOffsetAnim.value
    // Only intercept upward drag (expand) or dragging back up from below half;
    // let inner list scroll back to top first on downward drag before onPostScroll pulls the sheet.
    val shouldInterceptScroll =
        (available.y < 0f && current > HALF) ||
            (available.y > 0f && current > dragState.halfTopOffsetPx + HALF)
    return if (shouldInterceptScroll) {
        val consumedY = onDragDelta(available.y)
        Offset(0f, consumedY)
    } else {
        Offset.Zero
    }
}

/**
 * Post-scroll handling of the menu sheet nested scroll connection.
 */
private fun menuSheetOnPostScroll(
    dragState: MenuSheetDragState,
    onDragDelta: (Float) -> Float,
    available: Offset,
    source: NestedScrollSource,
): Offset {
    if (!dragState.isMenuSheet || source != NestedScrollSource.UserInput) {
        return Offset.Zero
    }
    return if (available.y > 0f) {
        val consumedY = onDragDelta(available.y)
        Offset(0f, consumedY)
    } else {
        Offset.Zero
    }
}

/**
 * Pre-fling handling of the menu sheet nested scroll connection.
 */
private fun menuSheetOnPreFling(
    dragState: MenuSheetDragState,
    onDragRelease: (Float) -> Unit,
    available: Velocity,
): Velocity {
    if (!dragState.isMenuSheet) {
        return Velocity.Zero
    }
    val current = dragState.topOffsetAnim.value
    val shouldInterceptFling =
        (available.y < 0f && current > HALF) || current > dragState.halfTopOffsetPx + HALF
    return if (shouldInterceptFling) {
        onDragRelease(available.y)
        Velocity(0f, available.y)
    } else {
        Velocity.Zero
    }
}

/**
 * Post-fling handling of the menu sheet nested scroll connection.
 */
private fun menuSheetOnPostFling(
    dragState: MenuSheetDragState,
    onDragRelease: (Float) -> Unit,
    available: Velocity,
): Velocity {
    if (!dragState.isMenuSheet) {
        return Velocity.Zero
    }
    onDragRelease(available.y)
    return Velocity.Zero
}

/**
 * Nested scroll connection that drags the menu sheet with the inner list.
 */
@Composable
private fun rememberMenuNestedScrollConnection(
    dragState: MenuSheetDragState,
    onDragDelta: (Float) -> Float,
    onDragRelease: (Float) -> Unit,
): NestedScrollConnection =
    remember(dragState.isMenuSheet, dragState.halfTopOffsetPx, dragState.availHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                menuSheetOnPreScroll(dragState, onDragDelta, available, source)

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = menuSheetOnPostScroll(dragState, onDragDelta, available, source)

            override suspend fun onPreFling(available: Velocity): Velocity =
                menuSheetOnPreFling(dragState, onDragRelease, available)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                menuSheetOnPostFling(dragState, onDragRelease, available)
        }
    }

/**
 * Effect that lowers a menu sheet to half when its trigger fires.
 */
@Composable
private fun PillMenuLowerEffect(
    dragState: MenuSheetDragState,
    trigger: Int,
    expandSpring: AnimationSpec<Float>,
) {
    var lastLowerTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (dragState.isMenuSheet && trigger > lastLowerTrigger) {
            lastLowerTrigger = trigger
            dragState.topOffsetAnim.animateTo(dragState.halfTopOffsetPx, expandSpring)
        } else {
            lastLowerTrigger = trigger
        }
    }
}

/**
 * Effect that dismisses a menu sheet when its trigger fires.
 */
@Composable
private fun PillMenuDismissEffect(
    isMenuSheet: Boolean,
    trigger: Int,
    onCollapseAll: () -> Unit,
) {
    var lastDismissTrigger by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (isMenuSheet && trigger > lastDismissTrigger) {
            lastDismissTrigger = trigger
            onCollapseAll()
        } else {
            lastDismissTrigger = trigger
        }
    }
}

/**
 * Effect that reports the menu sheet anchor (expanded or half) to the parent.
 */
@Composable
private fun PillMenuAnchorEffect(
    isMenuSheet: Boolean,
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
) {
    val isAtExpandedTop by remember(isMenuSheet) {
        derivedStateOf { isMenuSheet && topOffsetAnim.value <= 2f }
    }
    LaunchedEffect(isMenuSheet, isAtExpandedTop) {
        onMenuAnchorChanged(
            if (isMenuSheet && isAtExpandedTop) {
                MenuSheetAnchor.Expanded
            } else {
                MenuSheetAnchor.Half
            },
        )
    }
}

/**
 * Flags that decide whether the pill backdrop blur is enabled. Resizing and dragging
 * are State objects so the derived state below subscribes to them.
 */
private data class PillBlurFlags(
    val morphSettled: Boolean,
    val isCollapsing: Boolean,
    val isResizing: State<Boolean>,
    val isActivelyDragging: State<Boolean>,
)

/**
 * Blur-enabled state of the pill surface.
 */
@Composable
private fun rememberPillBlurEnabled(
    flags: PillBlurFlags,
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
): State<Boolean> =
    remember(flags.morphSettled, flags.isCollapsing) {
        derivedStateOf {
            flags.morphSettled &&
                !flags.isCollapsing &&
                !flags.isResizing.value &&
                !flags.isActivelyDragging.value &&
                !topOffsetAnim.isRunning &&
                !nonMenuDragAnim.isRunning
        }
    }

/**
 * Target size of the pill surface.
 */
private data class PillResizeTargets(
    val targetWidthPx: Int,
    val targetHeightPx: Int,
)

/**
 * Resizing state of the pill surface. The animated sizes are State objects so the
 * derived state below subscribes to them.
 */
@Composable
private fun rememberPillIsResizing(
    targets: PillResizeTargets,
    animatedWidthPx: State<Int>,
    animatedHeightPx: State<Int>,
): State<Boolean> =
    remember(targets.targetWidthPx, targets.targetHeightPx) {
        derivedStateOf {
            animatedWidthPx.value != targets.targetWidthPx || animatedHeightPx.value != targets.targetHeightPx
        }
    }

/**
 * Flags of the pill surface that affect its graphics layer.
 */
private data class PillSurfaceFlags(
    val isCollapsing: Boolean,
    val isImeOpen: Boolean,
)

/**
 * Back-gesture state of the pill surface.
 */
private data class PillBackState(
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
    val predictiveBackProgressProvider: () -> Float,
)

/**
 * Panel sizes of the pill surface in the Layout phase.
 */
private data class PillPanelSize(
    val panelWidthPx: Int,
    val collapsedWidthPx: Int,
    val fullScreenWidthPx: Int,
    val animatedWidthPx: Int,
    val animatedHeightPx: Int,
)

/**
 * Everything the pill surface layout phase needs.
 */
private data class PillSurfaceLayoutInputs(
    val dragState: MenuSheetDragState,
    val pads: PillSheetPads,
    val panelSize: PillPanelSize,
    val isCollapsing: Boolean,
)

/**
 * Background color of the pill surface.
 */
@Composable
private fun pillSurfaceColor(): Color =
    if (LocalFrostedBackdropState.current?.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.Glass
    }

/**
 * Shadow elevation of the pill surface.
 */
private fun pillSurfaceShadowElevation(showShadow: Boolean): Dp =
    if (showShadow) {
        16.dp
    } else {
        0.dp
    }

/**
 * Offset modifier of the pill surface: bottom padding shrinks to zero on expand.
 */
private fun pillSurfaceOffsetModifier(dragState: MenuSheetDragState, pads: PillSheetPads): Modifier =
    Modifier.offset {
        val bottomPadPx = (pads.defaultBottomPadPx * (1f - dragExpandFraction(dragState))).roundToInt()
        IntOffset(0, -bottomPadPx)
    }

/**
 * Target alpha of the pill surface while dragging or collapsing.
 */
private fun pillSurfaceTargetAlpha(dragState: MenuSheetDragState, isCollapsing: Boolean): Float =
    when {
        isCollapsing -> {
            1f
        }

        dragState.isMenuSheet -> {
            (1f - dragDismissFraction(dragState) * MENU_DISMISS_SCALE_FACTOR).coerceIn(MENU_MIN_SCALE, 1f)
        }

        else -> {
            1f
        }
    }

/**
 * Base vertical translation of the pill surface.
 */
private fun pillSurfaceBaseTransY(
    dragState: MenuSheetDragState,
    isImeOpen: Boolean,
    backState: PillBackState,
): Float =
    when {
        isImeOpen -> 0f
        dragState.isMenuSheet -> (dragTopOffsetPx(dragState) - dragState.halfTopOffsetPx).coerceAtLeast(0f)
        else -> backState.nonMenuDragAnim.value.coerceAtLeast(0f)
    }

/**
 * Compositing strategy of the pill surface.
 */
private fun pillSurfaceCompositingStrategy(targetAlpha: Float): CompositingStrategy =
    if (targetAlpha < OPAQUE_ALPHA_THRESHOLD) {
        CompositingStrategy.Offscreen
    } else {
        CompositingStrategy.Auto
    }

/**
 * Graphics-layer modifier of the pill surface: drag alpha, scale and translation.
 */
private fun pillSurfaceGraphicsLayerModifier(
    dragState: MenuSheetDragState,
    flags: PillSurfaceFlags,
    backState: PillBackState,
): Modifier =
    Modifier.graphicsLayer {
        val targetAlpha = pillSurfaceTargetAlpha(dragState, flags.isCollapsing)
        compositingStrategy = pillSurfaceCompositingStrategy(targetAlpha)
        val backProgress = backState.predictiveBackProgressProvider().coerceIn(0f, 1f)
        val backScale = 1f - (backProgress * BACK_SCALE_FACTOR)
        scaleX = backScale
        scaleY = backScale
        transformOrigin = TransformOrigin(HALF, 1f)
        val baseTransY = pillSurfaceBaseTransY(dragState, flags.isImeOpen, backState)
        translationY = baseTransY + (backProgress * BACK_TRANSLATION_FACTOR)
        alpha = targetAlpha
    }

/**
 * Width of the pill surface in px: expanded width for menu sheets, animated width otherwise.
 */
private fun pillSurfaceWidthPx(inputs: PillSurfaceLayoutInputs, expandFraction: Float): Int {
    val morphWidthPx =
        if (inputs.isCollapsing) {
            inputs.panelSize.collapsedWidthPx
        } else {
            inputs.panelSize.panelWidthPx
        }
    return if (inputs.dragState.isMenuSheet) {
        (morphWidthPx + (inputs.panelSize.fullScreenWidthPx - morphWidthPx) * expandFraction).roundToInt()
    } else {
        inputs.panelSize.animatedWidthPx
    }
}

/**
 * Height of the pill surface in px: dragged height for menu sheets, animated height otherwise.
 */
private fun pillSurfaceHeightPx(
    inputs: PillSurfaceLayoutInputs,
    expandFraction: Float,
    bottomPadPx: Int,
): Int =
    if (inputs.dragState.isMenuSheet) {
        (inputs.dragState.availHeightPx - bottomPadPx - dragTopOffsetPx(inputs.dragState))
            .coerceAtLeast(inputs.pads.halfHeightPx)
            .roundToInt()
    } else {
        inputs.panelSize.animatedHeightPx
    }

/**
 * Layout modifier of the pill surface: exact panel size enforced in the Layout phase.
 */
private fun pillSurfaceLayoutModifier(inputs: PillSurfaceLayoutInputs): Modifier =
    Modifier.layout { measurable, constraints ->
        val expandFraction = dragExpandFraction(inputs.dragState)
        val widthPx = pillSurfaceWidthPx(inputs = inputs, expandFraction = expandFraction)
        val bottomPadPx = (inputs.pads.defaultBottomPadPx * (1f - expandFraction)).roundToInt()
        val heightPx =
            pillSurfaceHeightPx(inputs = inputs, expandFraction = expandFraction, bottomPadPx = bottomPadPx)
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = widthPx, maxWidth = widthPx, minHeight = heightPx, maxHeight = heightPx),
            )
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }

/**
 * State of the expanded pill drag handle.
 */
private data class DragHandleState(
    val isMenuSheet: Boolean,
    val sheetKey: String,
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
    val expandSpring: AnimationSpec<Float>,
    val dragScope: CoroutineScope,
)

/**
 * Actions of the expanded pill drag handle.
 */
private data class DragHandleActions(
    val onDragRelease: (Float) -> Unit,
    val onDraggingChanged: (Boolean) -> Unit,
    val onDismissStep: () -> Unit,
)

/**
 * Alpha of the drag handle bar.
 */
private fun pillDragHandleBarAlpha(isMenuSheet: Boolean): Float =
    if (isMenuSheet) {
        MENU_SCRIM_ALPHA
    } else {
        NON_MENU_SCRIM_ALPHA
    }

/**
 * Pointer input of the drag handle for non-menu sheets.
 */
private fun Modifier.dragHandlePointerInput(state: DragHandleState, actions: DragHandleActions): Modifier =
    pointerInput(state.sheetKey) {
        detectVerticalDragGestures(
            onDragEnd = {
                actions.onDraggingChanged(false)
                if (state.nonMenuDragAnim.value > NON_MENU_DISMISS_THRESHOLD_PX) {
                    actions.onDismissStep()
                } else {
                    state.dragScope.launch { state.nonMenuDragAnim.animateTo(0f, state.expandSpring) }
                }
            },
            onDragCancel = {
                actions.onDraggingChanged(false)
                state.dragScope.launch { state.nonMenuDragAnim.animateTo(0f, state.expandSpring) }
            },
            onVerticalDrag = { _, dragAmount ->
                actions.onDraggingChanged(true)
                val next = (state.nonMenuDragAnim.value + dragAmount).coerceAtLeast(0f)
                state.dragScope.launch { state.nonMenuDragAnim.snapTo(next) }
            },
        )
    }

/**
 * Bar of the expanded pill drag handle.
 */
@Composable
private fun ExpandedPillDragHandleBar(isMenuSheet: Boolean) {
    Box(
        modifier =
            Modifier
                .width(44.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = pillDragHandleBarAlpha(isMenuSheet))),
    )
}

/**
 * Top drag handle of the expanded pill.
 */
@Composable
private fun ExpandedPillDragHandle(state: DragHandleState, actions: DragHandleActions) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("sheet_drag_handle")
                .then(
                    if (!state.isMenuSheet) {
                        Modifier.dragHandlePointerInput(state, actions)
                    } else {
                        Modifier
                    },
                ).padding(top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        ExpandedPillDragHandleBar(isMenuSheet = state.isMenuSheet)
    }
}

/**
 * Dock bar configuration of the expanded pill content.
 */
private data class PillDockBarConfig(
    val state: PillDockBarState,
    val actions: PillDockBarActions,
)

/**
 * State of the expanded pill content column.
 */
private data class PillContentState(
    val isMenuSheet: Boolean,
    val showDockBar: Boolean,
    val menuNestedScrollConnection: NestedScrollConnection,
    val motionScheme: MotionScheme,
    val dockBar: PillDockBarConfig,
)

/**
 * Enter transition of the expanded pill dock bar.
 */
private fun pillDockBarEnter(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(animationSpec = motionScheme.fastSpatialSpec(), expandFrom = Alignment.Bottom)

/**
 * Exit transition of the expanded pill dock bar.
 */
private fun pillDockBarExit(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(animationSpec = motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.Bottom)

/**
 * Modifier of the expanded pill content column: weight, menu scroll, and enter/exit animation.
 */
@Composable
private fun ColumnScope.expandedPillContentModifier(
    scope: AnimatedVisibilityScope,
    state: PillContentState,
): Modifier =
    Modifier
        .weight(1f)
        .fillMaxWidth()
        .then(
            if (state.isMenuSheet) {
                Modifier.nestedScroll(state.menuNestedScrollConnection)
            } else {
                Modifier
            },
        ).then(
            with(scope) {
                Modifier.animateEnterExit(
                    enter = fadeIn(state.motionScheme.fastEffectsSpec()),
                    exit = fadeOut(state.motionScheme.fastEffectsSpec()),
                )
            },
        )

/**
 * Dock bar section of the expanded pill content: divider plus dock bar, shown when enabled.
 */
@Composable
private fun ExpandedPillDockBarSection(state: PillContentState) {
    AnimatedVisibility(
        visible = state.showDockBar,
        enter = pillDockBarEnter(state.motionScheme),
        exit = pillDockBarExit(state.motionScheme),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = NoxPalette.GlassBorder)

            ExpandedPillDockBar(state = state.dockBar.state, actions = state.dockBar.actions)
        }
    }
}

/**
 * Content column of the expanded pill: sheet content plus the dock bar.
 */
@Composable
private fun ColumnScope.ExpandedPillContentColumn(
    scope: AnimatedVisibilityScope,
    state: PillContentState,
    content: @Composable ColumnScope.() -> Unit,
) {
    NoxPillGlassTheme {
        Column(modifier = expandedPillContentModifier(scope = scope, state = state)) {
            content()
        }
    }

    ExpandedPillDockBarSection(state = state)
}

/**
 * Dismiss progress provider of the morphing pill: a settable lambda provider.
 */
private class MorphDismissProgress(private val state: MutableState<() -> Float>) {
    /** Current dismiss progress. */
    operator fun invoke(): Float = state.value()

    /** Replaces the dismiss progress provider. */
    fun update(provider: () -> Float) {
        state.value = provider
    }
}

/**
 * Scrim state of the morphing navbar pill overlay.
 */
private data class MorphScrimState(
    val scrimAlphaAnim: Animatable<Float, AnimationVector1D>,
    val dismissProgress: MorphDismissProgress,
    val scrimAcceptsInput: State<Boolean>,
    val onDismissProgressProviderChanged: (() -> Float) -> Unit,
)

/**
 * Effect that fades the scrim in and out with the expanded state.
 */
@Composable
private fun MorphScrimAlphaEffect(
    isExpanded: Boolean,
    scrimAlphaAnim: Animatable<Float, AnimationVector1D>,
    dismissProgress: MorphDismissProgress,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAlphaAnim.animateTo(SCRIM_ALPHA, effectsSpec)
        } else {
            // Capture current effective scrim alpha (accounting for drag-to-dismiss fade)
            // before resetting dismissProgressProvider so closing never flashes black.
            val currentEffective = (scrimAlphaAnim.value * (1f - dismissProgress())).coerceIn(0f, SCRIM_ALPHA)
            scrimAlphaAnim.snapTo(currentEffective)
            dismissProgress.update { 0f }
            if (currentEffective > SCRIM_ALPHA_EPSILON) {
                scrimAlphaAnim.animateTo(0f, effectsSpec)
            } else {
                scrimAlphaAnim.snapTo(0f)
            }
        }
    }
}

/**
 * Input-accepting state of the scrim: input is ignored during the fade-in.
 */
@Composable
private fun rememberMorphScrimInputState(isExpanded: Boolean): State<Boolean> {
    val scrimAcceptsInputState = remember { mutableStateOf(false) }
    var scrimAcceptsInput by scrimAcceptsInputState
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAcceptsInput = false
            delay(SCRIM_INPUT_DELAY_MS)
            scrimAcceptsInput = true
        } else {
            scrimAcceptsInput = false
        }
    }
    return scrimAcceptsInputState
}

/**
 * Scrim state of the morphing navbar pill overlay.
 */
@Composable
private fun rememberMorphScrimState(isExpanded: Boolean): MorphScrimState {
    val dismissProgressState = remember { mutableStateOf<() -> Float>({ 0f }) }
    val dismissProgress = remember { MorphDismissProgress(dismissProgressState) }
    val scrimAlphaAnim = remember { Animatable(0f) }
    MorphScrimAlphaEffect(isExpanded = isExpanded, scrimAlphaAnim = scrimAlphaAnim, dismissProgress = dismissProgress)
    val scrimAcceptsInput = rememberMorphScrimInputState(isExpanded = isExpanded)
    return MorphScrimState(
        scrimAlphaAnim = scrimAlphaAnim,
        dismissProgress = dismissProgress,
        scrimAcceptsInput = scrimAcceptsInput,
        onDismissProgressProviderChanged = { dismissProgress.update(it) },
    )
}

/**
 * Current alpha of the scrim.
 */
private fun morphScrimAlpha(scrimState: MorphScrimState): Float =
    (scrimState.scrimAlphaAnim.value * (1f - scrimState.dismissProgress())).coerceIn(0f, 1f)

/**
 * State of the scrim box behind the morphed pill stack.
 */
private data class MorphScrimBoxState(
    val scrimState: MorphScrimState,
    val isExpanded: Boolean,
    val currentTop: MorphSheet?,
)

/**
 * Actions of the scrim box behind the morphed pill stack.
 */
private data class MorphScrimBoxActions(
    val onCollapseAll: () -> Unit = {},
    val onPopMorph: () -> Unit = {},
)

/**
 * Clickable modifier of the scrim: collapse the menu sheet, pop any other sheet.
 */
@Composable
private fun Modifier.morphScrimClickable(state: MorphScrimBoxState, actions: MorphScrimBoxActions): Modifier =
    clickable(
        enabled = state.scrimState.scrimAcceptsInput.value,
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {
            if (state.currentTop == MorphSheet.Menu) {
                actions.onCollapseAll()
            } else {
                actions.onPopMorph()
            }
        },
    )

/**
 * Scrim behind the morphed pill stack.
 */
@Composable
private fun MorphScrimBox(state: MorphScrimBoxState, actions: MorphScrimBoxActions) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = morphScrimAlpha(state.scrimState) }
                .background(Color.Black)
                .then(
                    if (state.isExpanded) {
                        Modifier.morphScrimClickable(state, actions)
                    } else {
                        Modifier
                    },
                ),
    )
}

/**
 * Layout geometry of the morphing navbar pill overlay.
 */
private data class MorphGeometry(
    val availHeight: Dp,
    val safePanelAvailHeight: Dp,
    val collapsedWidth: Dp,
    val expandedWidth: Dp,
    val fullScreenWidth: Dp,
)

/**
 * Status bar height in px, 0 when unknown.
 */
@Composable
private fun morphTopInsetPx(): Int =
    with(LocalContext.current.resources) {
        val resId = getIdentifier("status_bar_height", "dimen", "android")
        if (resId > 0) {
            getDimensionPixelSize(resId)
        } else {
            0
        }
    }

/**
 * Layout geometry of the morphing navbar pill overlay.
 */
@Composable
private fun rememberMorphGeometry(): MorphGeometry {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val containerSize = LocalWindowInfo.current.containerSize
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
    val topInsetPx = morphTopInsetPx()
    val bottomInsetPx = bottomInsets.getBottom(density)
    val leftInsetPx = bottomInsets.getLeft(density, layoutDirection)
    val rightInsetPx = bottomInsets.getRight(density, layoutDirection)
    val availWidth = with(density) { (containerSize.width - leftInsetPx - rightInsetPx).coerceAtLeast(0).toDp() }
    val availHeight = with(density) { (containerSize.height - topInsetPx - bottomInsetPx).coerceAtLeast(0).toDp() }
    val safePanelAvailHeight = (availHeight - 16.dp).coerceAtLeast(180.dp)
    val collapsedWidth = (availWidth - 88.dp).coerceIn(260.dp, 400.dp)
    val expandedWidth = (availWidth - 20.dp).coerceAtMost(600.dp).coerceAtLeast(collapsedWidth)
    val fullScreenWidth = availWidth.coerceAtMost(680.dp).coerceAtLeast(expandedWidth)
    return MorphGeometry(
        availHeight = availHeight,
        safePanelAvailHeight = safePanelAvailHeight,
        collapsedWidth = collapsedWidth,
        expandedWidth = expandedWidth,
        fullScreenWidth = fullScreenWidth,
    )
}

/**
 * Last non-null sheet of the morph stack, for the collapsing animation.
 */
private data class MorphLastSheet(
    val sheet: MorphSheet,
    val depth: Int,
)

/**
 * Last non-null sheet of the morph stack, for the collapsing animation.
 */
@Composable
private fun rememberMorphLastSheet(currentTop: MorphSheet?, stackDepth: Int): MorphLastSheet {
    var lastNonNullSheet by remember { mutableStateOf<MorphSheet>(MorphSheet.Menu) }
    var lastNonNullDepth by remember { mutableIntStateOf(1) }
    SideEffect {
        if (currentTop != null) {
            lastNonNullSheet = currentTop
            lastNonNullDepth = stackDepth
        }
    }
    return MorphLastSheet(sheet = lastNonNullSheet, depth = lastNonNullDepth)
}

/**
 * Transition scopes of the morphing navbar pill.
 */
private data class MorphTransitionScopes(
    val sharedTransitionScope: SharedTransitionScope,
    val animatedVisibilityScope: AnimatedVisibilityScope,
    val boundsTransform: BoundsTransform,
)

/**
 * State of the collapsed morph pill.
 */
private data class CollapsedMorphPillState(
    val collapsedWidth: Dp,
    val morphRunning: Boolean,
    val tabCount: Int,
    val bottomIsHistory: Boolean,
    val enabled: Boolean,
)

/**
 * Actions of the collapsed morph pill.
 */
private data class CollapsedMorphPillActions(
    val navActions: CollapsedNavActions,
    val tabsActions: TabsButtonActions,
)

/**
 * Surface modifier of the collapsed morph pill.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun collapsedPillSurfaceModifier(scopes: MorphTransitionScopes, state: CollapsedMorphPillState): Modifier =
    with(scopes.sharedTransitionScope) {
        Modifier
            .sharedElement(
                sharedContentState = rememberSharedContentState(key = PillSharedElementKey.Container),
                animatedVisibilityScope = scopes.animatedVisibilityScope,
                boundsTransform = scopes.boundsTransform,
            ).graphicsLayer {
                compositingStrategy = CompositingStrategy.Auto
            }.width(state.collapsedWidth)
            .height(64.dp)
            .clip(RoundedCornerShape(999.dp))
            .testTag("morphing_navbar_pill")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { /* consume clicks on pill */ }
    }

/**
 * Background color of the collapsed morph pill.
 */
@Composable
private fun collapsedPillSurfaceColor(): Color =
    if (LocalFrostedBackdropState.current?.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.GlassMenu
    }

/**
 * Frosted backdrop of the collapsed morph pill.
 */
@Composable
private fun BoxScope.CollapsedPillBackdrop(morphRunning: Boolean) {
    FrostedGlassBackdrop(
        tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
        blurRadius = 26.dp,
        noiseAlpha = 0.015f,
        blurEnabled = !morphRunning,
        modifier = Modifier.matchParentSize().zIndex(1f),
    )
}

/**
 * Surface content of the collapsed morph pill: backdrop plus the navbar row.
 */
@Composable
private fun CollapsedMorphPillSurfaceContent(
    scopes: MorphTransitionScopes,
    state: CollapsedMorphPillState,
    actions: CollapsedMorphPillActions,
) {
    Box(contentAlignment = Alignment.Center) {
        CollapsedPillBackdrop(morphRunning = state.morphRunning)
        CollapsedNavbarPillRow(
            tabCount = state.tabCount,
            navActions = actions.navActions,
            tabsActions = actions.tabsActions,
            bottomIsHistory = state.bottomIsHistory,
            enabled = state.enabled,
            modifier = Modifier.zIndex(2f).fillMaxWidth(),
        )
    }
}

/**
 * Collapsed morph pill: the navbar pill shown when no sheet is open.
 */
@Composable
private fun CollapsedMorphPill(
    scopes: MorphTransitionScopes,
    state: CollapsedMorphPillState,
    actions: CollapsedMorphPillActions,
) {
    Box(modifier = Modifier.fillMaxSize().padding(bottom = 16.dp), contentAlignment = Alignment.BottomCenter) {
        with(scopes.sharedTransitionScope) {
            Surface(
                modifier = collapsedPillSurfaceModifier(scopes = scopes, state = state),
                shape = RoundedCornerShape(999.dp),
                color = collapsedPillSurfaceColor(),
                border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                shadowElevation = 10.dp,
            ) {
                CollapsedMorphPillSurfaceContent(scopes = scopes, state = state, actions = actions)
            }
        }
    }
}

/**
 * Content transform of a root-tab switch inside the pill.
 */
private fun morphRootSwitchTransform(motionScheme: MotionScheme): ContentTransform =
    (
        fadeIn(motionScheme.fastEffectsSpec()) +
            scaleIn(initialScale = 0.985f, animationSpec = motionScheme.fastSpatialSpec())
    ) togetherWith
        fadeOut(motionScheme.fastEffectsSpec())

/**
 * Content transform of pushing a submenu sheet.
 */
private fun morphSubmenuPushTransform(motionScheme: MotionScheme): ContentTransform =
    (
        slideInVertically(
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            scaleOut(targetScale = 0.96f, animationSpec = motionScheme.fastSpatialSpec()) +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Content transform of popping back to a parent sheet.
 */
private fun morphSubmenuPopTransform(motionScheme: MotionScheme): ContentTransform =
    (
        scaleIn(
            initialScale = 0.96f,
            animationSpec = motionScheme.defaultSpatialSpec(),
        ) +
            fadeIn(motionScheme.fastEffectsSpec())
    ) togetherWith
        (
            slideOutVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
            ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } +
                fadeOut(motionScheme.fastEffectsSpec())
        )

/**
 * Transition spec of the submenu AnimatedContent inside the pill.
 */
private fun morphSubmenuTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Pair<MorphSheet, Int>>.() -> ContentTransform =
    {
        val isRootSwitch =
            initialState.first.isRootDockTab &&
                targetState.first.isRootDockTab &&
                initialState.second == targetState.second
        when {
            isRootSwitch -> morphRootSwitchTransform(motionScheme)
            targetState.second >= initialState.second -> morphSubmenuPushTransform(motionScheme)
            else -> morphSubmenuPopTransform(motionScheme)
        }
    }

/**
 * Transition spec of the expand/collapse AnimatedContent of the pill.
 */
private fun morphExpandCollapseTransitionSpec(
    motionScheme: MotionScheme,
): AnimatedContentTransitionScope<Boolean>.() -> ContentTransform =
    {
        if (targetState) {
            fadeIn(motionScheme.fastEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec())
        } else {
            // Collapsing sheet -> pill: keep entering pill opaque immediately
            // so SharedElement morph never dips alpha or flickers
            androidx.compose.animation.EnterTransition.None togetherWith
                androidx.compose.animation.ExitTransition.None
        }
    }

/**
 * Data of the sheet content inside the pill.
 */
private data class MorphSheetContentState(
    val tabs: List<BrowserTab> = emptyList(),
    val activeTab: BrowserTab? = null,
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val settings: NoxSettings = NoxSettings(),
    val dnsTestState: DnsTestState = DnsTestState(),
    val cacheSizeMb: Double = 0.0,
    val isIncognitoNext: Boolean = false,
    val stackDepth: Int = 1,
    val showSettingsBack: Boolean = false,
)

/**
 * Actions of the sheet content inside the pill.
 */
private data class MorphSheetContentActions(
    val onBack: () -> Unit = {},
    val onCollapseAll: () -> Unit = {},
    val onPushMorph: (MorphSheet) -> Unit = {},
    val onPopMorph: () -> Unit = {},
    val onSelectTab: (Long) -> Unit = {},
    val onCloseTab: (Long) -> Unit = {},
    val onNewTab: () -> Unit = {},
    val onReloadActive: () -> Unit = {},
    val onMenuItemClick: (String) -> Unit = {},
    val onReorderMenuItems: (List<String>) -> Unit = {},
    val onOpenUserAgent: () -> Unit = {},
    val onClearCache: () -> Unit = {},
    val onOpenClearData: () -> Unit = {},
    val onOpenSiteConfig: () -> Unit = {},
    val onOpenPasswordManager: () -> Unit = {},
    val onToggleNightMode: () -> Unit = {},
    val onToggleFollowSystemDark: () -> Unit = {},
    val onToggleShowImages: () -> Unit = {},
    val onToggleSearchSuggestions: () -> Unit = {},
    val onOpenReaderMode: () -> Unit = {},
    val onOpenToolbars: () -> Unit = {},
    val onOpenCustomization: () -> Unit = {},
    val onOpenCustomizeMenu: () -> Unit = {},
    val onOpenCustomizeContext: () -> Unit = {},
    val onOpenHomepage: () -> Unit = {},
    val onOpenSearchEngine: () -> Unit = {},
    val onOpenDownloadManager: () -> Unit = {},
    val onOpenDownloadLocation: () -> Unit = {},
    val onOpenVideoPlayer: () -> Unit = {},
    val onToggleUndoCloseTab: () -> Unit = {},
    val onToggleClearOnExit: () -> Unit = {},
    val onOpenPrivacy: () -> Unit = {},
    val onOpenAdvanced: () -> Unit = {},
    val onOpenProxy: () -> Unit = {},
    val onOpenDns: () -> Unit = {},
    val onOpenLanguage: () -> Unit = {},
    val onOpenOrientation: () -> Unit = {},
    val onOpenFont: () -> Unit = {},
    val onOpenTheme: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onOpenUrlFromData: (String, String) -> Unit = { _, _ -> },
    val onDeleteBookmark: (Long) -> Unit = {},
    val onImportBookmarksUri: (Uri) -> Unit = {},
    val onExportBookmarksUri: (Uri) -> Unit = {},
    val onDeleteHistoryItem: (Long) -> Unit = {},
    val onClearAllHistory: () -> Unit = {},
    val onOpenDownloadFile: (DownloadEntity) -> Unit = {},
    val onFindInPage: () -> Unit = {},
    val onViewSource: () -> Unit = {},
    val onReaderMode: () -> Unit = {},
    val onConfirmClearData: (ClearDataSelection) -> Unit = {},
    val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = {},
    val onToggleReaderConfirm: () -> Unit = {},
    val onSelectReaderTheme: (ReaderTheme) -> Unit = {},
    val onReaderTextSizeChange: (Int) -> Unit = {},
    val onUpdateSettings: ((NoxSettings) -> NoxSettings) -> Unit = {},
    val onToggleAdvanced: (String) -> Unit = {},
    val onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit = {},
    val onToggleCustomizeMenuItem: (String) -> Unit = {},
    val onMoveCustomizeMenuItem: (String, Boolean) -> Unit = { _, _ -> },
    val onResetCustomizeMenuItems: () -> Unit = {},
    val onToggleContextMenuItem: (String) -> Unit = {},
    val onResetContextMenuItems: () -> Unit = {},
    val onApplyProxy: (Boolean, String, Int) -> Unit = { _, _, _ -> },
    val onApplyDns: (DnsProviderMode, String) -> Unit = { _, _ -> },
    val onTestDns: (String, DnsProviderMode, String) -> Unit = { _, _, _ -> },
    val onToastMessage: (String) -> Unit = {},
    val onConfirmPadam: () -> Unit = {},
    val onConfirmClearOnExit: (ClearDataSelection) -> Unit = {},
    val onPickUserAgent: (String) -> Unit = {},
    val onOpenCustomUserAgent: () -> Unit = {},
    val onSaveCustomUserAgent: (String) -> Unit = {},
    val onPickSearchEngine: (String) -> Unit = {},
    val onOpenCustomSearchEngine: () -> Unit = {},
    val onSaveCustomSearchEngine: (String, String, String) -> Unit = { _, _, _ -> },
    val onPickHomepage: (String) -> Unit = {},
    val onSaveCustomHomepageUrl: (String) -> Unit = {},
    val onPickDownloadManager: (String) -> Unit = {},
    val onPickDownloadLocation: (String) -> Unit = {},
    val onPickVideoPlayer: (String) -> Unit = {},
    val onPickAdBlock: (String) -> Unit = {},
    val onPickTextSize: (Int) -> Unit = {},
    val onPickOrientation: (String) -> Unit = {},
    val onPickLanguage: (String) -> Unit = {},
    val onPickFont: (String) -> Unit = {},
    val onToggleAutoHide: () -> Unit = {},
    val onToggleTabBar: () -> Unit = {},
    val onCycleUrlFieldContent: () -> Unit = {},
    val onToggleColorMode: () -> Unit = {},
    val onToggleDnt: () -> Unit = {},
    val onToggleWebRtc: () -> Unit = {},
    val onToggleDoNotSell: () -> Unit = {},
    val onToggleOfferToSave: () -> Unit = {},
    val onSelectFontFamily: (String) -> Unit = {},
    val onUiFontScaleChange: (Int) -> Unit = {},
    val onWebpageTextSizeChange: (Int) -> Unit = {},
    val onToggleDynamicColor: () -> Unit = {},
    val onToggleBlurEffect: () -> Unit = {},
)

/**
 * Tab switcher sheet content.
 */
@Composable
private fun MorphSheetTabsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    TabSwitcherPanelContent(
        tabs = state.tabs,
        activeTabId = state.activeTab?.id,
        onSelectTab = actions.onSelectTab,
        onCloseTab = actions.onCloseTab,
        onNewTab = actions.onNewTab,
        onReloadActive = actions.onReloadActive,
        onDone = actions.onCollapseAll,
    )
}

/**
 * Menu sheet content.
 */
@Composable
private fun MorphSheetMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    MenuPanelContent(
        settings = state.settings,
        isDesktopActive = state.activeTab?.isDesktopSite == true,
        isIncognitoNext = state.isIncognitoNext,
        onMenuItemClick = actions.onMenuItemClick,
        onReorderMenuItems = actions.onReorderMenuItems,
        onCustomizeMenu = actions.onOpenCustomizeMenu,
    )
}

/**
 * Preference callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withPreferenceCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenTheme = actions.onOpenTheme,
        onToggleFollowSystemDark = actions.onToggleFollowSystemDark,
        onToggleShowImages = actions.onToggleShowImages,
        onToggleSearchSuggestions = actions.onToggleSearchSuggestions,
        onToggleUndoCloseTab = actions.onToggleUndoCloseTab,
    )

/**
 * Storage callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withStorageCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onClearCache = actions.onClearCache,
        onOpenClearData = actions.onOpenClearData,
        onOpenPrivacy = actions.onOpenPrivacy,
        onOpenPasswordManager = actions.onOpenPasswordManager,
        onToggleClearOnExit = actions.onToggleClearOnExit,
    )

/**
 * Browser callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withBrowserCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenSearchEngine = actions.onOpenSearchEngine,
        onOpenHomepage = actions.onOpenHomepage,
        onOpenUserAgent = actions.onOpenUserAgent,
        onOpenSiteConfig = actions.onOpenSiteConfig,
        onOpenReaderMode = actions.onOpenReaderMode,
    )

/**
 * Interface callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withInterfaceCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenToolbars = actions.onOpenToolbars,
        onOpenCustomization = actions.onOpenCustomization,
        onOpenCustomizeMenu = actions.onOpenCustomizeMenu,
        onOpenCustomizeContext = actions.onOpenCustomizeContext,
    )

/**
 * System callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withSystemCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenDownloadManager = actions.onOpenDownloadManager,
        onOpenDownloadLocation = actions.onOpenDownloadLocation,
        onOpenVideoPlayer = actions.onOpenVideoPlayer,
        onOpenDns = actions.onOpenDns,
        onOpenProxy = actions.onOpenProxy,
    )

/**
 * More system callbacks of the settings screen actions.
 */
private fun SettingsScreenActions.withSystemMoreCallbacks(actions: MorphSheetContentActions): SettingsScreenActions =
    copy(
        onOpenAdvanced = actions.onOpenAdvanced,
        onOpenLanguage = actions.onOpenLanguage,
        onOpenOrientation = actions.onOpenOrientation,
        onOpenFont = actions.onOpenFont,
        onOpenAbout = actions.onOpenAbout,
    )

/**
 * Settings screen actions of a morph sheet, grouped from the sheet content actions.
 */
private fun morphSheetSettingsActions(actions: MorphSheetContentActions): SettingsScreenActions =
    SettingsScreenActions()
        .withPreferenceCallbacks(actions = actions)
        .withStorageCallbacks(actions = actions)
        .withBrowserCallbacks(actions = actions)
        .withInterfaceCallbacks(actions = actions)
        .withSystemCallbacks(actions = actions)
        .withSystemMoreCallbacks(actions = actions)

/**
 * Settings sheet content.
 */
@Composable
private fun MorphSheetSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    SettingsPanelContent(
        state = SettingsScreenState(settings = state.settings, cacheSizeMb = state.cacheSizeMb),
        actions = morphSheetSettingsActions(actions = actions),
        showBackButton = state.showSettingsBack,
        onBack = actions.onPopMorph,
    )
}

/**
 * Tools sheet content.
 */
@Composable
private fun MorphSheetToolsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ToolsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onFindInPage = actions.onFindInPage,
        onViewSource = actions.onViewSource,
        onReaderMode = actions.onReaderMode,
        onToggleShowImages = actions.onToggleShowImages,
        onOpenUserAgent = actions.onOpenUserAgent,
        onOpenSiteConfig = actions.onOpenSiteConfig,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Bookmarks sheet content.
 */
@Composable
private fun MorphSheetBookmarksContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    BookmarksScreen(
        bookmarks = state.bookmarks,
        onBack = actions.onPopMorph,
        onOpenBookmark = actions.onOpenUrlFromData,
        onDeleteBookmark = actions.onDeleteBookmark,
        onImportUri = actions.onImportBookmarksUri,
        onExportUri = actions.onExportBookmarksUri,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * History sheet content.
 */
@Composable
private fun MorphSheetHistoryContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    HistoryScreen(
        history = state.history,
        onBack = actions.onPopMorph,
        onOpenHistory = actions.onOpenUrlFromData,
        onDeleteHistoryItem = actions.onDeleteHistoryItem,
        onClearAllHistory = actions.onClearAllHistory,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Downloads sheet content.
 */
@Composable
private fun MorphSheetDownloadsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    DownloadsScreen(
        downloads = state.downloads,
        settings = state.settings,
        onBack = actions.onPopMorph,
        onDownloadClick = actions.onOpenDownloadFile,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Saved pages sheet content.
 */
@Composable
private fun MorphSheetSavedPagesContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    SavedPagesScreen(
        savedPages = ext.state.savedPages,
        onBack = actions.onPopMorph,
        onOpenSavedPage = ext.actions.onOpenSavedPageFile,
        onDeleteSavedPage = ext.actions.onDeleteSavedPage,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Resource sniffer sheet content.
 */
@Composable
private fun MorphSheetResourceSnifferContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    ResourceSnifferScreen(
        resources = ext.state.sniffedResources,
        onBack = actions.onPopMorph,
        onRescan = ext.actions.onRescanSniffer,
        onCopyUrl = { url -> ext.actions.onCopyText("URL media", url) },
        onDownloadResource = ext.actions.onDownloadSniffed,
        onPlayExternal = ext.actions.onPlaySniffedExternal,
        onClear = ext.actions.onClearSniffer,
        showPopupButton = state.settings.advanced.showSnifferButton,
        onToggleShowPopupButton = ext.actions.onToggleShowSnifferButton,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Network log sheet content.
 */
@Composable
private fun MorphSheetNetworkLogContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    NetworkLogScreen(
        entries = ext.state.networkLogs,
        onBack = actions.onPopMorph,
        onCopyUrl = { url -> ext.actions.onCopyText("URL", url) },
        onBlockDomain = ext.actions.onBlockDomainFromLog,
        onClear = ext.actions.onClearNetworkLog,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * State of the ad blocking screen of a morph sheet.
 */
@Composable
private fun morphAdBlockingScreenState(state: MorphSheetContentState): AdBlockingScreenState {
    val ext = LocalExtendedFeatures.current
    return AdBlockingScreenState(
        settings = state.settings,
        subscriptions = ext.state.adFilterSubscriptions,
        blockedSessionCount = ext.state.blockedSessionCount,
        activeTabBlockedCount = ext.state.activeTabBlockedCount,
        totalAdsBlocked = ext.state.totalAdsBlocked,
        activeRuleCount = ext.state.activeAdRuleCount,
        isUpdatingFilters = ext.state.isUpdatingFilters,
        inSheet = true,
    )
}

/**
 * Actions of the ad blocking screen of a morph sheet.
 */
@Composable
private fun morphAdBlockingScreenActions(actions: MorphSheetContentActions): AdBlockingScreenActions {
    val ext = LocalExtendedFeatures.current
    return AdBlockingScreenActions(
        onBack = actions.onPopMorph,
        onToggleEnabled = ext.actions.onToggleAdBlocking,
        onToggleBuiltin = ext.actions.onToggleBuiltinAdFilters,
        onAddCustomFilter = ext.actions.onAddCustomAdFilter,
        onRemoveCustomFilter = ext.actions.onRemoveCustomAdFilter,
        onRemoveCosmeticSelector = ext.actions.onRemoveCosmeticSelector,
        onAddSubscription = ext.actions.onAddAdSubscription,
        onToggleSubscription = ext.actions.onToggleAdSubscription,
        onDeleteSubscription = ext.actions.onDeleteAdSubscription,
        onUpdateAllSubscriptions = ext.actions.onUpdateAllAdSubscriptions,
        onStartMarkAsAd = ext.actions.onStartMarkAsAd,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Ad blocking sheet content.
 */
@Composable
private fun MorphSheetAdBlockingContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    AdBlockingScreen(
        state = morphAdBlockingScreenState(state = state),
        actions = morphAdBlockingScreenActions(actions = actions),
    )
}

/**
 * Scripts sheet content.
 */
@Composable
private fun MorphSheetScriptsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    ScriptsScreen(
        settings = state.settings,
        scripts = ext.state.userScripts,
        isUpdatingScripts = ext.state.isUpdatingScripts,
        onBack = actions.onPopMorph,
        onToggleScriptsEnabled = ext.actions.onToggleScriptsEnabled,
        onCycleUpdateInterval = ext.actions.onCycleScriptsUpdateInterval,
        onUpdateAllScripts = ext.actions.onUpdateAllScripts,
        onSaveScript = ext.actions.onSaveUserScript,
        onToggleScript = ext.actions.onToggleUserScript,
        onDeleteScript = ext.actions.onDeleteUserScript,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * WebDAV sync sheet content.
 */
@Composable
private fun MorphSheetWebDavSyncContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    val ext = LocalExtendedFeatures.current
    WebDavSyncScreen(
        settings = state.settings,
        isSyncing = ext.state.isSyncingWebDav,
        onBack = actions.onPopMorph,
        onSaveWebDavConfig = ext.actions.onSaveWebDavConfig,
        onUploadSync = ext.actions.onUploadWebDavSync,
        onDownloadSync = ext.actions.onDownloadWebDavSync,
        onExportFullDataUri = ext.actions.onExportFullBackup,
        onImportFullDataUri = ext.actions.onImportFullBackup,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Clear data sheet content.
 */
@Composable
private fun MorphSheetClearDataContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ClearDataScreen(
        initialSelection = state.settings.clearDataSelection,
        onBack = actions.onPopMorph,
        onConfirmClear = actions.onConfirmClearData,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Site config sheet content.
 */
@Composable
private fun MorphSheetSiteConfigContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    SiteConfigScreen(
        siteConfig = state.settings.siteConfig,
        userAgentName = state.settings.userAgentName,
        onBack = actions.onPopMorph,
        onOpenUserAgent = actions.onOpenUserAgent,
        onUpdateSiteConfig = actions.onUpdateSiteConfig,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Reader mode sheet content.
 */
@Composable
private fun MorphSheetReaderModeContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ReaderModeScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleConfirm = actions.onToggleReaderConfirm,
        onSelectTheme = actions.onSelectReaderTheme,
        onTextSizeChange = actions.onReaderTextSizeChange,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Toolbars sheet content.
 */
@Composable
private fun MorphSheetToolbarsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ToolbarsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleAutoHide = actions.onToggleAutoHide,
        onToggleTabBar = actions.onToggleTabBar,
        onCycleUrlFieldContent = actions.onCycleUrlFieldContent,
        onToggleColorMode = actions.onToggleColorMode,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Privacy sheet content.
 */
@Composable
private fun MorphSheetPrivacyContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    PrivacyScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleDnt = actions.onToggleDnt,
        onToggleWebRtc = actions.onToggleWebRtc,
        onToggleDoNotSell = actions.onToggleDoNotSell,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Advanced sheet content.
 */
@Composable
private fun MorphSheetAdvancedContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    AdvancedScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggle = actions.onToggleAdvanced,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Password manager sheet content.
 */
@Composable
private fun MorphSheetPasswordManagerContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    PasswordManagerScreen(
        offerToSave = state.settings.offerToSavePasswords,
        onBack = actions.onPopMorph,
        onToggleOfferToSave = actions.onToggleOfferToSave,
        neverSaveDomains = state.settings.neverSavePasswordDomains,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Customization sheet content.
 */
@Composable
private fun MorphSheetCustomizationContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizationScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onUpdateCustomization = actions.onUpdateCustomization,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Customize menu sheet content.
 */
@Composable
private fun MorphSheetCustomizeMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizeMenuScreen(
        activeItems = state.settings.activeMenuItems,
        onBack = actions.onPopMorph,
        onToggleItem = actions.onToggleCustomizeMenuItem,
        onMoveItem = actions.onMoveCustomizeMenuItem,
        onReset = actions.onResetCustomizeMenuItems,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Customize context menu sheet content.
 */
@Composable
private fun MorphSheetCustomizeContextMenuContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    CustomizeContextMenuScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleItem = actions.onToggleContextMenuItem,
        onReset = actions.onResetContextMenuItems,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Proxy settings sheet content.
 */
@Composable
private fun MorphSheetProxySettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ProxySettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onApplyProxy = actions.onApplyProxy,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * DNS settings sheet content.
 */
@Composable
private fun MorphSheetDnsSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    DnsSettingsScreen(
        settings = state.settings,
        dnsTestState = state.dnsTestState,
        onBack = actions.onPopMorph,
        onApplyDns = actions.onApplyDns,
        onTestDns = actions.onTestDns,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Font settings sheet content.
 */
@Composable
private fun MorphSheetFontSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    FontSettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onSelectFontFamily = actions.onSelectFontFamily,
        onUiFontScaleChange = actions.onUiFontScaleChange,
        onWebpageTextSizeChange = actions.onWebpageTextSizeChange,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Theme settings sheet content.
 */
@Composable
private fun MorphSheetThemeSettingsContent(state: MorphSheetContentState, actions: MorphSheetContentActions) {
    ThemeSettingsScreen(
        settings = state.settings,
        onBack = actions.onPopMorph,
        onToggleNightMode = actions.onToggleNightMode,
        onToggleDynamicColor = actions.onToggleDynamicColor,
        onToggleBlurEffect = actions.onToggleBlurEffect,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * About sheet content.
 */
@Composable
private fun MorphSheetAboutContent(actions: MorphSheetContentActions) {
    AboutScreen(
        onBack = actions.onPopMorph,
        inSheet = true,
        onCloseSheet = actions.onCollapseAll,
    )
}

/**
 * Header of a picker sheet.
 */
@Composable
private fun MorphSheetPickerHeader(
    sheet: NoxSheet,
    stackDepth: Int,
    onPopMorph: () -> Unit,
    onCollapseAll: () -> Unit,
) {
    NoxSheetPanelHeader(
        title = sheet.title,
        subtitle = sheet.subtitle,
        onBack =
            if (stackDepth > 1) {
                onPopMorph
            } else {
                null
            },
        onClose =
            if (stackDepth > 1) {
                onCollapseAll
            } else {
                onPopMorph
            },
    )
}

/**
 * Body of a picker sheet.
 */
@Composable
private fun ColumnScope.MorphSheetPickerBody(
    sheet: NoxSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
): Unit =
    NoxSheetContentBody(
        sheet = sheet,
        initialClearSelection = state.settings.clearDataSelection,
        onDismissTop = actions.onPopMorph,
        onConfirmPadam = actions.onConfirmPadam,
        onConfirmClearOnExit = actions.onConfirmClearOnExit,
        onPickUserAgent = actions.onPickUserAgent,
        onOpenCustomUserAgent = actions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = actions.onSaveCustomUserAgent,
        onPickSearchEngine = actions.onPickSearchEngine,
        onOpenCustomSearchEngine = actions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = actions.onSaveCustomSearchEngine,
        onPickHomepage = actions.onPickHomepage,
        onSaveCustomHomepageUrl = actions.onSaveCustomHomepageUrl,
        onPickDownloadManager = actions.onPickDownloadManager,
        onPickDownloadLocation = actions.onPickDownloadLocation,
        onPickVideoPlayer = actions.onPickVideoPlayer,
        onPickAdBlock = actions.onPickAdBlock,
        onPickTextSize = actions.onPickTextSize,
        onPickOrientation = actions.onPickOrientation,
        onPickLanguage = actions.onPickLanguage,
        onPickFont = actions.onPickFont,
    )

/**
 * Picker sheet content.
 */
@Composable
private fun MorphSheetPickerContent(
    sheet: NoxSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MorphSheetPickerHeader(
            sheet = sheet,
            stackDepth = state.stackDepth,
            onPopMorph = actions.onPopMorph,
            onCollapseAll = actions.onCollapseAll,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            MorphSheetPickerBody(sheet = sheet, state = state, actions = actions)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Core sheet content: tabs, menu, settings, tools, bookmarks.
 */
@Composable
private fun MorphSheetCoreContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Tabs -> {
            MorphSheetTabsContent(state = state, actions = actions)
        }

        MorphSheet.Menu -> {
            MorphSheetMenuContent(state = state, actions = actions)
        }

        MorphSheet.Settings -> {
            MorphSheetSettingsContent(state = state, actions = actions)
        }

        MorphSheet.Tools -> {
            MorphSheetToolsContent(state = state, actions = actions)
        }

        MorphSheet.Bookmarks -> {
            MorphSheetBookmarksContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Data sheet content: history, downloads, saved pages, sniffer, network log.
 */
@Composable
private fun MorphSheetDataContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.History -> {
            MorphSheetHistoryContent(state = state, actions = actions)
        }

        MorphSheet.Downloads -> {
            MorphSheetDownloadsContent(state = state, actions = actions)
        }

        MorphSheet.SavedPages -> {
            MorphSheetSavedPagesContent(state = state, actions = actions)
        }

        MorphSheet.ResourceSniffer -> {
            MorphSheetResourceSnifferContent(state = state, actions = actions)
        }

        MorphSheet.NetworkLog -> {
            MorphSheetNetworkLogContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Blocking sheet content: ad blocking, scripts, sync, clear data, site config.
 */
@Composable
private fun MorphSheetBlockingContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.AdBlocking -> {
            MorphSheetAdBlockingContent(state = state, actions = actions)
        }

        MorphSheet.Scripts -> {
            MorphSheetScriptsContent(state = state, actions = actions)
        }

        MorphSheet.WebDavSync -> {
            MorphSheetWebDavSyncContent(state = state, actions = actions)
        }

        MorphSheet.ClearData -> {
            MorphSheetClearDataContent(state = state, actions = actions)
        }

        MorphSheet.SiteConfig -> {
            MorphSheetSiteConfigContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Preference sheet content: reader mode, toolbars, privacy, advanced, passwords.
 */
@Composable
private fun MorphSheetPrefsContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.ReaderMode -> {
            MorphSheetReaderModeContent(state = state, actions = actions)
        }

        MorphSheet.Toolbars -> {
            MorphSheetToolbarsContent(state = state, actions = actions)
        }

        MorphSheet.Privacy -> {
            MorphSheetPrivacyContent(state = state, actions = actions)
        }

        MorphSheet.Advanced -> {
            MorphSheetAdvancedContent(state = state, actions = actions)
        }

        MorphSheet.PasswordManager -> {
            MorphSheetPasswordManagerContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Customization sheet content: customization, menus, proxy, DNS.
 */
@Composable
private fun MorphSheetCustomizeContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Customization -> {
            MorphSheetCustomizationContent(state = state, actions = actions)
        }

        MorphSheet.CustomizeMenu -> {
            MorphSheetCustomizeMenuContent(state = state, actions = actions)
        }

        MorphSheet.CustomizeContextMenu -> {
            MorphSheetCustomizeContextMenuContent(state = state, actions = actions)
        }

        MorphSheet.ProxySettings -> {
            MorphSheetProxySettingsContent(state = state, actions = actions)
        }

        MorphSheet.DnsSettings -> {
            MorphSheetDnsSettingsContent(state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Theme sheet content: font, theme, about, picker.
 */
@Composable
private fun MorphSheetThemeContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.FontSettings -> {
            MorphSheetFontSettingsContent(state = state, actions = actions)
        }

        MorphSheet.ThemeSettings -> {
            MorphSheetThemeSettingsContent(state = state, actions = actions)
        }

        MorphSheet.About -> {
            MorphSheetAboutContent(actions = actions)
        }

        is MorphSheet.Picker -> {
            MorphSheetPickerContent(sheet = targetSheet.sheet, state = state, actions = actions)
        }

        else -> {}
    }
}

/**
 * Sheet content inside the pill, dispatched by sheet type.
 */
@Composable
private fun MorphSheetContent(
    targetSheet: MorphSheet,
    state: MorphSheetContentState,
    actions: MorphSheetContentActions,
) {
    when (targetSheet) {
        MorphSheet.Tabs, MorphSheet.Menu, MorphSheet.Settings, MorphSheet.Tools, MorphSheet.Bookmarks,
        -> MorphSheetCoreContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.History, MorphSheet.Downloads, MorphSheet.SavedPages,
        MorphSheet.ResourceSniffer, MorphSheet.NetworkLog,
        -> MorphSheetDataContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.AdBlocking, MorphSheet.Scripts, MorphSheet.WebDavSync,
        MorphSheet.ClearData, MorphSheet.SiteConfig,
        -> MorphSheetBlockingContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.ReaderMode, MorphSheet.Toolbars, MorphSheet.Privacy, MorphSheet.Advanced,
        MorphSheet.PasswordManager,
        -> MorphSheetPrefsContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.Customization, MorphSheet.CustomizeMenu, MorphSheet.CustomizeContextMenu,
        MorphSheet.ProxySettings, MorphSheet.DnsSettings,
        -> MorphSheetCustomizeContent(targetSheet = targetSheet, state = state, actions = actions)

        MorphSheet.FontSettings, MorphSheet.ThemeSettings, MorphSheet.About, is MorphSheet.Picker,
        -> MorphSheetThemeContent(targetSheet = targetSheet, state = state, actions = actions)
    }
}

/**
 * Top of the morph stack of the navbar pill overlay: current sheet, expansion, and depth.
 */
private data class MorphOverlayTopState(
    val currentTop: MorphSheet?,
    val isExpanded: Boolean,
    val stackDepth: Int,
    val visible: Boolean,
)

/**
 * Top of the morph stack: the PageInfo picker sheet never becomes the current top.
 */
private fun morphOverlayTopState(morphStack: List<MorphSheet>, visible: Boolean): MorphOverlayTopState {
    val rawTop = morphStack.lastOrNull()
    val currentTop =
        if ((rawTop as? MorphSheet.Picker)?.sheet is NoxSheet.PageInfoSheet) {
            null
        } else {
            rawTop
        }
    val stackDepth = morphStack.size
    val isExpanded = visible && currentTop != null
    return MorphOverlayTopState(
        currentTop = currentTop,
        isExpanded = isExpanded,
        stackDepth = stackDepth,
        visible = visible,
    )
}

/**
 * Focus effect of the navbar pill overlay: clear focus when the top sheet changes.
 */
@Composable
private fun MorphOverlayFocusEffect(currentTop: MorphSheet?) {
    val focusManager = LocalFocusManager.current
    val lastFocusedStackKey = remember { arrayOf<Any?>(null) }
    SideEffect {
        val key = currentTop?.stackKey
        if (key != null && key != lastFocusedStackKey[0]) {
            focusManager.clearFocus()
        }
        lastFocusedStackKey[0] = key
    }
}

/**
 * Bounds transform of the navbar pill overlay from the theme motion scheme.
 */
@Composable
private fun morphBoundsTransform(motionScheme: MotionScheme): BoundsTransform =
    remember(motionScheme) {
        BoundsTransform { _, _ -> motionScheme.fastSpatialSpec() }
    }

/**
 * Predictive back handler of the navbar pill overlay: pops the top sheet on back.
 * Returns a provider of the current back progress.
 */
@Composable
private fun MorphPredictiveBackHandler(isExpanded: Boolean, onPopMorph: () -> Unit): () -> Float {
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = isExpanded) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            onPopMorph()
        } catch (e: kotlinx.coroutines.CancellationException) {
            predictiveBackProgress = 0f
            throw e
        }
    }
    return { predictiveBackProgress }
}

/**
 * Sheet displayed by the navbar pill overlay: the current top, or the last sheet while collapsing.
 */
private fun morphDisplayedSheet(topState: MorphOverlayTopState, lastSheet: MorphLastSheet): MorphSheet =
    topState.currentTop ?: lastSheet.sheet

/**
 * Depth of the sheet displayed by the navbar pill overlay.
 */
private fun morphDisplayedDepth(topState: MorphOverlayTopState, lastSheet: MorphLastSheet): Int =
    if (topState.currentTop != null) {
        topState.stackDepth
    } else {
        lastSheet.depth
    }

/**
 * Whether the displayed sheet shows a back button to Settings from the menu.
 */
private fun morphShowSettingsBack(displayedSheet: MorphSheet, morphStack: List<MorphSheet>): Boolean =
    displayedSheet == MorphSheet.Settings &&
        morphStack.dropLast(1).lastOrNull() == MorphSheet.Menu

/**
 * Next URL field content when cycling between domain and full URL.
 */
private fun nextUrlFieldContent(current: UrlFieldContent): UrlFieldContent =
    if (current == UrlFieldContent.DOMAIN) {
        UrlFieldContent.FULL_URL
    } else {
        UrlFieldContent.DOMAIN
    }

/**
 * Layout state of the navbar pill overlay: visibility, scrim, transform, and dock tab.
 */
private data class MorphPillLayoutState(
    val modifier: Modifier,
    val topState: MorphOverlayTopState,
    val scrimState: MorphScrimState,
    val pillBoundsTransform: BoundsTransform,
    val motionScheme: MotionScheme,
    val settings: NoxSettings,
    val tabCount: Int,
    val bottomIsHistory: Boolean,
)

/**
 * Layout content of the navbar pill overlay: sheet state, actions, and displayed sheet.
 */
private data class MorphPillLayoutContent(
    val sheetContentState: MorphSheetContentState,
    val sheetContentActions: MorphSheetContentActions,
    val displayedSheet: MorphSheet,
    val displayedDepth: Int,
    val showSettingsBack: Boolean,
)

/**
 * Layout callbacks of the navbar pill overlay: menu triggers, navigation, and back progress.
 */
private data class MorphPillLayoutCallbacks(
    val menuLowerToHalfTrigger: Int,
    val menuDismissTrigger: Int,
    val onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
    val onSelectMorphRoot: (MorphSheet) -> Unit,
    val onPopMorph: () -> Unit,
    val onCollapseAll: () -> Unit,
    val onBack: () -> Unit,
    val onForward: () -> Unit,
    val onHome: () -> Unit,
    val onNewTabLongPress: () -> Unit,
    val predictiveBackProgressProvider: () -> Float,
)

/**
 * Input of a morph pill branch: scopes, running state, layout state, content, and callbacks.
 */
private data class MorphPillBranchInput(
    val scopes: MorphTransitionScopes,
    val morphRunning: Boolean,
    val state: MorphPillLayoutState,
    val content: MorphPillLayoutContent,
    val callbacks: MorphPillLayoutCallbacks,
    val geometry: MorphGeometry,
)

/**
 * Layout of the navbar pill overlay: scrim behind the morphing pill stack.
 */
@Composable
private fun MorphPillLayout(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    Box(modifier = state.modifier.fillMaxSize()) {
        MorphPillScrim(state, callbacks)
        MorphPillAnimatedVisibility(state, content, callbacks)
    }
}

/**
 * Scrim of the navbar pill overlay.
 *
 * K-04: always composed as one opaque black Box; alpha is evaluated in the
 * Draw phase (the graphicsLayer lambda reads scrimAlpha and the dismiss
 * provider), so neither the fade nor a sheet drag recomposes this scope.
 * No `if (alpha > 0.01f)` gate: an alpha-0 Box with no clickable consumes
 * no input, exactly like the absent Box did.
 */
@Composable
private fun MorphPillScrim(state: MorphPillLayoutState, callbacks: MorphPillLayoutCallbacks) {
    MorphScrimBox(
        state =
            MorphScrimBoxState(
                scrimState = state.scrimState,
                isExpanded = state.topState.isExpanded,
                currentTop = state.topState.currentTop,
            ),
        actions = MorphScrimBoxActions(onCollapseAll = callbacks.onCollapseAll, onPopMorph = callbacks.onPopMorph),
    )
}

/**
 * Animated visibility of the navbar pill overlay: the pill slides in from the bottom.
 */
@Composable
private fun MorphPillAnimatedVisibility(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    AnimatedVisibility(
        visible = state.topState.visible,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .clipToBounds(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            MorphPillTransitionLayout(state, content, callbacks)
        }
    }
}

/**
 * Transition scopes of the navbar pill overlay from the shared transition layout.
 */
private fun morphTransitionScopes(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    boundsTransform: BoundsTransform,
): MorphTransitionScopes =
    MorphTransitionScopes(
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        boundsTransform = boundsTransform,
    )

/**
 * Shared transition of the navbar pill overlay: collapsed pill or expanded sheet.
 */
@Composable
private fun MorphPillTransitionLayout(
    state: MorphPillLayoutState,
    content: MorphPillLayoutContent,
    callbacks: MorphPillLayoutCallbacks,
) {
    val geometry = rememberMorphGeometry()
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.topState.currentTop != null,
            transitionSpec = morphExpandCollapseTransitionSpec(state.motionScheme),
            modifier = Modifier.fillMaxSize(),
            label = "morph_pill_expand_collapse",
        ) { expanded ->
            val sharedScope = this@SharedTransitionLayout
            val visibilityScope = this@AnimatedContent
            val scopes = morphTransitionScopes(sharedScope, visibilityScope, state.pillBoundsTransform)
            val morphRunning = this@AnimatedContent.transition.isRunning
            val all = MorphPillBranchInput(scopes, morphRunning, state, content, callbacks, geometry)
            if (!expanded) {
                MorphCollapsedBranch(all)
            } else {
                MorphExpandedBranch(all)
            }
        }
    }
}

/**
 * Back, forward, and home actions of the collapsed morph pill.
 */
private fun collapsedNavActions(all: MorphPillBranchInput): CollapsedNavActions =
    CollapsedNavActions(
        onBack = all.callbacks.onBack,
        onForward = all.callbacks.onForward,
        onHome = all.callbacks.onHome,
        onMenuClick = { all.callbacks.onSelectMorphRoot(MorphSheet.Menu) },
    )

/**
 * Tabs actions of the collapsed morph pill: sidebar, or history when the bottom button is history.
 */
@Composable
private fun collapsedTabsActions(all: MorphPillBranchInput): TabsButtonActions {
    val extActions = LocalExtendedFeatures.current.actions
    val bottomIsHistory = all.state.bottomIsHistory
    return TabsButtonActions(
        onTabsClick = {
            if (bottomIsHistory) {
                extActions.onOpenRightSidebarHistory()
            } else {
                extActions.onOpenRightSidebar(true)
            }
        },
        onTabsLongClick =
            if (bottomIsHistory) {
                ({})
            } else {
                all.callbacks.onNewTabLongPress
            },
    )
}

/**
 * State of the collapsed morph pill.
 */
private fun morphCollapsedPillState(all: MorphPillBranchInput): CollapsedMorphPillState =
    CollapsedMorphPillState(
        collapsedWidth = all.geometry.collapsedWidth,
        morphRunning = all.morphRunning,
        tabCount = all.state.tabCount,
        bottomIsHistory = all.state.bottomIsHistory,
        enabled = !all.state.topState.isExpanded,
    )

/**
 * Collapsed morph pill: the navbar pill shown when no sheet is open.
 *
 * K-01: while the morph transition runs, both branches are composed at once —
 * keep both blurs off and show the solid backing; blur returns once the
 * transition settles. `isRunning` is a boolean State: Composition only
 * invalidates when it flips, never per animation frame.
 */
@Composable
private fun MorphCollapsedBranch(all: MorphPillBranchInput) {
    val navActions = collapsedNavActions(all)
    val tabsActions = collapsedTabsActions(all)
    CollapsedMorphPill(
        scopes = all.scopes,
        state = morphCollapsedPillState(all),
        actions = CollapsedMorphPillActions(navActions = navActions, tabsActions = tabsActions),
    )
}

/**
 * Submenu content of an expanded morph pill sheet.
 */
@Composable
private fun MorphSubmenuContent(all: MorphPillBranchInput, submenuTransition: Transition<Pair<MorphSheet, Int>>) {
    submenuTransition.AnimatedContent(
        contentKey = { "${it.first.stackKey}_${it.second}" },
        transitionSpec = morphSubmenuTransitionSpec(all.state.motionScheme),
        modifier = Modifier.fillMaxSize(),
    ) { (targetSheet, _) ->
        MorphSheetContent(
            targetSheet = targetSheet,
            state = all.content.sheetContentState,
            actions = all.content.sheetContentActions,
        )
    }
}

/**
 * Expanded morph pill: the sheet container of the displayed sheet.
 *
 * K-01: same morph gate as the collapsed pill (see above).
 */
@Composable
private fun MorphExpandedBranch(all: MorphPillBranchInput) {
    val displayedSheet = all.content.displayedSheet
    val displayedDepth = all.content.displayedDepth
    val targetHeight =
        computeMorphSheetHeight(
            sheet = displayedSheet,
            availHeight = all.geometry.safePanelAvailHeight,
            activeMenuCount = all.state.settings.activeMenuItems.size,
        )
    val showDockBar = displayedSheet.isRootDockTab
    val submenuTransition =
        updateTransition(
            targetState = displayedSheet to displayedDepth,
            label = "morph_submenu_content",
        )

    fun containerSheet(): PillContainerSheet =
        PillContainerSheet(
            isCollapsing = all.state.topState.currentTop == null,
            sheetKey = displayedSheet.stackKey,
            availHeight = all.geometry.availHeight,
            panelWidth = all.geometry.expandedWidth,
            collapsedWidth = all.geometry.collapsedWidth,
            fullScreenWidth = all.geometry.fullScreenWidth,
            targetHeight = targetHeight,
            showDockBar = showDockBar,
            activeRootTab = displayedSheet.takeIf { it.isRootDockTab },
            tabCount = all.state.tabCount,
            bottomDockIsHistory = all.state.bottomIsHistory,
            morphSettled = !all.morphRunning && !submenuTransition.isRunning,
        )

    fun containerCallbacks(): PillContainerCallbacks =
        PillContainerCallbacks(
            menuLowerToHalfTrigger = all.callbacks.menuLowerToHalfTrigger,
            menuDismissTrigger = all.callbacks.menuDismissTrigger,
            onMenuAnchorChanged = all.callbacks.onMenuAnchorChanged,
            onDismissProgressProviderChanged = all.state.scrimState.onDismissProgressProviderChanged,
            predictiveBackProgressProvider = all.callbacks.predictiveBackProgressProvider,
            onSelectMorphRoot = all.callbacks.onSelectMorphRoot,
            onDismissStep = all.callbacks.onPopMorph,
            onCollapseAll = all.callbacks.onCollapseAll,
            content = { MorphSubmenuContent(all, submenuTransition) },
        )

    ExpandedPillContainer(scopes = all.scopes, sheet = containerSheet(), callbacks = containerCallbacks())
}

/**
 * Displays the morphing navbar pill overlay.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
public fun MorphingNavbarPillOverlay(
    visible: Boolean,
    morphStack: List<MorphSheet>,
    activeTab: BrowserTab?,
    tabs: List<BrowserTab>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    downloads: List<DownloadEntity>,
    settings: NoxSettings,
    dnsTestState: DnsTestState,
    cacheSizeMb: Double,
    isIncognitoNext: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onNewTabLongPress: () -> Unit,
    onSelectMorphRoot: (MorphSheet) -> Unit,
    onPushMorph: (MorphSheet) -> Unit,
    onPopMorph: () -> Unit,
    onCollapseAll: () -> Unit,
    menuLowerToHalfTrigger: Int = 0,
    menuDismissTrigger: Int = 0,
    onMenuAnchorChanged: (MenuSheetAnchor) -> Unit = {},
    onSelectTab: (Long) -> Unit,
    onCloseTab: (Long) -> Unit,
    onNewTab: () -> Unit,
    onReloadActive: () -> Unit,
    onMenuItemClick: (String) -> Unit,
    onReorderMenuItems: (List<String>) -> Unit = {},
    onOpenUserAgent: () -> Unit,
    onClearCache: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleFollowSystemDark: () -> Unit = {},
    onToggleShowImages: () -> Unit,
    onToggleSearchSuggestions: () -> Unit,
    onOpenHomepage: () -> Unit,
    onOpenSearchEngine: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenDownloadLocation: () -> Unit,
    onOpenVideoPlayer: () -> Unit,
    onToggleUndoCloseTab: () -> Unit,
    onToggleClearOnExit: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenOrientation: () -> Unit,
    onOpenUrlFromData: (String, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onImportBookmarksUri: (Uri) -> Unit,
    onExportBookmarksUri: (Uri) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onOpenDownloadFile: (DownloadEntity) -> Unit,
    onFindInPage: () -> Unit,
    onViewSource: () -> Unit,
    onReaderMode: () -> Unit,
    onConfirmClearData: (ClearDataSelection) -> Unit,
    onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit,
    onToggleReaderConfirm: () -> Unit,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onReaderTextSizeChange: (Int) -> Unit,
    onUpdateSettings: ((NoxSettings) -> NoxSettings) -> Unit,
    onToggleAdvanced: (String) -> Unit,
    onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit,
    onToggleCustomizeMenuItem: (String) -> Unit,
    onMoveCustomizeMenuItem: (String, Boolean) -> Unit,
    onResetCustomizeMenuItems: () -> Unit,
    onToggleContextMenuItem: (String) -> Unit,
    onResetContextMenuItems: () -> Unit,
    onApplyProxy: (Boolean, String, Int) -> Unit,
    onApplyDns: (DnsProviderMode, String) -> Unit,
    onTestDns: (String, DnsProviderMode, String) -> Unit,
    onToastMessage: (String) -> Unit,
    onConfirmPadam: () -> Unit,
    onConfirmClearOnExit: (ClearDataSelection) -> Unit,
    onPickUserAgent: (String) -> Unit,
    onOpenCustomUserAgent: () -> Unit,
    onSaveCustomUserAgent: (String) -> Unit,
    onPickSearchEngine: (String) -> Unit,
    onOpenCustomSearchEngine: () -> Unit,
    onSaveCustomSearchEngine: (String, String, String) -> Unit,
    onPickHomepage: (String) -> Unit,
    onSaveCustomHomepageUrl: (String) -> Unit,
    onPickDownloadManager: (String) -> Unit,
    onPickDownloadLocation: (String) -> Unit,
    onPickVideoPlayer: (String) -> Unit,
    onPickAdBlock: (String) -> Unit,
    onPickTextSize: (Int) -> Unit,
    onPickOrientation: (String) -> Unit,
    onPickLanguage: (String) -> Unit,
    onPickFont: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topState = morphOverlayTopState(morphStack, visible)
    MorphOverlayFocusEffect(topState.currentTop)
    val motionScheme = MaterialTheme.motionScheme
    val pillBoundsTransform = morphBoundsTransform(motionScheme)
    val predictiveBackProgressProvider = MorphPredictiveBackHandler(topState.isExpanded, onPopMorph)
    val extActions = LocalExtendedFeatures.current.actions
    // K-07: the sheet's dismiss fraction is exposed by ExpandedPillContainer as a
    // lambda provider (see onDismissProgressProviderChanged), never as a Float state.
    // The scrim reads it inside graphicsLayer (Draw phase), so dragging the sheet
    // redraws the scrim without recomposing this overlay or restarting any effect.
    val scrimState = rememberMorphScrimState(isExpanded = topState.isExpanded)
    val lastSheet = rememberMorphLastSheet(currentTop = topState.currentTop, stackDepth = topState.stackDepth)
    val displayedSheet = morphDisplayedSheet(topState, lastSheet)
    val displayedDepth = morphDisplayedDepth(topState, lastSheet)
    val showSettingsBack = morphShowSettingsBack(displayedSheet, morphStack)

    fun buildSheetContentState(): MorphSheetContentState =
        MorphSheetContentState(
            tabs = tabs,
            activeTab = activeTab,
            bookmarks = bookmarks,
            history = history,
            downloads = downloads,
            settings = settings,
            dnsTestState = dnsTestState,
            cacheSizeMb = cacheSizeMb,
            isIncognitoNext = isIncognitoNext,
            stackDepth = displayedDepth,
            showSettingsBack = showSettingsBack,
        )

    fun navigationActions(): MorphSheetContentActions =
        MorphSheetContentActions(
            onBack = onPopMorph,
            onCollapseAll = onCollapseAll,
            onPushMorph = onPushMorph,
            onPopMorph = onPopMorph,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = onNewTab,
            onReloadActive = onReloadActive,
            onMenuItemClick = onMenuItemClick,
            onReorderMenuItems = onReorderMenuItems,
            onOpenUserAgent = onOpenUserAgent,
            onClearCache = onClearCache,
        )

    fun withSheetActions(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onOpenClearData = { onPushMorph(MorphSheet.ClearData) },
            onOpenSiteConfig = { onPushMorph(MorphSheet.SiteConfig) },
            onOpenPasswordManager = { onPushMorph(MorphSheet.PasswordManager) },
            onToggleNightMode = onToggleNightMode,
            onToggleFollowSystemDark = onToggleFollowSystemDark,
            onToggleShowImages = onToggleShowImages,
            onToggleSearchSuggestions = onToggleSearchSuggestions,
            onOpenReaderMode = { onPushMorph(MorphSheet.ReaderMode) },
            onOpenToolbars = { onPushMorph(MorphSheet.Toolbars) },
            onOpenCustomization = { onPushMorph(MorphSheet.Customization) },
            onOpenCustomizeMenu = { onPushMorph(MorphSheet.CustomizeMenu) },
            onOpenCustomizeContext = { onPushMorph(MorphSheet.CustomizeContextMenu) },
            onOpenHomepage = onOpenHomepage,
            onOpenSearchEngine = onOpenSearchEngine,
        )

    fun withSettingsNavActions(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onOpenDownloadManager = onOpenDownloadManager,
            onOpenDownloadLocation = onOpenDownloadLocation,
            onOpenVideoPlayer = onOpenVideoPlayer,
            onToggleUndoCloseTab = onToggleUndoCloseTab,
            onToggleClearOnExit = onToggleClearOnExit,
            onOpenPrivacy = { onPushMorph(MorphSheet.Privacy) },
            onOpenAdvanced = { onPushMorph(MorphSheet.Advanced) },
            onOpenProxy = { onPushMorph(MorphSheet.ProxySettings) },
            onOpenDns = { onPushMorph(MorphSheet.DnsSettings) },
            onOpenLanguage = onOpenLanguage,
            onOpenOrientation = onOpenOrientation,
            onOpenFont = { onPushMorph(MorphSheet.FontSettings) },
            onOpenTheme = { onPushMorph(MorphSheet.ThemeSettings) },
            onOpenAbout = { onPushMorph(MorphSheet.About) },
        )

    fun withDataActions1(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onOpenUrlFromData = onOpenUrlFromData,
            onDeleteBookmark = onDeleteBookmark,
            onImportBookmarksUri = onImportBookmarksUri,
            onExportBookmarksUri = onExportBookmarksUri,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearAllHistory = onClearAllHistory,
            onOpenDownloadFile = onOpenDownloadFile,
            onFindInPage = onFindInPage,
            onViewSource = onViewSource,
            onReaderMode = onReaderMode,
            onConfirmClearData = onConfirmClearData,
            onUpdateSiteConfig = onUpdateSiteConfig,
            onToggleReaderConfirm = onToggleReaderConfirm,
            onSelectReaderTheme = onSelectReaderTheme,
            onReaderTextSizeChange = onReaderTextSizeChange,
        )

    fun withDataActions2(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onUpdateSettings = onUpdateSettings,
            onToggleAdvanced = onToggleAdvanced,
            onUpdateCustomization = onUpdateCustomization,
            onToggleCustomizeMenuItem = onToggleCustomizeMenuItem,
            onMoveCustomizeMenuItem = onMoveCustomizeMenuItem,
            onResetCustomizeMenuItems = onResetCustomizeMenuItems,
            onToggleContextMenuItem = onToggleContextMenuItem,
            onResetContextMenuItems = onResetContextMenuItems,
            onApplyProxy = onApplyProxy,
            onApplyDns = onApplyDns,
            onTestDns = onTestDns,
            onToastMessage = onToastMessage,
            onConfirmPadam = onConfirmPadam,
            onConfirmClearOnExit = onConfirmClearOnExit,
        )

    fun withPickerActions(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onPickUserAgent = onPickUserAgent,
            onOpenCustomUserAgent = onOpenCustomUserAgent,
            onSaveCustomUserAgent = onSaveCustomUserAgent,
            onPickSearchEngine = onPickSearchEngine,
            onOpenCustomSearchEngine = onOpenCustomSearchEngine,
            onSaveCustomSearchEngine = onSaveCustomSearchEngine,
            onPickHomepage = onPickHomepage,
            onSaveCustomHomepageUrl = onSaveCustomHomepageUrl,
            onPickDownloadManager = onPickDownloadManager,
            onPickDownloadLocation = onPickDownloadLocation,
            onPickVideoPlayer = onPickVideoPlayer,
            onPickAdBlock = onPickAdBlock,
            onPickTextSize = onPickTextSize,
            onPickOrientation = onPickOrientation,
            onPickLanguage = onPickLanguage,
            onPickFont = onPickFont,
        )

    fun withToggleActions1(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onToggleAutoHide = { onUpdateSettings { it.copy(autoHideToolbars = !it.autoHideToolbars) } },
            onToggleTabBar = { onUpdateSettings { it.copy(enableTabBar = !it.enableTabBar) } },
            onCycleUrlFieldContent = {
                onUpdateSettings { it.copy(urlFieldContent = nextUrlFieldContent(it.urlFieldContent)) }
            },
            onToggleColorMode = { onUpdateSettings { it.copy(colorModeAutoAdjust = !it.colorModeAutoAdjust) } },
        )

    fun withToggleActions2(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onToggleDnt = {
                onUpdateSettings {
                    it.copy(
                        privacy =
                            it.privacy.copy(
                                doNotTrack = !it.privacy.doNotTrack,
                            ),
                    )
                }
            },
            onToggleWebRtc = {
                onUpdateSettings {
                    it.copy(
                        privacy =
                            it.privacy.copy(
                                disableWebRtc = !it.privacy.disableWebRtc,
                            ),
                    )
                }
            },
        )

    fun withToggleActions3(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onToggleDoNotSell = {
                onUpdateSettings {
                    it.copy(
                        privacy =
                            it.privacy.copy(
                                doNotSellOrShareData = !it.privacy.doNotSellOrShareData,
                            ),
                    )
                }
            },
            onToggleOfferToSave = { onUpdateSettings { it.copy(offerToSavePasswords = !it.offerToSavePasswords) } },
            onSelectFontFamily = { family -> onUpdateSettings { it.copy(fontChoice = family) } },
            onToggleDynamicColor = { extActions.onToggleDynamicColor() },
            onToggleBlurEffect = { extActions.onToggleBlurEffect() },
        )

    fun withToggleActions4(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onUiFontScaleChange = { pct ->
                onUpdateSettings {
                    it.copy(
                        uiFontScalePercent =
                            pct.coerceIn(
                                MIN_UI_FONT_SCALE_PERCENT,
                                MAX_UI_FONT_SCALE_PERCENT,
                            ),
                    )
                }
            },
        )

    fun withToggleActions5(actions: MorphSheetContentActions): MorphSheetContentActions =
        actions.copy(
            onWebpageTextSizeChange = { pct ->
                onUpdateSettings {
                    it.copy(
                        siteConfig =
                            it.siteConfig.copy(
                                textSizePercent =
                                    pct.coerceIn(
                                        MIN_TEXT_SIZE_PERCENT,
                                        MAX_TEXT_SIZE_PERCENT,
                                    ),
                            ),
                    )
                }
            },
        )

    fun buildSheetContentActions(): MorphSheetContentActions =
        withToggleActions5(
            withToggleActions4(
                withToggleActions3(
                    withToggleActions2(
                        withToggleActions1(
                            withPickerActions(
                                withDataActions2(
                                    withDataActions1(
                                        withSettingsNavActions(
                                            withSheetActions(navigationActions()),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

    fun layoutState(): MorphPillLayoutState =
        MorphPillLayoutState(
            modifier = modifier,
            topState = topState,
            scrimState = scrimState,
            pillBoundsTransform = pillBoundsTransform,
            motionScheme = motionScheme,
            settings = settings,
            tabCount = tabs.size,
            bottomIsHistory = settings.addressBarButton == "Tab",
        )

    fun layoutContent(): MorphPillLayoutContent =
        MorphPillLayoutContent(
            sheetContentState = buildSheetContentState(),
            sheetContentActions = buildSheetContentActions(),
            displayedSheet = displayedSheet,
            displayedDepth = displayedDepth,
            showSettingsBack = showSettingsBack,
        )

    fun layoutCallbacks(): MorphPillLayoutCallbacks =
        MorphPillLayoutCallbacks(
            menuLowerToHalfTrigger = menuLowerToHalfTrigger,
            menuDismissTrigger = menuDismissTrigger,
            onMenuAnchorChanged = onMenuAnchorChanged,
            onSelectMorphRoot = onSelectMorphRoot,
            onPopMorph = onPopMorph,
            onCollapseAll = onCollapseAll,
            onBack = onBack,
            onForward = onForward,
            onHome = onHome,
            onNewTabLongPress = onNewTabLongPress,
            predictiveBackProgressProvider = predictiveBackProgressProvider,
        )

    MorphPillLayout(layoutState(), layoutContent(), layoutCallbacks())
}

private fun computeMorphSheetHeight(
    sheet: MorphSheet?,
    availHeight: Dp,
    activeMenuCount: Int,
): Dp {
    val maxBound = (availHeight - 24.dp).coerceAtLeast(180.dp)
    val raw =
        when (sheet) {
            null -> 60.dp
            MorphSheet.Tabs -> (availHeight * TABS_SHEET_HEIGHT_FRACTION).coerceIn(300.dp, 580.dp)
            MorphSheet.Menu -> menuSheetHeight(availHeight = availHeight, activeMenuCount = activeMenuCount)
            is MorphSheet.Picker -> pickerSheetHeight(sheet = sheet.sheet, availHeight = availHeight)
            else -> morphSheetHeightFor(sheet = sheet, availHeight = availHeight)
        }
    return raw.coerceAtMost(maxBound)
}

/**
 * Back, forward, and home buttons of the collapsed navbar pill row.
 */
@Composable
private fun CollapsedNavbarNavButtons(navActions: CollapsedNavActions, enabled: Boolean) {
    PillNavButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = "Kembali",
        onClick = navActions.onBack,
        enabled = enabled,
        testTag = "toolbar_back_button",
    )
    PillNavButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Maju",
        onClick = navActions.onForward,
        enabled = enabled,
        testTag = "toolbar_forward_button",
    )
    PillNavButton(
        icon = Icons.Default.Home,
        contentDescription = "Beranda",
        onClick = navActions.onHome,
        enabled = enabled,
        testTag = "toolbar_home_button",
    )
}

/**
 * Menu button of the collapsed navbar pill row.
 */
@Composable
private fun CollapsedNavbarMenuButton(onMenuClick: () -> Unit, enabled: Boolean) {
    PillNavButton(
        icon = Icons.Default.Menu,
        contentDescription = "Menu",
        onClick = onMenuClick,
        enabled = enabled,
        testTag = "toolbar_menu_button",
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollapsedNavbarPillRow(
    tabCount: Int,
    navActions: CollapsedNavActions,
    tabsActions: TabsButtonActions,
    bottomIsHistory: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        CollapsedNavbarNavButtons(navActions = navActions, enabled = enabled)
        CollapsedTabsButton(
            tabCount = tabCount,
            bottomIsHistory = bottomIsHistory,
            actions = tabsActions,
            enabled = enabled,
        )
        CollapsedNavbarMenuButton(onMenuClick = navActions.onMenuClick, enabled = enabled)
    }
}

/**
 * Drag geometry of an expanded pill sheet in px.
 */
private data class PillDragGeometry(
    val availHeightPx: Float,
    val defaultBottomPadPx: Float,
    val halfHeightPx: Float,
    val halfTopOffsetPx: Float,
)

/**
 * Drag geometry of an expanded pill sheet from its Dp sizes.
 */
@Composable
private fun pillDragGeometry(availHeight: Dp, targetHeight: Dp): PillDragGeometry {
    val density = LocalDensity.current
    val defaultBottomPad = 16.dp
    val availHeightPx = with(density) { availHeight.toPx() }.coerceAtLeast(MIN_AVAIL_HEIGHT_PX)
    val defaultBottomPadPx = with(density) { defaultBottomPad.toPx() }
    val halfHeightPx =
        with(density) { targetHeight.toPx() }
            .coerceIn(MIN_HALF_HEIGHT_PX, (availHeightPx - defaultBottomPadPx).coerceAtLeast(MIN_HALF_HEIGHT_PX))
    val halfTopOffsetPx = (availHeightPx - defaultBottomPadPx - halfHeightPx).coerceAtLeast(1f)
    return PillDragGeometry(
        availHeightPx = availHeightPx,
        defaultBottomPadPx = defaultBottomPadPx,
        halfHeightPx = halfHeightPx,
        halfTopOffsetPx = halfTopOffsetPx,
    )
}

/**
 * Mutable drag state of an expanded pill sheet: animations, sheet identity, and drag flags.
 */
private data class PillFreeDragController(
    val dragState: MenuSheetDragState,
    val pads: PillSheetPads,
    val dragScope: CoroutineScope,
    val expandSpring: AnimationSpec<Float>,
    val isMenuSheet: Boolean,
    val sheetKey: String,
    val slideDismissedFiredState: MutableState<Boolean>,
    val isActivelyDraggingState: MutableState<Boolean>,
    val nonMenuDragAnim: Animatable<Float, AnimationVector1D>,
)

/**
 * Drag state of a menu sheet from its animation and geometry.
 */
private fun pillMenuDragState(
    topOffsetAnim: Animatable<Float, AnimationVector1D>,
    isMenuSheet: Boolean,
    geometry: PillDragGeometry,
): MenuSheetDragState =
    MenuSheetDragState(
        topOffsetAnim = topOffsetAnim,
        isMenuSheet = isMenuSheet,
        halfTopOffsetPx = geometry.halfTopOffsetPx,
        availHeightPx = geometry.availHeightPx,
    )

/**
 * Mutable drag state of an expanded pill sheet.
 */
@Composable
private fun rememberPillFreeDragController(
    geometry: PillDragGeometry,
    isMenuSheet: Boolean,
    sheetKey: String,
): PillFreeDragController {
    val motionScheme = MaterialTheme.motionScheme
    val dragScope = rememberCoroutineScope()
    val topOffsetAnim = remember { Animatable(geometry.halfTopOffsetPx) }
    val slideDismissedFiredState = remember(isMenuSheet, sheetKey) { mutableStateOf(false) }
    val isActivelyDraggingState = remember(sheetKey) { mutableStateOf(false) }
    val nonMenuDragAnim = remember(sheetKey) { Animatable(0f) }
    val expandSpring = remember(motionScheme) { motionScheme.fastSpatialSpec<Float>() }
    val dragState = pillMenuDragState(topOffsetAnim, isMenuSheet, geometry)
    val pads = PillSheetPads(geometry.defaultBottomPadPx, geometry.halfHeightPx)
    return PillFreeDragController(
        dragState = dragState,
        pads = pads,
        dragScope = dragScope,
        expandSpring = expandSpring,
        isMenuSheet = isMenuSheet,
        sheetKey = sheetKey,
        slideDismissedFiredState = slideDismissedFiredState,
        isActivelyDraggingState = isActivelyDraggingState,
        nonMenuDragAnim = nonMenuDragAnim,
    )
}

/**
 * Dismiss distance of a free-dragged menu sheet in px.
 */
private fun pillDismissThresholdPx(dragState: MenuSheetDragState): Float =
    ((dragState.availHeightPx - dragState.halfTopOffsetPx) * DISMISS_FRACTION).coerceAtLeast(
        MIN_DISMISS_THRESHOLD_PX,
    )

/**
 * Applies a free-drag delta to a menu sheet and returns the consumed distance in px.
 */
private fun applyFreeDragDelta(controller: PillFreeDragController, deltaY: Float): Float {
    controller.isActivelyDraggingState.value = true
    val current = controller.dragState.topOffsetAnim.value
    val next = (current + deltaY).coerceIn(0f, controller.dragState.availHeightPx)
    val consumed = next - current
    if (consumed != 0f) {
        controller.dragScope.launch { controller.dragState.topOffsetAnim.snapTo(next) }
    }
    return consumed
}

/**
 * Whether a free-drag release should dismiss the menu sheet.
 */
private fun shouldDismissFreeDrag(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean =
    current > controller.dragState.halfTopOffsetPx + pillDismissThresholdPx(controller.dragState) ||
        (current > controller.dragState.halfTopOffsetPx + DRAG_NUDGE_PX && velocityY > FLING_DISMISS_VELOCITY)

/**
 * Whether a free-drag release should snap the menu sheet back to half height.
 */
private fun shouldSnapFreeDragToHalf(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean = velocityY > FLING_COLLAPSE_VELOCITY && current < controller.dragState.halfTopOffsetPx

/**
 * Whether a free-drag release should expand the menu sheet fully.
 */
private fun shouldExpandFreeDragFull(
    controller: PillFreeDragController,
    current: Float,
    velocityY: Float,
): Boolean =
    (velocityY < FLING_EXPAND_VELOCITY && current < controller.dragState.halfTopOffsetPx) ||
        current < (controller.dragState.halfTopOffsetPx * EXPAND_FRACTION)

/**
 * Snaps a free-dragged menu sheet back to half height.
 */
private fun snapFreeDragToHalf(controller: PillFreeDragController) {
    controller.dragScope.launch {
        controller.dragState.topOffsetAnim.animateTo(controller.dragState.halfTopOffsetPx, controller.expandSpring)
    }
}

/**
 * Expands a free-dragged menu sheet fully to the top.
 */
private fun expandFreeDragFull(controller: PillFreeDragController) {
    controller.dragScope.launch {
        controller.dragState.topOffsetAnim.animateTo(0f, controller.expandSpring)
    }
}

/**
 * Settles a free-dragged menu sheet on release: dismiss, snap to half, or expand fully.
 */
private fun checkFreeDragRelease(
    controller: PillFreeDragController,
    velocityY: Float = 0f,
    onCollapseAll: () -> Unit,
) {
    controller.isActivelyDraggingState.value = false
    if (!controller.isMenuSheet || controller.slideDismissedFiredState.value) {
        return
    }
    val current = controller.dragState.topOffsetAnim.value
    if (shouldDismissFreeDrag(controller, current, velocityY)) {
        controller.slideDismissedFiredState.value = true
        onCollapseAll()
    } else if (shouldSnapFreeDragToHalf(controller, current, velocityY)) {
        snapFreeDragToHalf(controller)
    } else if (shouldExpandFreeDragFull(controller, current, velocityY) && current > HALF) {
        expandFreeDragFull(controller)
    }
    // Otherwise: no snap-back on slow drag — keep the sheet where the user placed it.
}

/**
 * Whether the IME should expand a menu sheet to the top of the available space.
 */
private fun shouldExpandForIme(controller: PillFreeDragController, isImeOpen: Boolean): Boolean =
    controller.isMenuSheet && isImeOpen && !controller.slideDismissedFiredState.value

/**
 * Whether the IME closing should snap a menu sheet back to half height.
 */
private fun shouldSnapToHalfForIme(controller: PillFreeDragController, isImeOpen: Boolean): Boolean =
    controller.isMenuSheet &&
        !isImeOpen &&
        !controller.slideDismissedFiredState.value &&
        controller.dragState.topOffsetAnim.value > 2f &&
        !controller.dragState.topOffsetAnim.isRunning

/**
 * IME effects of an expanded pill sheet: expand for the keyboard, snap back when it closes.
 * Returns whether the IME is open.
 */
@Composable
private fun PillImeEffects(controller: PillFreeDragController, sheetKey: String): Boolean {
    val isImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    // When IME opens inside Menu/Settings (e.g. searching), expand sheet to top of available
    // above-keyboard space so the keyboard never covers the search bar or results.
    LaunchedEffect(controller.isMenuSheet, isImeOpen) {
        if (shouldExpandForIme(controller, isImeOpen)) {
            controller.dragState.topOffsetAnim.animateTo(0f, controller.expandSpring)
        }
    }
    LaunchedEffect(sheetKey, controller.dragState.halfTopOffsetPx, controller.isMenuSheet, isImeOpen) {
        if (shouldSnapToHalfForIme(controller, isImeOpen)) {
            controller.dragState.topOffsetAnim.animateTo(controller.dragState.halfTopOffsetPx, controller.expandSpring)
        }
    }
    return isImeOpen
}

/**
 * Panel widths of an expanded pill sheet in px.
 */
private data class PillPanelWidths(
    val panelWidthPx: Int,
    val collapsedWidthPx: Int,
    val fullScreenWidthPx: Int,
)

/**
 * Panel widths of an expanded pill sheet from their Dp sizes.
 */
@Composable
private fun pillPanelWidths(
    panelWidth: Dp,
    collapsedWidth: Dp,
    fullScreenWidth: Dp,
): PillPanelWidths {
    val density = LocalDensity.current
    return PillPanelWidths(
        panelWidthPx = with(density) { panelWidth.toPx().roundToInt() },
        collapsedWidthPx = with(density) { collapsedWidth.toPx().roundToInt() },
        fullScreenWidthPx = with(density) { fullScreenWidth.toPx().roundToInt() },
    )
}

/**
 * Animated size of an expanded pill sheet.
 */
private data class PillAnimatedSize(
    val animatedWidthPxState: State<Int>,
    val animatedHeightPxState: State<Int>,
    val animatedWidthPx: Int,
    val animatedHeightPx: Int,
    val targetWidthPx: Int,
    val targetHeightPx: Int,
    val panelSize: PillPanelSize,
    val isCollapsing: Boolean,
)

/**
 * Animated width of an expanded pill sheet in px.
 */
@Composable
private fun rememberPillAnimatedWidthPx(widths: PillPanelWidths, isCollapsing: Boolean): State<Int> {
    val motionScheme = MaterialTheme.motionScheme
    return animateIntAsState(
        targetValue =
            if (isCollapsing) {
                widths.collapsedWidthPx
            } else {
                widths.panelWidthPx
            },
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_width",
    )
}

/**
 * Animated height of an expanded pill sheet in px.
 */
@Composable
private fun rememberPillAnimatedHeightPx(targetHeightPx: Int): State<Int> {
    val motionScheme = MaterialTheme.motionScheme
    return animateIntAsState(
        targetValue = targetHeightPx,
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_height",
    )
}

/**
 * Target width of an expanded pill sheet in px: collapsed width while collapsing.
 */
private fun pillTargetWidthPx(widths: PillPanelWidths, isCollapsing: Boolean): Int =
    if (isCollapsing) {
        widths.collapsedWidthPx
    } else {
        widths.panelWidthPx
    }

/**
 * Animated size of an expanded pill sheet.
 */
@Composable
private fun rememberPillAnimatedSize(
    widths: PillPanelWidths,
    targetHeight: Dp,
    isCollapsing: Boolean,
): PillAnimatedSize {
    val widthState = rememberPillAnimatedWidthPx(widths, isCollapsing)
    val targetHeightPx = with(LocalDensity.current) { targetHeight.toPx().roundToInt() }
    val heightState = rememberPillAnimatedHeightPx(targetHeightPx)
    val panelSize =
        PillPanelSize(
            panelWidthPx = widths.panelWidthPx,
            collapsedWidthPx = widths.collapsedWidthPx,
            fullScreenWidthPx = widths.fullScreenWidthPx,
            animatedWidthPx = widthState.value,
            animatedHeightPx = heightState.value,
        )
    return PillAnimatedSize(
        animatedWidthPxState = widthState,
        animatedHeightPxState = heightState,
        animatedWidthPx = widthState.value,
        animatedHeightPx = heightState.value,
        targetWidthPx = pillTargetWidthPx(widths, isCollapsing),
        targetHeightPx = targetHeightPx,
        panelSize = panelSize,
        isCollapsing = isCollapsing,
    )
}

/**
 * Dismiss progress of an expanded pill sheet, reported to the parent for the scrim.
 */
@Composable
private fun PillDismissProviderEffect(
    dragState: MenuSheetDragState,
    onDismissProgressProviderChanged: (() -> Float) -> Unit,
) {
    // K-07: expose the dismiss fraction as a lambda provider. The parent scrim reads
    // it inside graphicsLayer (Draw phase). The provider instance only changes when
    // its keys change (sheet/anchors), so handing it over in SideEffect writes the
    // parent exactly once per sheet — zero coroutines and zero parent writes per
    // drag pixel. (The old LaunchedEffect(dismissFraction) restarted per pixel.)
    val dismissProgressProvider: () -> Float =
        remember(dragState.topOffsetAnim, dragState.isMenuSheet, dragState.availHeightPx, dragState.halfTopOffsetPx) {
            {
                if (dragState.isMenuSheet) {
                    dragDismissFraction(dragState)
                } else {
                    0f
                }
            }
        }
    SideEffect {
        onDismissProgressProviderChanged(dismissProgressProvider)
    }
}

/**
 * Flags that decide the visual state of an expanded pill surface.
 */
private data class PillSurfaceVisualFlags(
    val isCollapsing: Boolean,
    val morphSettled: Boolean,
    val isImeOpen: Boolean,
)

/**
 * Flags that decide the visual state of an expanded pill surface.
 */
private fun pillSurfaceVisualFlags(
    isCollapsing: Boolean,
    morphSettled: Boolean,
    isImeOpen: Boolean,
): PillSurfaceVisualFlags =
    PillSurfaceVisualFlags(
        isCollapsing = isCollapsing,
        morphSettled = morphSettled,
        isImeOpen = isImeOpen,
    )

/**
 * Corner radius of an expanded pill sheet in dp, animated between collapsed and expanded.
 */
@Composable
private fun rememberPillPanelCornerRadius(isCollapsing: Boolean): State<Dp> {
    val motionScheme = MaterialTheme.motionScheme
    val panelCornerRadiusState =
        animateDpAsState(
            targetValue =
                if (isCollapsing) {
                    32.dp
                } else {
                    8.dp
                },
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "pill_sheet_corner_radius",
        )
    return remember {
        derivedStateOf {
            (
                ((panelCornerRadiusState.value.value / 2f).roundToInt() * 2).coerceIn(
                    MIN_PANEL_CORNER_RADIUS_DP,
                    MAX_PANEL_CORNER_RADIUS_DP,
                )
            ).dp
        }
    }
}

/**
 * Blur and resizing state of an expanded pill surface.
 */
private data class PillSurfaceBlurState(
    val isResizing: State<Boolean>,
    val blurEnabled: Boolean,
)

/**
 * Blur and resizing state of an expanded pill surface.
 */
@Composable
private fun rememberPillSurfaceBlurState(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
    flags: PillSurfaceVisualFlags,
): PillSurfaceBlurState {
    val isResizingState =
        rememberPillIsResizing(
            targets = PillResizeTargets(animatedSize.targetWidthPx, animatedSize.targetHeightPx),
            animatedWidthPx = animatedSize.animatedWidthPxState,
            animatedHeightPx = animatedSize.animatedHeightPxState,
        )
    val blurEnabled by rememberPillBlurEnabled(
        flags =
            PillBlurFlags(
                morphSettled = flags.morphSettled,
                isCollapsing = flags.isCollapsing,
                isResizing = isResizingState,
                isActivelyDragging = controller.isActivelyDraggingState,
            ),
        topOffsetAnim = controller.dragState.topOffsetAnim,
        nonMenuDragAnim = controller.nonMenuDragAnim,
    )
    return PillSurfaceBlurState(isResizing = isResizingState, blurEnabled = blurEnabled)
}

/**
 * Visual state of an expanded pill surface: corner radius, shadow, blur, and layout inputs.
 */
private data class PillSurfaceVisualState(
    val panelCornerRadius: State<Dp>,
    val showShadow: Boolean,
    val blurEnabled: Boolean,
    val surfaceFlags: PillSurfaceFlags,
    val layoutInputs: PillSurfaceLayoutInputs,
)

/**
 * Layout inputs of an expanded pill surface.
 */
private fun pillSurfaceLayoutInputs(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
): PillSurfaceLayoutInputs =
    PillSurfaceLayoutInputs(
        dragState = controller.dragState,
        pads = controller.pads,
        panelSize = animatedSize.panelSize,
        isCollapsing = animatedSize.isCollapsing,
    )

/**
 * Visual state of an expanded pill surface.
 */
@Composable
private fun rememberPillSurfaceVisualState(
    controller: PillFreeDragController,
    animatedSize: PillAnimatedSize,
    flags: PillSurfaceVisualFlags,
): PillSurfaceVisualState {
    val panelCornerRadius = rememberPillPanelCornerRadius(flags.isCollapsing)
    val blurState = rememberPillSurfaceBlurState(controller, animatedSize, flags)
    val showShadow = flags.morphSettled && !flags.isCollapsing && !blurState.isResizing.value
    val surfaceFlags = PillSurfaceFlags(flags.isCollapsing, flags.isImeOpen)
    val layoutInputs = pillSurfaceLayoutInputs(controller, animatedSize)
    return PillSurfaceVisualState(
        panelCornerRadius = panelCornerRadius,
        showShadow = showShadow,
        blurEnabled = blurState.blurEnabled,
        surfaceFlags = surfaceFlags,
        layoutInputs = layoutInputs,
    )
}

/**
 * Back-gesture state of an expanded pill surface.
 */
private fun pillBackState(
    controller: PillFreeDragController,
    predictiveBackProgressProvider: () -> Float,
): PillBackState =
    PillBackState(
        nonMenuDragAnim = controller.nonMenuDragAnim,
        predictiveBackProgressProvider = predictiveBackProgressProvider,
    )

/**
 * Content column state of an expanded pill sheet: content state and free-drag state.
 */
private data class PillSurfaceColumnState(
    val pillContentState: PillContentState,
    val freeDraggableState: DraggableState,
)

/**
 * Content column state of an expanded pill sheet.
 */
@Composable
private fun rememberPillContentColumnState(
    controller: PillFreeDragController,
    dockBarConfig: PillDockBarConfig,
    showDockBar: Boolean,
): PillSurfaceColumnState {
    val freeDraggableState =
        rememberDraggableState { delta ->
            if (controller.isMenuSheet) {
                applyFreeDragDelta(controller, delta)
            }
        }
    val onCollapsePill = dockBarConfig.actions.onCollapsePill
    val menuNestedScrollConnection =
        rememberMenuNestedScrollConnection(
            dragState = controller.dragState,
            onDragDelta = { delta -> applyFreeDragDelta(controller, delta) },
            onDragRelease = { velocity -> checkFreeDragRelease(controller, velocity, onCollapsePill) },
        )
    val pillContentState =
        PillContentState(
            isMenuSheet = controller.isMenuSheet,
            showDockBar = showDockBar,
            menuNestedScrollConnection = menuNestedScrollConnection,
            motionScheme = MaterialTheme.motionScheme,
            dockBar = dockBarConfig,
        )
    return PillSurfaceColumnState(pillContentState = pillContentState, freeDraggableState = freeDraggableState)
}

/**
 * Drag handle state and actions of an expanded pill sheet.
 */
private data class PillDragHandleBundle(
    val state: DragHandleState,
    val actions: DragHandleActions,
)

/**
 * Drag handle state and actions of an expanded pill sheet.
 */
private fun pillDragHandleBundle(
    controller: PillFreeDragController,
    onDismissStep: () -> Unit,
    onCollapseAll: () -> Unit,
): PillDragHandleBundle {
    val state =
        DragHandleState(
            isMenuSheet = controller.isMenuSheet,
            sheetKey = controller.sheetKey,
            nonMenuDragAnim = controller.nonMenuDragAnim,
            expandSpring = controller.expandSpring,
            dragScope = controller.dragScope,
        )
    val actions =
        DragHandleActions(
            onDragRelease = { velocity -> checkFreeDragRelease(controller, velocity, onCollapseAll) },
            onDraggingChanged = { controller.isActivelyDraggingState.value = it },
            onDismissStep = onDismissStep,
        )
    return PillDragHandleBundle(state = state, actions = actions)
}

/**
 * Everything an expanded pill surface needs: layout inputs, visual state, and back state.
 */
private data class ExpandedPillSurfaceState(
    val layoutInputs: PillSurfaceLayoutInputs,
    val visual: PillSurfaceVisualState,
    val backState: PillBackState,
)

/**
 * Content of an expanded pill surface: column state, drag handle, and sheet content.
 */
private data class PillSurfaceContentState(
    val columnState: PillSurfaceColumnState,
    val dragHandleBundle: PillDragHandleBundle,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * Modifier of an expanded pill surface: shared element, drag offset, graphics layer, and layout.
 *
 * K-03: translation/alpha evaluated in the Draw phase — the drag offset is read inside
 * this lambda, never in Composition. K-03: bottom padding (16dp -> 0dp on expand) MUST
 * precede graphicsLayer(Offscreen), otherwise the offscreen layer clips the top 16dp
 * (including sheet_drag_handle) in Half mode.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.pillSurfaceModifier(
    scopes: MorphTransitionScopes,
    surfaceState: ExpandedPillSurfaceState,
): Modifier =
    Modifier
        .sharedElement(
            sharedContentState =
                rememberSharedContentState(
                    key = PillSharedElementKey.Container,
                ),
            animatedVisibilityScope = scopes.animatedVisibilityScope,
            boundsTransform = scopes.boundsTransform,
        ).then(pillSurfaceOffsetModifier(surfaceState.layoutInputs.dragState, surfaceState.layoutInputs.pads))
        .then(
            pillSurfaceGraphicsLayerModifier(
                surfaceState.layoutInputs.dragState,
                surfaceState.visual.surfaceFlags,
                surfaceState.backState,
            ),
        ).then(pillSurfaceLayoutModifier(surfaceState.layoutInputs))
        .testTag("morphing_navbar_pill")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* consume clicks on panel */ }

/**
 * Backdrop of an expanded pill surface: frosted glass when the backdrop style asks for it.
 */
@Composable
private fun BoxScope.ExpandedPillSurfaceBackdrop(blurEnabled: Boolean) {
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    if (backdropStyle == "Blur" || backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        FrostedGlassBackdrop(
            tintColor = NoxPalette.GlassFrostedSheet,
            blurRadius = 30.dp,
            noiseAlpha = 0.015f,
            preferFullViewport = true,
            // K-01: solid fallback while morphing or dragging/settling.
            blurEnabled = blurEnabled,
            modifier =
                Modifier
                    .matchParentSize()
                    .zIndex(1f),
        )
    }
}

/**
 * Modifier of the content column of an expanded pill surface: free drag for menu sheets.
 */
private fun pillSurfaceColumnModifier(
    isMenuSheet: Boolean,
    freeDraggableState: DraggableState,
    onDragRelease: (Float) -> Unit,
): Modifier =
    if (isMenuSheet) {
        Modifier.draggable(
            state = freeDraggableState,
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> onDragRelease(velocity) },
        )
    } else {
        Modifier
    }

/**
 * Modifier of the content column of an expanded pill surface: glass stack and free drag.
 */
private fun pillSurfaceContentColumnModifier(contentState: PillSurfaceContentState): Modifier =
    Modifier
        .zIndex(2f)
        .fillMaxSize()
        .then(
            pillSurfaceColumnModifier(
                isMenuSheet = contentState.columnState.pillContentState.isMenuSheet,
                freeDraggableState = contentState.columnState.freeDraggableState,
                onDragRelease = contentState.dragHandleBundle.actions.onDragRelease,
            ),
        )

/**
 * Content of an expanded pill surface: backdrop, drag handle, and sheet content.
 */
@Composable
private fun ExpandedPillSurfaceContent(
    scopes: MorphTransitionScopes,
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        ExpandedPillSurfaceBackdrop(blurEnabled = surfaceState.visual.blurEnabled)
        Column(
            modifier = pillSurfaceContentColumnModifier(contentState),
        ) {
            ExpandedPillDragHandle(
                state = contentState.dragHandleBundle.state,
                actions = contentState.dragHandleBundle.actions,
            )
            ExpandedPillContentColumn(
                scope = scopes.animatedVisibilityScope,
                state = contentState.columnState.pillContentState,
                content = contentState.content,
            )
        }
    }
}

/**
 * Expanded pill container: the sheet panel with its drag, size, and surface state.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.ExpandedPillSurface(
    scopes: MorphTransitionScopes,
    surfaceState: ExpandedPillSurfaceState,
    contentState: PillSurfaceContentState,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = pillSurfaceModifier(scopes, surfaceState),
            shape = RoundedCornerShape(surfaceState.visual.panelCornerRadius.value),
            color = pillSurfaceColor(),
            border = BorderStroke(1.dp, NoxPalette.GlassBorder),
            shadowElevation = pillSurfaceShadowElevation(surfaceState.visual.showShadow),
        ) {
            ExpandedPillSurfaceContent(scopes, surfaceState, contentState)
        }
    }
}

/**
 * Sheet of an expanded pill container: sizes, dock tab, and settle state.
 */
private data class PillContainerSheet(
    val isCollapsing: Boolean,
    val sheetKey: String,
    val availHeight: Dp,
    val panelWidth: Dp,
    val collapsedWidth: Dp,
    val fullScreenWidth: Dp,
    val targetHeight: Dp,
    val showDockBar: Boolean,
    val activeRootTab: MorphSheet?,
    val tabCount: Int,
    val bottomDockIsHistory: Boolean,
    val morphSettled: Boolean,
)

/**
 * Callbacks of an expanded pill container: menu triggers, dismiss, and sheet content.
 */
private data class PillContainerCallbacks(
    val menuLowerToHalfTrigger: Int,
    val menuDismissTrigger: Int,
    val onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
    val onDismissProgressProviderChanged: (() -> Float) -> Unit,
    val predictiveBackProgressProvider: () -> Float,
    val onSelectMorphRoot: (MorphSheet) -> Unit,
    val onDismissStep: () -> Unit,
    val onCollapseAll: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ExpandedPillContainer(
    scopes: MorphTransitionScopes,
    sheet: PillContainerSheet,
    callbacks: PillContainerCallbacks,
) {
    val isMenuSheet = sheet.sheetKey == MorphSheet.Menu.stackKey || sheet.sheetKey == MorphSheet.Settings.stackKey
    val geometry = pillDragGeometry(sheet.availHeight, sheet.targetHeight)
    val controller = rememberPillFreeDragController(geometry, isMenuSheet, sheet.sheetKey)
    val isImeOpen = PillImeEffects(controller, sheet.sheetKey)
    PillMenuAnchorEffect(controller.isMenuSheet, controller.dragState.topOffsetAnim, callbacks.onMenuAnchorChanged)
    PillMenuLowerEffect(controller.dragState, callbacks.menuLowerToHalfTrigger, controller.expandSpring)
    PillMenuDismissEffect(controller.isMenuSheet, callbacks.menuDismissTrigger, callbacks.onCollapseAll)
    val widths = pillPanelWidths(sheet.panelWidth, sheet.collapsedWidth, sheet.fullScreenWidth)
    val animatedSize = rememberPillAnimatedSize(widths, sheet.targetHeight, sheet.isCollapsing)
    PillDismissProviderEffect(controller.dragState, callbacks.onDismissProgressProviderChanged)
    val visualFlags = pillSurfaceVisualFlags(sheet.isCollapsing, sheet.morphSettled, isImeOpen)
    val visual = rememberPillSurfaceVisualState(controller, animatedSize, visualFlags)
    val backState = pillBackState(controller, callbacks.predictiveBackProgressProvider)
    val dockBarState = PillDockBarState(sheet.activeRootTab, sheet.tabCount, sheet.bottomDockIsHistory)
    val dockBarActions = PillDockBarActions(callbacks.onSelectMorphRoot, callbacks.onCollapseAll)
    val dockBarConfig = PillDockBarConfig(dockBarState, dockBarActions)
    val columnState = rememberPillContentColumnState(controller, dockBarConfig, sheet.showDockBar)
    val dragHandleBundle = pillDragHandleBundle(controller, callbacks.onDismissStep, callbacks.onCollapseAll)
    val surfaceState = ExpandedPillSurfaceState(visual.layoutInputs, visual, backState)
    val contentState = PillSurfaceContentState(columnState, dragHandleBundle, callbacks.content)
    scopes.sharedTransitionScope.ExpandedPillSurface(scopes, surfaceState, contentState)
}

/**
 * Tabs chip of the expanded pill dock bar.
 */
@Composable
private fun RowScope.ExpandedPillDockTabsChip(state: PillDockBarState, actions: PillDockBarActions) {
    val dockExtActions = LocalExtendedFeatures.current.actions
    PillDockTabChip(
        config =
            PillDockTabChipConfig(
                pillDockTabsLabel(state.tabCount, state.bottomDockIsHistory),
                pillDockTabsIcon(state.bottomDockIsHistory),
            ),
        selected = state.activeRootTab == MorphSheet.Tabs,
        onClick = {
            onDockTabsClick(
                state.bottomDockIsHistory,
                actions.onCollapsePill,
                dockExtActions.onOpenRightSidebarHistory,
                dockExtActions.onOpenRightSidebar,
            )
        },
        modifier = Modifier.weight(1f).testTag("pill_dock_tabs"),
    )
}

/**
 * Menu chip of the expanded pill dock bar.
 */
@Composable
private fun RowScope.ExpandedPillDockMenuChip(state: PillDockBarState, actions: PillDockBarActions) {
    PillDockTabChip(
        config = PillDockTabChipConfig(stringResource(R.string.menu_title), Icons.Default.Menu),
        selected = state.activeRootTab == MorphSheet.Menu,
        onClick = { selectDockRootTab(state.activeRootTab, MorphSheet.Menu, actions.onSelectMorphRoot) },
        modifier = Modifier.weight(1f).testTag("pill_dock_menu"),
    )
}

/**
 * Settings chip of the expanded pill dock bar.
 */
@Composable
private fun RowScope.ExpandedPillDockSettingsChip(state: PillDockBarState, actions: PillDockBarActions) {
    PillDockTabChip(
        config =
            PillDockTabChipConfig(stringResource(R.string.action_settings), Icons.Outlined.Settings),
        selected = state.activeRootTab == MorphSheet.Settings,
        onClick = { selectDockRootTab(state.activeRootTab, MorphSheet.Settings, actions.onSelectMorphRoot) },
        modifier = Modifier.weight(DOCK_SETTINGS_WEIGHT).testTag("pill_dock_settings"),
    )
}

@Composable
private fun ExpandedPillDockBar(
    state: PillDockBarState,
    actions: PillDockBarActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpandedPillDockTabsChip(state = state, actions = actions)
        ExpandedPillDockMenuChip(state = state, actions = actions)
        ExpandedPillDockSettingsChip(state = state, actions = actions)
        PillDockCollapseButton(onCollapsePill = actions.onCollapsePill)
    }
}

@Composable
private fun PillDockTabChip(
    config: PillDockTabChipConfig,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipContentColor = pillDockTabChipColor(selected = selected)
    Box(
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(enabled = !selected, onClick = onClick)
                .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        PillDockTabChipContent(config = config, chipContentColor = chipContentColor, selected = selected)
    }
}
