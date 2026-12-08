@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import android.net.Uri
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.state.MenuSheetAnchor
import com.onlasdan.nox.ui.state.MorphSheet

/** Duplicated string literals extracted as constants. */
internal const val BACKDROP_STYLE_TRANSPARENT_LABEL = "Transparan"

internal const val SCRIM_ALPHA = 0.62f

internal const val SCRIM_ALPHA_EPSILON = 0.001f

internal const val SCRIM_INPUT_DELAY_MS = 140L

internal const val SLIDE_OFFSET_FRACTION = 0.28f

private const val MIN_UI_FONT_SCALE_PERCENT = 85

private const val MAX_UI_FONT_SCALE_PERCENT = 130

private const val MIN_TEXT_SIZE_PERCENT = 90

private const val MAX_TEXT_SIZE_PERCENT = 125

internal const val TABS_SHEET_HEIGHT_FRACTION = 0.72f

internal const val MENU_SHEET_HEIGHT_FRACTION = 0.68f

internal const val SETTINGS_SHEET_HEIGHT_FRACTION = 0.84f

internal const val TOOLS_SHEET_HEIGHT_FRACTION = 0.80f

internal const val SMALL_SHEET_HEIGHT_FRACTION = 0.66f

internal const val PICKER_SHEET_HEIGHT_FRACTION = 0.64f

internal const val CLEAR_ON_EXIT_SHEET_HEIGHT_FRACTION = 0.72f

internal const val MENU_COLUMNS = 4

internal const val MENU_BASE_HEIGHT_DP = 192

internal const val MENU_ROW_HEIGHT_DP = 82

internal const val MENU_EXTRA_PADDING_DP = 12

internal const val MIN_AVAIL_HEIGHT_PX = 180f

internal const val MIN_HALF_HEIGHT_PX = 60f

internal const val DISMISS_FRACTION = 0.22f

internal const val MIN_DISMISS_THRESHOLD_PX = 48f

internal const val DRAG_NUDGE_PX = 12f

internal const val FLING_DISMISS_VELOCITY = 900f

internal const val FLING_EXPAND_VELOCITY = -600f

internal const val EXPAND_FRACTION = 0.35f

internal const val FLING_COLLAPSE_VELOCITY = 600f

internal const val HALF = 0.5f

internal const val MIN_PANEL_CORNER_RADIUS_DP = 8

internal const val MAX_PANEL_CORNER_RADIUS_DP = 32

internal const val MENU_DISMISS_SCALE_FACTOR = 0.2f

internal const val MENU_MIN_SCALE = 0.8f

internal const val OPAQUE_ALPHA_THRESHOLD = 0.999f

internal const val BACK_SCALE_FACTOR = 0.08f

internal const val BACK_TRANSLATION_FACTOR = 44f

internal const val NON_MENU_DISMISS_THRESHOLD_PX = 110f

internal const val MENU_SCRIM_ALPHA = 0.48f

internal const val NON_MENU_SCRIM_ALPHA = 0.32f

internal const val DOCK_SETTINGS_WEIGHT = 1.25f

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
