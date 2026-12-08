package com.onlasdan.nox.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.components.TabCountGlyphIcon
import com.onlasdan.nox.ui.state.ExtendedFeaturesActions
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NightNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val PERCENT_MAX = 100
private const val PERCENT_MAX_FLOAT = 100f
private const val SEARCH_CORNER_RADIUS_FACTOR = 0.28f
private const val FAVORITE_CORNER_RADIUS_FACTOR = 0.2f
private const val MIN_BACKGROUND_WIDTH_PX = 1080
private const val MIN_BACKGROUND_HEIGHT_PX = 1920
private const val MIN_BORDER_WIDTH_PX = 1
private const val MAX_BORDER_WIDTH_PX = 3
private const val MAX_RECENT_SEARCHES = 5
private const val MAX_HOME_FAVORITES = 4
private const val MIN_FAVORITE_WIDTH_PX = 32
private const val MAX_FAVORITE_WIDTH_PX = 44

/**
 * Displays the homepage content.
 */
@Composable
public fun HomepageContent(
    settings: NoxSettings,
    tabCount: Int = 0,
    favorites: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    onSearchClick: () -> Unit,
    onOpenUrl: (String, String) -> Unit,
    onOpenIncognito: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    isEditingAddress: Boolean = false,
    hasOverlayOpen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val state =
        HomepageContentState(
            settings = settings,
            tabCount = tabCount,
            favorites = favorites,
            recentHistory = recentHistory,
            onSearchClick = onSearchClick,
            onOpenUrl = onOpenUrl,
            onOpenIncognito = onOpenIncognito,
            onOpenDownloads = onOpenDownloads,
            onOpenSettings = onOpenSettings,
            onOpenDrawer = onOpenDrawer,
            isEditingAddress = isEditingAddress,
            hasOverlayOpen = hasOverlayOpen,
            modifier = modifier,
        )
    HomepageContentBody(state)
}

internal suspend fun decodeSampledImageBitmap(
    path: String,
    reqWidth: Int,
    reqHeight: Int,
): ImageBitmap? =
    withContext(Dispatchers.IO) {
        if (path.isBlank()) {
            null
        } else {
            runCatching { decodeSampledBitmapFile(path, reqWidth, reqHeight) }.getOrNull()
        }
    }

/**
 * Decodes the image file at [path] downsampled to fit [reqWidth] x [reqHeight].
 * Returns null when the file is missing, unreadable, or has no usable dimensions.
 */
private fun decodeSampledBitmapFile(
    path: String,
    reqWidth: Int,
    reqHeight: Int,
): ImageBitmap? {
    val file = File(path)
    if (!file.exists()) {
        return null
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val rawSize = IntSize(bounds.outWidth, bounds.outHeight)
    if (rawSize.width <= 0 || rawSize.height <= 0) {
        return null
    }
    val sampleSize = sampleSizeFor(rawSize, IntSize(reqWidth, reqHeight))
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}

/**
 * State shared by the homepage content sections.
 */
private data class HomepageContentState(
    val settings: NoxSettings,
    val tabCount: Int,
    val favorites: List<BookmarkEntity>,
    val recentHistory: List<HistoryEntity>,
    val onSearchClick: () -> Unit,
    val onOpenUrl: (String, String) -> Unit,
    val onOpenIncognito: () -> Unit,
    val onOpenDownloads: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenDrawer: () -> Unit,
    val isEditingAddress: Boolean,
    val hasOverlayOpen: Boolean,
    val modifier: Modifier,
) {
    /** Whether homepage interactions are enabled (no address editing or overlay open). */
    val interactionsEnabled: Boolean
        get() = !isEditingAddress && !hasOverlayOpen
}

/**
 * Resolves the effective homepage colors, honoring the dark-home override.
 */
private fun effectiveHomeColors(custom: CustomizationSettings, colors: NoxColors): NoxColors =
    if (custom.backgroundThemeColor == "Dark" && !colors.isNight) {
        NightNoxColors
    } else {
        colors
    }

/**
 * Draws the blank homepage background.
 */
@Composable
private fun BlankHomepage(colors: NoxColors, modifier: Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.background),
    )
}

