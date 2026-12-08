@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.DownloadEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.ClearDataSelection
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.DnsProviderMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.data.model.SiteConfig
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.data.model.UrlFieldContent
import com.onlasdan.nox.ui.components.FrostedBackdropState
import com.onlasdan.nox.ui.components.FrostedGlassBackdrop
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.MorphingNavbarPillOverlay
import com.onlasdan.nox.ui.components.NoxBookmarksDrawerSheet
import com.onlasdan.nox.ui.components.NoxDrawerSide
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.components.NoxRightSidebarDrawerSheet
import com.onlasdan.nox.ui.components.NoxSheetContentBody
import com.onlasdan.nox.ui.components.NoxSheetPanelHeader
import com.onlasdan.nox.ui.components.NoxSideDrawer
import com.onlasdan.nox.ui.components.NoxTabFavicon
import com.onlasdan.nox.ui.components.TabCountGlyphIcon
import com.onlasdan.nox.ui.components.captureWebViewPixelCopy
import com.onlasdan.nox.ui.components.captureWebViewSnapshot
import com.onlasdan.nox.ui.components.frostedBackdropSource
import com.onlasdan.nox.ui.components.rememberFrostedBackdropState
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.ContentCopy as OutlinedContentCopy

/** Duplicated string literals extracted as constants. */
private const val MENU_LABEL_HISTORY = "History"
private const val BACKDROP_STYLE_TRANSPARENT_LABEL = "Transparan"

private const val POST_EDIT_COOLDOWN_MS = 150L
private const val SOURCE_INPUT_DELAY_MS = 150L
private const val DEFAULT_ROOT_WIDTH_PX = 1080f
private const val DEFAULT_SHIELD_PIVOT_X = 0.20f
private const val BACKDROP_CAPTURE_DELAY_MS = 120L
private const val SCROLL_REFRESH_DELAY_MS = 220L
private const val PULL_REFRESH_DELAY_MS = 180L
private const val SCROLL_OFFSET_EPSILON = 0.5f
private const val PROGRESS_COMPLETE = 100
private const val PERCENT_MAX_FLOAT = 100f
private const val MIN_SHIELD_PIVOT_X = 0.08f
private const val MAX_SHIELD_PIVOT_X = 0.92f
private const val MAX_BLOCKED_COUNT_DISPLAY = 99
private const val AMPLITUDE_RANGE_START = 0.04f
private const val AMPLITUDE_RANGE_END = 0.96f
private const val AMPLITUDE_VALUE = 0.55f
private const val TRANSFORM_ORIGIN_CENTER_X = 0.5f
private const val MAX_RECENT_SEARCHES = 8

/**
 * Grouped parameters for [BrowserScreen].
 */
public data class BrowserScreenState(
    /**
     * The active tab of the browserscreenstate.
     */
    public val activeTab: BrowserTab? = null,
    /**
     * The tabs of the browserscreenstate.
     */
    public val tabs: List<BrowserTab> = emptyList(),
    /**
     * The bookmarks of the browserscreenstate.
     */
    public val bookmarks: List<BookmarkEntity> = emptyList(),
    /**
     * The downloads of the browserscreenstate.
     */
    public val downloads: List<DownloadEntity> = emptyList(),
    /**
     * The settings of the browserscreenstate.
     */
    public val settings: NoxSettings = NoxSettings(),
    /**
     * The dns test state of the browserscreenstate.
     */
    public val dnsTestState: DnsTestState = DnsTestState(),
    /**
     * The cache size mb of the browserscreenstate.
     */
    public val cacheSizeMb: Double = 0.0,
    /**
     * The morph stack of the browserscreenstate.
     */
    public val morphStack: List<MorphSheet> = emptyList(),
    /**
     * Whether it is incognito next.
     */
    public val isIncognitoNext: Boolean = false,
    /**
     * The favorites of the browserscreenstate.
     */
    public val favorites: List<BookmarkEntity> = emptyList(),
    /**
     * The recent history of the browserscreenstate.
     */
    public val recentHistory: List<HistoryEntity> = emptyList(),
    /**
     * Whether it is editing address.
     */
    public val isEditingAddress: Boolean = false,
    /**
     * The address input of the browserscreenstate.
     */
    public val addressInput: String = "",
    /**
     * The suggestions of the browserscreenstate.
     */
    public val suggestions: List<SuggestionItem> = emptyList(),
    /**
     * Whether it is find open.
     */
    public val isFindOpen: Boolean = false,
    /**
     * The find query of the browserscreenstate.
     */
    public val findQuery: String = "",
    /**
     * The find match count of the browserscreenstate.
     */
    public val findMatchCount: Int = 0,
    /**
     * The find active index of the browserscreenstate.
     */
    public val findActiveIndex: Int = 0,
    /**
     * The view source html of the browserscreenstate.
     */
    public val viewSourceHtml: String? = null,
    /**
     * The reader content of the browserscreenstate.
     */
    public val readerContent: ReaderContent? = null,
    /**
     * The toolbars hidden of the browserscreenstate.
     */
    public val toolbarsHidden: Boolean = false,
    /**
     * Whether it is full screen.
     */
    public val isFullScreen: Boolean = false,
    /**
     * The web view pool of the browserscreenstate.
     */
    public val webViewPool: WebViewPool,
    /**
     * The menu lower to half trigger of the browserscreenstate.
     */
    public val menuLowerToHalfTrigger: Int = 0,
    /**
     * The menu dismiss trigger of the browserscreenstate.
     */
    public val menuDismissTrigger: Int = 0,
)

/**
 * Grouped parameters for [BrowserScreen].
 */
public data class BrowserScreenActions(
    /**
     * Callback invoked when begin edit address.
     */
    public val onBeginEditAddress: () -> Unit = {},
    /**
     * Callback invoked when update address input.
     */
    public val onUpdateAddressInput: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when clear address input.
     */
    public val onClearAddressInput: () -> Unit = {},
    /**
     * Callback invoked when expand address input.
     */
    public val onExpandAddressInput: () -> Unit = {},
    /**
     * Callback invoked when submit address.
     */
    public val onSubmitAddress: () -> Unit = {},
    /**
     * Callback invoked when cancel edit address.
     */
    public val onCancelEditAddress: () -> Unit = {},
    /**
     * Callback invoked when open suggestion.
     */
    public val onOpenSuggestion: (SuggestionItem, Boolean) -> Unit = { _, _ -> },
    /**
     * Callback invoked when open url.
     */
    public val onOpenUrl: (String, String) -> Unit = { _, _ -> },
    /**
     * Callback invoked when open incognito.
     */
    public val onOpenIncognito: () -> Unit = {},
    /**
     * Callback invoked when open downloads.
     */
    public val onOpenDownloads: () -> Unit = {},
    /**
     * Callback invoked when open settings.
     */
    public val onOpenSettings: () -> Unit = {},
    /**
     * Callback invoked when reload.
     */
    public val onReload: () -> Unit = {},
    /**
     * Callback invoked when open reader.
     */
    public val onOpenReader: () -> Unit = {},
    /**
     * Callback invoked when exit full screen.
     */
    public val onExitFullScreen: () -> Unit = {},
    /**
     * Callback invoked when back.
     */
    public val onBack: () -> Unit = {},
    /**
     * Callback invoked when forward.
     */
    public val onForward: () -> Unit = {},
    /**
     * Callback invoked when home.
     */
    public val onHome: () -> Unit = {},
    /**
     * Callback invoked when select morph root.
     */
    public val onSelectMorphRoot: (MorphSheet) -> Unit = { _ -> },
    /**
     * Callback invoked when push morph.
     */
    public val onPushMorph: (MorphSheet) -> Unit = { _ -> },
    /**
     * Callback invoked when pop morph.
     */
    public val onPopMorph: () -> Unit = {},
    /**
     * Callback invoked when collapse all.
     */
    public val onCollapseAll: () -> Unit = {},
    /**
     * Callback invoked when menu anchor changed.
     */
    public val onMenuAnchorChanged: (com.onlasdan.nox.ui.state.MenuSheetAnchor) -> Unit = {},
    /**
     * Callback invoked when new tab long press.
     */
    public val onNewTabLongPress: () -> Unit = {},
    /**
     * Callback invoked when select tab.
     */
    public val onSelectTab: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when close tab.
     */
    public val onCloseTab: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when new tab.
     */
    public val onNewTab: () -> Unit = {},
    /**
     * Callback invoked when menu item click.
     */
    public val onMenuItemClick: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when reorder menu items.
     */
    public val onReorderMenuItems: (List<String>) -> Unit = {},
    /**
     * Callback invoked when select tab chip.
     */
    public val onSelectTabChip: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when find query change.
     */
    public val onFindQueryChange: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when find step.
     */
    public val onFindStep: (Boolean) -> Unit = { _ -> },
    /**
     * Callback invoked when close find.
     */
    public val onCloseFind: () -> Unit = {},
    /**
     * Callback invoked when close view source.
     */
    public val onCloseViewSource: () -> Unit = {},
    /**
     * Callback invoked when copy view source.
     */
    public val onCopyViewSource: () -> Unit = {},
    /**
     * Callback invoked when close reader.
     */
    public val onCloseReader: () -> Unit = {},
    /**
     * Callback invoked when open user agent.
     */
    public val onOpenUserAgent: () -> Unit = {},
    /**
     * Callback invoked when clear cache.
     */
    public val onClearCache: () -> Unit = {},
    /**
     * Callback invoked when open ad block.
     */
    public val onOpenAdBlock: () -> Unit = {},
    /**
     * Callback invoked when toggle night mode.
     */
    public val onToggleNightMode: () -> Unit = {},
    /**
     * Callback invoked when toggle follow system dark.
     */
    public val onToggleFollowSystemDark: () -> Unit = {},
    /**
     * Callback invoked when toggle show images.
     */
    public val onToggleShowImages: () -> Unit = {},
    /**
     * Callback invoked when toggle desktop site global.
     */
    public val onToggleDesktopSiteGlobal: () -> Unit = {},
    /**
     * Callback invoked when toggle search suggestions.
     */
    public val onToggleSearchSuggestions: () -> Unit = {},
    /**
     * Callback invoked when open homepage picker.
     */
    public val onOpenHomepagePicker: () -> Unit = {},
    /**
     * Callback invoked when open search engine.
     */
    public val onOpenSearchEngine: () -> Unit = {},
    /**
     * Callback invoked when open download manager.
     */
    public val onOpenDownloadManager: () -> Unit = {},
    /**
     * Callback invoked when open download location.
     */
    public val onOpenDownloadLocation: () -> Unit = {},
    /**
     * Callback invoked when open video player.
     */
    public val onOpenVideoPlayer: () -> Unit = {},
    /**
     * Callback invoked when toggle undo close tab.
     */
    public val onToggleUndoCloseTab: () -> Unit = {},
    /**
     * Callback invoked when toggle clear on exit.
     */
    public val onToggleClearOnExit: () -> Unit = {},
    /**
     * Callback invoked when open language.
     */
    public val onOpenLanguage: () -> Unit = {},
    /**
     * Callback invoked when open orientation.
     */
    public val onOpenOrientation: () -> Unit = {},
    /**
     * Callback invoked when open font.
     */
    public val onOpenFont: () -> Unit = {},
    /**
     * Callback invoked when open theme.
     */
    public val onOpenTheme: () -> Unit = {},
    /**
     * Callback invoked when delete bookmark.
     */
    public val onDeleteBookmark: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when import bookmarks uri.
     */
    public val onImportBookmarksUri: (Uri) -> Unit = { _ -> },
    /**
     * Callback invoked when export bookmarks uri.
     */
    public val onExportBookmarksUri: (Uri) -> Unit = { _ -> },
    /**
     * Callback invoked when delete history item.
     */
    public val onDeleteHistoryItem: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when clear all history.
     */
    public val onClearAllHistory: () -> Unit = {},
    /**
     * Callback invoked when open download file.
     */
    public val onOpenDownloadFile: (DownloadEntity) -> Unit = { _ -> },
    /**
     * Callback invoked when open find in page.
     */
    public val onOpenFindInPage: () -> Unit = {},
    /**
     * Callback invoked when open view source.
     */
    public val onOpenViewSource: () -> Unit = {},
    /**
     * Callback invoked when confirm clear data.
     */
    public val onConfirmClearData: (ClearDataSelection) -> Unit = { _ -> },
    /**
     * Callback invoked when update site config.
     */
    public val onUpdateSiteConfig: ((SiteConfig) -> SiteConfig) -> Unit = { _ -> },
    /**
     * Callback invoked when toggle reader confirm.
     */
    public val onToggleReaderConfirm: () -> Unit = {},
    /**
     * Callback invoked when select reader theme.
     */
    public val onSelectReaderTheme: (ReaderTheme) -> Unit = { _ -> },
    /**
     * Callback invoked when reader text size change.
     */
    public val onReaderTextSizeChange: (Int) -> Unit = { _ -> },
    /**
     * Callback invoked when update settings.
     */
    public val onUpdateSettings: ((NoxSettings) -> NoxSettings) -> Unit = { _ -> },
    /**
     * Callback invoked when toggle advanced.
     */
    public val onToggleAdvanced: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when update customization.
     */
    public val onUpdateCustomization: ((CustomizationSettings) -> CustomizationSettings) -> Unit = { _ -> },
    /**
     * Callback invoked when toggle customize menu item.
     */
    public val onToggleCustomizeMenuItem: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when move customize menu item.
     */
    public val onMoveCustomizeMenuItem: (String, Boolean) -> Unit = { _, _ -> },
    /**
     * Callback invoked when reset customize menu items.
     */
    public val onResetCustomizeMenuItems: () -> Unit = {},
    /**
     * Callback invoked when toggle context menu item.
     */
    public val onToggleContextMenuItem: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when reset context menu items.
     */
    public val onResetContextMenuItems: () -> Unit = {},
    /**
     * Callback invoked when apply proxy.
     */
    public val onApplyProxy: (Boolean, String, Int) -> Unit = { _, _, _ -> },
    /**
     * Callback invoked when apply dns.
     */
    public val onApplyDns: (DnsProviderMode, String) -> Unit = { _, _ -> },
    /**
     * Callback invoked when test dns.
     */
    public val onTestDns: (String, DnsProviderMode, String) -> Unit = { _, _, _ -> },
    /**
     * Callback invoked when toast message.
     */
    public val onToastMessage: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when confirm padam.
     */
    public val onConfirmPadam: () -> Unit = {},
    /**
     * Callback invoked when confirm clear on exit.
     */
    public val onConfirmClearOnExit: (ClearDataSelection) -> Unit = { _ -> },
    /**
     * Callback invoked when pick user agent.
     */
    public val onPickUserAgent: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when open custom user agent.
     */
    public val onOpenCustomUserAgent: () -> Unit = {},
    /**
     * Callback invoked when save custom user agent.
     */
    public val onSaveCustomUserAgent: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick search engine.
     */
    public val onPickSearchEngine: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when open custom search engine.
     */
    public val onOpenCustomSearchEngine: () -> Unit = {},
    /**
     * Callback invoked when save custom search engine.
     */
    public val onSaveCustomSearchEngine: (String, String, String) -> Unit = { _, _, _ -> },
    /**
     * Callback invoked when pick homepage.
     */
    public val onPickHomepage: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when save custom homepage url.
     */
    public val onSaveCustomHomepageUrl: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick download manager.
     */
    public val onPickDownloadManager: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick download location.
     */
    public val onPickDownloadLocation: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick video player.
     */
    public val onPickVideoPlayer: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick ad block.
     */
    public val onPickAdBlock: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick text size.
     */
    public val onPickTextSize: (Int) -> Unit = { _ -> },
    /**
     * Callback invoked when pick orientation.
     */
    public val onPickOrientation: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick language.
     */
    public val onPickLanguage: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when pick font.
     */
    public val onPickFont: (String) -> Unit = { _ -> },
)

