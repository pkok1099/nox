@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import com.onlasdan.nox.ui.screens.AboutScreen
import com.onlasdan.nox.ui.screens.AdBlockingScreen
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    onOpenAdBlock: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleFollowSystemDark: () -> Unit = {},
    onToggleShowImages: () -> Unit,
    onToggleDesktopSiteGlobal: () -> Unit,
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
    onOpenFont: () -> Unit,
    onOpenTheme: () -> Unit,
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
    val rawTop = morphStack.lastOrNull()
    val currentTop =
        if ((rawTop as? MorphSheet.Picker)?.sheet is NoxSheet.PageInfoSheet) {
            null
        } else {
            rawTop
        }
    val stackDepth = morphStack.size
    val isExpanded = visible && currentTop != null
    val focusManager = LocalFocusManager.current
    val extActions = LocalExtendedFeatures.current.actions

    val lastFocusedStackKey = remember { arrayOf<Any?>(null) }
    SideEffect {
        val key = currentTop?.stackKey
        if (key != null && key != lastFocusedStackKey[0]) {
            focusManager.clearFocus()
        }
        lastFocusedStackKey[0] = key
    }

    val motionScheme = MaterialTheme.motionScheme
    val pillBoundsTransform =
        remember(motionScheme) {
            BoundsTransform { _, _ -> motionScheme.fastSpatialSpec() }
        }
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

    // K-07: the sheet's dismiss fraction is exposed by ExpandedPillContainer as a
    // lambda provider (see onDismissProgressProviderChanged), never as a Float state.
    // The scrim reads it inside graphicsLayer (Draw phase), so dragging the sheet
    // redraws the scrim without recomposing this overlay or restarting any effect.
    var dismissProgressProvider by remember { mutableStateOf<() -> Float>({ 0f }) }
    val scrimAlphaAnim = remember { Animatable(0f) }

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAlphaAnim.animateTo(SCRIM_ALPHA, motionScheme.defaultEffectsSpec())
        } else {
            // Capture current effective scrim alpha (accounting for drag-to-dismiss fade)
            // before resetting dismissProgressProvider so closing never flashes black.
            val currentEffective = (scrimAlphaAnim.value * (1f - dismissProgressProvider())).coerceIn(0f, SCRIM_ALPHA)
            scrimAlphaAnim.snapTo(currentEffective)
            dismissProgressProvider = { 0f }
            if (currentEffective > SCRIM_ALPHA_EPSILON) {
                scrimAlphaAnim.animateTo(0f, motionScheme.defaultEffectsSpec())
            } else {
                scrimAlphaAnim.snapTo(0f)
            }
        }
    }
    var scrimAcceptsInput by remember { mutableStateOf(false) }
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            scrimAcceptsInput = false
            delay(SCRIM_INPUT_DELAY_MS)
            scrimAcceptsInput = true
        } else {
            scrimAcceptsInput = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim behind morphed pill stack.
        // K-04: always composed as one opaque black Box; alpha is evaluated in the
        // Draw phase (the graphicsLayer lambda reads scrimAlpha and the dismiss
        // provider), so neither the fade nor a sheet drag recomposes this scope.
        // No `if (alpha > 0.01f)` gate: an alpha-0 Box with no clickable consumes
        // no input, exactly like the absent Box did.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (scrimAlphaAnim.value * (1f - dismissProgressProvider())).coerceIn(0f, 1f)
                    }.background(Color.Black)
                    .then(
                        if (isExpanded) {
                            Modifier.clickable(
                                enabled = scrimAcceptsInput,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (currentTop == MorphSheet.Menu) {
                                        onCollapseAll()
                                    } else {
                                        onPopMorph()
                                    }
                                },
                            )
                        } else {
                            Modifier
                        },
                    ),
        )

        // Morphing Navbar Pill & Stacked Expanded Containers
        AnimatedVisibility(
            visible = visible,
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
                val density = LocalDensity.current
                val layoutDirection = LocalLayoutDirection.current
                val containerSize = LocalWindowInfo.current.containerSize
                val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
                val topInsetPx =
                    with(LocalContext.current.resources) {
                        val resId = getIdentifier("status_bar_height", "dimen", "android")
                        if (resId > 0) {
                            getDimensionPixelSize(resId)
                        } else {
                            0
                        }
                    }
                val bottomInsetPx = bottomInsets.getBottom(density)
                val leftInsetPx = bottomInsets.getLeft(density, layoutDirection)
                val rightInsetPx = bottomInsets.getRight(density, layoutDirection)
                val availWidth =
                    with(density) { (containerSize.width - leftInsetPx - rightInsetPx).coerceAtLeast(0).toDp() }
                val availHeight =
                    with(density) { (containerSize.height - topInsetPx - bottomInsetPx).coerceAtLeast(0).toDp() }
                val safePanelAvailHeight = (availHeight - 16.dp).coerceAtLeast(180.dp)

                val collapsedWidth = (availWidth - 88.dp).coerceIn(260.dp, 400.dp)
                val expandedWidth = (availWidth - 20.dp).coerceAtMost(600.dp).coerceAtLeast(collapsedWidth)
                val fullScreenWidth = availWidth.coerceAtMost(680.dp).coerceAtLeast(expandedWidth)

                var lastNonNullSheet by remember { mutableStateOf<MorphSheet>(MorphSheet.Menu) }
                var lastNonNullDepth by remember { mutableIntStateOf(1) }
                SideEffect {
                    if (currentTop != null) {
                        lastNonNullSheet = currentTop
                        lastNonNullDepth = stackDepth
                    }
                }

                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentTop != null,
                        transitionSpec = {
                            if (targetState) {
                                fadeIn(motionScheme.fastEffectsSpec()) togetherWith
                                    fadeOut(motionScheme.fastEffectsSpec())
                            } else {
                                // Collapsing sheet -> pill: keep entering pill opaque immediately
                                // so SharedElement morph never dips alpha or flickers
                                androidx.compose.animation.EnterTransition.None togetherWith
                                    androidx.compose.animation.ExitTransition.None
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "morph_pill_expand_collapse",
                    ) { expanded ->
                        if (!expanded) {
                            // K-01: while the morph transition runs, both branches are
                            // composed at once — keep both blurs off and show the solid
                            // backing; blur returns once the transition settles.
                            // `isRunning` is a boolean State: Composition only
                            // invalidates when it flips, never per animation frame.
                            val morphRunning = this@AnimatedContent.transition.isRunning
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 16.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                val colors = LocalNoxColors.current
                                with(this@SharedTransitionLayout) {
                                    Surface(
                                        modifier =
                                            Modifier
                                                .sharedElement(
                                                    sharedContentState =
                                                        rememberSharedContentState(
                                                            key = PillSharedElementKey.Container,
                                                        ),
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    boundsTransform = pillBoundsTransform,
                                                ).graphicsLayer {
                                                    compositingStrategy = CompositingStrategy.Auto
                                                }.width(collapsedWidth)
                                                .height(64.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .testTag("morphing_navbar_pill")
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                ) { /* consume clicks on pill */ },
                                        shape = RoundedCornerShape(999.dp),
                                        color =
                                            if (LocalFrostedBackdropState.current?.backdropStyle ==
                                                "Transparan"
                                            ) {
                                                Color.Transparent
                                            } else {
                                                NoxPalette.GlassMenu
                                            },
                                        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                                        shadowElevation = 10.dp,
                                    ) {
                                        val pillBackdropBase =
                                            if (LocalFrostedBackdropState.current?.backdropStyle ==
                                                "Transparan"
                                            ) {
                                                Color.Transparent
                                            } else {
                                                NoxPalette.GlassMenu
                                            }
                                        Box(contentAlignment = Alignment.Center) {
                                            FrostedGlassBackdrop(
                                                tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
                                                blurRadius = 26.dp,
                                                noiseAlpha = 0.015f,
                                                blurEnabled = !morphRunning,
                                                modifier =
                                                    Modifier
                                                        .matchParentSize()
                                                        .zIndex(1f),
                                            )
                                            val bottomIsHistory = settings.addressBarButton == "Tab"
                                            CollapsedNavbarPillRow(
                                                tabCount = tabs.size,
                                                bottomIsHistory = bottomIsHistory,
                                                enabled = !isExpanded,
                                                onBack = onBack,
                                                onForward = onForward,
                                                onHome = onHome,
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
                                                        onNewTabLongPress
                                                    },
                                                onMenuClick = { onSelectMorphRoot(MorphSheet.Menu) },
                                                modifier =
                                                    Modifier
                                                        .zIndex(2f)
                                                        .fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // K-01: same morph gate as the collapsed pill (see above).
                            val morphRunning = this@AnimatedContent.transition.isRunning
                            val displayedSheet = currentTop ?: lastNonNullSheet
                            val displayedDepth =
                                if (currentTop != null) {
                                    stackDepth
                                } else {
                                    lastNonNullDepth
                                }
                            val targetHeight =
                                computeMorphSheetHeight(
                                    sheet = displayedSheet,
                                    availHeight = safePanelAvailHeight,
                                    activeMenuCount = settings.activeMenuItems.size,
                                )
                            val showDockBar = displayedSheet.isRootDockTab
                            val showSettingsBack =
                                displayedSheet == MorphSheet.Settings &&
                                    morphStack.dropLast(1).lastOrNull() == MorphSheet.Menu

                            val submenuTransition =
                                updateTransition(
                                    targetState = displayedSheet to displayedDepth,
                                    label = "morph_submenu_content",
                                )
                            ExpandedPillContainer(
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedContent,
                                isCollapsing = currentTop == null,
                                sheetKey = displayedSheet.stackKey,
                                availHeight = availHeight,
                                panelWidth = expandedWidth,
                                collapsedWidth = collapsedWidth,
                                fullScreenWidth = fullScreenWidth,
                                targetHeight = targetHeight,
                                showDockBar = showDockBar,
                                activeRootTab = displayedSheet.takeIf { it.isRootDockTab },
                                tabCount = tabs.size,
                                bottomDockIsHistory = settings.addressBarButton == "Tab",
                                menuLowerToHalfTrigger = menuLowerToHalfTrigger,
                                menuDismissTrigger = menuDismissTrigger,
                                onMenuAnchorChanged = onMenuAnchorChanged,
                                onDismissProgressProviderChanged = { dismissProgressProvider = it },
                                morphSettled = !morphRunning && !submenuTransition.isRunning,
                                boundsTransform = pillBoundsTransform,
                                predictiveBackProgressProvider = { predictiveBackProgress },
                                onSelectMorphRoot = onSelectMorphRoot,
                                onDismissStep = onPopMorph,
                                onCollapseAll = onCollapseAll,
                            ) {
                                submenuTransition.AnimatedContent(
                                    contentKey = { "${it.first.stackKey}_${it.second}" },
                                    transitionSpec = {
                                        val isRootSwitch =
                                            initialState.first.isRootDockTab &&
                                                targetState.first.isRootDockTab &&
                                                initialState.second == targetState.second
                                        when {
                                            isRootSwitch -> {
                                                (
                                                    fadeIn(motionScheme.fastEffectsSpec()) +
                                                        scaleIn(
                                                            initialScale = 0.985f,
                                                            animationSpec = motionScheme.fastSpatialSpec(),
                                                        )
                                                ) togetherWith
                                                    fadeOut(motionScheme.fastEffectsSpec())
                                            }

                                            targetState.second >= initialState.second -> {
                                                (
                                                    slideInVertically(
                                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                                    ) { (it * SLIDE_OFFSET_FRACTION).roundToInt() } +
                                                        fadeIn(motionScheme.fastEffectsSpec())
                                                ) togetherWith
                                                    (
                                                        scaleOut(
                                                            targetScale = 0.96f,
                                                            animationSpec = motionScheme.fastSpatialSpec(),
                                                        ) +
                                                            fadeOut(motionScheme.fastEffectsSpec())
                                                    )
                                            }

                                            else -> {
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
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                ) { (targetSheet, _) ->
                                    when (targetSheet) {
                                        MorphSheet.Tabs -> {
                                            TabSwitcherPanelContent(
                                                tabs = tabs,
                                                activeTabId = activeTab?.id,
                                                onSelectTab = onSelectTab,
                                                onCloseTab = onCloseTab,
                                                onNewTab = onNewTab,
                                                onReloadActive = onReloadActive,
                                                onDone = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Menu -> {
                                            MenuPanelContent(
                                                settings = settings,
                                                isDesktopActive = activeTab?.isDesktopSite == true,
                                                isIncognitoNext = isIncognitoNext,
                                                onMenuItemClick = onMenuItemClick,
                                                onReorderMenuItems = onReorderMenuItems,
                                                onCustomizeMenu = { onPushMorph(MorphSheet.CustomizeMenu) },
                                            )
                                        }

                                        MorphSheet.Settings -> {
                                            SettingsPanelContent(
                                                settings = settings,
                                                cacheSizeMb = cacheSizeMb,
                                                showBackButton = showSettingsBack,
                                                onBack = onPopMorph,
                                                onOpenUserAgent = onOpenUserAgent,
                                                onClearCache = onClearCache,
                                                onOpenClearData = { onPushMorph(MorphSheet.ClearData) },
                                                onOpenAdBlock = onOpenAdBlock,
                                                onOpenSiteConfig = { onPushMorph(MorphSheet.SiteConfig) },
                                                onOpenPasswordManager = { onPushMorph(MorphSheet.PasswordManager) },
                                                onToggleNightMode = onToggleNightMode,
                                                onToggleFollowSystemDark = onToggleFollowSystemDark,
                                                onToggleShowImages = onToggleShowImages,
                                                onToggleDesktopSiteGlobal = onToggleDesktopSiteGlobal,
                                                onToggleSearchSuggestions = onToggleSearchSuggestions,
                                                onOpenReaderMode = { onPushMorph(MorphSheet.ReaderMode) },
                                                onOpenToolbars = { onPushMorph(MorphSheet.Toolbars) },
                                                onOpenCustomization = { onPushMorph(MorphSheet.Customization) },
                                                onOpenCustomizeMenu = { onPushMorph(MorphSheet.CustomizeMenu) },
                                                onOpenCustomizeContext = {
                                                    onPushMorph(
                                                        MorphSheet.CustomizeContextMenu,
                                                    )
                                                },
                                                onOpenHomepage = onOpenHomepage,
                                                onOpenSearchEngine = onOpenSearchEngine,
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
                                        }

                                        MorphSheet.Tools -> {
                                            ToolsScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onFindInPage = onFindInPage,
                                                onViewSource = onViewSource,
                                                onReaderMode = onReaderMode,
                                                onToggleShowImages = onToggleShowImages,
                                                onOpenUserAgent = onOpenUserAgent,
                                                onOpenSiteConfig = { onPushMorph(MorphSheet.SiteConfig) },
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Bookmarks -> {
                                            BookmarksScreen(
                                                bookmarks = bookmarks,
                                                onBack = onPopMorph,
                                                onOpenBookmark = onOpenUrlFromData,
                                                onDeleteBookmark = onDeleteBookmark,
                                                onImportUri = onImportBookmarksUri,
                                                onExportUri = onExportBookmarksUri,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.History -> {
                                            HistoryScreen(
                                                history = history,
                                                onBack = onPopMorph,
                                                onOpenHistory = onOpenUrlFromData,
                                                onDeleteHistoryItem = onDeleteHistoryItem,
                                                onClearAllHistory = onClearAllHistory,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Downloads -> {
                                            DownloadsScreen(
                                                downloads = downloads,
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onDownloadClick = onOpenDownloadFile,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.SavedPages -> {
                                            val ext = LocalExtendedFeatures.current
                                            SavedPagesScreen(
                                                savedPages = ext.state.savedPages,
                                                onBack = onPopMorph,
                                                onOpenSavedPage = ext.actions.onOpenSavedPageFile,
                                                onDeleteSavedPage = ext.actions.onDeleteSavedPage,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.ResourceSniffer -> {
                                            val ext = LocalExtendedFeatures.current
                                            ResourceSnifferScreen(
                                                resources = ext.state.sniffedResources,
                                                onBack = onPopMorph,
                                                onRescan = ext.actions.onRescanSniffer,
                                                onCopyUrl = { url -> ext.actions.onCopyText("URL media", url) },
                                                onDownloadResource = ext.actions.onDownloadSniffed,
                                                onPlayExternal = ext.actions.onPlaySniffedExternal,
                                                onClear = ext.actions.onClearSniffer,
                                                showPopupButton = settings.advanced.showSnifferButton,
                                                onToggleShowPopupButton = ext.actions.onToggleShowSnifferButton,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.NetworkLog -> {
                                            val ext = LocalExtendedFeatures.current
                                            NetworkLogScreen(
                                                entries = ext.state.networkLogs,
                                                onBack = onPopMorph,
                                                onCopyUrl = { url -> ext.actions.onCopyText("URL", url) },
                                                onBlockDomain = ext.actions.onBlockDomainFromLog,
                                                onClear = ext.actions.onClearNetworkLog,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.AdBlocking -> {
                                            val ext = LocalExtendedFeatures.current
                                            AdBlockingScreen(
                                                settings = settings,
                                                subscriptions = ext.state.adFilterSubscriptions,
                                                blockedSessionCount = ext.state.blockedSessionCount,
                                                activeTabBlockedCount = ext.state.activeTabBlockedCount,
                                                totalAdsBlocked = ext.state.totalAdsBlocked,
                                                activeRuleCount = ext.state.activeAdRuleCount,
                                                isUpdatingFilters = ext.state.isUpdatingFilters,
                                                onBack = onPopMorph,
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
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Scripts -> {
                                            val ext = LocalExtendedFeatures.current
                                            ScriptsScreen(
                                                settings = settings,
                                                scripts = ext.state.userScripts,
                                                isUpdatingScripts = ext.state.isUpdatingScripts,
                                                onBack = onPopMorph,
                                                onToggleScriptsEnabled = ext.actions.onToggleScriptsEnabled,
                                                onCycleUpdateInterval = ext.actions.onCycleScriptsUpdateInterval,
                                                onUpdateAllScripts = ext.actions.onUpdateAllScripts,
                                                onSaveScript = ext.actions.onSaveUserScript,
                                                onToggleScript = ext.actions.onToggleUserScript,
                                                onDeleteScript = ext.actions.onDeleteUserScript,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.WebDavSync -> {
                                            val ext = LocalExtendedFeatures.current
                                            WebDavSyncScreen(
                                                settings = settings,
                                                isSyncing = ext.state.isSyncingWebDav,
                                                onBack = onPopMorph,
                                                onSaveWebDavConfig = ext.actions.onSaveWebDavConfig,
                                                onUploadSync = ext.actions.onUploadWebDavSync,
                                                onDownloadSync = ext.actions.onDownloadWebDavSync,
                                                onExportFullDataUri = ext.actions.onExportFullBackup,
                                                onImportFullDataUri = ext.actions.onImportFullBackup,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.ClearData -> {
                                            ClearDataScreen(
                                                initialSelection = settings.clearDataSelection,
                                                onBack = onPopMorph,
                                                onConfirmClear = onConfirmClearData,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.SiteConfig -> {
                                            SiteConfigScreen(
                                                siteConfig = settings.siteConfig,
                                                userAgentName = settings.userAgentName,
                                                onBack = onPopMorph,
                                                onOpenUserAgent = onOpenUserAgent,
                                                onUpdateSiteConfig = onUpdateSiteConfig,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.ReaderMode -> {
                                            ReaderModeScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onToggleConfirm = onToggleReaderConfirm,
                                                onSelectTheme = onSelectReaderTheme,
                                                onTextSizeChange = onReaderTextSizeChange,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Toolbars -> {
                                            ToolbarsScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onToggleAutoHide = {
                                                    onUpdateSettings {
                                                        it.copy(
                                                            autoHideToolbars = !it.autoHideToolbars,
                                                        )
                                                    }
                                                },
                                                onToggleTabBar = {
                                                    onUpdateSettings { it.copy(enableTabBar = !it.enableTabBar) }
                                                },
                                                onCycleUrlFieldContent = {
                                                    onUpdateSettings {
                                                        val next =
                                                            if (it.urlFieldContent ==
                                                                com.onlasdan.nox.data.model.UrlFieldContent.DOMAIN
                                                            ) {
                                                                com.onlasdan.nox.data.model.UrlFieldContent.FULL_URL
                                                            } else {
                                                                com.onlasdan.nox.data.model.UrlFieldContent.DOMAIN
                                                            }
                                                        it.copy(urlFieldContent = next)
                                                    }
                                                },
                                                onToggleColorMode = {
                                                    onUpdateSettings {
                                                        it.copy(
                                                            colorModeAutoAdjust = !it.colorModeAutoAdjust,
                                                        )
                                                    }
                                                },
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Privacy -> {
                                            PrivacyScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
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
                                                onToggleDoNotSell = {
                                                    onUpdateSettings {
                                                        it.copy(
                                                            privacy =
                                                                it.privacy.copy(
                                                                    doNotSellOrShareData =
                                                                        !it.privacy.doNotSellOrShareData,
                                                                ),
                                                        )
                                                    }
                                                },
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Advanced -> {
                                            AdvancedScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onToggle = onToggleAdvanced,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.PasswordManager -> {
                                            PasswordManagerScreen(
                                                offerToSave = settings.offerToSavePasswords,
                                                onBack = onPopMorph,
                                                onToggleOfferToSave = {
                                                    onUpdateSettings {
                                                        it.copy(offerToSavePasswords = !it.offerToSavePasswords)
                                                    }
                                                },
                                                onToastMessage = onToastMessage,
                                                neverSaveDomains = settings.neverSavePasswordDomains,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.Customization -> {
                                            CustomizationScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onUpdateCustomization = onUpdateCustomization,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.CustomizeMenu -> {
                                            CustomizeMenuScreen(
                                                activeItems = settings.activeMenuItems,
                                                onBack = onPopMorph,
                                                onToggleItem = onToggleCustomizeMenuItem,
                                                onMoveItem = onMoveCustomizeMenuItem,
                                                onReset = onResetCustomizeMenuItems,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.CustomizeContextMenu -> {
                                            CustomizeContextMenuScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onToggleItem = onToggleContextMenuItem,
                                                onReset = onResetContextMenuItems,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.ProxySettings -> {
                                            ProxySettingsScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onApplyProxy = onApplyProxy,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.DnsSettings -> {
                                            DnsSettingsScreen(
                                                settings = settings,
                                                dnsTestState = dnsTestState,
                                                onBack = onPopMorph,
                                                onApplyDns = onApplyDns,
                                                onTestDns = onTestDns,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.FontSettings -> {
                                            FontSettingsScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onSelectFontFamily = { family ->
                                                    onUpdateSettings { it.copy(fontChoice = family) }
                                                },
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
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.ThemeSettings -> {
                                            ThemeSettingsScreen(
                                                settings = settings,
                                                onBack = onPopMorph,
                                                onToggleNightMode = onToggleNightMode,
                                                onToggleDynamicColor = { extActions.onToggleDynamicColor() },
                                                onToggleBlurEffect = { extActions.onToggleBlurEffect() },
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        MorphSheet.About -> {
                                            AboutScreen(
                                                onBack = onPopMorph,
                                                inSheet = true,
                                                onCloseSheet = onCollapseAll,
                                            )
                                        }

                                        is MorphSheet.Picker -> {
                                            val sheet = targetSheet.sheet
                                            Column(modifier = Modifier.fillMaxSize()) {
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
                                                Column(
                                                    modifier =
                                                        Modifier
                                                            .weight(1f)
                                                            .fillMaxWidth()
                                                            .verticalScroll(rememberScrollState())
                                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                                ) {
                                                    NoxSheetContentBody(
                                                        sheet = sheet,
                                                        initialClearSelection = settings.clearDataSelection,
                                                        onDismissTop = onPopMorph,
                                                        onConfirmPadam = onConfirmPadam,
                                                        onConfirmClearOnExit = onConfirmClearOnExit,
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
                                                    Spacer(modifier = Modifier.height(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeMorphSheetHeight(
    sheet: MorphSheet?,
    availHeight: Dp,
    activeMenuCount: Int,
): Dp {
    val maxBound = (availHeight - 24.dp).coerceAtLeast(180.dp)
    val raw =
        when (sheet) {
            null -> {
                60.dp
            }

            MorphSheet.Tabs -> {
                (availHeight * TABS_SHEET_HEIGHT_FRACTION).coerceIn(300.dp, 580.dp)
            }

            MorphSheet.Menu -> {
                val menuRows = ((activeMenuCount + MENU_COLUMNS - 1) / MENU_COLUMNS).coerceAtLeast(1)
                val targetMenuHeight = (MENU_BASE_HEIGHT_DP + menuRows * MENU_ROW_HEIGHT_DP + MENU_EXTRA_PADDING_DP).dp
                targetMenuHeight.coerceIn(320.dp, (availHeight * MENU_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 540.dp))
            }

            MorphSheet.Settings,
            MorphSheet.Bookmarks,
            MorphSheet.History,
            MorphSheet.Downloads,
            MorphSheet.SavedPages,
            MorphSheet.ResourceSniffer,
            MorphSheet.NetworkLog,
            MorphSheet.AdBlocking,
            MorphSheet.Scripts,
            MorphSheet.WebDavSync,
            MorphSheet.SiteConfig,
            MorphSheet.ReaderMode,
            MorphSheet.Customization,
            MorphSheet.CustomizeMenu,
            MorphSheet.CustomizeContextMenu,
            MorphSheet.DnsSettings,
            MorphSheet.ClearData,
            MorphSheet.Advanced,
            MorphSheet.PasswordManager,
            -> {
                (availHeight * SETTINGS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 700.dp)
            }

            MorphSheet.Tools -> {
                (availHeight * TOOLS_SHEET_HEIGHT_FRACTION).coerceIn(340.dp, 640.dp)
            }

            MorphSheet.Toolbars,
            MorphSheet.Privacy,
            MorphSheet.ProxySettings,
            MorphSheet.FontSettings,
            MorphSheet.ThemeSettings,
            MorphSheet.About,
            -> {
                (availHeight * SMALL_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 540.dp)
            }

            is MorphSheet.Picker -> {
                when (sheet.sheet) {
                    is NoxSheet.UserAgentPicker,
                    is NoxSheet.SearchEnginePicker,
                    is NoxSheet.TranslatePicker,
                    -> {
                        (availHeight * PICKER_SHEET_HEIGHT_FRACTION).coerceIn(320.dp, 520.dp)
                    }

                    is NoxSheet.ClearOnExit -> {
                        (availHeight * CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION).coerceIn(
                            360.dp,
                            560.dp,
                        )
                    }

                    is NoxSheet.CustomSearchEngineInput,
                    is NoxSheet.PageInfoSheet,
                    is NoxSheet.ReportAbuseSheet,
                    -> {
                        390.dp
                    }

                    is NoxSheet.HomepagePicker,
                    is NoxSheet.DownloadManagerPicker,
                    is NoxSheet.DownloadLocationPicker,
                    is NoxSheet.RightSidebarPicker,
                    is NoxSheet.AddressBarButtonPicker,
                    is NoxSheet.TabDisplayFormPicker,
                    is NoxSheet.VideoPlayerPicker,
                    is NoxSheet.OrientationPicker,
                    is NoxSheet.LanguagePicker,
                    is NoxSheet.FontPicker,
                    is NoxSheet.TextSizeQuickPicker,
                    -> {
                        360.dp
                    }

                    is NoxSheet.CustomUserAgentInput,
                    is NoxSheet.CustomHomepageUrlInput,
                    is NoxSheet.PadamConfirm,
                    is NoxSheet.AdBlockingPreview,
                    -> {
                        290.dp
                    }
                }
            }
        }
    return raw.coerceAtMost(maxBound)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollapsedNavbarPillRow(
    tabCount: Int,
    bottomIsHistory: Boolean = false,
    enabled: Boolean = true,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onTabsClick: () -> Unit,
    onTabsLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(
            onClick = onBack,
            enabled = enabled,
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("toolbar_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Kembali",
                tint = Color.White,
            )
        }
        IconButton(
            onClick = onForward,
            enabled = enabled,
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("toolbar_forward_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Maju",
                tint = Color.White,
            )
        }
        IconButton(
            onClick = onHome,
            enabled = enabled,
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("toolbar_home_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = "Beranda",
                tint = Color.White,
            )
        }
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onTabsClick,
                        onLongClick = onTabsLongClick,
                    ).testTag("toolbar_tabs_button"),
            contentAlignment = Alignment.Center,
        ) {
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
        IconButton(
            onClick = onMenuClick,
            enabled = enabled,
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("toolbar_menu_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu",
                tint = Color.White,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ExpandedPillContainer(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    isCollapsing: Boolean,
    sheetKey: String,
    availHeight: Dp,
    panelWidth: Dp,
    collapsedWidth: Dp,
    fullScreenWidth: Dp,
    targetHeight: Dp,
    showDockBar: Boolean,
    activeRootTab: MorphSheet?,
    tabCount: Int,
    bottomDockIsHistory: Boolean,
    menuLowerToHalfTrigger: Int,
    menuDismissTrigger: Int,
    onMenuAnchorChanged: (MenuSheetAnchor) -> Unit,
    onDismissProgressProviderChanged: (() -> Float) -> Unit,
    morphSettled: Boolean = true,
    boundsTransform: BoundsTransform,
    predictiveBackProgressProvider: () -> Float = { 0f },
    onSelectMorphRoot: (MorphSheet) -> Unit,
    onDismissStep: () -> Unit,
    onCollapseAll: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isMenuSheet = sheetKey == MorphSheet.Menu.stackKey || sheetKey == MorphSheet.Settings.stackKey
    val density = LocalDensity.current
    val defaultBottomPad = 16.dp
    val availHeightPx = with(density) { availHeight.toPx() }.coerceAtLeast(MIN_AVAIL_HEIGHT_PX)
    val defaultBottomPadPx = with(density) { defaultBottomPad.toPx() }
    val halfHeightPx =
        with(density) { targetHeight.toPx() }
            .coerceIn(MIN_HALF_HEIGHT_PX, (availHeightPx - defaultBottomPadPx).coerceAtLeast(MIN_HALF_HEIGHT_PX))
    val halfTopOffsetPx = (availHeightPx - defaultBottomPadPx - halfHeightPx).coerceAtLeast(1f)

    val motionScheme = MaterialTheme.motionScheme
    val dragScope = rememberCoroutineScope()
    val topOffsetAnim = remember { Animatable(halfTopOffsetPx) }
    var slideDismissedFired by remember(isMenuSheet, sheetKey) { mutableStateOf(false) }
    var isActivelyDragging by remember(sheetKey) { mutableStateOf(false) }
    val dismissThresholdPx =
        ((availHeightPx - halfTopOffsetPx) * DISMISS_FRACTION).coerceAtLeast(
            MIN_DISMISS_THRESHOLD_PX,
        )
    val expandSpring = remember(motionScheme) { motionScheme.fastSpatialSpec<Float>() }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isImeOpen = imeBottomPx > 0

    // When IME opens inside Menu/Settings (e.g. searching), expand sheet to top of available
    // above-keyboard space so the keyboard never covers the search bar or results.
    LaunchedEffect(isMenuSheet, isImeOpen) {
        if (isMenuSheet && isImeOpen && !slideDismissedFired) {
            topOffsetAnim.animateTo(0f, expandSpring)
        }
    }

    LaunchedEffect(sheetKey, halfTopOffsetPx, isMenuSheet, isImeOpen) {
        if (isMenuSheet && !isImeOpen && !slideDismissedFired && topOffsetAnim.value > 2f && !topOffsetAnim.isRunning) {
            topOffsetAnim.animateTo(halfTopOffsetPx, expandSpring)
        }
    }

    fun applyFreeDragDelta(deltaY: Float): Float {
        isActivelyDragging = true
        val current = topOffsetAnim.value
        val next = (current + deltaY).coerceIn(0f, availHeightPx)
        val consumed = next - current
        if (consumed != 0f) {
            dragScope.launch { topOffsetAnim.snapTo(next) }
        }
        return consumed
    }

    fun checkFreeDragRelease(velocityY: Float = 0f) {
        isActivelyDragging = false
        if (!isMenuSheet || slideDismissedFired) {
            return
        }
        val current = topOffsetAnim.value
        val shouldDismiss =
            current > halfTopOffsetPx + dismissThresholdPx ||
                (current > halfTopOffsetPx + DRAG_NUDGE_PX && velocityY > FLING_DISMISS_VELOCITY)
        val shouldExpandFull =
            (velocityY < FLING_EXPAND_VELOCITY && current < halfTopOffsetPx) ||
                current < (halfTopOffsetPx * EXPAND_FRACTION)
        if (shouldDismiss) {
            slideDismissedFired = true
            onCollapseAll()
        } else if (velocityY > FLING_COLLAPSE_VELOCITY && current < halfTopOffsetPx) {
            dragScope.launch { topOffsetAnim.animateTo(halfTopOffsetPx, expandSpring) }
        } else if (shouldExpandFull && current > HALF) {
            dragScope.launch { topOffsetAnim.animateTo(0f, expandSpring) }
        }
        // Otherwise: no snap-back on slow drag — keep the sheet where the user placed it.
    }

    val freeDraggableState =
        rememberDraggableState { delta ->
            if (isMenuSheet) {
                applyFreeDragDelta(delta)
            }
        }

    val menuNestedScrollConnection =
        remember(isMenuSheet, halfTopOffsetPx, availHeightPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (!isMenuSheet || source != NestedScrollSource.UserInput) {
                        return Offset.Zero
                    }
                    val current = topOffsetAnim.value
                    // Only intercept upward drag (expand) or dragging back up from below half;
                    // let inner list scroll back to top first on downward drag before onPostScroll pulls the sheet.
                    return if ((available.y < 0f && current > HALF) ||
                        (available.y > 0f && current > halfTopOffsetPx + HALF)
                    ) {
                        val consumedY = applyFreeDragDelta(available.y)
                        Offset(0f, consumedY)
                    } else {
                        Offset.Zero
                    }
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (!isMenuSheet || source != NestedScrollSource.UserInput) {
                        return Offset.Zero
                    }
                    return if (available.y > 0f) {
                        val consumedY = applyFreeDragDelta(available.y)
                        Offset(0f, consumedY)
                    } else {
                        Offset.Zero
                    }
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (!isMenuSheet) {
                        return Velocity.Zero
                    }
                    val current = topOffsetAnim.value
                    return if ((available.y < 0f && current > HALF) || current > halfTopOffsetPx + HALF) {
                        checkFreeDragRelease(available.y)
                        Velocity(0f, available.y)
                    } else {
                        Velocity.Zero
                    }
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (!isMenuSheet) {
                        return Velocity.Zero
                    }
                    checkFreeDragRelease(available.y)
                    return Velocity.Zero
                }
            }
        }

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

    var lastLowerTrigger by remember { mutableIntStateOf(menuLowerToHalfTrigger) }
    LaunchedEffect(menuLowerToHalfTrigger) {
        if (isMenuSheet && menuLowerToHalfTrigger > lastLowerTrigger) {
            lastLowerTrigger = menuLowerToHalfTrigger
            topOffsetAnim.animateTo(halfTopOffsetPx, expandSpring)
        } else {
            lastLowerTrigger = menuLowerToHalfTrigger
        }
    }

    var lastDismissTrigger by remember { mutableIntStateOf(menuDismissTrigger) }
    LaunchedEffect(menuDismissTrigger) {
        if (isMenuSheet && menuDismissTrigger > lastDismissTrigger) {
            lastDismissTrigger = menuDismissTrigger
            onCollapseAll()
        } else {
            lastDismissTrigger = menuDismissTrigger
        }
    }

    val nonMenuDragAnim = remember(sheetKey) { Animatable(0f) }

    // K-02: morph size is animated in px and applied in the Layout phase
    // (Modifier.layout below), never as .width()/.height() from Composition.
    // Size is a spatial property (M3E §2.3) — theme spatial spec, no hand-tuned spring.
    val panelWidthPx = with(density) { panelWidth.toPx().roundToInt() }
    val collapsedWidthPx = with(density) { collapsedWidth.toPx().roundToInt() }
    val fullScreenWidthPx = with(density) { fullScreenWidth.toPx().roundToInt() }
    val targetHeightPx = with(density) { targetHeight.toPx().roundToInt() }
    val animatedWidthPx by animateIntAsState(
        targetValue =
            if (isCollapsing) {
                collapsedWidthPx
            } else {
                panelWidthPx
            },
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_width",
    )
    val animatedHeightPx by animateIntAsState(
        targetValue = targetHeightPx,
        animationSpec = motionScheme.fastSpatialSpec<Int>(),
        label = "pill_expanded_height",
    )

    // K-02/K-03/K-07: drag-derived geometry. These are plain local functions —
    // NOT Composition reads. They are only ever called from a Layout/Draw lambda,
    // from a derivedStateOf calculation, or from the dismiss provider below, so the
    // drag offset is evaluated in the Layout/Draw phase and never recomposes this
    // scope. Never call them to compute a Modifier argument in the body below.
    fun dragTopOffsetPx(): Float =
        if (isMenuSheet) {
            topOffsetAnim.value.coerceIn(0f, availHeightPx)
        } else {
            halfTopOffsetPx
        }

    fun dragExpandFraction(): Float {
        if (!isMenuSheet || halfTopOffsetPx <= 0f) {
            return 0f
        }
        return ((halfTopOffsetPx - dragTopOffsetPx()) / halfTopOffsetPx).coerceIn(0f, 1f)
    }

    fun dragDismissFraction(): Float {
        if (!isMenuSheet || availHeightPx <= halfTopOffsetPx) {
            return 0f
        }
        return ((dragTopOffsetPx() - halfTopOffsetPx) / (availHeightPx - halfTopOffsetPx)).coerceIn(0f, 1f)
    }

    // K-07: expose the dismiss fraction as a lambda provider. The parent scrim reads
    // it inside graphicsLayer (Draw phase). The provider instance only changes when
    // its keys change (sheet/anchors), so handing it over in SideEffect writes the
    // parent exactly once per sheet — zero coroutines and zero parent writes per
    // drag pixel. (The old LaunchedEffect(dismissFraction) restarted per pixel.)
    /**
     * The dismiss progress provider of the pill shared element key.
     */
    val dismissProgressProvider: () -> Float =
        remember(topOffsetAnim, isMenuSheet, availHeightPx, halfTopOffsetPx) {
            {
                if (isMenuSheet) {
                    dragDismissFraction()
                } else {
                    0f
                }
            }
        }
    SideEffect {
        onDismissProgressProviderChanged(dismissProgressProvider)
    }

    val isResizing by remember(panelWidthPx, collapsedWidthPx, targetHeightPx, isCollapsing) {
        derivedStateOf {
            val targetW =
                if (isCollapsing) {
                    collapsedWidthPx
                } else {
                    panelWidthPx
                }
            animatedWidthPx != targetW || animatedHeightPx != targetHeightPx
        }
    }
    val blurEnabled by remember(morphSettled, isCollapsing) {
        derivedStateOf {
            morphSettled &&
                !isCollapsing &&
                !isResizing &&
                !isActivelyDragging &&
                !topOffsetAnim.isRunning &&
                !nonMenuDragAnim.isRunning
        }
    }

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
    val panelCornerRadius by remember {
        derivedStateOf {
            (
                ((panelCornerRadiusState.value.value / 2f).roundToInt() * 2).coerceIn(
                    MIN_PANEL_CORNER_RADIUS_DP,
                    MAX_PANEL_CORNER_RADIUS_DP,
                )
            ).dp
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        with(sharedTransitionScope) {
            Surface(
                modifier =
                    Modifier
                        .sharedElement(
                            sharedContentState =
                                rememberSharedContentState(
                                    key = PillSharedElementKey.Container,
                                ),
                            animatedVisibilityScope = animatedVisibilityScope,
                            boundsTransform = boundsTransform,
                        )
                        // K-03: translation/alpha evaluated in the Draw phase — the drag
                        // offset is read inside this lambda, never in Composition.
                        // K-03: bottom padding (16dp -> 0dp on expand) MUST precede graphicsLayer(Offscreen),
                        // otherwise the offscreen layer clips the top 16dp (including sheet_drag_handle) in Half mode.
                        .offset {
                            val bottomPadPx = (defaultBottomPadPx * (1f - dragExpandFraction())).roundToInt()
                            IntOffset(0, -bottomPadPx)
                        }.graphicsLayer {
                            val targetAlpha =
                                when {
                                    isCollapsing -> {
                                        1f
                                    }

                                    isMenuSheet -> {
                                        (1f - dragDismissFraction() * MENU_DISMISS_SCALE_FACTOR).coerceIn(
                                            MENU_MIN_SCALE,
                                            1f,
                                        )
                                    }

                                    else -> {
                                        1f
                                    }
                                }
                            compositingStrategy =
                                if (targetAlpha < OPAQUE_ALPHA_THRESHOLD) {
                                    CompositingStrategy.Offscreen
                                } else {
                                    CompositingStrategy.Auto
                                }
                            val backProgress = predictiveBackProgressProvider().coerceIn(0f, 1f)
                            val backScale = 1f - (backProgress * BACK_SCALE_FACTOR)
                            scaleX = backScale
                            scaleY = backScale
                            transformOrigin = TransformOrigin(HALF, 1f)
                            val baseTransY =
                                when {
                                    isImeOpen -> 0f
                                    isMenuSheet -> (dragTopOffsetPx() - halfTopOffsetPx).coerceAtLeast(0f)
                                    else -> nonMenuDragAnim.value.coerceAtLeast(0f)
                                }
                            translationY = baseTransY + (backProgress * BACK_TRANSLATION_FACTOR)
                            alpha = targetAlpha
                        }
                        // K-02/K-03: exact panel size enforced in the Layout phase.
                        // Width/height come from the morph animation (animateIntAsState)
                        // or, for menu sheets, from the drag offset — both read here.
                        .layout { measurable, constraints ->
                            val expandFraction = dragExpandFraction()
                            val widthPx =
                                if (isMenuSheet) {
                                    val morphWidthPx =
                                        if (isCollapsing) {
                                            collapsedWidthPx
                                        } else {
                                            panelWidthPx
                                        }
                                    (morphWidthPx + (fullScreenWidthPx - morphWidthPx) * expandFraction).roundToInt()
                                } else {
                                    animatedWidthPx
                                }
                            val bottomPadPx = (defaultBottomPadPx * (1f - expandFraction)).roundToInt()
                            val heightPx =
                                if (isMenuSheet) {
                                    (availHeightPx - bottomPadPx - dragTopOffsetPx())
                                        .coerceAtLeast(
                                            halfHeightPx,
                                        ).roundToInt()
                                } else {
                                    animatedHeightPx
                                }
                            val placeable =
                                measurable.measure(
                                    constraints.copy(
                                        minWidth = widthPx,
                                        maxWidth = widthPx,
                                        minHeight = heightPx,
                                        maxHeight = heightPx,
                                    ),
                                )
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }.testTag("morphing_navbar_pill")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* consume clicks on panel */ },
                shape = RoundedCornerShape(panelCornerRadius),
                color =
                    if (LocalFrostedBackdropState.current?.backdropStyle ==
                        "Transparan"
                    ) {
                        Color.Transparent
                    } else {
                        NoxPalette.Glass
                    },
                border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                shadowElevation =
                    if (morphSettled && !isCollapsing && !isResizing) {
                        16.dp
                    } else {
                        0.dp
                    },
            ) {
                val sheetBackdropBase =
                    if (LocalFrostedBackdropState.current?.backdropStyle == "Transparan") {
                        Color.Transparent
                    } else {
                        NoxPalette.Glass
                    }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
                    if (backdropStyle == "Blur" || backdropStyle == "Transparan") {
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
                    Column(
                        modifier =
                            Modifier
                                .zIndex(2f)
                                .fillMaxSize()
                                .then(
                                    if (isMenuSheet) {
                                        Modifier.draggable(
                                            state = freeDraggableState,
                                            orientation = Orientation.Vertical,
                                            onDragStopped = { velocity -> checkFreeDragRelease(velocity) },
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        // Top drag handle
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .testTag("sheet_drag_handle")
                                    .then(
                                        if (!isMenuSheet) {
                                            Modifier.pointerInput(sheetKey) {
                                                detectVerticalDragGestures(
                                                    onDragEnd = {
                                                        isActivelyDragging = false
                                                        if (nonMenuDragAnim.value > NON_MENU_DISMISS_THRESHOLD_PX) {
                                                            onDismissStep()
                                                        } else {
                                                            dragScope.launch {
                                                                nonMenuDragAnim.animateTo(0f, expandSpring)
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        isActivelyDragging = false
                                                        dragScope.launch {
                                                            nonMenuDragAnim.animateTo(0f, expandSpring)
                                                        }
                                                    },
                                                    onVerticalDrag = { _, dragAmount ->
                                                        isActivelyDragging = true
                                                        val next =
                                                            (nonMenuDragAnim.value + dragAmount).coerceAtLeast(
                                                                0f,
                                                            )
                                                        dragScope.launch { nonMenuDragAnim.snapTo(next) }
                                                    },
                                                )
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ).padding(top = 8.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .width(44.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Color.White.copy(
                                                alpha =
                                                    if (isMenuSheet) {
                                                        MENU_SCRIM_ALPHA
                                                    } else {
                                                        NON_MENU_SCRIM_ALPHA
                                                    },
                                            ),
                                        ),
                            )
                        }

                        NoxPillGlassTheme {
                            Column(
                                modifier =
                                    with(animatedVisibilityScope) {
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .then(
                                                if (isMenuSheet) {
                                                    Modifier.nestedScroll(menuNestedScrollConnection)
                                                } else {
                                                    Modifier
                                                },
                                            ).animateEnterExit(
                                                enter = fadeIn(motionScheme.fastEffectsSpec()),
                                                exit = fadeOut(motionScheme.fastEffectsSpec()),
                                            )
                                    },
                            ) {
                                content()
                            }
                        }

                        AnimatedVisibility(
                            visible = showDockBar,
                            enter =
                                fadeIn(motionScheme.fastEffectsSpec()) +
                                    expandVertically(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        expandFrom = Alignment.Bottom,
                                    ),
                            exit =
                                fadeOut(motionScheme.fastEffectsSpec()) +
                                    shrinkVertically(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        shrinkTowards = Alignment.Bottom,
                                    ),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = NoxPalette.GlassBorder,
                                )

                                ExpandedPillDockBar(
                                    activeRootTab = activeRootTab,
                                    tabCount = tabCount,
                                    bottomDockIsHistory = bottomDockIsHistory,
                                    onSelectMorphRoot = onSelectMorphRoot,
                                    onCollapsePill = onCollapseAll,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedPillDockBar(
    activeRootTab: MorphSheet?,
    tabCount: Int,
    bottomDockIsHistory: Boolean,
    onSelectMorphRoot: (MorphSheet) -> Unit,
    onCollapsePill: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val dockExtActions = LocalExtendedFeatures.current.actions
        PillDockTabChip(
            label =
                if (bottomDockIsHistory) {
                    "History"
                } else {
                    "Tab ($tabCount)"
                },
            icon =
                if (bottomDockIsHistory) {
                    Icons.Outlined.History
                } else {
                    Icons.Outlined.Layers
                },
            selected = activeRootTab == MorphSheet.Tabs,
            onClick = {
                onCollapsePill()
                if (bottomDockIsHistory) {
                    dockExtActions.onOpenRightSidebarHistory()
                } else {
                    dockExtActions.onOpenRightSidebar(true)
                }
            },
            modifier =
                Modifier
                    .weight(1f)
                    .testTag("pill_dock_tabs"),
        )
        PillDockTabChip(
            label = stringResource(R.string.menu_title),
            icon = Icons.Default.Menu,
            selected = activeRootTab == MorphSheet.Menu,
            onClick = {
                if (activeRootTab != MorphSheet.Menu) {
                    onSelectMorphRoot(MorphSheet.Menu)
                }
            },
            modifier =
                Modifier
                    .weight(1f)
                    .testTag("pill_dock_menu"),
        )
        PillDockTabChip(
            label = stringResource(R.string.action_settings),
            icon = Icons.Outlined.Settings,
            selected = activeRootTab == MorphSheet.Settings,
            onClick = {
                if (activeRootTab != MorphSheet.Settings) {
                    onSelectMorphRoot(MorphSheet.Settings)
                }
            },
            modifier =
                Modifier
                    .weight(DOCK_SETTINGS_WEIGHT)
                    .testTag("pill_dock_settings"),
        )
        IconButton(
            onClick = onCollapsePill,
            modifier =
                Modifier
                    .size(48.dp)
                    .testTag("pill_dock_collapse"),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Tutup panel",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun PillDockTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipContentColor =
        if (selected) {
            LocalNoxColors.current.accent
        } else {
            Color.White.copy(alpha = 0.78f)
        }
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = chipContentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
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
    }
}