/**
 * Remembers the sampled homepage background bitmap for the given container size.
 */
@Composable
private fun rememberHomeBackgroundBitmap(backgroundImagePath: String, containerSize: IntSize): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        backgroundImagePath,
        containerSize.width,
        containerSize.height,
    ) {
        value =
            decodeSampledImageBitmap(
                path = backgroundImagePath,
                reqWidth = containerSize.width.coerceAtLeast(MIN_BACKGROUND_WIDTH_PX),
                reqHeight = containerSize.height.coerceAtLeast(MIN_BACKGROUND_HEIGHT_PX),
            )
    }
    return bitmap
}

/**
 * Computes the power-of-two sample size that keeps the image at least as large as requested.
 */
private fun sampleSizeFor(rawSize: IntSize, reqSize: IntSize): Int {
    var sampleSize = 1
    if (rawSize.height > reqSize.height || rawSize.width > reqSize.width) {
        val halfH = rawSize.height / 2
        val halfW = rawSize.width / 2
        while (halfH / sampleSize >= reqSize.height && halfW / sampleSize >= reqSize.width) {
            sampleSize *= 2
        }
    }
    return sampleSize
}

/**
 * Returns the overlay color for the homepage background image.
 */
private fun backgroundOverlayColor(isNight: Boolean): Color =
    if (isNight) {
        Color.Black
    } else {
        Color.White
    }

/**
 * Builds the modifier for the homepage scrollable content column.
 */
@Composable
private fun homeContentColumnModifier(): Modifier =
    Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())

/**
 * Builds the modifier for the homepage width-constrained content column.
 */
private fun homeContentWidthModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 140.dp)

/**
 * Renders the homepage body for the given state.
 */
@Composable
private fun HomepageContentBody(state: HomepageContentState) {
    val colors = LocalNoxColors.current
    val interactionsEnabled = state.interactionsEnabled
    val custom = state.settings.customization
    val effectiveColors = effectiveHomeColors(custom, colors)
    if (state.settings.homepageMode == HomepageMode.BLANK) {
        BlankHomepage(colors = effectiveColors, modifier = state.modifier)
        return
    }
    val containerSize = LocalWindowInfo.current.containerSize
    val bgBitmap = rememberHomeBackgroundBitmap(custom.backgroundImagePath, containerSize)
    CompositionLocalProvider(LocalNoxColors provides effectiveColors) {
        HomeBackgroundScaffold(state, bgBitmap) {
            HomeTopBar(state)
            HomeWordmark()
            HomeSearchBar(state)
            HomeRecentSearches(state)
            HomeFavorites(state)
            HomeRecentHistory(state)
            HomeOtherSection(state)
        }
    }
}

/**
 * Lays out the homepage background and content column.
 */
@Composable
private fun HomeBackgroundScaffold(
    state: HomepageContentState,
    bitmap: ImageBitmap?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier =
            state.modifier
                .fillMaxSize()
                .background(LocalNoxColors.current.background),
    ) {
        HomeBackgroundImage(bitmap = bitmap, custom = state.settings.customization)
        Column(
            modifier = homeContentColumnModifier(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = homeContentWidthModifier(),
            ) {
                content()
            }
        }
    }
}

/**
 * Draws the homepage background image with its opacity overlay.
 */
@Composable
private fun HomeBackgroundImage(bitmap: ImageBitmap?, custom: CustomizationSettings) {
    val homeColors = LocalNoxColors.current
    val image = bitmap ?: return
    Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
    val overlayAlpha = (custom.backgroundOpacityPercent.coerceIn(0, PERCENT_MAX) / PERCENT_MAX_FLOAT)
    if (overlayAlpha > 0f) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(backgroundOverlayColor(homeColors.isNight).copy(alpha = overlayAlpha)),
        )
    }
}

/**
 * Displays the homepage top bar with the drawer and sidebar buttons.
 */
