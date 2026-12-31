@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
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
import com.onlasdan.nox.data.repository.AppPreferences
import com.onlasdan.nox.ui.components.FrostedBackdropState
import com.onlasdan.nox.ui.components.LocalFrostedBackdropState
import com.onlasdan.nox.ui.components.frostedBackdropSource
import com.onlasdan.nox.ui.components.rememberFrostedBackdropState
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.DnsTestState
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.webview.WebViewPool
import kotlinx.coroutines.flow.StateFlow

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
     * Live flow of the tabs, for sheet content that must recompose when tabs
     * change even while its AnimatedContent subtree holds a stale snapshot.
     */
    public val tabsFlow: StateFlow<List<BrowserTab>>,
    /**
     * Live flow of the active tab, same reason as [tabsFlow].
     */
    public val activeTabFlow: StateFlow<BrowserTab?>,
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
     * The device-local app preferences of the browserscreenstate.
     */
    public val appPreferences: AppPreferences = AppPreferences(),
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
     * Callback invoked when retrying an HTTPS-only blocked or failed-upgrade URL.
     */
    public val onRetryBlockedHttpsOnly: () -> Unit = {},
    /**
     * Callback invoked when opening the blocked URL once without changing settings.
     */
    public val onOpenBlockedOnce: () -> Unit = {},
    /**
     * Callback invoked when adding the blocked HTTP host to the allowlist.
     */
    public val onAllowBlockedHttpHost: () -> Unit = {},
    /**
     * Callback invoked when turning HTTPS-only off after confirmation and retrying.
     */
    public val onDisableHttpsOnly: () -> Unit = {},
    /**
     * Callback invoked when toggling the HTTPS-only setting.
     */
    public val onToggleHttpsOnly: () -> Unit = {},
    /**
     * Callback invoked when adding an exact HTTP host to the allowlist.
     */
    public val onAddHttpAllowlist: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when removing an exact HTTP host from the allowlist.
     */
    public val onRemoveHttpAllowlist: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when storing the next-launch cleanup opt-in.
     */
    public val onSetNextLaunchCleanupEnabled: (Boolean) -> Unit = {},
    /**
     * Callback invoked when storing the next-launch cleanup interval.
     */
    public val onSetNextLaunchCleanupIntervalDays: (Int) -> Unit = {},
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
     * Callback invoked when share the reader article.
     */
    public val onShareReader: () -> Unit = {},
    /**
     * Callback invoked when export the reader article to the given document uri.
     */
    public val onExportReader: (Uri) -> Unit = { _ -> },
    /**
     * Callback invoked when retry the reader extraction.
     */
    public val onRetryReader: () -> Unit = {},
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
     * Callback invoked when exporting bookmarks as HTML. Null keeps the action hidden.
     */
    public val onExportBookmarksHtmlUri: ((Uri) -> Unit)? = null,
    /**
     * Callback invoked when delete history item.
     */
    public val onDeleteHistoryItem: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when clear all history.
     */
    public val onClearAllHistory: () -> Unit = {},
    /**
     * Callback invoked when exporting history as JSON. Null keeps the action hidden.
     */
    public val onExportHistoryJsonUri: ((Uri) -> Unit)? = null,
    /**
     * Callback invoked when exporting history as CSV. Null keeps the action hidden.
     */
    public val onExportHistoryCsvUri: ((Uri) -> Unit)? = null,
    /**
     * Callback invoked when open download file.
     */
    public val onOpenDownloadFile: (DownloadEntity) -> Unit = { _ -> },
    /**
     * Callback invoked when copy download URL.
     */
    public val onCopyDownloadUrl: (DownloadEntity) -> Unit = { _ -> },
    /**
     * Callback invoked when retry download.
     */
    public val onRetryDownload: (DownloadEntity) -> Unit = { _ -> },
    /**
     * Callback invoked when delete download.
     */
    public val onDeleteDownload: (DownloadEntity) -> Unit = { _ -> },
    /**
     * Callback invoked when clear downloads.
     */
    public val onClearDownloads: () -> Unit = {},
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
internal data class BrowserScreenChrome(
    val backdropState: FrostedBackdropState,
    val leftDrawerOpen: MutableState<Boolean>,
    val postEditCooldown: MutableState<Boolean>,
    val topFloatingZoneHeightPx: MutableIntState,
    val pendingTopZoneHeightPx: MutableIntState,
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
            pendingTopZoneHeightPx = mutableIntStateOf(0),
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