/**
 * Mutable chrome state owned by [BrowserScreen] and shared by its section helpers.
 *
 * Groups the drawer, edit-cooldown, top-offset and shield-pivot holders so section
 * helpers take a single extra parameter instead of a long parameter list.
 */
private data class BrowserScreenChrome(
    val backdropState: FrostedBackdropState,
    val leftDrawerOpen: MutableState<Boolean>,
    val postEditCooldown: MutableState<Boolean>,
    val topFloatingZoneHeightPx: MutableIntState,
    val shieldPivotX: MutableFloatState,
    val shieldCenterXInWindowPx: FloatArray,
    val rootWidthPx: FloatArray,
    val rootWindowTopY: FloatArray,
    val lastPageInfo: MutableState<NoxSheet.PageInfoSheet?>,
    val rightExt: ExtendedFeaturesBundle,
)

/**
 * Creates the mutable chrome state shared by the [BrowserScreen] section helpers.
 *
 * The backdrop state is resolved once here so every section observes the same
 * instance, matching the previous single local in [BrowserScreen].
 */
@Composable
private fun rememberBrowserScreenChrome(state: BrowserScreenState): BrowserScreenChrome {
    val backdropState = LocalFrostedBackdropState.current ?: rememberFrostedBackdropState()
    val rightExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val isOnHomepage = state.activeTab == null || state.activeTab.isHomepage
    backdropState.useGraphicsLayer = isOnHomepage
    return remember(backdropState, rightExt) {
        BrowserScreenChrome(
            backdropState = backdropState,
            leftDrawerOpen = mutableStateOf(false),
            postEditCooldown = mutableStateOf(false),
            topFloatingZoneHeightPx = mutableIntStateOf(0),
            shieldPivotX = mutableFloatStateOf(DEFAULT_SHIELD_PIVOT_X),
            // K-06: pusat shield dalam koordinat window disimpan di holder biasa (bukan
            // snapshot State) via onPlaced — tulis-di-Layout tanpa recomposition, dan
            // pivot baru hanya dihitung sekali di onClick pembuka PageInfo (event),
            // sebelum onOpenPageInfo() memunculkan sheet (event -> Composition, maju).
            shieldCenterXInWindowPx = floatArrayOf(0f),
            rootWidthPx = floatArrayOf(DEFAULT_ROOT_WIDTH_PX),
            rootWindowTopY = floatArrayOf(0f),
            lastPageInfo = mutableStateOf(null),
            rightExt = rightExt,
        )
    }
}

/**
 * Displays the browser screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun BrowserScreen(state: BrowserScreenState, actions: BrowserScreenActions) {
    val chrome = rememberBrowserScreenChrome(state)
    BrowserScreenEditEffects(state, chrome)
    BrowserScreenFindEffects(state)
    BrowserScreenDrawerCloser(state, chrome)
    BrowserScreenBackHandler(state, actions, chrome)
    BrowserScreenHomepageBackdropEffect(state, chrome)
    BrowserScreenRoot(state, actions, chrome)
}

/**
 * Invalidates the backdrop when the homepage is shown, so its blur refreshes
 * after a theme or customization change.
 */
@Composable
private fun BrowserScreenHomepageBackdropEffect(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val isOnHomepage = state.activeTab == null || state.activeTab.isHomepage
    LaunchedEffect(isOnHomepage, state.settings.nightMode, state.settings.customization) {
        if (isOnHomepage) {
            chrome.backdropState.invalidate()
        }
    }
}

/**
 * Runs the focus and keyboard effect for the address editor: when editing ends,
 * focus and the keyboard are dismissed and a short cooldown suppresses the top
 * chrome so it does not flash back in.
 */
@Composable
private fun BrowserScreenEditEffects(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var wasEditingAddress by remember { mutableStateOf(false) }
    LaunchedEffect(state.isEditingAddress) {
        if (wasEditingAddress && !state.isEditingAddress) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            chrome.postEditCooldown.value = true
            kotlinx.coroutines.delay(POST_EDIT_COOLDOWN_MS)
            chrome.postEditCooldown.value = false
        } else if (state.isEditingAddress) {
            chrome.postEditCooldown.value = false
        }
        wasEditingAddress = state.isEditingAddress
    }
}

/**
 * Runs the focus and keyboard effect for find-in-page: when the find bar closes,
 * focus and the keyboard are dismissed.
 */
@Composable
private fun BrowserScreenFindEffects(state: BrowserScreenState) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val wasFindOpen = remember { booleanArrayOf(state.isFindOpen) }
    SideEffect {
        if (wasFindOpen[0] && !state.isFindOpen) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        wasFindOpen[0] = state.isFindOpen
    }
}

/**
 * Closes both side drawers while the address editor, an expanded pill sheet or
 * fullscreen mode is active.
 */
@Composable
private fun BrowserScreenDrawerCloser(state: BrowserScreenState, chrome: BrowserScreenChrome) {
    val isPillExpanded = state.morphStack.isNotEmpty()
    val isRightDrawerOpen = chrome.rightExt.state.isRightSidebarOpen
    LaunchedEffect(state.isEditingAddress, isPillExpanded, state.isFullScreen) {
        val shouldCloseDrawers = state.isEditingAddress || isPillExpanded || state.isFullScreen
        if (shouldCloseDrawers) {
            if (chrome.leftDrawerOpen.value) {
                chrome.leftDrawerOpen.value = false
            }
            if (isRightDrawerOpen) {
                chrome.rightExt.actions.onCloseRightSidebar()
            }
        }
    }
}

/**
 * Reports whether a topmost overlay (page info, drawer or fullscreen) is open
 * and should consume the back press.
 */
private fun hasBrowserOverlayToClose(
    state: BrowserScreenState,
    chrome: BrowserScreenChrome,
    activePageInfo: NoxSheet.PageInfoSheet?,
): Boolean =
    activePageInfo != null ||
        chrome.rightExt.state.isRightSidebarOpen ||
        chrome.leftDrawerOpen.value ||
        state.isFullScreen

/**
 * Reports whether closable content (view source, reader, find bar, address
 * editor) is open, or the active tab can navigate back.
 */
private fun hasBrowserContentToClose(state: BrowserScreenState): Boolean {
    val canGoBackInTab = state.activeTab != null && !state.activeTab.isHomepage
    return state.viewSourceHtml != null ||
        state.readerContent != null ||
        state.isFindOpen ||
        state.isEditingAddress ||
        canGoBackInTab
}

/**
 * Handles the back press for the topmost overlays, in the same order as the
 * previous inline `when`: page info, right drawer, left drawer, fullscreen,
 * view source. Returns whether the press was consumed.
 */
private fun handleBrowserBackTop(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
): Boolean {
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    when {
        activePageInfo != null -> actions.onPopMorph()
        chrome.rightExt.state.isRightSidebarOpen -> chrome.rightExt.actions.onCloseRightSidebar()
        chrome.leftDrawerOpen.value -> chrome.leftDrawerOpen.value = false
        state.isFullScreen -> actions.onExitFullScreen()
        state.viewSourceHtml != null -> actions.onCloseViewSource()
        else -> return false
    }
    return true
}

/**
 * Handles the back press for the remaining closable content, in the same order
 * as the previous inline `when`: reader, find bar, address editor, then tab
 * navigation.
 */
private fun handleBrowserBackBottom(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    onClearFocus: () -> Unit,
) {
    when {
        state.readerContent != null -> {
            actions.onCloseReader()
        }

        state.isFindOpen -> {
            onClearFocus()
            actions.onCloseFind()
        }

        state.isEditingAddress -> {
            onClearFocus()
            actions.onCancelEditAddress()
        }

        state.activeTab != null && !state.activeTab.isHomepage -> {
            actions.onBack()
        }
    }
}

/**
 * Handles the system back press for the browser screen, from the topmost
 * overlay down to navigating back in the active tab.
 */
@Composable
private fun BrowserScreenBackHandler(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    val clearFocusAndHideKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    BackHandler(
        enabled = hasBrowserOverlayToClose(state, chrome, activePageInfo) || hasBrowserContentToClose(state),
    ) {
        if (!handleBrowserBackTop(state, actions, chrome)) {
            handleBrowserBackBottom(state, actions, clearFocusAndHideKeyboard)
        }
    }
}

/**
 * Root container of [BrowserScreen]: tracks the window origin and width used for
 * the shield pivot, then composes every browser section.
 */
@Composable
private fun BrowserScreenRoot(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .onPlaced { coords ->
                    chrome.rootWindowTopY[0] = coords.localToWindow(Offset.Zero).y
                    if (coords.size.width > 0) {
                        chrome.rootWidthPx[0] = coords.size.width.toFloat()
                    }
                },
    ) {
        BrowserScreenMainContent(state, actions, chrome)
        BrowserScreenTopZone(state, actions, chrome)
        BrowserScreenAddressEditOverlay(state, actions, chrome)
        BrowserScreenViewSourceOverlay(state, actions)
        BrowserScreenReaderOverlay(state, actions, chrome)
        BrowserScreenBottomChrome(state, actions, chrome)
        BrowserScreenFloatingOverlays(state, actions, chrome)
        BrowserScreenDrawers(state, actions, chrome)
    }
}

/**
 * Reports whether any overlay is open above the homepage content.
 */