@Composable
private fun HomeTopBar(state: HomepageContentState) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        HomeDrawerButton(state)
        HomeRightSidebarButton(state)
    }
}

/**
 * Displays the homepage drawer button.
 */
@Composable
private fun HomeDrawerButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Surface(
        shape = CircleShape,
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
        shadowElevation = 2.dp,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("home_drawer_button")
                .clickable(enabled = state.interactionsEnabled, onClick = state.onOpenDrawer),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Bookmarks,
                contentDescription = stringResource(R.string.drawer_open_description),
                tint = homeColors.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Displays the homepage right sidebar button.
 */
@Composable
private fun HomeRightSidebarButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val homeExt = LocalExtendedFeatures.current
    val homeRightIsHistory = state.settings.addressBarButton == "History"
    Surface(
        shape = CircleShape,
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
        shadowElevation = 2.dp,
        modifier =
            Modifier
                .size(48.dp)
                .testTag("home_right_sidebar_button")
                .clickable(
                    enabled = state.interactionsEnabled,
                ) { openRightSidebar(homeExt.actions, homeRightIsHistory) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            HomeRightSidebarIcon(homeRightIsHistory, state.tabCount)
        }
    }
}

/**
 * Opens the right sidebar, or its history view when the history button is configured.
 */
private fun openRightSidebar(actions: ExtendedFeaturesActions, isHistory: Boolean) {
    if (isHistory) {
        actions.onOpenRightSidebarHistory()
    } else {
        actions.onOpenRightSidebar(true)
    }
}

/**
 * Displays the homepage right sidebar button icon.
 */
@Composable
private fun HomeRightSidebarIcon(isHistory: Boolean, tabCount: Int) {
    val homeColors = LocalNoxColors.current
    if (isHistory) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = "History",
            tint = homeColors.ink,
            modifier = Modifier.size(20.dp),
        )
    } else {
        TabCountGlyphIcon(
            tabCount = tabCount,
            tint = homeColors.ink,
        )
    }
}

/**
 * Displays the homepage wordmark and tagline.
 */
@Composable
private fun HomeWordmark() {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(8.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NoxWordmark(fontSize = 52.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Displays the homepage search bar.
 */
@Composable
private fun HomeSearchBar(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    if (!custom.searchPartShow) {
        return
    }
    val searchCorner = (custom.searchCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * SEARCH_CORNER_RADIUS_FACTOR).dp
    val searchSurface =
        if (custom.searchBarStyle == "Filled") {
            homeColors.softSurface
        } else {
            homeColors.surface
        }
    Spacer(modifier = Modifier.height(24.dp))
    HomeSearchBarSurface(state, searchCorner, searchSurface)
}

/**
 * Displays the homepage search bar surface.
 */
@Composable
private fun HomeSearchBarSurface(
    state: HomepageContentState,
    searchCorner: Dp,
    searchSurface: Color,
) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("home_search_bar")
                .clickable(enabled = state.interactionsEnabled, onClick = state.onSearchClick),
        shape = RoundedCornerShape(searchCorner),
        color = searchSurface,
        border = searchBarBorder(custom, homeColors),
        shadowElevation = 2.dp,
    ) {
        HomeSearchBarRow()
    }
}

/**
 * Builds the homepage search bar border.
 */
private fun searchBarBorder(custom: CustomizationSettings, colors: NoxColors): BorderStroke =
    BorderStroke(
        width =
            custom.searchBorderWidthPx
                .coerceIn(
                    MIN_BORDER_WIDTH_PX,
                    MAX_BORDER_WIDTH_PX,
                ).dp,
        color = colors.hairline,
    )

/**
 * Displays the homepage search bar row content.
 */
@Composable
private fun HomeSearchBarRow() {
    val homeColors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "Cari",
            tint = homeColors.muted,
            modifier = Modifier.size(18.dp),
        )
        HomeSearchHintText()
    }
}

/**
 * Displays the homepage search bar hint text.
 */
