@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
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
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.data.model.UrlFieldContent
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
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import com.onlasdan.nox.ui.theme.NoxPillGlassTheme
import com.onlasdan.nox.webview.WebViewPool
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
 * Displays the browser screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
public fun BrowserScreen(state: BrowserScreenState, actions: BrowserScreenActions) {
    val colors = LocalNoxColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isPillExpanded = state.morphStack.isNotEmpty()
    val activePageInfo = (state.morphStack.lastOrNull() as? MorphSheet.Picker)?.sheet as? NoxSheet.PageInfoSheet

    var wasEditingAddress by remember { mutableStateOf(false) }
    var postEditCooldown by remember { mutableStateOf(false) }
    LaunchedEffect(state.isEditingAddress) {
        if (wasEditingAddress && !state.isEditingAddress) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            postEditCooldown = true
            kotlinx.coroutines.delay(POST_EDIT_COOLDOWN_MS)
            postEditCooldown = false
        } else if (state.isEditingAddress) {
            postEditCooldown = false
        }
        wasEditingAddress = state.isEditingAddress
    }

    val wasFindOpen = remember { booleanArrayOf(state.isFindOpen) }
    SideEffect {
        if (wasFindOpen[0] && !state.isFindOpen) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        wasFindOpen[0] = state.isFindOpen
    }

    var isLeftDrawerOpen by remember { mutableStateOf(false) }
    val rightExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val isRightDrawerOpen = rightExt.state.isRightSidebarOpen

    LaunchedEffect(state.isEditingAddress, isPillExpanded, state.isFullScreen) {
        if (state.isEditingAddress || isPillExpanded || state.isFullScreen) {
            if (isLeftDrawerOpen) {
                isLeftDrawerOpen = false
            }
            if (isRightDrawerOpen) {
                rightExt.actions.onCloseRightSidebar()
            }
        }
    }

    BackHandler(
        enabled =
            activePageInfo != null ||
                isRightDrawerOpen ||
                isLeftDrawerOpen ||
                state.isFullScreen ||
                state.viewSourceHtml != null ||
                state.readerContent != null ||
                state.isFindOpen ||
                state.isEditingAddress ||
                (state.activeTab != null && !state.activeTab.isHomepage),
    ) {
        when {
            activePageInfo != null -> {
                actions.onPopMorph()
            }

            isRightDrawerOpen -> {
                rightExt.actions.onCloseRightSidebar()
            }

            isLeftDrawerOpen -> {
                isLeftDrawerOpen = false
            }

            state.isFullScreen -> {
                actions.onExitFullScreen()
            }

            state.viewSourceHtml != null -> {
                actions.onCloseViewSource()
            }

            state.readerContent != null -> {
                actions.onCloseReader()
            }

            state.isFindOpen -> {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                actions.onCloseFind()
            }

            state.isEditingAddress -> {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                actions.onCancelEditAddress()
            }

            state.activeTab != null && !state.activeTab.isHomepage -> {
                actions.onBack()
            }
        }
    }

    val activeTab = state.activeTab
    val isOnHomepage = activeTab == null || activeTab.isHomepage
    val backdropState = LocalFrostedBackdropState.current ?: rememberFrostedBackdropState()
    backdropState.useGraphicsLayer = isOnHomepage
    val rootWindowTopY = remember { floatArrayOf(0f) }
    val rootWidthPx = remember { floatArrayOf(DEFAULT_ROOT_WIDTH_PX) }
    var shieldPivotX by remember { androidx.compose.runtime.mutableFloatStateOf(DEFAULT_SHIELD_PIVOT_X) }
    // K-06: pusat shield dalam koordinat window disimpan di holder biasa (bukan
    // snapshot State) via onPlaced — tulis-di-Layout tanpa recomposition, dan
    // pivot baru hanya dihitung sekali di onClick pembuka PageInfo (event),
    // sebelum onOpenPageInfo() memunculkan sheet (event -> Composition, maju).
    val shieldCenterXInWindowPx = remember { floatArrayOf(0f) }
    var lastPageInfo by remember { mutableStateOf<NoxSheet.PageInfoSheet?>(null) }
    SideEffect {
        if (activePageInfo != null) {
            lastPageInfo = activePageInfo
        }
    }
    var topFloatingZoneHeightPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val webViewScrollYPx = remember(state.activeTab?.id) { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(
        isOnHomepage,
        state.settings.nightMode,
        state.settings.customization,
    ) {
        if (isOnHomepage) {
            backdropState.invalidate()
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .onPlaced { coords ->
                    rootWindowTopY[0] = coords.localToWindow(Offset.Zero).y
                    if (coords.size.width > 0) {
                        rootWidthPx[0] = coords.size.width.toFloat()
                    }
                },
    ) {
        val topChromeEnabled =
            !state.isEditingAddress &&
                !postEditCooldown &&
                !isPillExpanded &&
                state.viewSourceHtml == null &&
                state.readerContent == null &&
                !isLeftDrawerOpen &&
                !isRightDrawerOpen

        // 1. Main Page Content (stays 100% sharp outside the blurred navbar pill / bottom sheet)
        if (activeTab == null || activeTab.isHomepage) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .frostedBackdropSource(backdropState),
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
                    onOpenDrawer = { isLeftDrawerOpen = true },
                    isEditingAddress = state.isEditingAddress,
                    hasOverlayOpen =
                        postEditCooldown ||
                            isPillExpanded ||
                            state.viewSourceHtml != null ||
                            state.readerContent != null ||
                            isLeftDrawerOpen ||
                            isRightDrawerOpen,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            val webView =
                remember(activeTab.id) {
                    state.webViewPool.getOrCreateWebView(activeTab, state.settings)
                }
            val density = androidx.compose.ui.platform.LocalDensity.current
            val stripHeightPx = remember(density) { with(density) { 128.dp.roundToPx() } }
            val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()

            val webViewExposed =
                !isPillExpanded &&
                    !state.isEditingAddress &&
                    !isLeftDrawerOpen &&
                    !isRightDrawerOpen &&
                    !state.isFullScreen &&
                    state.viewSourceHtml == null &&
                    state.readerContent == null
            val currentWebViewExposed by rememberUpdatedState(webViewExposed)

            // Fallback software snapshot when a bottom sheet opens if PixelCopy hasn't populated yet
            LaunchedEffect(isPillExpanded, activeTab.id, backdropState.isBlurEnabled) {
                if (isPillExpanded && backdropState.isBlurEnabled && backdropState.webViewViewportBitmap == null) {
                    captureWebViewSnapshot(webView, backdropState, rootWindowTopY[0], bottomStripOnlyPx = null)
                }
            }

            // Refresh snapshot once after page load finishes / theme / tab changes (never per progress tick)
            LaunchedEffect(
                activeTab.id,
                activeTab.url,
                activeTab.isLoading,
                state.settings.nightMode,
                backdropState.isBlurEnabled,
            ) {
                if (backdropState.isBlurEnabled && !activeTab.isLoading) {
                    kotlinx.coroutines.delay(BACKDROP_CAPTURE_DELAY_MS)
                    if (currentWebViewExposed) {
                        captureWebViewPixelCopy(webView, backdropState, rootWindowTopY[0])
                    } else if (backdropState.webViewViewportBitmap == null) {
                        captureWebViewSnapshot(
                            webView = webView,
                            state = backdropState,
                            rootTopY = rootWindowTopY[0],
                            bottomStripOnlyPx = null,
                        )
                    }
                }
            }

            // Track WebView scrollY directly from WebView.setOnScrollChangeListener;
            // debounce PixelCopy until 220ms after scroll settles so active scrolling stays 60fps.
            val scrollRefreshScope = androidx.compose.runtime.rememberCoroutineScope()
            androidx.compose.runtime.DisposableEffect(
                webView,
                activeTab.id,
                backdropState,
                stripHeightPx,
                backdropState.isBlurEnabled,
            ) {
                webViewScrollYPx.intValue = webView.scrollY.coerceAtLeast(0)
                /**
                 * The pending job of the .
                 */
                var pendingJob: kotlinx.coroutines.Job? = null
                var lastScrollX = webView.scrollX
                var lastScrollY = webView.scrollY
                state.webViewPool.setScrollObserver(activeTab.id) { sx, sy ->
                    if (sx != lastScrollX || sy != lastScrollY) {
                        lastScrollX = sx
                        lastScrollY = sy
                        webViewScrollYPx.intValue = sy.coerceAtLeast(0)
                        if (backdropState.isBlurEnabled && currentWebViewExposed) {
                            pendingJob?.cancel()
                            pendingJob =
                                scrollRefreshScope.launch {
                                    kotlinx.coroutines.delay(SCROLL_REFRESH_DELAY_MS)
                                    if (currentWebViewExposed) {
                                        captureWebViewPixelCopy(webView, backdropState, rootWindowTopY[0])
                                    }
                                }
                        }
                    }
                }
                onDispose {
                    pendingJob?.cancel()
                    state.webViewPool.setScrollObserver(activeTab.id, null)
                }
            }

            key(activeTab.id) {
                var isPullRefreshing by remember(activeTab.id) { mutableStateOf(false) }
                val currentOnReload by rememberUpdatedState(actions.onReload)
                val refreshIndicatorArgb = colors.accent.toArgb()
                val refreshBgArgb = colors.surface.toArgb()
                val webViewBgArgb = colors.background.toArgb()
                val pullRefreshEnabled =
                    !state.isFullScreen &&
                        !state.isEditingAddress &&
                        !state.isFindOpen &&
                        !isPillExpanded &&
                        state.viewSourceHtml == null &&
                        state.readerContent == null

                LaunchedEffect(activeTab.isLoading, isPullRefreshing) {
                    if (isPullRefreshing && !activeTab.isLoading) {
                        delay(PULL_REFRESH_DELAY_MS)
                        isPullRefreshing = false
                    }
                }

                AndroidView(
                    factory = { context ->
                        NoxTopOffsetSwipeRefreshLayout(context).apply {
                            layoutParams =
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                            targetWebView = webView
                            syncTopOffsetBounds(
                                minOffsetPx = 0f,
                                maxOffsetPx =
                                    if (state.isFullScreen) {
                                        0f
                                    } else {
                                        (
                                            topFloatingZoneHeightPx.toFloat() -
                                                statusBarTopPx
                                        ).coerceAtLeast(0f)
                                    },
                                fullScreen = state.isFullScreen,
                                webScrollY = webView.scrollY,
                            )
                            setColorSchemeColors(refreshIndicatorArgb)
                            setProgressBackgroundColorSchemeColor(refreshBgArgb)
                            setOnChildScrollUpCallback { _, _ ->
                                webView.scrollY > 0 ||
                                    webView.canScrollVertically(-1) ||
                                    currentTopOffsetPx > minTopOffsetPx + SCROLL_OFFSET_EPSILON
                            }
                            setOnRefreshListener {
                                isPullRefreshing = true
                                currentOnReload()
                            }
                            (webView.parent as? ViewGroup)?.removeView(webView)
                            addView(
                                webView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    update = { swipeRefresh ->
                        if (webView.parent !== swipeRefresh) {
                            swipeRefresh.removeAllViews()
                            (webView.parent as? ViewGroup)?.removeView(webView)
                            swipeRefresh.addView(
                                webView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                        swipeRefresh.targetWebView = webView
                        swipeRefresh.syncTopOffsetBounds(
                            minOffsetPx = 0f,
                            maxOffsetPx =
                                if (state.isFullScreen) {
                                    0f
                                } else {
                                    (topFloatingZoneHeightPx.toFloat() - statusBarTopPx)
                                        .coerceAtLeast(
                                            0f,
                                        )
                                },
                            fullScreen = state.isFullScreen,
                            webScrollY = webView.scrollY,
                        )
                        webView.setBackgroundColor(webViewBgArgb)
                        swipeRefresh.setColorSchemeColors(refreshIndicatorArgb)
                        swipeRefresh.setProgressBackgroundColorSchemeColor(refreshBgArgb)
                        swipeRefresh.setOnChildScrollUpCallback { _, _ ->
                            webView.scrollY > 0 ||
                                webView.canScrollVertically(-1) ||
                                swipeRefresh.currentTopOffsetPx > swipeRefresh.minTopOffsetPx + SCROLL_OFFSET_EPSILON
                        }
                        swipeRefresh.isEnabled = pullRefreshEnabled
                        if (swipeRefresh.isRefreshing != isPullRefreshing) {
                            swipeRefresh.isRefreshing = isPullRefreshing
                        }
                    },
                    onRelease = { swipeRefresh ->
                        swipeRefresh.isRefreshing = false
                        swipeRefresh.removeAllViews()
                    },
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (state.isFullScreen) {
                                    Modifier
                                } else {
                                    Modifier.statusBarsPadding().clipToBounds()
                                },
                            ).testTag("webview_swipe_refresh"),
                )
            }

            // Page load error card
            if (activeTab.errorMessage != null) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { /* absorb clicks so touches don't hit WebView beneath error card */ }
                            .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.softSurface,
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier.widthIn(max = 420.dp),
                    ) {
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
                                text = activeTab.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                            )
                            Button(
                                onClick = actions.onReload,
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
                    }
                }
            }
        }

        // 2. Top Floating Address Zone + Optional Tab Strip + Find Bar
        // Scroll-to-hide seperti nav bar: sembunyi saat scroll ke bawah.
        val motionScheme = MaterialTheme.motionScheme
        if (!state.isFullScreen) {
            AnimatedVisibility(
                visible = !state.toolbarsHidden && !state.isEditingAddress,
                enter =
                    fadeIn(motionScheme.fastEffectsSpec()) + slideInVertically(motionScheme.fastSpatialSpec()) { -it },
                exit =
                    fadeOut(
                        motionScheme.fastEffectsSpec(),
                    ) +
                        slideOutVertically(motionScheme.fastSpatialSpec()) { -it },
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFrostedBackdropState provides backdropState,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onSizeChanged { size ->
                                    if (size.height > 0) {
                                        topFloatingZoneHeightPx = size.height
                                    }
                                }.statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        if (activeTab != null && !activeTab.isHomepage) {
                            val displayText =
                                if (state.settings.urlFieldContent == UrlFieldContent.FULL_URL) {
                                    activeTab.url.ifBlank { activeTab.domain }
                                } else {
                                    activeTab.domain.ifBlank {
                                        com.onlasdan.nox.data.repository.UrlHelper
                                            .extractDomain(activeTab.url)
                                    }
                                }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val topChromeColor =
                                    if (backdropState.backdropStyle ==
                                        BACKDROP_STYLE_TRANSPARENT_LABEL
                                    ) {
                                        Color.Transparent
                                    } else {
                                        NoxPalette.GlassMenu
                                    }
                                Surface(
                                    modifier =
                                        Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .testTag("browser_drawer_button")
                                            .clickable(enabled = topChromeEnabled) {
                                                isLeftDrawerOpen = true
                                            },
                                    shape = CircleShape,
                                    color = topChromeColor,
                                    border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                                    shadowElevation = 8.dp,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        FrostedGlassBackdrop(
                                            tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
                                            blurRadius = 26.dp,
                                            noiseAlpha = 0.015f,
                                            preferFullViewport = true,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Bookmarks,
                                            contentDescription = stringResource(R.string.drawer_open_description),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Surface(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .testTag("address_bar_pill")
                                            .clickable(
                                                enabled = topChromeEnabled,
                                                onClick = actions.onBeginEditAddress,
                                            ),
                                    shape = RoundedCornerShape(999.dp),
                                    color = topChromeColor,
                                    border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                                    shadowElevation = 8.dp,
                                ) {
                                    val isPageLoading =
                                        activeTab.isLoading && activeTab.progress < PROGRESS_COMPLETE
                                    val animatedProgress by animateFloatAsState(
                                        targetValue = (
                                            activeTab.progress.coerceIn(0, PROGRESS_COMPLETE) /
                                                PERCENT_MAX_FLOAT
                                        ),
                                        animationSpec = motionScheme.fastEffectsSpec(),
                                        label = "address_bar_loading_progress",
                                    )
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        FrostedGlassBackdrop(
                                            tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
                                            blurRadius = 26.dp,
                                            noiseAlpha = 0.015f,
                                            preferFullViewport = true,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                        val addressExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
                                        val tabBlockedCount = addressExt.state.activeTabBlockedCount
                                        val showShieldBadge =
                                            !activeTab.isHomepage &&
                                                state.settings.adBlockingEnabled &&
                                                tabBlockedCount > 0
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .padding(start = 8.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                modifier =
                                                    Modifier
                                                        .onPlaced { coords ->
                                                            shieldCenterXInWindowPx[0] =
                                                                coords.boundsInWindow().center.x
                                                        }.clip(RoundedCornerShape(999.dp))
                                                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                                        .testTag("address_shield_button")
                                                        .clickable(enabled = topChromeEnabled) {
                                                            val shieldCenterX = shieldCenterXInWindowPx[0]
                                                            if (shieldCenterX > 0f && rootWidthPx[0] > 0f) {
                                                                shieldPivotX =
                                                                    (shieldCenterX / rootWidthPx[0])
                                                                        .coerceIn(
                                                                            MIN_SHIELD_PIVOT_X,
                                                                            MAX_SHIELD_PIVOT_X,
                                                                        )
                                                            }
                                                            addressExt.actions.onOpenPageInfo()
                                                        },
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color.Transparent,
                                                border = null,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement =
                                                        Arrangement.spacedBy(
                                                            4.dp,
                                                            Alignment.CenterHorizontally,
                                                        ),
                                                ) {
                                                    Icon(
                                                        imageVector =
                                                            when {
                                                                activeTab.isIncognito -> {
                                                                    Icons.Default.VisibilityOff
                                                                }

                                                                showShieldBadge -> {
                                                                    Icons.Outlined.Shield
                                                                }

                                                                else -> {
                                                                    Icons.Default.Lock
                                                                }
                                                            },
                                                        contentDescription =
                                                            if (activeTab.isIncognito) {
                                                                "Incognito"
                                                            } else {
                                                                stringResource(
                                                                    R.string.blocker_shield_description,
                                                                    tabBlockedCount,
                                                                )
                                                            },
                                                        tint =
                                                            when {
                                                                activeTab.isIncognito -> colors.accentTextOnDark
                                                                showShieldBadge -> colors.accent
                                                                else -> Color.White
                                                            },
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    if (showShieldBadge) {
                                                        Text(
                                                            text =
                                                                if (tabBlockedCount >
                                                                    MAX_BLOCKED_COUNT_DISPLAY
                                                                ) {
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
                                                }
                                            }
                                            Text(
                                                text = displayText,
                                                color = Color.White,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = actions.onReload,
                                                enabled = topChromeEnabled,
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
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isPageLoading,
                                            enter = fadeIn(motionScheme.fastEffectsSpec()),
                                            exit = fadeOut(motionScheme.fastEffectsSpec()),
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth(),
                                        ) {
                                            LinearWavyProgressIndicator(
                                                progress = { animatedProgress },
                                                color = colors.accent,
                                                trackColor = Color.White.copy(alpha = 0.14f),
                                                gapSize = 0.dp,
                                                stopSize = 0.dp,
                                                amplitude = { p ->
                                                    if (p in
                                                        AMPLITUDE_RANGE_START..AMPLITUDE_RANGE_END
                                                    ) {
                                                        AMPLITUDE_VALUE
                                                    } else {
                                                        0f
                                                    }
                                                },
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .testTag("address_bar_progress"),
                                            )
                                        }
                                    }
                                }
                                val addrRightExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
                                val addrIsHistory = state.settings.addressBarButton == MENU_LABEL_HISTORY
                                Surface(
                                    modifier =
                                        Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .testTag("address_bar_right_button")
                                            .clickable(enabled = topChromeEnabled) {
                                                if (addrIsHistory) {
                                                    addrRightExt.actions.onOpenRightSidebarHistory()
                                                } else {
                                                    addrRightExt.actions.onOpenRightSidebar(true)
                                                }
                                            },
                                    shape = CircleShape,
                                    color = topChromeColor,
                                    border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                                    shadowElevation = 8.dp,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        FrostedGlassBackdrop(
                                            tintColor = NoxPalette.GlassMenu.copy(alpha = 0.55f),
                                            blurRadius = 26.dp,
                                            noiseAlpha = 0.015f,
                                            preferFullViewport = true,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                        if (addrIsHistory) {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = MENU_LABEL_HISTORY,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            TabCountGlyphIcon(
                                                tabCount = state.tabs.size,
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Optional horizontal tab bar (Toolbars -> Enable tab bar)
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
                                    val isActive = tab.id == state.activeTab?.id
                                    Surface(
                                        modifier =
                                            Modifier
                                                .widthIn(max = 176.dp)
                                                .testTag("tab_strip_chip_${tab.id}")
                                                .clickable(
                                                    enabled = topChromeEnabled,
                                                ) { actions.onSelectTabChip(tab.id) },
                                        shape = RoundedCornerShape(999.dp),
                                        color =
                                            if (isActive) {
                                                colors.accentSoft
                                            } else {
                                                colors.softSurface
                                            },
                                        border =
                                            BorderStroke(
                                                1.dp,
                                                if (isActive) {
                                                    colors.accentLabel
                                                } else {
                                                    colors.hairline
                                                },
                                            ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            val stripExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
                                            NoxTabFavicon(
                                                letter = tab.title.firstOrNull()?.toString() ?: "N",
                                                favicon = stripExt.state.tabFavicons[tab.id],
                                                highlighted = isActive,
                                                sizeDp = 20,
                                            )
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
                                            IconButton(
                                                onClick = { actions.onCloseTab(tab.id) },
                                                enabled = topChromeEnabled,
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
                                    }
                                }
                                Surface(
                                    modifier =
                                        Modifier
                                            .size(32.dp)
                                            .testTag("tab_strip_new_tab_button")
                                            .clickable(enabled = topChromeEnabled, onClick = actions.onNewTab),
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
                        }

                        // Find in Page Bar
                        if (state.isFindOpen) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .testTag("find_in_page_bar")
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { /* absorb non-button taps on find bar */ },
                                shape = RoundedCornerShape(4.dp),
                                color = colors.softSurface,
                                border = BorderStroke(1.dp, colors.hairline),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    BasicTextField(
                                        value = state.findQuery,
                                        onValueChange = actions.onFindQueryChange,
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.ink, fontSize = 14.sp),
                                        cursorBrush = SolidColor(colors.accent),
                                        decorationBox = { inner ->
                                            if (state.findQuery.isEmpty()) {
                                                Text(
                                                    stringResource(R.string.find_in_page_hint),
                                                    color = colors.muted,
                                                    fontSize = 14.sp,
                                                )
                                            }
                                            inner()
                                        },
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .padding(vertical = 8.dp)
                                                .testTag("find_input"),
                                    )
                                    if (state.findQuery.isNotEmpty()) {
                                        val idxText =
                                            if (state.findMatchCount >
                                                0
                                            ) {
                                                " · ${state.findActiveIndex + 1}/$state.findMatchCount"
                                            } else {
                                                ""
                                            }
                                        Text(
                                            text = "$state.findMatchCount hasil$idxText",
                                            fontSize = 13.sp,
                                            color = colors.muted,
                                        )
                                    }
                                    IconButton(
                                        onClick = { actions.onFindStep(false) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Sebelumnya",
                                            tint = colors.ink,
                                        )
                                    }
                                    IconButton(
                                        onClick = { actions.onFindStep(true) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Berikutnya",
                                            tint = colors.ink,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            actions.onCloseFind()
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
                            }
                        }
                    }
                }
            }
        }

        // Address Edit Overlay (M3E expressive spatial morph matching bottom sheet)
        AnimatedVisibility(
            visible = state.isEditingAddress,
            enter =
                fadeIn(motionScheme.fastEffectsSpec()) +
                    expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) +
                    scaleIn(
                        initialScale = 0.96f,
                        transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ),
            exit =
                fadeOut(motionScheme.fastEffectsSpec()) +
                    shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) +
                    scaleOut(
                        targetScale = 0.96f,
                        transformOrigin = TransformOrigin(TRANSFORM_ORIGIN_CENTER_X, 0f),
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalFrostedBackdropState provides backdropState,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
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
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        AddressEditOverlay(
                            activeTab = state.activeTab,
                            addressInput = state.addressInput,
                            suggestions = state.suggestions,
                            onUpdateInput = actions.onUpdateAddressInput,
                            onClear = actions.onClearAddressInput,
                            onExpand = actions.onExpandAddressInput,
                            onSubmit = actions.onSubmitAddress,
                            onCancel = actions.onCancelEditAddress,
                            onOpenSuggestion = actions.onOpenSuggestion,
                        )
                    }
                }
            }
        }

        // 3. View Source Overlay
        if (state.viewSourceHtml != null) {
            var sourceAcceptsInput by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                sourceAcceptsInput = false
                kotlinx.coroutines.delay(SOURCE_INPUT_DELAY_MS)
                sourceAcceptsInput = true
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(NoxPalette.NightBg)
                        .then(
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
                            },
                        ).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* absorb touches so clicks don't pass through to WebView */ }
                        .statusBarsPadding()
                        .navigationBarsPadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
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
                    HorizontalDivider(color = NoxPalette.NightBorder)
                    Text(
                        text = state.viewSourceHtml,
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
            }
        }

        // 4. Distraction-Free Reader Mode Overlay
        val readerExt = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
        if (state.readerContent != null) {
            val isReaderBookmarked =
                remember(state.activeTab?.url, state.bookmarks) {
                    val clean =
                        state.activeTab
                            ?.url
                            ?.trim()
                            .orEmpty()
                    clean.isNotEmpty() && state.bookmarks.any { it.url.trim().equals(clean, ignoreCase = true) }
                }
            com.onlasdan.nox.ui.components.ReaderModeOverlay(
                readerContent = state.readerContent,
                settings = state.settings,
                isBookmarked = isReaderBookmarked,
                onCloseReader = actions.onCloseReader,
                onSelectReaderTheme = actions.onSelectReaderTheme,
                onReaderTextSizeChange = actions.onReaderTextSizeChange,
            )
        } else if (readerExt.state.isLoadingReader) {
            com.onlasdan.nox.ui.components
                .ReaderExtractionLoadingOverlay()
        }

        if (readerExt.state.pendingReaderConfirm) {
            com.onlasdan.nox.ui.components.ReaderConfirmDialog(
                pageTitle = state.activeTab?.title.orEmpty(),
                domain = state.activeTab?.domain.orEmpty(),
                onConfirm = readerExt.actions.onConfirmReaderMode,
                onDismiss = readerExt.actions.onDismissReaderConfirm,
            )
        }

        // 5. Floating Bottom Chrome: Unified Stackable Morphing Navbar Pill
        androidx.compose.runtime.CompositionLocalProvider(
            LocalFrostedBackdropState provides backdropState,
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

            // Top-anchored Page Info sheet morphing directly out of the shield icon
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
            AnimatedVisibility(
                visible = activePageInfo != null,
                enter =
                    fadeIn(motionScheme.fastEffectsSpec()) +
                        scaleIn(
                            initialScale = 0.14f,
                            transformOrigin = TransformOrigin(shieldPivotX, 0f),
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ),
                exit =
                    fadeOut(motionScheme.fastEffectsSpec()) +
                        scaleOut(
                            targetScale = 0.14f,
                            transformOrigin = TransformOrigin(shieldPivotX, 0f),
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ),
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 62.dp, start = 16.dp, end = 16.dp),
            ) {
                val infoSheet = activePageInfo ?: lastPageInfo
                if (infoSheet != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = NoxPalette.Glass,
                        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
                        shadowElevation = 16.dp,
                        modifier =
                            Modifier
                                .widthIn(max = 540.dp)
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                                .testTag("page_info_top_morph_sheet")
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { /* consume clicks */ },
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            FrostedGlassBackdrop(
                                tintColor = NoxPalette.GlassFrostedSheet,
                                blurRadius = 30.dp,
                                noiseAlpha = 0.015f,
                                preferFullViewport = true,
                                blurEnabled = !this@AnimatedVisibility.transition.isRunning,
                                modifier = Modifier.matchParentSize(),
                            )
                            NoxPillGlassTheme {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    NoxSheetPanelHeader(
                                        title = infoSheet.title,
                                        subtitle = infoSheet.subtitle,
                                        onBack = null,
                                        onClose = actions.onPopMorph,
                                    )
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .verticalScroll(rememberScrollState())
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                    ) {
                                        NoxSheetContentBody(
                                            sheet = infoSheet,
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
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
        val mediaCount =
            remember(ext.state.sniffedResources) {
                ext.state.sniffedResources.count {
                    it.category == com.onlasdan.nox.ui.state.SniffedCategory.VIDEO ||
                        it.category == com.onlasdan.nox.ui.state.SniffedCategory.AUDIO
                }
            }
        if (state.settings.advanced.showSnifferButton &&
            mediaCount > 0 &&
            !isPillExpanded &&
            !state.isEditingAddress &&
            !state.isFullScreen &&
            state.activeTab?.isHomepage == false
        ) {
            com.onlasdan.nox.ui.components.SnifferFloatingBadge(
                mediaCount = mediaCount,
                onClick = ext.actions.onOpenResourceSniffer,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = 16.dp,
                            bottom =
                                if (ext.state.readAloudState.isActive) {
                                    152.dp
                                } else {
                                    88.dp
                                },
                        ),
            )
        }

        if (ext.state.readAloudState.isActive && !isPillExpanded) {
            com.onlasdan.nox.ui.components.ReadAloudFloatingBar(
                state = ext.state.readAloudState,
                onPrev = ext.actions.onReadAloudPrev,
                onTogglePlayPause = ext.actions.onReadAloudTogglePause,
                onNext = ext.actions.onReadAloudNext,
                onCycleRate = ext.actions.onReadAloudCycleRate,
                onStop = ext.actions.onReadAloudStop,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom =
                                if (state.isFullScreen) {
                                    18.dp
                                } else {
                                    84.dp
                                },
                        ),
            )
        }

        val pendingPw = ext.state.pendingPasswordSave
        if (pendingPw != null && !isPillExpanded) {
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

        val ctxTarget = ext.state.contextMenuTarget
        if (ctxTarget != null) {
            com.onlasdan.nox.ui.components.WebContextMenuDialog(
                target = ctxTarget,
                contextItems = state.settings.contextMenuItems,
                onAction = ext.actions.onContextMenuAction,
                onDismiss = ext.actions.onDismissContextMenu,
            )
        }

        if (state.isFullScreen) {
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
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = "Keluar layar penuh",
                        tint = Color.White,
                    )
                }
            }
        }

        // Unified Left & Right Side Drawers (shared open/close, swipe-to-close, tap-outside-to-close, sizing)
        NoxSideDrawer(
            visible = isLeftDrawerOpen,
            side = NoxDrawerSide.Left,
            onDismiss = { isLeftDrawerOpen = false },
            drawerTestTag = "nox_bookmarks_drawer",
        ) {
            NoxBookmarksDrawerSheet(
                activeTab = state.activeTab,
                favorites = state.favorites,
                bookmarks = state.bookmarks,
                onOpenUrl = actions.onOpenUrl,
                onOpenAllBookmarks = { actions.onPushMorph(MorphSheet.Bookmarks) },
                onCloseDrawer = { isLeftDrawerOpen = false },
            )
        }

        val computedShowHistory =
            rightExt.state.rightSidebarForceHistory ||
                (!rightExt.state.rightSidebarForceTabs && state.settings.rightSidebarContent == MENU_LABEL_HISTORY)
        var latchedShowHistory by remember { mutableStateOf(computedShowHistory) }
        SideEffect {
            if (isRightDrawerOpen) {
                latchedShowHistory = computedShowHistory
            }
        }
        NoxSideDrawer(
            visible = isRightDrawerOpen,
            side = NoxDrawerSide.Right,
            onDismiss = { rightExt.actions.onCloseRightSidebar() },
            drawerTestTag = "nox_right_sidebar_drawer",
        ) {
            NoxRightSidebarDrawerSheet(
                showHistory = latchedShowHistory,
                tabs = state.tabs,
                tabGroups = state.settings.tabGroups,
                tabDisplayForm = state.settings.tabDisplayForm,
                activeTabId = state.activeTab?.id,
                isIncognitoMode = rightExt.state.isIncognitoMode,
                history = state.recentHistory,
                onSelectTab = actions.onSelectTab,
                onCloseTab = actions.onCloseTab,
                onNewTab = actions.onNewTab,
                onToggleIncognitoMode = rightExt.actions.onToggleIncognitoMode,
                onOpenHistoryUrl = actions.onOpenUrl,
                onDeleteHistoryItem = actions.onDeleteHistoryItem,
                onClearAllHistory = actions.onClearAllHistory,
                onCloseDrawer = { rightExt.actions.onCloseRightSidebar() },
            )
        }
    }
}

@Composable
private fun AddressEditOverlay(
    activeTab: BrowserTab?,
    addressInput: String,
    suggestions: List<SuggestionItem>,
    onUpdateInput: (String) -> Unit,
    onClear: () -> Unit,
    onExpand: () -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    onOpenSuggestion: (SuggestionItem, Boolean) -> Unit,
) {
    val colors = LocalNoxColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var tfv by remember {
        androidx.compose.runtime.mutableStateOf(
            TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length)),
        )
    }

    /**
     * The finish and submit of the .
     */
    val finishAndSubmit: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSubmit()
    }

    /**
     * The finish and open suggestion of the .
     */
    val finishAndOpenSuggestion: (SuggestionItem, Boolean) -> Unit = { item, openInNewTab ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onOpenSuggestion(item, openInNewTab)
    }

    val lastSyncedAddressInput = remember { arrayOf(addressInput) }
    SideEffect {
        if (lastSyncedAddressInput[0] != addressInput) {
            lastSyncedAddressInput[0] = addressInput
            if (addressInput != tfv.text) {
                tfv = TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length))
            }
        }
    }

    // Focus request must run post-layout so BasicTextField is attached.
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val trimmedQuery = addressInput.trim()
    val recentSearches =
        remember(ext.state.searchHistory, trimmedQuery) {
            if (trimmedQuery.isEmpty()) {
                ext.state.searchHistory.take(MAX_RECENT_SEARCHES)
            } else {
                emptyList()
            }
        }
    val showActivePage = activeTab != null && !activeTab.isHomepage && activeTab.url.isNotBlank()
    val showSuggestionsCard = suggestions.isNotEmpty() || (trimmedQuery.isNotEmpty() && ext.state.isLoadingSuggestions)
    val hasDropdownContent = showActivePage || recentSearches.isNotEmpty() || showSuggestionsCard

    val motionScheme = MaterialTheme.motionScheme
    val frostedBackdrop = LocalFrostedBackdropState.current
    val backdropStyle = frostedBackdrop?.backdropStyle ?: "Solid"
    val glassContainerColor =
        if (backdropStyle == BACKDROP_STYLE_TRANSPARENT_LABEL) {
            Color.Transparent
        } else {
            NoxPalette.Glass
        }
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

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .imePadding()
                .animateContentSize(
                    animationSpec = motionScheme.fastSpatialSpec(),
                ).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* absorb non-control taps inside address morph container */ },
        shape = RoundedCornerShape(morphCornerRadius),
        color = glassContainerColor,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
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
                        BasicTextField(
                            value = tfv,
                            onValueChange = { updated ->
                                tfv = updated
                                onUpdateInput(updated.text)
                            },
                            singleLine = true,
                            maxLines = 1,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(glassColors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions =
                                KeyboardActions(
                                    onGo = { finishAndSubmit() },
                                    onDone = { finishAndSubmit() },
                                ),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (tfv.text.isEmpty()) {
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
                            },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .padding(vertical = 8.dp)
                                    .testTag("address_edit_input"),
                        )
                        IconButton(
                            onClick = {
                                onClear()
                                focusRequester.requestFocus()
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
                        IconButton(
                            onClick = onExpand,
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
                        Button(
                            onClick = finishAndSubmit,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = colors.accentDeep,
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

                    AnimatedVisibility(
                        visible = hasDropdownContent,
                        enter =
                            fadeIn(motionScheme.fastEffectsSpec()) +
                                expandVertically(
                                    expandFrom = Alignment.Top,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                ),
                        exit =
                            fadeOut(motionScheme.fastEffectsSpec()) +
                                shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                ),
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp)
                                    .verticalScroll(rememberScrollState()),
                        ) {
                            if (activeTab != null && !activeTab.isHomepage && activeTab.url.isNotBlank()) {
                                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .testTag("address_active_page_card")
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { /* absorb non-button taps */ },
                                ) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        NoxFaviconLetter(
                                            letter = activeTab.title.firstOrNull()?.toString() ?: "N",
                                            highlighted = true,
                                            sizeDp = 36,
                                        )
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                    ext.actions.onCopyText("Tautan", activeTab.url)
                                                    onCancel()
                                                },
                                                modifier =
                                                    Modifier
                                                        .size(48.dp)
                                                        .testTag("address_copy_button"),
                                            ) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(glassColors.softSurface),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.OutlinedContentCopy,
                                                        contentDescription = stringResource(R.string.action_copy_link),
                                                        tint = glassColors.ink,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                    ext.actions.onShareActivePage()
                                                    onCancel()
                                                },
                                                modifier =
                                                    Modifier
                                                        .size(48.dp)
                                                        .testTag("address_share_button"),
                                            ) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(glassColors.softSurface),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Share,
                                                        contentDescription = stringResource(R.string.action_share_link),
                                                        tint = glassColors.ink,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    tfv =
                                                        TextFieldValue(
                                                            text = activeTab.url,
                                                            selection = TextRange(activeTab.url.length),
                                                        )
                                                    onUpdateInput(activeTab.url)
                                                    focusRequester.requestFocus()
                                                    keyboardController?.show()
                                                },
                                                modifier =
                                                    Modifier
                                                        .size(48.dp)
                                                        .testTag("address_edit_url_button"),
                                            ) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(glassColors.accentSoft),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Edit,
                                                        contentDescription =
                                                            stringResource(
                                                                R.string.action_edit_address,
                                                            ),
                                                        tint = glassColors.accentLabel,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (recentSearches.isNotEmpty()) {
                                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .testTag("recent_searches_card")
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { /* absorb non-row taps */ },
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                            TextButton(
                                                onClick = ext.actions.onClearSearchHistory,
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
                                        HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                        recentSearches.forEachIndexed { idx, entry ->
                                            Row(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            focusManager.clearFocus(force = true)
                                                            keyboardController?.hide()
                                                            ext.actions.onSubmitSearchQuery(entry.query)
                                                        }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                                                        .testTag("recent_search_row"),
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
                                                IconButton(
                                                    onClick = { ext.actions.onDeleteSearchHistoryItem(entry.id) },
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
                                            if (idx < recentSearches.lastIndex) {
                                                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                            }
                                        }
                                    }
                                }
                            }

                            if (showSuggestionsCard) {
                                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .testTag("address_suggestions_card")
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { /* absorb non-row taps inside suggestions card */ },
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (trimmedQuery.isNotEmpty()) {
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
                                                Text(
                                                    text =
                                                        stringResource(
                                                            R.string.suggestions_header,
                                                            ext.state.activeSearchEngineName,
                                                        ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = glassColors.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (ext.state.isLoadingSuggestions) {
                                                    LoadingIndicator(
                                                        modifier =
                                                            Modifier
                                                                .size(18.dp)
                                                                .testTag("suggestions_loading_indicator"),
                                                        color = glassColors.accentLabel,
                                                    )
                                                }
                                            }
                                            HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
                                        }

                                        suggestions.forEachIndexed { idx, item ->
                                            Row(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 52.dp)
                                                        .testTag("suggestion_row_$idx")
                                                        .clickable { finishAndOpenSuggestion(item, false) }
                                                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                if (item.isSearchQuery) {
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .size(34.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(
                                                                    if (item.isRemoteSuggestion) {
                                                                        glassColors.accentSoft
                                                                    } else {
                                                                        glassColors.softSurface
                                                                    },
                                                                ).border(
                                                                    width = 1.dp,
                                                                    color =
                                                                        if (item.isRemoteSuggestion) {
                                                                            glassColors.accentLabel.copy(alpha = 0.35f)
                                                                        } else {
                                                                            glassColors.hairline
                                                                        },
                                                                    shape = RoundedCornerShape(4.dp),
                                                                ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector =
                                                                if (item.sourceLabel == "Riwayat cari") {
                                                                    Icons.Outlined.History
                                                                } else {
                                                                    Icons.Default.Search
                                                                },
                                                            contentDescription = null,
                                                            tint =
                                                                if (item.isRemoteSuggestion) {
                                                                    glassColors.accentLabel
                                                                } else {
                                                                    glassColors.muted
                                                                },
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                } else {
                                                    NoxFaviconLetter(
                                                        letter = item.title.firstOrNull()?.toString() ?: "S",
                                                        highlighted = item.existingTabId != null,
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text =
                                                            buildHighlightedSuggestion(
                                                                text = item.title,
                                                                query = trimmedQuery,
                                                                highlightColor = glassColors.accentLabel,
                                                                normalColor = glassColors.ink,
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
                                                if (item.isSearchQuery && !item.queryText.isNullOrBlank()) {
                                                    IconButton(
                                                        onClick = {
                                                            val fillText = item.queryText
                                                            tfv =
                                                                TextFieldValue(
                                                                    text = fillText,
                                                                    selection = TextRange(fillText.length),
                                                                )
                                                            onUpdateInput(fillText)
                                                            focusRequester.requestFocus()
                                                        },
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
                                                } else {
                                                    IconButton(
                                                        onClick = { finishAndOpenSuggestion(item, true) },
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
                                            }
                                            if (idx < suggestions.lastIndex) {
                                                HorizontalDivider(thickness = 1.dp, color = glassColors.divider)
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

private fun buildHighlightedSuggestion(
    text: String,
    query: String,
    highlightColor: Color,
    normalColor: Color,
): AnnotatedString {
    if (query.isBlank()) {
        return AnnotatedString(text, spanStyle = SpanStyle(color = normalColor))
    }
    val matchIdx = text.indexOf(query, ignoreCase = true)
    if (matchIdx < 0) {
        return AnnotatedString(text, spanStyle = SpanStyle(color = normalColor))
    }
    val matchEnd = matchIdx + query.length
    return buildAnnotatedString {
        if (matchIdx > 0) {
            withStyle(SpanStyle(color = normalColor, fontWeight = FontWeight.Normal)) {
                append(text.substring(0, matchIdx))
            }
        }
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
            append(text.substring(matchIdx, matchEnd))
        }
        if (matchEnd < text.length) {
            withStyle(SpanStyle(color = normalColor, fontWeight = FontWeight.Normal)) {
                append(text.substring(matchEnd))
            }
        }
    }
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

    fun syncTopOffsetBounds(
        minOffsetPx: Float,
        maxOffsetPx: Float,
        fullScreen: Boolean,
        webScrollY: Int,
    ) {
        val safeMin =
            if (fullScreen) {
                0f
            } else {
                minOffsetPx.coerceAtLeast(0f)
            }
        val safeMax = maxOffsetPx.coerceAtLeast(safeMin)
        minTopOffsetPx = safeMin
        maxTopOffsetPx = safeMax
        isFullScreenMode = fullScreen
        if (fullScreen) {
            currentTopOffsetPx = 0f
            translationY = 0f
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
        if (translationY != currentTopOffsetPx) {
            translationY = currentTopOffsetPx
        }
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        val wv = targetWebView
        if (isFullScreenMode || maxTopOffsetPx <= 0f || wv == null) {
            return super.dispatchTouchEvent(ev)
        }
        if (ev.pointerCount > 1) {
            isDraggingTopOffset = false
            return super.dispatchTouchEvent(ev)
        }

        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                lastRawY = ev.rawY
                isDraggingTopOffset = false
                isHorizontalGesture = false
                return super.dispatchTouchEvent(ev)
            }

            android.view.MotionEvent.ACTION_MOVE -> {
                val totalDx = kotlin.math.abs(ev.rawX - downRawX)
                val totalDy = kotlin.math.abs(ev.rawY - downRawY)
                if (!isDraggingTopOffset && !isHorizontalGesture && totalDx > touchSlop && totalDx > totalDy) {
                    isHorizontalGesture = true
                }
                if (isHorizontalGesture) {
                    return super.dispatchTouchEvent(ev)
                }

                val dy = ev.rawY - lastRawY
                lastRawY = ev.rawY
                val pastSlop = isDraggingTopOffset || totalDy > touchSlop

                var consumed = 0f
                if (pastSlop) {
                    if (dy < 0f && currentTopOffsetPx > minTopOffsetPx) {
                        val take = (-dy).coerceAtMost(currentTopOffsetPx - minTopOffsetPx)
                        currentTopOffsetPx = (currentTopOffsetPx - take).coerceAtLeast(minTopOffsetPx)
                        consumed = take
                    } else if (dy > 0f &&
                        wv.scrollY <= 0 &&
                        !wv.canScrollVertically(-1) &&
                        currentTopOffsetPx < maxTopOffsetPx
                    ) {
                        val take = dy.coerceAtMost(maxTopOffsetPx - currentTopOffsetPx)
                        currentTopOffsetPx = (currentTopOffsetPx + take).coerceAtMost(maxTopOffsetPx)
                        consumed = take
                    }
                }

                if (consumed > 0f) {
                    if (!isDraggingTopOffset) {
                        isDraggingTopOffset = true
                        val cancel =
                            android.view.MotionEvent.obtain(ev).apply {
                                action = android.view.MotionEvent.ACTION_CANCEL
                            }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                    }
                    translationY = currentTopOffsetPx
                    return true
                }

                if (isDraggingTopOffset) {
                    isDraggingTopOffset = false
                    val down =
                        android.view.MotionEvent.obtain(ev).apply {
                            action = android.view.MotionEvent.ACTION_DOWN
                        }
                    super.dispatchTouchEvent(down)
                    down.recycle()
                }
                return super.dispatchTouchEvent(ev)
            }

            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                isDraggingTopOffset = false
                isHorizontalGesture = false
                return super.dispatchTouchEvent(ev)
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}