private fun hasBrowserOverlayOpen(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean =
    chrome.postEditCooldown.value ||
        state.morphStack.isNotEmpty() ||
        state.viewSourceHtml != null ||
        state.readerContent != null ||
        chrome.leftDrawerOpen.value ||
        chrome.rightExt.state.isRightSidebarOpen

/**
 * Section 1 of [BrowserScreen]: the homepage, or the WebView for a loaded tab.
 */
@Composable
private fun BrowserScreenMainContent(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val activeTab = state.activeTab
    if (activeTab == null || activeTab.isHomepage) {
        BrowserHomepageContent(state, actions, chrome)
    } else {
        BrowserWebViewSection(state, actions, chrome)
    }
}

/**
 * Homepage content with the frosted backdrop source, shown when no tab or
 * the homepage tab is active.
 */
@Composable
private fun BrowserHomepageContent(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .frostedBackdropSource(chrome.backdropState),
    ) {
        HomepageContent(
            settings = state.settings,
            tabCount = state.tabs.size,
            favorites = state.favorites,
            recentHistory = state.recentHistory,
            onSearchClick = actions.onBeginEditAddress,
            onOpenUrl = actions.onOpenUrl,
            onOpenIncognito = actions.onOpenIncognito,
            onOpenDownloads = actions.onOpenDownloads,
            onOpenSettings = actions.onOpenSettings,
            onOpenDrawer = { chrome.leftDrawerOpen.value = true },
            isEditingAddress = state.isEditingAddress,
            hasOverlayOpen = hasBrowserOverlayOpen(state, chrome),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Reports whether the WebView is currently exposed (no overlay, drawer or
 * fullscreen hides it), used to decide if backdrop snapshots may be taken.
 */
private fun isWebViewExposed(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean =
    !state.morphStack.isNotEmpty() &&
        !state.isEditingAddress &&
        !chrome.leftDrawerOpen.value &&
        !chrome.rightExt.state.isRightSidebarOpen &&
        !state.isFullScreen &&
        state.viewSourceHtml == null &&
        state.readerContent == null

/**
 * Values computed once per WebView tab by [rememberBrowserWebViewScope] and
 * shared by the WebView section helpers, so they take a single parameter.
 */
private data class BrowserWebViewScope(
    val state: BrowserScreenState,
    val chrome: BrowserScreenChrome,
    val activeTab: BrowserTab,
    val webView: WebView,
    val stripHeightPx: Int,
    val statusBarTopPx: Float,
    val currentWebViewExposed: State<Boolean>,
    val webViewScrollYPx: MutableIntState,
    val refreshIndicatorArgb: Int,
    val refreshBgArgb: Int,
    val webViewBgArgb: Int,
)

/**
 * Creates the per-tab WebView scope: the pooled WebView, the strip and status
 * bar metrics, the exposed-state tracker and the refresh colors.
 */
@Composable
private fun rememberBrowserWebViewScope(
    state: BrowserScreenState,
    chrome: BrowserScreenChrome,
    activeTab: BrowserTab,
): BrowserWebViewScope {
    val webView = remember(activeTab.id) { state.webViewPool.getOrCreateWebView(activeTab, state.settings) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stripHeightPx = remember(density) { with(density) { 128.dp.roundToPx() } }
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val currentWebViewExposed = rememberUpdatedState(isWebViewExposed(state, chrome))
    val webViewScrollYPx = remember(activeTab.id) { mutableIntStateOf(0) }
    val colors = LocalNoxColors.current
    return BrowserWebViewScope(
        state = state,
        chrome = chrome,
        activeTab = activeTab,
        webView = webView,
        stripHeightPx = stripHeightPx,
        statusBarTopPx = statusBarTopPx,
        currentWebViewExposed = currentWebViewExposed,
        webViewScrollYPx = webViewScrollYPx,
        refreshIndicatorArgb = colors.accent.toArgb(),
        refreshBgArgb = colors.surface.toArgb(),
        webViewBgArgb = colors.background.toArgb(),
    )
}

/**
 * WebView section of [BrowserScreen]: snapshot and scroll effects, the
 * swipe-refresh layout hosting the WebView, and the page load error card.
 */
@Composable
private fun BrowserWebViewSection(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val activeTab = state.activeTab ?: return
    val scope = rememberBrowserWebViewScope(state, chrome, activeTab)
    BrowserWebViewSnapshotEffect(scope)
    BrowserWebViewRefreshEffect(scope)
    BrowserWebViewScrollEffect(scope)
    key(activeTab.id) {
        BrowserWebViewAndroidView(scope, actions)
    }
    if (activeTab.errorMessage != null) {
        BrowserWebViewErrorCard(scope, actions)
    }
}

/**
 * Takes a software snapshot of the WebView as a blur fallback when a bottom
 * sheet opens before PixelCopy has populated the backdrop.
 */
@Composable
private fun BrowserWebViewSnapshotEffect(scope: BrowserWebViewScope) {
    val isPillExpanded = scope.state.morphStack.isNotEmpty()
    val backdropState = scope.chrome.backdropState
    // Fallback software snapshot when a bottom sheet opens if PixelCopy hasn't populated yet
    LaunchedEffect(isPillExpanded, scope.activeTab.id, backdropState.isBlurEnabled) {
        val needsFallbackSnapshot =
            isPillExpanded && backdropState.isBlurEnabled && backdropState.webViewViewportBitmap == null
        if (needsFallbackSnapshot) {
            captureWebViewSnapshot(
                scope.webView,
                backdropState,
                scope.chrome.rootWindowTopY[0],
                bottomStripOnlyPx = null,
            )
        }
    }
}

/**
 * Captures the backdrop snapshot after a refresh: PixelCopy when the WebView
 * is exposed, otherwise a software snapshot when none exists yet.
 */
private fun refreshWebViewSnapshot(scope: BrowserWebViewScope, backdropState: FrostedBackdropState) {
    if (scope.currentWebViewExposed.value) {
        captureWebViewPixelCopy(scope.webView, backdropState, scope.chrome.rootWindowTopY[0])
    } else if (backdropState.webViewViewportBitmap == null) {
        captureWebViewSnapshot(
            webView = scope.webView,
            state = backdropState,
            rootTopY = scope.chrome.rootWindowTopY[0],
            bottomStripOnlyPx = null,
        )
    }
}

/**
 * Refreshes the backdrop snapshot once after page load finishes, or when the
 * theme or tab changes (never per progress tick).
 */
@Composable
private fun BrowserWebViewRefreshEffect(scope: BrowserWebViewScope) {
    val activeTab = scope.activeTab
    val backdropState = scope.chrome.backdropState
    LaunchedEffect(
        activeTab.id,
        activeTab.url,
        activeTab.isLoading,
        scope.state.settings.nightMode,
        backdropState.isBlurEnabled,
    ) {
        if (backdropState.isBlurEnabled && !activeTab.isLoading) {
            kotlinx.coroutines.delay(BACKDROP_CAPTURE_DELAY_MS)
            refreshWebViewSnapshot(scope, backdropState)
        }
    }
}

/**
 * Tracks WebView scroll positions and debounces backdrop snapshot refreshes
 * until scrolling settles, so active scrolling stays at 60fps.
 */
private class WebViewScrollObserver(
    private val scope: BrowserWebViewScope,
    private val refreshScope: CoroutineScope,
) {
    private var pendingJob: Job? = null
    private var lastScrollX: Int = 0
    private var lastScrollY: Int = 0

    /**
     * Resets the tracked position to the WebView's current scroll offset.
     */
    fun reset() {
        scope.webViewScrollYPx.intValue = scope.webView.scrollY.coerceAtLeast(0)
        lastScrollX = scope.webView.scrollX
        lastScrollY = scope.webView.scrollY
    }

    /**
     * Records a scroll change and schedules a backdrop snapshot refresh once
     * scrolling settles.
     */
    fun onScroll(sx: Int, sy: Int) {
        if (sx != lastScrollX || sy != lastScrollY) {
            lastScrollX = sx
            lastScrollY = sy
            scope.webViewScrollYPx.intValue = sy.coerceAtLeast(0)
            if (scope.chrome.backdropState.isBlurEnabled && scope.currentWebViewExposed.value) {
                pendingJob?.cancel()
                pendingJob =
                    refreshScope.launch {
                        kotlinx.coroutines.delay(SCROLL_REFRESH_DELAY_MS)
                        if (scope.currentWebViewExposed.value) {
                            captureWebViewPixelCopy(
                                scope.webView,
                                scope.chrome.backdropState,
                                scope.chrome.rootWindowTopY[0],
                            )
                        }
                    }
            }
        }
    }

    /**
     * Cancels any pending refresh and unregisters the scroll observer.
     */
    fun dispose() {
        pendingJob?.cancel()
        scope.state.webViewPool.setScrollObserver(scope.activeTab.id, null)
    }
}

/**
 * Observes WebView scroll changes directly from the WebView and debounces
 * backdrop snapshots until scrolling settles.
 */
@Composable
private fun BrowserWebViewScrollEffect(scope: BrowserWebViewScope) {
    val scrollRefreshScope = rememberCoroutineScope()
    // Track WebView scrollY directly from WebView.setOnScrollChangeListener;
    // debounce PixelCopy until 220ms after scroll settles so active scrolling stays 60fps.
    DisposableEffect(
        scope.webView,
        scope.activeTab.id,
        scope.chrome.backdropState,
        scope.stripHeightPx,
        scope.chrome.backdropState.isBlurEnabled,
    ) {
        val observer = WebViewScrollObserver(scope, scrollRefreshScope)
        observer.reset()
        scope.state.webViewPool.setScrollObserver(scope.activeTab.id, observer::onScroll)
        onDispose { observer.dispose() }
    }
}

/**
 * Reports whether pull-to-refresh is available: disabled while fullscreen,
 * editing, finding or while a sheet or overlay is open.
 */
private fun isPullRefreshEnabled(state: BrowserScreenState): Boolean =
    !state.isFullScreen &&
        !state.isEditingAddress &&
        !state.isFindOpen &&
        state.morphStack.isEmpty() &&
        state.viewSourceHtml == null &&
        state.readerContent == null

/**
 * Computes the maximum top offset of the WebView: the floating zone height
 * minus the status bar, or zero in fullscreen.
 */
private fun maxTopOffsetPx(scope: BrowserWebViewScope): Float {
    if (scope.state.isFullScreen) {
        return 0f
    }
    return (
        scope.chrome.topFloatingZoneHeightPx.intValue
            .toFloat() -
            scope.statusBarTopPx
    ).coerceAtLeast(0f)
}

/**
 * Reports whether the swipe-refresh layout should let the WebView consume a
 * scroll-up gesture instead of starting a pull-to-refresh.
 */
private fun isSwipeRefreshChildScrolledUp(layout: NoxTopOffsetSwipeRefreshLayout, webView: WebView): Boolean =
    webView.scrollY > 0 ||
        webView.canScrollVertically(-1) ||
        layout.currentTopOffsetPx > layout.minTopOffsetPx + SCROLL_OFFSET_EPSILON

/**
 * Moves the WebView into the swipe-refresh layout, detaching it from any
 * previous parent first.
 */
private fun attachWebViewToSwipeRefresh(swipeRefresh: NoxTopOffsetSwipeRefreshLayout, scope: BrowserWebViewScope) {
    if (scope.webView.parent !== swipeRefresh) {
        swipeRefresh.removeAllViews()
        (scope.webView.parent as? ViewGroup)?.removeView(scope.webView)
        swipeRefresh.addView(
            scope.webView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
    }
}

/**
 * Creates the swipe-refresh layout that hosts the WebView, translating it
 * 1:1 with the finger for the top floating address-bar clearance.
 */
private fun createNoxSwipeRefreshLayout(
    context: Context,
    scope: BrowserWebViewScope,
    onRefresh: () -> Unit,
): NoxTopOffsetSwipeRefreshLayout =
    NoxTopOffsetSwipeRefreshLayout(context).apply {
        layoutParams =
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        targetWebView = scope.webView
        syncTopOffsetBounds(
            minOffsetPx = 0f,
            maxOffsetPx = maxTopOffsetPx(scope),
            fullScreen = scope.state.isFullScreen,
            webScrollY = scope.webView.scrollY,
        )
        setColorSchemeColors(scope.refreshIndicatorArgb)
        setProgressBackgroundColorSchemeColor(scope.refreshBgArgb)
        setOnChildScrollUpCallback { _, _ -> isSwipeRefreshChildScrolledUp(this, scope.webView) }
        setOnRefreshListener { onRefresh() }
        attachWebViewToSwipeRefresh(this, scope)
    }

/**
 * Re-syncs the swipe-refresh layout on every recomposition: re-parents the
 * WebView if needed, refreshes the top-offset bounds and the refresh state.
 */
private fun updateNoxSwipeRefreshLayout(
    swipeRefresh: NoxTopOffsetSwipeRefreshLayout,
    scope: BrowserWebViewScope,
    isPullRefreshing: Boolean,
) {
    attachWebViewToSwipeRefresh(swipeRefresh, scope)
    swipeRefresh.targetWebView = scope.webView
    swipeRefresh.syncTopOffsetBounds(
        minOffsetPx = 0f,
        maxOffsetPx = maxTopOffsetPx(scope),
        fullScreen = scope.state.isFullScreen,
        webScrollY = scope.webView.scrollY,
    )
    scope.webView.setBackgroundColor(scope.webViewBgArgb)
    swipeRefresh.setColorSchemeColors(scope.refreshIndicatorArgb)
    swipeRefresh.setProgressBackgroundColorSchemeColor(scope.refreshBgArgb)
    swipeRefresh.setOnChildScrollUpCallback { _, _ -> isSwipeRefreshChildScrolledUp(swipeRefresh, scope.webView) }
    swipeRefresh.isEnabled = isPullRefreshEnabled(scope.state)
    if (swipeRefresh.isRefreshing != isPullRefreshing) {
        swipeRefresh.isRefreshing = isPullRefreshing
    }
}

/**
 * Sizes the swipe-refresh layout fullscreen, or inset below the status bar
 * with clipped bounds when the top chrome is shown.
 */
private fun webViewSwipeRefreshModifier(isFullScreen: Boolean): Modifier =
    Modifier
        .fillMaxSize()
        .then(
            if (isFullScreen) {
                Modifier
            } else {
                Modifier.statusBarsPadding().clipToBounds()
            },
        ).testTag("webview_swipe_refresh")

/**
 * Factory of the AndroidView hosting the WebView: creates the swipe-refresh
 * layout and wires pull-to-refresh to reload.
 */
private fun createWebViewFactory(
    scope: BrowserWebViewScope,
    onReloadState: State<() -> Unit>,
    onRefreshStart: () -> Unit,
): (Context) -> NoxTopOffsetSwipeRefreshLayout =
    { context ->
        createNoxSwipeRefreshLayout(
            context = context,
            scope = scope,
            onRefresh = {
                onRefreshStart()
                onReloadState.value()
            },
        )
    }

/**
 * AndroidView hosting the WebView inside the swipe-refresh layout, with the
 * pull-to-refresh state.
 */
@Composable
private fun BrowserWebViewAndroidView(scope: BrowserWebViewScope, actions: BrowserScreenActions) {
    val activeTab = scope.activeTab
    var isPullRefreshing by remember(activeTab.id) { mutableStateOf(false) }
    val onReloadState = rememberUpdatedState(actions.onReload)
    LaunchedEffect(activeTab.isLoading, isPullRefreshing) {
        if (isPullRefreshing && !activeTab.isLoading) {
            delay(PULL_REFRESH_DELAY_MS)
            isPullRefreshing = false
        }
    }
    AndroidView(
        factory = createWebViewFactory(scope, onReloadState) { isPullRefreshing = true },
        update = { swipeRefresh -> updateNoxSwipeRefreshLayout(swipeRefresh, scope, isPullRefreshing) },
        onRelease = ::releaseNoxSwipeRefreshLayout,
        modifier = webViewSwipeRefreshModifier(scope.state.isFullScreen),
    )
}

/**
 * Releases a swipe-refresh layout: stops the refresh indicator and detaches
 * the WebView.
 */
private fun releaseNoxSwipeRefreshLayout(swipeRefresh: NoxTopOffsetSwipeRefreshLayout) {
    swipeRefresh.isRefreshing = false
    swipeRefresh.removeAllViews()
}

/**
 * Retry button of the page load error card.
 */
@Composable
private fun BrowserWebViewErrorRetryButton(onReload: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onReload,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.height(48.dp),
    ) {
        Text(stringResource(R.string.action_reload))
    }
}

/**
 * Content of the page load error card: title, message and reload button.
 */
@Composable
private fun BrowserWebViewErrorContent(errorMessage: String, onReload: () -> Unit) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.error_page_failed_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
        BrowserWebViewErrorRetryButton(onReload)
    }
}

/**
 * Modifier of the page load error card box: absorbs touches so they do not
 * reach the WebView beneath it.
 */
@Composable
private fun errorCardBoxModifier(): Modifier {
    val colors = LocalNoxColors.current
    return Modifier
        .fillMaxSize()
        .background(colors.background)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb clicks so touches don't hit WebView beneath error card */ }
        .padding(16.dp)
}

/**
 * Page load error card shown above the WebView, absorbing touches so they do
 * not reach the WebView beneath it.
 */
@Composable
private fun BrowserWebViewErrorCard(scope: BrowserWebViewScope, actions: BrowserScreenActions) {
    val colors = LocalNoxColors.current
    val errorMessage = scope.activeTab.errorMessage ?: return
    Box(
        modifier = errorCardBoxModifier(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = colors.softSurface,
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            BrowserWebViewErrorContent(errorMessage, actions.onReload)
        }
    }
}

/**
 * Reports whether the top chrome controls may be interacted with: disabled
 * while editing, during the post-edit cooldown, while a sheet is open, while
 * the view source or reader overlay is shown, or while a drawer is open.
 */
private fun isTopChromeEnabled(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean =
    !state.isEditingAddress &&
        !chrome.postEditCooldown.value &&
        !state.morphStack.isNotEmpty() &&
        state.viewSourceHtml == null &&
        state.readerContent == null &&
        !chrome.leftDrawerOpen.value &&
        !chrome.rightExt.state.isRightSidebarOpen

/**
 * Values shared by the top zone helpers (address bar, tab strip, find bar),
 * so they take a single parameter.
 */
private data class BrowserTopZoneScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val topChromeEnabled: Boolean,
)

/**
 * Enter transition of the top floating zone: fade plus slide from above.
 */
private fun topZoneEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        slideInVertically(motionScheme.fastSpatialSpec()) { -it }

/**
 * Exit transition of the top floating zone: fade plus slide upwards.
 */
private fun topZoneExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        slideOutVertically(motionScheme.fastSpatialSpec()) { -it }

/**
 * Modifier of the top zone column: full width, reports its height for the
 * WebView top offset, and sits below the status bar with padding.
 */
private fun browserTopZoneColumnModifier(scope: BrowserTopZoneScope): Modifier =
    Modifier
        .fillMaxWidth()
        .onSizeChanged { size ->
            if (size.height > 0) {
                scope.chrome.topFloatingZoneHeightPx.intValue = size.height
            }
        }.statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)

/**
 * Section 2 of [BrowserScreen]: the floating address zone with the optional
 * tab strip and find bar. Scroll-to-hide like the nav bar.
 */
@Composable
private fun BrowserScreenTopZone(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val scope = BrowserTopZoneScope(state, actions, chrome, isTopChromeEnabled(state, chrome))
    val motionScheme = MaterialTheme.motionScheme
    if (!state.isFullScreen) {
        AnimatedVisibility(
            visible = !state.toolbarsHidden && !state.isEditingAddress,
            enter = topZoneEnterTransition(motionScheme),
            exit = topZoneExitTransition(motionScheme),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalFrostedBackdropState provides chrome.backdropState,
            ) {
                Column(modifier = browserTopZoneColumnModifier(scope)) {
                    BrowserTopZoneAddressRow(scope)
                    BrowserTabStrip(scope)
                    BrowserFindBar(scope)
                }
            }
        }
    }
}

/**
 * Text shown in the address bar: the full URL or the domain, depending on
 * the url field content setting.
 */
private fun addressDisplayText(state: BrowserScreenState, activeTab: BrowserTab): String =
    if (state.settings.urlFieldContent == UrlFieldContent.FULL_URL) {
        activeTab.url.ifBlank { activeTab.domain }
    } else {
        activeTab.domain.ifBlank {
            com.onlasdan.nox.data.repository.UrlHelper
                .extractDomain(activeTab.url)
        }
    }

/**
 * Background color of the top chrome controls: transparent on a transparent
 * backdrop, glass otherwise.
 */
private fun topChromeColor(backdropState: FrostedBackdropState): Color =
    if (backdropState.backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.GlassMenu
    }

/**
 * Frosted glass layer shared by the top chrome controls.
 */
@Composable
private fun BoxScope.GlassMenuBackdrop() {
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
private fun BrowserDrawerButtonIcon() {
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
private fun BrowserDrawerButton(scope: BrowserTopZoneScope) {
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
 * Address row: drawer button, address pill and the right button.
 */
@Composable
private fun BrowserTopZoneAddressRow(scope: BrowserTopZoneScope) {
    val state = scope.state
    val activeTab = state.activeTab
    if (activeTab != null && !activeTab.isHomepage) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrowserDrawerButton(scope)
            BrowserAddressBarPill(scope, activeTab)
            BrowserAddressBarRightButton(scope)
        }
    }
}

/**
 * Animated loading progress of the address bar pill.
 */
@Composable
private fun rememberAddressBarProgress(activeTab: BrowserTab, motionScheme: MotionScheme): Float {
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
 * Modifier of the address bar pill: fills the row width and opens the
 * address editor on tap.
 */
private fun RowScope.addressBarPillModifier(scope: BrowserTopZoneScope): Modifier =
    Modifier
        .weight(1f)
        .height(48.dp)
        .clip(RoundedCornerShape(999.dp))
        .testTag("address_bar_pill")
        .clickable(
            enabled = scope.topChromeEnabled,
            onClick = scope.actions.onBeginEditAddress,
        )

/**
 * Address bar pill: shield button, address text, reload button and the
 * loading progress at the bottom.
 */
@Composable
private fun RowScope.BrowserAddressBarPill(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    val motionScheme = MaterialTheme.motionScheme
    val isPageLoading = activeTab.isLoading && activeTab.progress < PROGRESS_COMPLETE
    val animatedProgress = rememberAddressBarProgress(activeTab, motionScheme)
    Surface(
        modifier = addressBarPillModifier(scope),
        shape = RoundedCornerShape(999.dp),
        color = topChromeColor(scope.chrome.backdropState),
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GlassMenuBackdrop()
            BrowserAddressBarPillContent(scope, activeTab)
            BrowserAddressBarProgress(scope.state, animatedProgress, isPageLoading)
        }
    }
}

/**
 * Address text of the address bar pill.
 */
@Composable
private fun RowScope.BrowserAddressBarPillText(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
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
private fun addressBarPillContentRowModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .height(48.dp)
        .padding(start = 8.dp, end = 4.dp)

/**
 * Content row of the address bar pill: shield button, address text and the
 * reload button.
 */
@Composable
private fun BrowserAddressBarPillContent(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
    Row(
        modifier = addressBarPillContentRowModifier(),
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

/**
 * Amplitude of the wavy loading progress: waves only in the middle band.
 */
private fun addressBarProgressAmplitude(p: Float): Float =
    if (p in AMPLITUDE_RANGE_START..AMPLITUDE_RANGE_END) {
        AMPLITUDE_VALUE
    } else {
        0f
    }

/**
 * Wavy loading progress indicator at the bottom of the address bar pill.
 */
@Composable
private fun AddressBarProgressIndicator(animatedProgress: Float) {
    val colors = LocalNoxColors.current
    LinearWavyProgressIndicator(
        progress = { animatedProgress },
        color = colors.accent,
        trackColor = Color.White.copy(alpha = 0.14f),
        gapSize = 0.dp,
        stopSize = 0.dp,
        amplitude = ::addressBarProgressAmplitude,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .testTag("address_bar_progress"),
    )
}

/**
 * Loading progress of the address bar pill, shown while the page loads.
 */
@Composable
private fun BoxScope.BrowserAddressBarProgress(
    state: BrowserScreenState,
    animatedProgress: Float,
    isPageLoading: Boolean,
) {
    val motionScheme = MaterialTheme.motionScheme
    androidx.compose.animation.AnimatedVisibility(
        visible = isPageLoading,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
    ) {
        AddressBarProgressIndicator(animatedProgress)
    }
}

/**
 * Opens the page info sheet from the shield button, anchoring its enter
 * pivot to the shield position.
 */
private fun openPageInfoFromShield(scope: BrowserTopZoneScope) {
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
private fun shieldIconForTab(activeTab: BrowserTab, showShieldBadge: Boolean): ImageVector =
    when {
        activeTab.isIncognito -> Icons.Default.VisibilityOff
        showShieldBadge -> Icons.Outlined.Shield
        else -> Icons.Default.Lock
    }

/**
 * Tint of the shield button icon.
 */
private fun shieldIconTintForTab(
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
private fun BrowserShieldIcon(
    activeTab: BrowserTab,
    showShieldBadge: Boolean,
    tabBlockedCount: Int,
) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = shieldIconForTab(activeTab, showShieldBadge),
        contentDescription =
            if (activeTab.isIncognito) {
                "Incognito"
            } else {
                stringResource(R.string.blocker_shield_description, tabBlockedCount)
            },
        tint = shieldIconTintForTab(activeTab, showShieldBadge, colors),
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Blocked tracker count badge next to the shield icon.
 */
@Composable
private fun BrowserShieldBadgeText(tabBlockedCount: Int) {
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
private fun BrowserShieldIconRow(state: BrowserScreenState, activeTab: BrowserTab) {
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
private fun BrowserAddressShieldButton(scope: BrowserTopZoneScope, activeTab: BrowserTab) {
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

/**
 * Opens the right sidebar target of the address bar button: history or the
 * sidebar.
 */
private fun openAddressBarRightTarget(ext: ExtendedFeaturesBundle, isHistory: Boolean) {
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
private fun BrowserAddressBarRightContent(
    scope: BrowserTopZoneScope,
    ext: ExtendedFeaturesBundle,
    isHistory: Boolean,
) {
    Box(contentAlignment = Alignment.Center) {
        GlassMenuBackdrop()
        if (isHistory) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = MENU_LABEL_HISTORY,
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
private fun BrowserAddressBarRightButton(scope: BrowserTopZoneScope) {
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
        BrowserAddressBarRightContent(scope, addrRightExt, addrIsHistory)
    }
}

/**
 * Background color of a tab strip chip: accented when active.
 */
private fun tabStripChipColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) {
        colors.accentSoft
    } else {
        colors.softSurface
    }

/**
 * Border color of a tab strip chip: accented when active.
 */
private fun tabStripChipBorderColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) {
        colors.accentLabel
    } else {
        colors.hairline
    }

/**
 * One tab chip in the tab strip: favicon, title and close button.
 */
@Composable
private fun BrowserTabStripChip(tab: BrowserTab, scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    val isActive = tab.id == scope.state.activeTab?.id
    Surface(
        modifier =
            Modifier
                .widthIn(max = 176.dp)
                .testTag("tab_strip_chip_${tab.id}")
                .clickable(
                    enabled = scope.topChromeEnabled,
                ) { scope.actions.onSelectTabChip(tab.id) },
        shape = RoundedCornerShape(999.dp),
        color = tabStripChipColor(isActive, colors),
        border =
            BorderStroke(
                1.dp,
                tabStripChipBorderColor(isActive, colors),
            ),
    ) {
        BrowserTabStripChipContent(tab, scope, isActive)
    }
}

/**
 * Favicon of a tab strip chip.
 */
@Composable
private fun BrowserTabStripChipFavicon(
    tab: BrowserTab,
    scope: BrowserTopZoneScope,
    isActive: Boolean,
) {
    val stripExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    NoxTabFavicon(
        letter = tab.title.firstOrNull()?.toString() ?: "N",
        favicon = stripExt.state.tabFavicons[tab.id],
        highlighted = isActive,
        sizeDp = 20,
    )
}

/**
 * Title of a tab strip chip.
 */
@Composable
private fun RowScope.BrowserTabStripChipTitle(
    tab: BrowserTab,
    colors: NoxColors,
    isActive: Boolean,
) {
    Text(
        text = tab.title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color =
            if (isActive) {
                colors.accentLabel
            } else {
                colors.ink
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
    )
}

/**
 * Close button of a tab strip chip.
 */
@Composable
private fun BrowserTabStripChipClose(
    tab: BrowserTab,
    scope: BrowserTopZoneScope,
    isActive: Boolean,
) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { scope.actions.onCloseTab(tab.id) },
        enabled = scope.topChromeEnabled,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("tab_strip_close_${tab.id}"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup tab ${tab.title}",
            tint =
                if (isActive) {
                    colors.accentLabel
                } else {
                    colors.muted
                },
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Content row of a tab strip chip: favicon, title and close button.
 */
@Composable
private fun BrowserTabStripChipContent(
    tab: BrowserTab,
    scope: BrowserTopZoneScope,
    isActive: Boolean,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrowserTabStripChipFavicon(tab, scope, isActive)
        BrowserTabStripChipTitle(tab, colors, isActive)
        BrowserTabStripChipClose(tab, scope, isActive)
    }
}

/**
 * New tab button at the end of the tab strip.
 */
@Composable
private fun BrowserTabStripNewTabButton(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            Modifier
                .size(32.dp)
                .testTag("tab_strip_new_tab_button")
                .clickable(enabled = scope.topChromeEnabled, onClick = scope.actions.onNewTab),
        shape = CircleShape,
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Tab baru",
                tint = colors.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Optional horizontal tab bar below the address row.
 */
@Composable
private fun BrowserTabStrip(scope: BrowserTopZoneScope) {
    val state = scope.state
    if (state.settings.enableTabBar && state.tabs.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.tabs.forEach { tab ->
                BrowserTabStripChip(tab, scope)
            }
            BrowserTabStripNewTabButton(scope)
        }
    }
}

/**
 * Modifier of the find bar surface: absorbs non-button taps.
 */
@Composable
private fun findBarSurfaceModifier(): Modifier =
    Modifier
        .fillMaxWidth()
        .testTag("find_in_page_bar")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb non-button taps on find bar */ }

/**
 * Placeholder of the find bar text field, shown while the query is empty.
 */
@Composable
private fun BrowserFindBarDecoration(scope: BrowserTopZoneScope, inner: @Composable () -> Unit) {
    val colors = LocalNoxColors.current
    if (scope.state.findQuery.isEmpty()) {
        Text(
            stringResource(R.string.find_in_page_hint),
            color = colors.muted,
            fontSize = 14.sp,
        )
    }
    inner()
}

/**
 * Text field of the find bar.
 */
@Composable
private fun RowScope.BrowserFindBarField(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    BasicTextField(
        value = scope.state.findQuery,
        onValueChange = scope.actions.onFindQueryChange,
        singleLine = true,
        textStyle = TextStyle(color = colors.ink, fontSize = 14.sp),
        cursorBrush = SolidColor(colors.accent),
        decorationBox = { inner -> BrowserFindBarDecoration(scope, inner) },
        modifier =
            Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
                .testTag("find_input"),
    )
}

/**
 * Match count of the find bar, shown while a query is typed.
 */
@Composable
private fun BrowserFindBarMatchCount(scope: BrowserTopZoneScope) {
    val state = scope.state
    if (state.findQuery.isNotEmpty()) {
        val idxText =
            if (state.findMatchCount > 0) {
                " · ${state.findActiveIndex + 1}/$state.findMatchCount"
            } else {
                ""
            }
        Text(
            text = "$state.findMatchCount hasil$idxText",
            fontSize = 13.sp,
            color = LocalNoxColors.current.muted,
        )
    }
}

/**
 * Previous/next step button of the find bar.
 */
@Composable
private fun BrowserFindBarStepButton(scope: BrowserTopZoneScope, forward: Boolean) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = { scope.actions.onFindStep(forward) },
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector =
                if (forward) {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft
                },
            contentDescription = if (forward) "Berikutnya" else "Sebelumnya",
            tint = colors.ink,
        )
    }
}

/**
 * Close button of the find bar: clears focus, hides the keyboard and closes
 * the bar.
 */
@Composable
private fun BrowserFindBarCloseButton(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    IconButton(
        onClick = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            scope.actions.onCloseFind()
        },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("find_close_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup cari",
            tint = colors.ink,
        )
    }
}

/**
 * Find in Page bar below the address row.
 */
@Composable
private fun BrowserFindBar(scope: BrowserTopZoneScope) {
    val colors = LocalNoxColors.current
    if (scope.state.isFindOpen) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = findBarSurfaceModifier(),
            shape = RoundedCornerShape(4.dp),
            color = colors.softSurface,
            border = BorderStroke(1.dp, colors.hairline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BrowserFindBarField(scope)
                BrowserFindBarMatchCount(scope)
                BrowserFindBarStepButton(scope, forward = false)
                BrowserFindBarStepButton(scope, forward = true)
                BrowserFindBarCloseButton(scope)
            }
        }
    }
}

/**
 * Enter transition of the address edit overlay: fade, expand from the top
 * and scale in.
 */
private fun addressEditEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        ) +
        scaleIn(
            initialScale = 0.96f,
            transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the address edit overlay: fade, shrink towards the top
 * and scale out.
 */
private fun addressEditExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        ) +
        scaleOut(
            targetScale = 0.96f,
            transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Dim background of the address edit overlay: tapping outside cancels the
 * edit and hides the keyboard.
 */
@Composable
private fun AddressEditDimBackground(actions: BrowserScreenActions) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        actions.onCancelEditAddress()
                    },
                ),
    )
}