@Composable
private fun RowScope.HomeSearchHintText() {
    Text(
        text = stringResource(R.string.search_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = LocalNoxColors.current.muted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Displays the homepage recent searches section.
 */
@Composable
private fun HomeRecentSearches(state: HomepageContentState) {
    val ext = LocalExtendedFeatures.current
    val recentSearches = ext.state.searchHistory.take(MAX_RECENT_SEARCHES)
    if (recentSearches.isEmpty()) {
        return
    }
    Spacer(modifier = Modifier.height(16.dp))
    HomeRecentSearchesHeader(state)
    recentSearches.forEach { item ->
        HomeRecentSearchItem(item, state.interactionsEnabled)
    }
}

/**
 * Displays the homepage recent searches section header.
 */
@Composable
private fun HomeRecentSearchesHeader(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("home_recent_searches_section"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Pencarian terbaru",
            style = MaterialTheme.typography.labelLarge,
            color = homeColors.muted,
            modifier = Modifier.weight(1f),
        )
        HomeClearSearchHistoryButton(state)
    }
}

/**
 * Displays the clear button for the homepage recent searches.
 */
@Composable
private fun HomeClearSearchHistoryButton(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    TextButton(
        onClick = ext.actions.onClearSearchHistory,
        enabled = state.interactionsEnabled,
        modifier = Modifier.testTag("home_clear_search_history"),
    ) {
        Text(
            text = "Hapus",
            color = homeColors.accentLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays one homepage recent search row.
 */
@Composable
private fun HomeRecentSearchItem(item: SearchHistoryEntity, interactionsEnabled: Boolean) {
    val ext = LocalExtendedFeatures.current
    NoxRowItem(
        title = item.query,
        leadingIcon = Icons.Outlined.History,
        showChevron = false,
        enabled = interactionsEnabled,
        onClick = { ext.actions.onSubmitSearchQuery(item.query) },
        trailing = {
            HomeDeleteSearchHistoryButton(item, interactionsEnabled)
        },
    )
}

/**
 * Displays the delete button for one homepage recent search row.
 */
@Composable
private fun HomeDeleteSearchHistoryButton(item: SearchHistoryEntity, interactionsEnabled: Boolean) {
    val homeColors = LocalNoxColors.current
    val ext = LocalExtendedFeatures.current
    IconButton(
        onClick = { ext.actions.onDeleteSearchHistoryItem(item.id) },
        enabled = interactionsEnabled,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Hapus pencarian",
            tint = homeColors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Displays the homepage favorites section.
 */
@Composable
private fun HomeFavorites(state: HomepageContentState) {
    Spacer(modifier = Modifier.height(24.dp))
    HomeFavoritesHeader(state)
    Spacer(modifier = Modifier.height(4.dp))
    val homeColors = LocalNoxColors.current
    if (state.favorites.isEmpty()) {
        Text(
            text = "Belum ada favorit. Ketuk ikon bookmark di kiri atas untuk menyimpan URL.",
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
        )
    } else {
        HomeFavoriteChips(state)
    }
}

/**
 * Displays the homepage favorites section header.
 */
@Composable
private fun HomeFavoritesHeader(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.section_favorites),
            style = MaterialTheme.typography.labelLarge,
            color = homeColors.muted,
            modifier = Modifier.weight(1f),
        )
        HomeFavoritesDrawerLink(state)
    }
}

/**
 * Displays the homepage favorites drawer link.
 */
@Composable
private fun HomeFavoritesDrawerLink(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    TextButton(
        onClick = state.onOpenDrawer,
        enabled = state.interactionsEnabled,
        modifier = Modifier.testTag("home_favorites_drawer_link"),
    ) {
        Text(
            text = "Drawer ›",
            color = homeColors.accentLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Displays the homepage favorite chips row.
 */
@Composable
private fun HomeFavoriteChips(state: HomepageContentState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.favorites.take(MAX_HOME_FAVORITES).forEach { fav ->
            HomeFavoriteChip(fav, state)
        }
    }
}

/**
 * Displays one homepage favorite chip.
 */
@Composable
private fun RowScope.HomeFavoriteChip(fav: BookmarkEntity, state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    val favCorner = (custom.favoriteCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * FAVORITE_CORNER_RADIUS_FACTOR).dp
    Surface(
        modifier =
            Modifier
                .weight(1f)
                .testTag("home_favorite_chip")
                .clickable(enabled = state.interactionsEnabled) { state.onOpenUrl(fav.url, fav.title) },
        shape = RoundedCornerShape(favCorner),
        color = homeColors.surface,
        border = BorderStroke(1.dp, homeColors.hairline),
    ) {
        HomeFavoriteChipContent(fav, state)
    }
}

/**
 * Displays the content of one homepage favorite chip.
 */
@Composable
private fun HomeFavoriteChipContent(fav: BookmarkEntity, state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    val custom = state.settings.customization
    Column(
        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeFavoriteFavicon(fav, custom)
        Text(
            text = fav.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = homeColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Displays the favicon letter of one homepage favorite chip.
 */
@Composable
private fun HomeFavoriteFavicon(fav: BookmarkEntity, custom: CustomizationSettings) {
    NoxFaviconLetter(
        letter =
            fav.title.firstOrNull()?.toString()
                ?: fav.domain.firstOrNull()?.toString()
                ?: "N",
        sizeDp =
            custom.favoriteWidthPx.coerceIn(
                MIN_FAVORITE_WIDTH_PX,
                MAX_FAVORITE_WIDTH_PX,
            ),
    )
}

/**
 * Displays the homepage recent history section.
 */
@Composable
private fun HomeRecentHistory(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.section_recent),
        style = MaterialTheme.typography.labelLarge,
        color = homeColors.muted,
    )
    Spacer(modifier = Modifier.height(8.dp))
    if (state.recentHistory.isEmpty()) {
        Text(
            text = "Halaman yang kamu buka akan muncul di sini.",
            style = MaterialTheme.typography.bodyMedium,
            color = homeColors.muted,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    } else {
        state.recentHistory.take(2).forEach { item ->
            HomeRecentHistoryItem(item, state)
        }
    }
}

/**
 * Displays one homepage recent history row.
 */
@Composable
private fun HomeRecentHistoryItem(item: HistoryEntity, state: HomepageContentState) {
    NoxRowItem(
        title = item.title,
        subtitle = item.domain,
        value = UrlHelper.formatTimestamp(item.visitedAt),
        onClick = { state.onOpenUrl(item.url, item.title) },
        enabled = state.interactionsEnabled,
    )
}

/**
 * Displays the homepage other section.
 */
@Composable
private fun ColumnScope.HomeOtherSection(state: HomepageContentState) {
    val homeColors = LocalNoxColors.current
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.section_other),
        style = MaterialTheme.typography.labelLarge,
        color = homeColors.muted,
    )
    Spacer(modifier = Modifier.height(4.dp))
    HomeOtherRows(state)
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        text = "com.onlasdan.nox",
        fontSize = 12.sp,
        color = homeColors.muted,
        modifier = Modifier.align(Alignment.CenterHorizontally),
    )
}

/**
 * Displays the homepage other section rows.
 */
@Composable
private fun HomeOtherRows(state: HomepageContentState) {
    NoxRowItem(
        title = stringResource(R.string.action_open_incognito),
        leadingIcon = Icons.Outlined.VisibilityOff,
        onClick = state.onOpenIncognito,
        modifier = Modifier.testTag("home_open_incognito"),
        enabled = state.interactionsEnabled,
    )
    NoxRowItem(
        title = stringResource(R.string.action_view_downloads),
        leadingIcon = Icons.Outlined.Download,
        onClick = state.onOpenDownloads,
        modifier = Modifier.testTag("home_open_downloads"),
        enabled = state.interactionsEnabled,
    )
    NoxRowItem(
        title = stringResource(R.string.action_settings),
        leadingIcon = Icons.Outlined.Settings,
        onClick = state.onOpenSettings,
        modifier = Modifier.testTag("home_open_settings"),
        enabled = state.interactionsEnabled,
    )
}