/**
 * Column of the address edit overlay: the edit overlay below the status bar.
 */
@Composable
private fun AddressEditOverlayColumn(state: BrowserScreenState, actions: BrowserScreenActions) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        AddressEditOverlay(state, actions)
    }
}

/**
 * Address edit overlay of [BrowserScreen] (M3E expressive spatial morph
 * matching the bottom sheet).
 */
@Composable
private fun BrowserScreenAddressEditOverlay(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = state.isEditingAddress,
        enter = addressEditEnterTransition(motionScheme),
        exit = addressEditExitTransition(motionScheme),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalFrostedBackdropState provides chrome.backdropState,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AddressEditDimBackground(actions)
                AddressEditOverlayColumn(state, actions)
            }
        }
    }
}

/**
 * Input gate of the view source overlay: consumes all pointer input for a
 * short delay after opening, so the tap that opened it cannot interact with
 * the source text.
 */
private fun viewSourceInputGateModifier(sourceAcceptsInput: Boolean): Modifier =
    if (!sourceAcceptsInput) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    } else {
        Modifier
    }

/**
 * Modifier of the view source overlay box: night background, input gate,
 * and touch absorption so clicks do not pass through to the WebView.
 */
@Composable
private fun viewSourceBoxModifier(sourceAcceptsInput: Boolean): Modifier =
    Modifier
        .fillMaxSize()
        .background(NoxPalette.NightBg)
        .then(viewSourceInputGateModifier(sourceAcceptsInput))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb touches so clicks don't pass through to WebView */ }
        .statusBarsPadding()
        .navigationBarsPadding()

/**
 * Copy and close actions of the view source header.
 */
@Composable
private fun ViewSourceHeaderActions(actions: BrowserScreenActions) {
    IconButton(onClick = actions.onCopyViewSource, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Salin sumber",
            tint = Color.White,
        )
    }
    IconButton(onClick = actions.onCloseViewSource, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Tutup sumber",
            tint = Color.White,
        )
    }
}

/**
 * Header row of the view source overlay: title and actions.
 */
@Composable
private fun ViewSourceHeaderRow(state: BrowserScreenState, actions: BrowserScreenActions) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "view-source: ${state.activeTab?.domain ?: ""}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ViewSourceHeaderActions(actions)
    }
}

/**
 * Source text of the view source overlay: monospace, scrollable.
 */
@Composable
private fun ViewSourceText(html: String) {
    Text(
        text = html,
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = NoxPalette.NightInk,
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
    )
}

/**
 * View source overlay of [BrowserScreen].
 */
@Composable
private fun BrowserScreenViewSourceOverlay(state: BrowserScreenState, actions: BrowserScreenActions) {
    val html = state.viewSourceHtml ?: return
    var sourceAcceptsInput by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sourceAcceptsInput = false
        kotlinx.coroutines.delay(SOURCE_INPUT_DELAY_MS)
        sourceAcceptsInput = true
    }
    Box(modifier = viewSourceBoxModifier(sourceAcceptsInput)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewSourceHeaderRow(state, actions)
            HorizontalDivider(color = NoxPalette.NightBorder)
            ViewSourceText(html)
        }
    }
}

/**
 * Reports whether the active tab is bookmarked, from the cleaned active URL.
 */
@Composable
private fun rememberReaderBookmarked(state: BrowserScreenState): Boolean =
    remember(state.activeTab?.url, state.bookmarks) {
        val clean =
            state.activeTab
                ?.url
                ?.trim()
                .orEmpty()
        clean.isNotEmpty() && state.bookmarks.any { it.url.trim().equals(clean, ignoreCase = true) }
    }

/**
 * Reader content of [BrowserScreen]: the reader overlay, or the extraction
 * loading overlay while the reader is being extracted.
 */
@Composable
private fun BrowserReaderContent(state: BrowserScreenState, actions: BrowserScreenActions) {
    val readerContent = state.readerContent
    if (readerContent != null) {
        val isReaderBookmarked = rememberReaderBookmarked(state)
        com.onlasdan.nox.ui.components.ReaderModeOverlay(
            readerContent = readerContent,
            settings = state.settings,
            isBookmarked = isReaderBookmarked,
            onCloseReader = actions.onCloseReader,
            onSelectReaderTheme = actions.onSelectReaderTheme,
            onReaderTextSizeChange = actions.onReaderTextSizeChange,
        )
    } else if (com.onlasdan.nox.ui.state.LocalExtendedFeatures.current.state.isLoadingReader) {
        com.onlasdan.nox.ui.components
            .ReaderExtractionLoadingOverlay()
    }
}

/**
 * Distraction-free reader mode overlay of [BrowserScreen], with the reader
 * confirmation dialog.
 */
@Composable
private fun BrowserScreenReaderOverlay(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val readerExt = chrome.rightExt
    BrowserReaderContent(state, actions)
    if (readerExt.state.pendingReaderConfirm) {
        com.onlasdan.nox.ui.components.ReaderConfirmDialog(
            pageTitle = state.activeTab?.title.orEmpty(),
            domain = state.activeTab?.domain.orEmpty(),
            onConfirm = readerExt.actions.onConfirmReaderMode,
            onDismiss = readerExt.actions.onDismissReaderConfirm,
        )
    }
}

/**
 * Floating bottom chrome of [BrowserScreen]: the unified stackable morphing
 * navbar pill.
 *
 * Kept as a single call: MorphingNavbarPillOverlay takes one argument per
 * state value and callback, so the call alone is ~87 lines and still flags
 * LongMethod. Splitting it further would need that overlay (in another file)
 * to accept grouped state/actions parameters like [BrowserScreen] does.
 */
@Composable
private fun BrowserMorphingNavbarPill(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    isPillExpanded: Boolean,
) {
    MorphingNavbarPillOverlay(
        visible =
            !state.isFullScreen &&
                !state.isEditingAddress &&
                state.viewSourceHtml == null &&
                state.readerContent == null &&
                (!state.toolbarsHidden || isPillExpanded),
        morphStack = state.morphStack,
        activeTab = state.activeTab,
        tabs = state.tabs,
        bookmarks = state.bookmarks,
        history = state.recentHistory,
        downloads = state.downloads,
        settings = state.settings,
        dnsTestState = state.dnsTestState,
        cacheSizeMb = state.cacheSizeMb,
        isIncognitoNext = state.isIncognitoNext,
        onBack = actions.onBack,
        onForward = actions.onForward,
        onHome = actions.onHome,
        onNewTabLongPress = actions.onNewTabLongPress,
        onSelectMorphRoot = actions.onSelectMorphRoot,
        onPushMorph = actions.onPushMorph,
        onPopMorph = actions.onPopMorph,
        onCollapseAll = actions.onCollapseAll,
        menuLowerToHalfTrigger = state.menuLowerToHalfTrigger,
        menuDismissTrigger = state.menuDismissTrigger,
        onMenuAnchorChanged = actions.onMenuAnchorChanged,
        onSelectTab = actions.onSelectTab,
        onCloseTab = actions.onCloseTab,
        onNewTab = actions.onNewTab,
        onReloadActive = actions.onReload,
        onMenuItemClick = actions.onMenuItemClick,
        onReorderMenuItems = actions.onReorderMenuItems,
        onOpenUserAgent = actions.onOpenUserAgent,
        onClearCache = actions.onClearCache,
        onToggleNightMode = actions.onToggleNightMode,
        onToggleFollowSystemDark = actions.onToggleFollowSystemDark,
        onToggleShowImages = actions.onToggleShowImages,
        onToggleSearchSuggestions = actions.onToggleSearchSuggestions,
        onOpenHomepage = actions.onOpenHomepagePicker,
        onOpenSearchEngine = actions.onOpenSearchEngine,
        onOpenDownloadManager = actions.onOpenDownloadManager,
        onOpenDownloadLocation = actions.onOpenDownloadLocation,
        onOpenVideoPlayer = actions.onOpenVideoPlayer,
        onToggleUndoCloseTab = actions.onToggleUndoCloseTab,
        onToggleClearOnExit = actions.onToggleClearOnExit,
        onOpenLanguage = actions.onOpenLanguage,
        onOpenOrientation = actions.onOpenOrientation,
        onOpenUrlFromData = actions.onOpenUrl,
        onDeleteBookmark = actions.onDeleteBookmark,
        onImportBookmarksUri = actions.onImportBookmarksUri,
        onExportBookmarksUri = actions.onExportBookmarksUri,
        onDeleteHistoryItem = actions.onDeleteHistoryItem,
        onClearAllHistory = actions.onClearAllHistory,
        onOpenDownloadFile = actions.onOpenDownloadFile,
        onFindInPage = actions.onOpenFindInPage,
        onViewSource = actions.onOpenViewSource,
        onReaderMode = actions.onOpenReader,
        onConfirmClearData = actions.onConfirmClearData,
        onUpdateSiteConfig = actions.onUpdateSiteConfig,
        onToggleReaderConfirm = actions.onToggleReaderConfirm,
        onSelectReaderTheme = actions.onSelectReaderTheme,
        onReaderTextSizeChange = actions.onReaderTextSizeChange,
        onUpdateSettings = actions.onUpdateSettings,
        onToggleAdvanced = actions.onToggleAdvanced,
        onUpdateCustomization = actions.onUpdateCustomization,
        onToggleCustomizeMenuItem = actions.onToggleCustomizeMenuItem,
        onMoveCustomizeMenuItem = actions.onMoveCustomizeMenuItem,
        onResetCustomizeMenuItems = actions.onResetCustomizeMenuItems,
        onToggleContextMenuItem = actions.onToggleContextMenuItem,
        onResetContextMenuItems = actions.onResetContextMenuItems,
        onApplyProxy = actions.onApplyProxy,
        onApplyDns = actions.onApplyDns,
        onTestDns = actions.onTestDns,
        onToastMessage = actions.onToastMessage,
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
}

/**
 * Dim background of the page info sheet: tapping outside pops the sheet.
 */
@Composable
private fun BrowserPageInfoDim(
    activePageInfo: NoxSheet.PageInfoSheet?,
    actions: BrowserScreenActions,
    motionScheme: MotionScheme,
) {
    AnimatedVisibility(
        visible = activePageInfo != null,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = actions.onPopMorph,
                    ),
        )
    }
}

/**
 * Enter transition of the page info sheet: fade plus scale from the shield
 * pivot.
 */
private fun pageInfoSheetEnterTransition(motionScheme: MotionScheme, shieldPivotX: Float): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        scaleIn(
            initialScale = 0.14f,
            transformOrigin = TransformOrigin(shieldPivotX, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the page info sheet: fade plus scale back to the shield
 * pivot.
 */
private fun pageInfoSheetExitTransition(motionScheme: MotionScheme, shieldPivotX: Float): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        scaleOut(
            targetScale = 0.14f,
            transformOrigin = TransformOrigin(shieldPivotX, 0f),
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Values needed by the page info sheet body, grouped so the content-body
 * call fits in an expression-body helper.
 */
private data class PageInfoSheetBodyScope(
    val sheet: NoxSheet.PageInfoSheet,
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
)

/**
 * Body of the page info sheet: the sheet content for its page. Expression
 * body so the 21-argument [NoxSheetContentBody] call (23 lines) fits the
 * LongMethod budget with a one-line signature.
 */
@Composable
private fun ColumnScope.PageInfoSheetContentBody(scope: PageInfoSheetBodyScope) =
    NoxSheetContentBody(
        sheet = scope.sheet,
        initialClearSelection = scope.state.settings.clearDataSelection,
        onDismissTop = scope.actions.onPopMorph,
        onConfirmPadam = scope.actions.onConfirmPadam,
        onConfirmClearOnExit = scope.actions.onConfirmClearOnExit,
        onPickUserAgent = scope.actions.onPickUserAgent,
        onOpenCustomUserAgent = scope.actions.onOpenCustomUserAgent,
        onSaveCustomUserAgent = scope.actions.onSaveCustomUserAgent,
        onPickSearchEngine = scope.actions.onPickSearchEngine,
        onOpenCustomSearchEngine = scope.actions.onOpenCustomSearchEngine,
        onSaveCustomSearchEngine = scope.actions.onSaveCustomSearchEngine,
        onPickHomepage = scope.actions.onPickHomepage,
        onSaveCustomHomepageUrl = scope.actions.onSaveCustomHomepageUrl,
        onPickDownloadManager = scope.actions.onPickDownloadManager,
        onPickDownloadLocation = scope.actions.onPickDownloadLocation,
        onPickVideoPlayer = scope.actions.onPickVideoPlayer,
        onPickAdBlock = scope.actions.onPickAdBlock,
        onPickTextSize = scope.actions.onPickTextSize,
        onPickOrientation = scope.actions.onPickOrientation,
        onPickLanguage = scope.actions.onPickLanguage,
        onPickFont = scope.actions.onPickFont,
    )

/**
 * Scrollable body column of the page info sheet.
 */
@Composable
private fun BrowserPageInfoSheetBody(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    infoSheet: NoxSheet.PageInfoSheet,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        PageInfoSheetContentBody(PageInfoSheetBodyScope(infoSheet, state, actions))
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Panel of the page info sheet: header and scrollable body in the pill
 * glass theme.
 */
@Composable
private fun BrowserPageInfoSheetPanel(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    infoSheet: NoxSheet.PageInfoSheet,
) {
    NoxPillGlassTheme {
        Column(modifier = Modifier.fillMaxWidth()) {
            NoxSheetPanelHeader(
                title = infoSheet.title,
                subtitle = infoSheet.subtitle,
                onBack = null,
                onClose = actions.onPopMorph,
            )
            BrowserPageInfoSheetBody(state, actions, infoSheet)
        }
    }
}

/**
 * Values shared by the page info sheet helpers, grouped so they take a
 * single parameter instead of a long parameter list.
 */
private data class PageInfoSheetScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val activePageInfo: NoxSheet.PageInfoSheet?,
    val motionScheme: MotionScheme,
)

/**
 * Modifier of the page info sheet surface: consumes clicks.
 */
@Composable
private fun pageInfoSheetSurfaceModifier(): Modifier =
    Modifier
        .widthIn(max = 540.dp)
        .fillMaxWidth()
        .heightIn(max = 460.dp)
        .testTag("page_info_top_morph_sheet")
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* consume clicks */ }

/**
 * Frosted backdrop of the page info sheet, disabled while its enter/exit
 * transition runs.
 */
@Composable
private fun BoxScope.PageInfoSheetBackdrop(isTransitionRunning: Boolean) {
    FrostedGlassBackdrop(
        tintColor = NoxPalette.GlassFrostedSheet,
        blurRadius = 30.dp,
        noiseAlpha = 0.015f,
        preferFullViewport = true,
        blurEnabled = !isTransitionRunning,
        modifier = Modifier.matchParentSize(),
    )
}

/**
 * Content of the page info sheet: frosted surface with the panel, kept
 * while the exit animation runs via the last shown sheet.
 */
@Composable
private fun BrowserPageInfoSheetContent(scope: PageInfoSheetScope, isTransitionRunning: Boolean) {
    val infoSheet = scope.activePageInfo ?: scope.chrome.lastPageInfo.value
    if (infoSheet != null) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = NoxPalette.Glass,
            border = BorderStroke(1.dp, NoxPalette.GlassBorder),
            shadowElevation = 16.dp,
            modifier = pageInfoSheetSurfaceModifier(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                PageInfoSheetBackdrop(isTransitionRunning)
                BrowserPageInfoSheetPanel(scope.state, scope.actions, infoSheet)
            }
        }
    }
}

/**
 * Top-anchored page info sheet morphing directly out of the shield icon,
 * with its dim background.
 */
@Composable
private fun BoxScope.BrowserPageInfoSheet(scope: PageInfoSheetScope) {
    BrowserPageInfoDim(scope.activePageInfo, scope.actions, scope.motionScheme)
    AnimatedVisibility(
        visible = scope.activePageInfo != null,
        enter = pageInfoSheetEnterTransition(scope.motionScheme, scope.chrome.shieldPivotX.floatValue),
        exit = pageInfoSheetExitTransition(scope.motionScheme, scope.chrome.shieldPivotX.floatValue),
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp, end = 16.dp),
    ) {
        BrowserPageInfoSheetContent(scope, transition.isRunning)
    }
}

/**
 * Floating bottom chrome of [BrowserScreen]: the morphing navbar pill and
 * the top-anchored page info sheet. Also latches the last shown page info
 * sheet so its exit animation keeps content.
 */
@Composable
private fun BoxScope.BrowserScreenBottomChrome(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val motionScheme = MaterialTheme.motionScheme
    val isPillExpanded = state.morphStack.isNotEmpty()
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet
    SideEffect {
        if (activePageInfo != null) {
            chrome.lastPageInfo.value = activePageInfo
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalFrostedBackdropState provides chrome.backdropState,
    ) {
        BrowserMorphingNavbarPill(state, actions, isPillExpanded)
        BrowserPageInfoSheet(PageInfoSheetScope(state, actions, chrome, activePageInfo, motionScheme))
    }
}

/**
 * Reports whether the media sniffer badge is visible: the setting is on,
 * media was sniffed, and no sheet, editor or fullscreen hides it.
 */
private fun isSnifferBadgeVisible(state: BrowserScreenState, mediaCount: Int): Boolean =
    state.settings.advanced.showSnifferButton &&
        mediaCount > 0 &&
        !state.morphStack.isNotEmpty() &&
        !state.isEditingAddress &&
        !state.isFullScreen &&
        state.activeTab?.isHomepage == false

/**
 * Counts the sniffed audio and video resources.
 */
@Composable
private fun rememberSnifferMediaCount(ext: ExtendedFeaturesBundle): Int =
    remember(ext.state.sniffedResources) {
        ext.state.sniffedResources.count {
            it.category == com.onlasdan.nox.ui.state.SniffedCategory.VIDEO ||
                it.category == com.onlasdan.nox.ui.state.SniffedCategory.AUDIO
        }
    }

/**
 * Modifier of the sniffer badge: bottom end, above the navigation bar, and
 * higher while the read-aloud bar is shown.
 */
private fun BoxScope.snifferBadgeModifier(isReadAloudActive: Boolean): Modifier =
    Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(
            end = 16.dp,
            bottom =
                if (isReadAloudActive) {
                    152.dp
                } else {
                    88.dp
                },
        )

/**
 * Floating badge for sniffed media, opening the resource sniffer.
 */
@Composable
private fun BoxScope.BrowserSnifferBadge(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val mediaCount = rememberSnifferMediaCount(ext)
    if (isSnifferBadgeVisible(state, mediaCount)) {
        com.onlasdan.nox.ui.components.SnifferFloatingBadge(
            mediaCount = mediaCount,
            onClick = ext.actions.onOpenResourceSniffer,
            modifier = snifferBadgeModifier(ext.state.readAloudState.isActive),
        )
    }
}

/**
 * Modifier of the read-aloud bar: bottom center, above the navigation bar.
 */
private fun BoxScope.readAloudBarModifier(isFullScreen: Boolean): Modifier =
    Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(
            bottom =
                if (isFullScreen) {
                    18.dp
                } else {
                    84.dp
                },
        )

/**
 * Floating read-aloud bar with playback controls.
 */
@Composable
private fun BoxScope.BrowserReadAloudBar(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    if (ext.state.readAloudState.isActive && !state.morphStack.isNotEmpty()) {
        com.onlasdan.nox.ui.components.ReadAloudFloatingBar(
            state = ext.state.readAloudState,
            onPrev = ext.actions.onReadAloudPrev,
            onTogglePlayPause = ext.actions.onReadAloudTogglePause,
            onNext = ext.actions.onReadAloudNext,
            onCycleRate = ext.actions.onReadAloudCycleRate,
            onStop = ext.actions.onReadAloudStop,
            modifier = readAloudBarModifier(state.isFullScreen),
        )
    }
}

/**
 * Save-password banner at the top of the screen.
 */
@Composable
private fun BoxScope.BrowserPasswordBanner(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val pendingPw = ext.state.pendingPasswordSave
    if (pendingPw != null && !state.morphStack.isNotEmpty()) {
        com.onlasdan.nox.ui.components.SavePasswordBanner(
            pending = pendingPw,
            onSave = ext.actions.onAcceptPendingPassword,
            onNever = ext.actions.onNeverPendingPassword,
            onDismiss = ext.actions.onDismissPendingPassword,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp),
        )
    }
}

/**
 * Long-press context menu dialog for the WebView.
 */
@Composable
private fun BrowserContextMenuDialog(state: BrowserScreenState, ext: ExtendedFeaturesBundle) {
    val ctxTarget = ext.state.contextMenuTarget
    if (ctxTarget != null) {
        com.onlasdan.nox.ui.components.WebContextMenuDialog(
            target = ctxTarget,
            contextItems = state.settings.contextMenuItems,
            onAction = ext.actions.onContextMenuAction,
            onDismiss = ext.actions.onDismissContextMenu,
        )
    }
}

/**
 * Exit-fullscreen button icon.
 */
@Composable
private fun BrowserFullscreenExitIcon() {
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Default.FullscreenExit,
            contentDescription = "Keluar layar penuh",
            tint = Color.White,
        )
    }
}

/**
 * Exit-fullscreen button shown while fullscreen.
 */
@Composable
private fun BoxScope.BrowserFullscreenExitButton(actions: BrowserScreenActions) {
    Surface(
        modifier =
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .testTag("exit_fullscreen_button")
                .clickable(onClick = actions.onExitFullScreen),
        shape = CircleShape,
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 8.dp,
    ) {
        BrowserFullscreenExitIcon()
    }
}

/**
 * Floating overlays of [BrowserScreen]: sniffer badge, read-aloud bar,
 * password banner, context menu and the fullscreen exit button.
 */
@Composable
private fun BoxScope.BrowserScreenFloatingOverlays(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val ext = chrome.rightExt
    BrowserSnifferBadge(state, ext)
    BrowserReadAloudBar(state, ext)
    BrowserPasswordBanner(state, ext)
    BrowserContextMenuDialog(state, ext)
    if (state.isFullScreen) {
        BrowserFullscreenExitButton(actions)
    }
}

/**
 * Left bookmarks drawer of [BrowserScreen].
 */
@Composable
private fun BoxScope.BrowserLeftDrawer(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    NoxSideDrawer(
        visible = chrome.leftDrawerOpen.value,
        side = NoxDrawerSide.Left,
        onDismiss = { chrome.leftDrawerOpen.value = false },
        drawerTestTag = "nox_bookmarks_drawer",
    ) {
        NoxBookmarksDrawerSheet(
            activeTab = state.activeTab,
            favorites = state.favorites,
            bookmarks = state.bookmarks,
            onOpenUrl = actions.onOpenUrl,
            onOpenAllBookmarks = { actions.onPushMorph(MorphSheet.Bookmarks) },
            onCloseDrawer = { chrome.leftDrawerOpen.value = false },
        )
    }
}

/**
 * Reports whether the right drawer shows history: forced, or the sidebar
 * content setting when tabs are not forced. Latched while the drawer is
 * open so it does not flip under the user.
 */
@Composable
private fun rememberRightDrawerShowHistory(state: BrowserScreenState, chrome: BrowserScreenChrome): Boolean {
    val computedShowHistory =
        chrome.rightExt.state.rightSidebarForceHistory ||
            (!chrome.rightExt.state.rightSidebarForceTabs && state.settings.rightSidebarContent == MENU_LABEL_HISTORY)
    var latchedShowHistory by remember { mutableStateOf(computedShowHistory) }
    SideEffect {
        if (chrome.rightExt.state.isRightSidebarOpen) {
            latchedShowHistory = computedShowHistory
        }
    }
    return latchedShowHistory
}

/**
 * Values shared by the right sidebar drawer content, grouped so it takes a
 * single parameter instead of a long parameter list.
 */
private data class RightSidebarDrawerScope(
    val state: BrowserScreenState,
    val actions: BrowserScreenActions,
    val chrome: BrowserScreenChrome,
    val showHistory: Boolean,
)

/**
 * Content of the right sidebar drawer sheet.
 */
@Composable
private fun RightSidebarDrawerSheetContent(scope: RightSidebarDrawerScope) {
    NoxRightSidebarDrawerSheet(
        showHistory = scope.showHistory,
        tabs = scope.state.tabs,
        tabGroups = scope.state.settings.tabGroups,
        tabDisplayForm = scope.state.settings.tabDisplayForm,
        activeTabId = scope.state.activeTab?.id,
        isIncognitoMode = scope.chrome.rightExt.state.isIncognitoMode,
        history = scope.state.recentHistory,
        onSelectTab = scope.actions.onSelectTab,
        onCloseTab = scope.actions.onCloseTab,
        onNewTab = scope.actions.onNewTab,
        onToggleIncognitoMode = scope.chrome.rightExt.actions.onToggleIncognitoMode,
        onOpenHistoryUrl = scope.actions.onOpenUrl,
        onDeleteHistoryItem = scope.actions.onDeleteHistoryItem,
        onClearAllHistory = scope.actions.onClearAllHistory,
        onCloseDrawer = {
            scope.chrome.rightExt.actions
                .onCloseRightSidebar()
        },
    )
}

/**
 * Right sidebar drawer of [BrowserScreen].
 */
@Composable
private fun BoxScope.BrowserRightDrawer(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    val showHistory = rememberRightDrawerShowHistory(state, chrome)
    NoxSideDrawer(
        visible = chrome.rightExt.state.isRightSidebarOpen,
        side = NoxDrawerSide.Right,
        onDismiss = { chrome.rightExt.actions.onCloseRightSidebar() },
        drawerTestTag = "nox_right_sidebar_drawer",
    ) {
        RightSidebarDrawerSheetContent(RightSidebarDrawerScope(state, actions, chrome, showHistory))
    }
}

/**
 * Unified left and right side drawers of [BrowserScreen].
 */
@Composable
private fun BoxScope.BrowserScreenDrawers(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    chrome: BrowserScreenChrome,
) {
    BrowserLeftDrawer(state, actions, chrome)
    BrowserRightDrawer(state, actions, chrome)
}

/**
 * Mutable state of the address edit overlay, grouped so its section helpers
 * take a single parameter instead of a long parameter list.
 *
 * The text field value and focus requester are remembered by
 * [rememberAddressEditText]; the rest is derived from the screen state and
 * actions on every composition.
 */
private data class AddressEditState(
    val activeTab: BrowserTab?,
    val addressInput: String,
    val suggestions: List<SuggestionItem>,
    val onUpdateInput: (String) -> Unit,
    val onClear: () -> Unit,
    val onExpand: () -> Unit,
    val onSubmit: () -> Unit,
    val onCancel: () -> Unit,
    val onOpenSuggestion: (SuggestionItem, Boolean) -> Unit,
    val ext: ExtendedFeaturesBundle,
    val colors: NoxColors,
    val focusManager: FocusManager,
    val keyboardController: SoftwareKeyboardController?,
    val textFieldValue: MutableState<TextFieldValue>,
    val focusRequester: FocusRequester,
    val recentSearches: List<SearchHistoryEntity>,
    val isLoadingSuggestions: Boolean,
) {
    /**
     * Trimmed address input, used as the suggestion query.
     */
    val trimmedQuery: String
        get() = addressInput.trim()

    /**
     * Reports whether the active page card is shown: a loaded non-homepage
     * tab with a non-blank URL.
     */
    val showActivePage: Boolean
        get() = activeTab != null && !activeTab.isHomepage && activeTab.url.isNotBlank()

    /**
     * Reports whether the suggestions card is shown: suggestions exist, or a
     * query is typed while suggestions load.
     */
    val showSuggestionsCard: Boolean
        get() = suggestions.isNotEmpty() || (trimmedQuery.isNotEmpty() && isLoadingSuggestions)

    /**
     * Reports whether the dropdown has any content at all.
     */
    val hasDropdownContent: Boolean
        get() = showActivePage || recentSearches.isNotEmpty() || showSuggestionsCard

    /**
     * Clears focus and hides the keyboard, finishing the edit interaction.
     */
    fun finishEditing() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    /**
     * Finishes the edit and submits the address.
     */
    fun finishAndSubmit() {
        finishEditing()
        onSubmit()
    }

    /**
     * Finishes the edit and opens a suggestion, optionally in a new tab.
     */
    fun finishAndOpenSuggestion(item: SuggestionItem, openInNewTab: Boolean) {
        finishEditing()
        onOpenSuggestion(item, openInNewTab)
    }

    /**
     * Fills the address field with the given URL and keeps the focus for
     * further editing.
     */
    fun editUrl(url: String) {
        textFieldValue.value = TextFieldValue(text = url, selection = TextRange(url.length))
        onUpdateInput(url)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    /**
     * Fills the address field with a suggestion's query text.
     */
    fun fillQuery(item: SuggestionItem) {
        val fillText = item.queryText ?: return
        textFieldValue.value = TextFieldValue(text = fillText, selection = TextRange(fillText.length))
        onUpdateInput(fillText)
        focusRequester.requestFocus()
    }
}

/**
 * Text field value and focus requester of the address edit overlay.
 */
private data class AddressEditText(
    val textFieldValue: MutableState<TextFieldValue>,
    val focusRequester: FocusRequester,
)

/**
 * Creates the initial text field value for the address input, selecting the
 * whole address so the user can type over it immediately.
 */
@Composable
private fun rememberAddressEditTextFieldValue(addressInput: String): MutableState<TextFieldValue> =
    remember {
        mutableStateOf(
            TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length)),
        )
    }

/**
 * Creates the address edit text state: the field value synced from the
 * address input, and the focus requester. Focus request must run post-layout
 * so BasicTextField is attached.
 */
@Composable
private fun rememberAddressEditText(addressInput: String): AddressEditText {
    val focusRequester = remember { FocusRequester() }
    val textFieldValue = rememberAddressEditTextFieldValue(addressInput)
    val lastSyncedAddressInput = remember { arrayOf(addressInput) }
    SideEffect {
        if (lastSyncedAddressInput[0] != addressInput) {
            lastSyncedAddressInput[0] = addressInput
            if (addressInput != textFieldValue.value.text) {
                textFieldValue.value =
                    TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length))
            }
        }
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    return AddressEditText(textFieldValue, focusRequester)
}

/**
 * Recent searches for the address edit dropdown: the latest searches while
 * the query is empty, none otherwise.
 */
@Composable
private fun rememberAddressRecentSearches(trimmedQuery: String): List<SearchHistoryEntity> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return remember(ext.state.searchHistory, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            ext.state.searchHistory.take(MAX_RECENT_SEARCHES)
        } else {
            emptyList()
        }
    }
}

/**
 * Creates the address edit overlay state from the screen state and actions.
 */
@Composable
private fun rememberAddressEditState(state: BrowserScreenState, actions: BrowserScreenActions): AddressEditState {
    val text = rememberAddressEditText(state.addressInput)
    val recentSearches = rememberAddressRecentSearches(state.addressInput.trim())
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return AddressEditState(
        activeTab = state.activeTab,
        addressInput = state.addressInput,
        suggestions = state.suggestions,
        onUpdateInput = actions.onUpdateAddressInput,
        onClear = actions.onClearAddressInput,
        onExpand = actions.onExpandAddressInput,
        onSubmit = actions.onSubmitAddress,
        onCancel = actions.onCancelEditAddress,
        onOpenSuggestion = actions.onOpenSuggestion,
        ext = ext,
        colors = LocalNoxColors.current,
        focusManager = LocalFocusManager.current,
        keyboardController = LocalSoftwareKeyboardController.current,
        textFieldValue = text.textFieldValue,
        focusRequester = text.focusRequester,
        recentSearches = recentSearches,
        isLoadingSuggestions = ext.state.isLoadingSuggestions,
    )
}

/**
 * Background color of the address edit container: transparent on a
 * transparent backdrop, glass otherwise.
 */
private fun addressEditContainerColor(backdropStyle: String): Color =
    if (backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
        Color.Transparent
    } else {
        NoxPalette.Glass
    }

/**
 * Animated corner radius of the address edit container: small while the
 * dropdown is open, large otherwise.
 */
@Composable
private fun rememberAddressMorphCornerRadius(hasDropdownContent: Boolean, motionScheme: MotionScheme): Dp {
    val morphCornerRadius by animateDpAsState(
        targetValue =
            if (hasDropdownContent) {
                8.dp
            } else {
                24.dp
            },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "address_morph_corner_radius",
    )
    return morphCornerRadius
}

/**
 * Modifier of the address edit surface: absorbs non-control taps inside the
 * address morph container.
 */
@Composable
private fun addressEditSurfaceModifier(motionScheme: MotionScheme): Modifier =
    Modifier
        .fillMaxWidth()
        .imePadding()
        .animateContentSize(
            animationSpec = motionScheme.fastSpatialSpec(),
        ).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb non-control taps inside address morph container */ }

/**
 * Content of the address edit surface: frosted backdrop, input row and the
 * dropdown.
 */
@Composable
private fun AddressEditSurfaceContent(
    editState: AddressEditState,
    motionScheme: MotionScheme,
    backdropStyle: String,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (backdropStyle == "Blur" || backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
            FrostedGlassBackdrop(
                tintColor = NoxPalette.GlassFrostedSheet,
                blurRadius = 30.dp,
                noiseAlpha = 0.015f,
                preferFullViewport = true,
                modifier = Modifier.matchParentSize(),
            )
        }
        NoxPillGlassTheme {
            val glassColors = LocalNoxColors.current
            Column(modifier = Modifier.fillMaxWidth()) {
                AddressEditInputRow(editState, glassColors)
                AddressEditDropdown(editState, glassColors, motionScheme)
            }
        }
    }
}

/**
 * Address edit overlay: the morphing address input with its suggestion
 * dropdown.
 */
@Composable
private fun AddressEditOverlay(state: BrowserScreenState, actions: BrowserScreenActions) {
    val editState = rememberAddressEditState(state, actions)
    val motionScheme = MaterialTheme.motionScheme
    val backdropStyle = LocalFrostedBackdropState.current?.backdropStyle ?: "Solid"
    val glassContainerColor = addressEditContainerColor(backdropStyle)
    val morphCornerRadius = rememberAddressMorphCornerRadius(editState.hasDropdownContent, motionScheme)
    Surface(
        modifier = addressEditSurfaceModifier(motionScheme),
        shape = RoundedCornerShape(morphCornerRadius),
        color = glassContainerColor,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        AddressEditSurfaceContent(editState, motionScheme, backdropStyle)
    }
}

/**
 * Keyboard actions of the address edit field: Go and Done both submit.
 */
private fun addressEditKeyboardActions(editState: AddressEditState): KeyboardActions =
    KeyboardActions(
        onGo = { editState.finishAndSubmit() },
        onDone = { editState.finishAndSubmit() },
    )

/**
 * Placeholder of the address edit field, shown while the query is empty.
 */
@Composable
private fun AddressEditTextFieldDecoration(editState: AddressEditState, inner: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (editState.textFieldValue.value.text
                .isEmpty()
        ) {
            Text(
                text = stringResource(R.string.search_hint),
                color = NoxPalette.NightMuted,
                fontSize = 15.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        inner()
    }
}

/**
 * Address input text field of the edit overlay.
 */
@Composable
private fun RowScope.AddressEditTextField(editState: AddressEditState, glassColors: NoxColors) {
    BasicTextField(
        value = editState.textFieldValue.value,
        onValueChange = { updated ->
            editState.textFieldValue.value = updated
            editState.onUpdateInput(updated.text)
        },
        singleLine = true,
        maxLines = 1,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(glassColors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = addressEditKeyboardActions(editState),
        decorationBox = { inner -> AddressEditTextFieldDecoration(editState, inner) },
        modifier =
            Modifier
                .weight(1f)
                .focusRequester(editState.focusRequester)
                .padding(vertical = 8.dp)
                .testTag("address_edit_input"),
    )
}

/**
 * Clear button of the address edit field: clears the input and keeps focus.
 */
@Composable
private fun AddressEditClearButton(editState: AddressEditState) {
    IconButton(
        onClick = {
            editState.onClear()
            editState.focusRequester.requestFocus()
        },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("address_clear_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Hapus alamat",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Expand button of the address edit field: expands the full URL.
 */
@Composable
private fun AddressEditExpandButton(editState: AddressEditState) {
    IconButton(
        onClick = editState.onExpand,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("address_expand_button"),
    ) {
        Icon(
            imageVector = Icons.Default.UnfoldMore,
            contentDescription = "Perluas URL",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Go button of the address edit field: submits the address.
 */
@Composable
private fun AddressEditGoButton(editState: AddressEditState) {
    Button(
        onClick = editState::finishAndSubmit,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = editState.colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(999.dp),
        modifier =
            Modifier
                .height(44.dp)
                .testTag("address_go_button"),
    ) {
        Text(stringResource(R.string.action_go), fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/**
 * Input row of the address edit overlay: search icon, text field, clear,
 * expand and Go buttons.
 */
@Composable
private fun AddressEditInputRow(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        AddressEditTextField(editState, glassColors)
        AddressEditClearButton(editState)
        AddressEditExpandButton(editState)
        AddressEditGoButton(editState)
    }
}

/**
 * Enter transition of the address edit dropdown: fade plus expand from the
 * top.
 */
private fun addressEditDropdownEnterTransition(motionScheme: MotionScheme): EnterTransition =
    fadeIn(motionScheme.fastEffectsSpec()) +
        expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Exit transition of the address edit dropdown: fade plus shrink towards
 * the top.
 */
private fun addressEditDropdownExitTransition(motionScheme: MotionScheme): ExitTransition =
    fadeOut(motionScheme.fastEffectsSpec()) +
        shrinkVertically(
            shrinkTowards = Alignment.Top,
            animationSpec = motionScheme.fastSpatialSpec(),
        )

/**
 * Dropdown of the address edit overlay: active page, recent searches and
 * suggestions.
 */
@Composable
private fun AddressEditDropdown(
    editState: AddressEditState,
    glassColors: NoxColors,
    motionScheme: MotionScheme,
) {
    AnimatedVisibility(
        visible = editState.hasDropdownContent,
        enter = addressEditDropdownEnterTransition(motionScheme),
        exit = addressEditDropdownExitTransition(motionScheme),
    ) {
        AddressEditDropdownContent(editState, glassColors)
    }
}

/**
 * Content of the address edit dropdown: the active page, recent searches
 * and suggestions cards.
 */
@Composable
private fun AddressEditDropdownContent(editState: AddressEditState, glassColors: NoxColors) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        if (editState.showActivePage) {
            AddressActivePageCard(editState, glassColors)
        }
        if (editState.recentSearches.isNotEmpty()) {
            AddressRecentSearchesCard(editState, glassColors)
        }
        if (editState.showSuggestionsCard) {
            AddressSuggestionsCard(editState, glassColors)
        }
    }
}

/**
 * Modifier of the dropdown card boxes: absorbs taps outside the card rows.
 */
@Composable
private fun addressCardBoxModifier(testTag: String): Modifier =
    Modifier
        .fillMaxWidth()
        .testTag(testTag)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb taps outside the card rows */ }

/**
 * Favicon letter of the active page card.
 */
@Composable
private fun AddressActivePageFavicon(activeTab: BrowserTab) {
    NoxFaviconLetter(
        letter = activeTab.title.firstOrNull()?.toString() ?: "N",
        highlighted = true,
        sizeDp = 36,
    )
}

/**
 * Title and URL of the active page card.
 */
@Composable
private fun RowScope.AddressActivePageTitle(activeTab: BrowserTab, glassColors: NoxColors) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = activeTab.title.ifBlank { activeTab.domain },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = glassColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = activeTab.url,
            style = MaterialTheme.typography.bodyMedium,
            color = glassColors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Round action button of the active page card: a circled icon in an
 * IconButton.
 */
@Composable
private fun AddressActivePageActionButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(48.dp)
                .testTag(testTag),
    ) {
        content()
    }
}

/**
 * Circled icon of an active page action button.
 */
@Composable
private fun AddressActionIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Circled background of an active page action button.
 */
@Composable
private fun AddressActionCircle(background: Color, content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(background),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Copy-link button of the active page card.
 */
@Composable
private fun AddressActivePageCopyButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = {
            editState.finishEditing()
            editState.ext.actions.onCopyText("Tautan", activeTab.url)
            editState.onCancel()
        },
        testTag = "address_copy_button",
    ) {
        AddressActionCircle(glassColors.softSurface) {
            AddressActionIcon(
                imageVector = Icons.Outlined.OutlinedContentCopy,
                contentDescription = stringResource(R.string.action_copy_link),
                tint = glassColors.ink,
            )
        }
    }
}

/**
 * Share button of the active page card.
 */
@Composable
private fun AddressActivePageShareButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = {
            editState.finishEditing()
            editState.ext.actions.onShareActivePage()
            editState.onCancel()
        },
        testTag = "address_share_button",
    ) {
        AddressActionCircle(glassColors.softSurface) {
            AddressActionIcon(
                imageVector = Icons.Outlined.Share,
                contentDescription = stringResource(R.string.action_share_link),
                tint = glassColors.ink,
            )
        }
    }
}

/**
 * Edit-URL button of the active page card: fills the field with the page URL.
 */
@Composable
private fun AddressActivePageEditUrlButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = { editState.editUrl(activeTab.url) },
        testTag = "address_edit_url_button",
    ) {
        AddressActionCircle(glassColors.accentSoft) {
            AddressActionIcon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.action_edit_address),
                tint = glassColors.accentLabel,
            )
        }
    }
}

/**
 * Copy, share and edit-URL actions of the active page card.
 */
@Composable
private fun AddressActivePageActions(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AddressActivePageCopyButton(editState, activeTab, glassColors)
        AddressActivePageShareButton(editState, activeTab, glassColors)
        AddressActivePageEditUrlButton(editState, activeTab, glassColors)
    }
}

/**
 * Active page card of the address edit dropdown: favicon, title, URL and
 * actions for the currently loaded page.
 */
@Composable
private fun AddressActivePageCard(editState: AddressEditState, glassColors: NoxColors) {
    val activeTab = editState.activeTab ?: return
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = addressCardBoxModifier("address_active_page_card")) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AddressActivePageFavicon(activeTab)
            AddressActivePageTitle(activeTab, glassColors)
            AddressActivePageActions(editState, activeTab, glassColors)
        }
    }
}

/**
 * Clear-all button of the recent searches header.
 */
@Composable
private fun AddressClearSearchHistoryButton(editState: AddressEditState, glassColors: NoxColors) {
    TextButton(
        onClick = editState.ext.actions.onClearSearchHistory,
        modifier =
            Modifier
                .heightIn(
                    min = 44.dp,
                ).testTag("clear_search_history_button"),
    ) {
        Text(
            text = stringResource(R.string.action_clear_all),
            color = glassColors.accentLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Header of the recent searches card: title and clear-all button.
 */
@Composable
private fun AddressRecentSearchesHeader(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.recent_searches_title),
            style = MaterialTheme.typography.labelLarge,
            color = glassColors.muted,
            modifier = Modifier.weight(1f),
        )
        AddressClearSearchHistoryButton(editState, glassColors)
    }
}

/**
 * Modifier of a recent search row: submits the query on tap.
 */
private fun recentSearchRowModifier(editState: AddressEditState, entry: SearchHistoryEntity): Modifier =
    Modifier
        .fillMaxWidth()
        .clickable {
            editState.finishEditing()
            editState.ext.actions.onSubmitSearchQuery(entry.query)
        }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
        .testTag("recent_search_row")

/**
 * Delete button of a recent search row.
 */
@Composable
private fun AddressRecentSearchDeleteButton(
    editState: AddressEditState,
    glassColors: NoxColors,
    entry: SearchHistoryEntity,
) {
    IconButton(
        onClick = { editState.ext.actions.onDeleteSearchHistoryItem(entry.id) },
        modifier =
            Modifier
                .size(44.dp)
                .testTag("delete_search_history_item"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription =
                stringResource(
                    R.string.action_clear_search,
                ),
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * One recent search row: history icon, query text and delete button.
 */
@Composable
private fun AddressRecentSearchRow(
    editState: AddressEditState,
    glassColors: NoxColors,
    entry: SearchHistoryEntity,
) {
    Row(
        modifier = recentSearchRowModifier(editState, entry),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = entry.query,
            style = MaterialTheme.typography.bodyLarge,
            color = glassColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AddressRecentSearchDeleteButton(editState, glassColors, entry)
    }
}

/**
 * Recent searches card of the address edit dropdown.
 */
@Composable
private fun AddressRecentSearchesCard(editState: AddressEditState, glassColors: NoxColors) {
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = addressCardBoxModifier("recent_searches_card")) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AddressRecentSearchesHeader(editState, glassColors)
            HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
            editState.recentSearches.forEachIndexed { idx, entry ->
                AddressRecentSearchRow(editState, glassColors, entry)
                if (idx < editState.recentSearches.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                }
            }
        }
    }
}

/**
 * Header text of the suggestions card: the search engine name.
 */
@Composable
private fun RowScope.AddressSuggestionsHeaderText(editState: AddressEditState, glassColors: NoxColors) {
    Text(
        text =
            stringResource(
                R.string.suggestions_header,
                editState.ext.state.activeSearchEngineName,
            ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = glassColors.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Loading indicator of the suggestions header.
 */
@Composable
private fun AddressSuggestionsLoadingIndicator(glassColors: NoxColors) {
    LoadingIndicator(
        modifier =
            Modifier
                .size(18.dp)
                .testTag("suggestions_loading_indicator"),
        color = glassColors.accentLabel,
    )
}

/**
 * Header of the suggestions card: search icon, engine name and the loading
 * indicator while suggestions load.
 */
@Composable
private fun AddressSuggestionsHeader(editState: AddressEditState, glassColors: NoxColors) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = glassColors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        AddressSuggestionsHeaderText(editState, glassColors)
        if (editState.isLoadingSuggestions) {
            AddressSuggestionsLoadingIndicator(glassColors)
        }
    }
}

/**
 * Background of a search-query suggestion icon: accented for remote
 * suggestions.
 */
private fun suggestionQueryIconBackground(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentSoft
    } else {
        colors.softSurface
    }

/**
 * Border color of a search-query suggestion icon: accented for remote
 * suggestions.
 */
private fun suggestionQueryIconBorderColor(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentLabel.copy(alpha = 0.35f)
    } else {
        colors.hairline
    }

/**
 * Icon of a search-query suggestion: history for past searches, search
 * otherwise.
 */
private fun suggestionQueryIconImage(sourceLabel: String): ImageVector =
    if (sourceLabel == "Riwayat cari") {
        Icons.Outlined.History
    } else {
        Icons.Default.Search
    }

/**
 * Tint of a search-query suggestion icon: accented for remote suggestions.
 */
private fun suggestionQueryIconTint(isRemoteSuggestion: Boolean, colors: NoxColors): Color =
    if (isRemoteSuggestion) {
        colors.accentLabel
    } else {
        colors.muted
    }

/**
 * Icon of a search-query suggestion.
 */
@Composable
private fun AddressSuggestionQueryIcon(item: SuggestionItem, glassColors: NoxColors) {
    Box(
        modifier =
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(suggestionQueryIconBackground(item.isRemoteSuggestion, glassColors))
                .border(
                    width = 1.dp,
                    color = suggestionQueryIconBorderColor(item.isRemoteSuggestion, glassColors),
                    shape = RoundedCornerShape(4.dp),
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = suggestionQueryIconImage(item.sourceLabel),
            contentDescription = null,
            tint = suggestionQueryIconTint(item.isRemoteSuggestion, glassColors),
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Icon of a suggestion row: query icon for searches, favicon otherwise.
 */
@Composable
private fun AddressSuggestionIcon(item: SuggestionItem, glassColors: NoxColors) {
    if (item.isSearchQuery) {
        AddressSuggestionQueryIcon(item, glassColors)
    } else {
        NoxFaviconLetter(
            letter = item.title.firstOrNull()?.toString() ?: "S",
            highlighted = item.existingTabId != null,
        )
    }
}

/**
 * Title and domain of a suggestion row, with the query match highlighted.
 */
@Composable
private fun RowScope.AddressSuggestionTexts(
    item: SuggestionItem,
    editState: AddressEditState,
    glassColors: NoxColors,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text =
                buildHighlightedSuggestion(
                    text = item.title,
                    query = editState.trimmedQuery,
                    colors = SuggestionHighlightColors(highlight = glassColors.accentLabel, normal = glassColors.ink),
                ),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${item.domain} · ${item.sourceLabel}",
            style = MaterialTheme.typography.bodyMedium,
            color = glassColors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Fill-query button of a suggestion row: fills the field with the query.
 */
@Composable
private fun AddressSuggestionFillButton(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
) {
    val glassColors = LocalNoxColors.current
    IconButton(
        onClick = { editState.fillQuery(item) },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("suggestion_fill_$idx"),
    ) {
        Icon(
            imageVector = Icons.Outlined.NorthWest,
            contentDescription =
                stringResource(
                    R.string.suggestions_fill_query,
                ),
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Open-in-new-tab button of a suggestion row.
 */
@Composable
private fun AddressSuggestionNewTabButton(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
) {
    val glassColors = LocalNoxColors.current
    IconButton(
        onClick = { editState.finishAndOpenSuggestion(item, true) },
        modifier =
            Modifier
                .size(48.dp)
                .testTag("suggestion_new_tab_$idx"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = "Buka di tab baru",
            tint = glassColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Modifier of a suggestion row: opens the suggestion on tap.
 */
private fun suggestionRowModifier(
    editState: AddressEditState,
    item: SuggestionItem,
    idx: Int,
): Modifier =
    Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .testTag("suggestion_row_$idx")
        .clickable { editState.finishAndOpenSuggestion(item, false) }
        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)

/**
 * One suggestion row: icon, texts and the fill or open-in-new-tab button.
 */
@Composable
private fun AddressSuggestionRow(
    editState: AddressEditState,
    glassColors: NoxColors,
    indexedItem: IndexedValue<SuggestionItem>,
) {
    val item = indexedItem.value
    val idx = indexedItem.index
    Row(
        modifier = suggestionRowModifier(editState, item, idx),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AddressSuggestionIcon(item, glassColors)
        AddressSuggestionTexts(item, editState, glassColors)
        if (item.isSearchQuery && !item.queryText.isNullOrBlank()) {
            AddressSuggestionFillButton(editState, item, idx)
        } else {
            AddressSuggestionNewTabButton(editState, item, idx)
        }
    }
}

/**
 * Suggestions card of the address edit dropdown.
 */
@Composable
private fun AddressSuggestionsCard(editState: AddressEditState, glassColors: NoxColors) {
    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
    Box(modifier = addressCardBoxModifier("address_suggestions_card")) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (editState.trimmedQuery.isNotEmpty()) {
                AddressSuggestionsHeader(editState, glassColors)
                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
            }
            editState.suggestions.forEachIndexed { idx, item ->
                AddressSuggestionRow(editState, glassColors, IndexedValue(idx, item))
                if (idx < editState.suggestions.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                }
            }
        }
    }
}

/**
 * Highlight and normal colors of a highlighted suggestion.
 */
private data class SuggestionHighlightColors(
    val highlight: Color,
    val normal: Color,
)

/**
 * Finds the query match in a suggestion text, or null when there is none.
 */
private fun findSuggestionMatch(text: String, query: String): IntRange? {
    val matchIdx =
        if (query.isBlank()) {
            -1
        } else {
            text.indexOf(query, ignoreCase = true)
        }
    return if (matchIdx < 0) {
        null
    } else {
        matchIdx until matchIdx + query.length
    }
}

/**
 * Builds a suggestion text with the matched range highlighted in bold.
 */
private fun buildHighlightedMatch(
    text: String,
    match: IntRange,
    colors: SuggestionHighlightColors,
): AnnotatedString =
    buildAnnotatedString {
        if (match.first > 0) {
            withStyle(SpanStyle(color = colors.normal, fontWeight = FontWeight.Normal)) {
                append(text.substring(0, match.first))
            }
        }
        withStyle(SpanStyle(color = colors.highlight, fontWeight = FontWeight.Bold)) {
            append(text.substring(match))
        }
        if (match.last + 1 < text.length) {
            withStyle(SpanStyle(color = colors.normal, fontWeight = FontWeight.Normal)) {
                append(text.substring(match.last + 1))
            }
        }
    }

/**
 * Builds a suggestion text with the query match highlighted, or the plain
 * text when there is no match.
 */
private fun buildHighlightedSuggestion(
    text: String,
    query: String,
    colors: SuggestionHighlightColors,
): AnnotatedString {
    val match = findSuggestionMatch(text, query)
    if (match == null) {
        return AnnotatedString(text, spanStyle = SpanStyle(color = colors.normal))
    }
    return buildHighlightedMatch(text, match, colors)
}

/**
 * Fixed-size [SwipeRefreshLayout] that translates smoothly 1:1 with the user's finger for the top
 * floating address-bar clearance without ever resizing the [WebView] (preventing Chromium viewport
 * re-layout flicker and Compose-vs-RenderThread desync during slow scroll).
 */
private class NoxTopOffsetSwipeRefreshLayout(context: android.content.Context) : SwipeRefreshLayout(context) {
    /**
     * The target web view of the nox top offset swipe refresh layout.
     */
    var targetWebView: android.webkit.WebView? = null

    /**
     * The min top offset px of the nox top offset swipe refresh layout.
     */
    var minTopOffsetPx: Float = 0f
        private set

    /**
     * The max top offset px of the nox top offset swipe refresh layout.
     */
    var maxTopOffsetPx: Float = 0f
        private set

    /**
     * The current top offset px of the nox top offset swipe refresh layout.
     */
    var currentTopOffsetPx: Float = 0f
        private set

    private var hasInitializedOffset = false
    private var isFullScreenMode = false
    private val touchSlop =
        android.view.ViewConfiguration
            .get(context)
            .scaledTouchSlop
            .toFloat()
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawY = 0f
    private var isDraggingTopOffset = false
    private var isHorizontalGesture = false

    /**
     * Resolves the safe top-offset bounds: zero minimum in fullscreen,
     * otherwise the requested minimum clamped at zero, with the maximum
     * clamped to at least the minimum.
     */
    private fun resolveSafeTopOffsetBounds(
        minOffsetPx: Float,
        maxOffsetPx: Float,
        fullScreen: Boolean,
    ): Pair<Float, Float> {
        val safeMin =
            if (fullScreen) {
                0f
            } else {
                minOffsetPx.coerceAtLeast(0f)
            }
        return safeMin to maxOffsetPx.coerceAtLeast(safeMin)
    }

    /**
     * Resets the top offset for fullscreen: offset and translation to zero.
     * Returns whether fullscreen was active.
     */
    private fun resetTopOffsetForFullscreen(fullScreen: Boolean): Boolean {
        if (fullScreen) {
            currentTopOffsetPx = 0f
            translationY = 0f
            return true
        }
        return false
    }

    /**
     * Syncs the translation with the current top offset.
     */
    private fun syncTranslationY() {
        if (translationY != currentTopOffsetPx) {
            translationY = currentTopOffsetPx
        }
    }

    fun syncTopOffsetBounds(
        minOffsetPx: Float,
        maxOffsetPx: Float,
        fullScreen: Boolean,
        webScrollY: Int,
    ) {
        val (safeMin, safeMax) = resolveSafeTopOffsetBounds(minOffsetPx, maxOffsetPx, fullScreen)
        minTopOffsetPx = safeMin
        maxTopOffsetPx = safeMax
        isFullScreenMode = fullScreen
        if (resetTopOffsetForFullscreen(fullScreen)) {
            return
        }
        if (webScrollY > 0) {
            currentTopOffsetPx = safeMin
            hasInitializedOffset = true
        } else if (!hasInitializedOffset && safeMax > safeMin) {
            currentTopOffsetPx = safeMax
            hasInitializedOffset = true
        } else {
            currentTopOffsetPx = currentTopOffsetPx.coerceIn(safeMin, safeMax)
        }
        syncTranslationY()
    }

    /**
     * Reports whether a touch should pass through untouched: no offset to
     * drag in fullscreen, with a zero range, or without a WebView; a
     * multi-touch also passes through and cancels any offset drag.
     */
    private fun isTouchPassthrough(ev: android.view.MotionEvent, wv: android.webkit.WebView?): Boolean {
        val noOffsetToDrag = isFullScreenMode || maxTopOffsetPx <= 0f || wv == null
        if (noOffsetToDrag) {
            return true
        }
        val multiTouch = ev.pointerCount > 1
        if (multiTouch) {
            isDraggingTopOffset = false
        }
        return multiTouch
    }

    /**
     * Records a touch down: the gesture start and a reset drag state.
     */
    private fun onTouchDown(ev: android.view.MotionEvent): Boolean {
        downRawX = ev.rawX
        downRawY = ev.rawY
        lastRawY = ev.rawY
        isDraggingTopOffset = false
        isHorizontalGesture = false
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Records a touch end or cancel: a reset drag state.
     */
    private fun onTouchEnd(ev: android.view.MotionEvent): Boolean {
        isDraggingTopOffset = false
        isHorizontalGesture = false
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Updates the horizontal-gesture latch from the total drag distance, and
     * reports whether the gesture is horizontal.
     */
    private fun updateHorizontalGestureState(totalDx: Float, totalDy: Float): Boolean {
        val isHorizontalSwipe = !isDraggingTopOffset && !isHorizontalGesture && totalDx > touchSlop && totalDx > totalDy
        if (isHorizontalSwipe) {
            isHorizontalGesture = true
        }
        return isHorizontalGesture
    }

    /**
     * Hides the top offset while scrolling up, taking at most the remaining
     * offset. Returns how much was consumed.
     */
    private fun hideTopOffsetTake(dy: Float): Float {
        val take = (-dy).coerceAtMost(currentTopOffsetPx - minTopOffsetPx)
        currentTopOffsetPx = (currentTopOffsetPx - take).coerceAtLeast(minTopOffsetPx)
        return take
    }

    /**
     * Pulls the top offset down while the page is at the top, taking at most
     * the remaining offset. Returns how much was consumed.
     */
    private fun pullDownTopOffsetTake(dy: Float): Float {
        val take = dy.coerceAtMost(maxTopOffsetPx - currentTopOffsetPx)
        currentTopOffsetPx = (currentTopOffsetPx + take).coerceAtMost(maxTopOffsetPx)
        return take
    }

    /**
     * Reports whether a downward move may pull the top offset down: the page
     * is at the top and offset remains.
     */
    private fun canPullDownTopOffset(wv: android.webkit.WebView, dy: Float): Boolean =
        dy > 0f &&
            wv.scrollY <= 0 &&
            !wv.canScrollVertically(-1) &&
            currentTopOffsetPx < maxTopOffsetPx

    /**
     * Applies a scroll move to the top offset. Returns how much of the move
     * was consumed by the offset.
     */
    private fun handleTopOffsetMove(
        wv: android.webkit.WebView,
        dy: Float,
        totalDy: Float,
    ): Float {
        val pastSlop = isDraggingTopOffset || totalDy > touchSlop
        if (!pastSlop) {
            return 0f
        }
        return if (dy < 0f && currentTopOffsetPx > minTopOffsetPx) {
            hideTopOffsetTake(dy)
        } else if (canPullDownTopOffset(wv, dy)) {
            pullDownTopOffsetTake(dy)
        } else {
            0f
        }
    }

    /**
     * Starts an offset drag: cancels the touch stream so the WebView stops
     * scrolling, then re-dispatches it as a fresh down on release.
     */
    private fun startTopOffsetDrag(ev: android.view.MotionEvent) {
        if (!isDraggingTopOffset) {
            isDraggingTopOffset = true
            val cancel =
                android.view.MotionEvent.obtain(ev).apply {
                    action = android.view.MotionEvent.ACTION_CANCEL
                }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
        }
    }

    /**
     * Ends an offset drag: re-dispatches a fresh down so the WebView resumes
     * the touch stream.
     */
    private fun restartTouchAfterDrag(ev: android.view.MotionEvent) {
        if (isDraggingTopOffset) {
            isDraggingTopOffset = false
            val down =
                android.view.MotionEvent.obtain(ev).apply {
                    action = android.view.MotionEvent.ACTION_DOWN
                }
            super.dispatchTouchEvent(down)
            down.recycle()
        }
    }

    /**
     * Consumes a scroll move through the top offset, starting or ending the
     * drag as needed. Returns whether the touch was consumed.
     */
    private fun consumeTopOffsetDrag(
        ev: android.view.MotionEvent,
        wv: android.webkit.WebView,
        dy: Float,
    ): Boolean {
        val totalDy = kotlin.math.abs(ev.rawY - downRawY)
        val consumed = handleTopOffsetMove(wv, dy, totalDy)
        if (consumed > 0f) {
            startTopOffsetDrag(ev)
            translationY = currentTopOffsetPx
            return true
        }
        restartTouchAfterDrag(ev)
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Handles a scroll move: latches horizontal gestures, otherwise routes
     * the move through the top offset.
     */
    private fun onTouchMove(ev: android.view.MotionEvent, wv: android.webkit.WebView): Boolean {
        val totalDx = kotlin.math.abs(ev.rawX - downRawX)
        val totalDy = kotlin.math.abs(ev.rawY - downRawY)
        if (updateHorizontalGestureState(totalDx, totalDy)) {
            return super.dispatchTouchEvent(ev)
        }
        val dy = ev.rawY - lastRawY
        lastRawY = ev.rawY
        return consumeTopOffsetDrag(ev, wv, dy)
    }

    /**
     * Dispatches a touch action to its handler.
     */
    private fun dispatchTouchAction(ev: android.view.MotionEvent, wv: android.webkit.WebView): Boolean =
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> onTouchDown(ev)
            android.view.MotionEvent.ACTION_MOVE -> onTouchMove(ev, wv)
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> onTouchEnd(ev)
            else -> super.dispatchTouchEvent(ev)
        }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        val wv = targetWebView
        if (isTouchPassthrough(ev, wv) || wv == null) {
            return super.dispatchTouchEvent(ev)
        }
        return dispatchTouchAction(ev, wv)
    }
}
