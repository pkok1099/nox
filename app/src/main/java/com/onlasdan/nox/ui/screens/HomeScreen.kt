package com.onlasdan.nox.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.components.TabCountGlyphIcon
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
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
    val colors = LocalNoxColors.current
    val interactionsEnabled = !isEditingAddress && !hasOverlayOpen

    val custom = settings.customization
    val isDarkHome = custom.backgroundThemeColor == "Dark" && !colors.isNight
    val effectiveColors =
        if (isDarkHome) {
            com.onlasdan.nox.ui.theme.NightNoxColors
        } else {
            colors
        }

    if (settings.homepageMode == HomepageMode.BLANK) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(effectiveColors.background),
        )
        return
    }

    val searchCorner = (custom.searchCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * SEARCH_CORNER_RADIUS_FACTOR).dp
    val favCorner = (custom.favoriteCornerRadiusPercent.coerceIn(0, PERCENT_MAX) * FAVORITE_CORNER_RADIUS_FACTOR).dp

    val containerSize = LocalWindowInfo.current.containerSize
    val bgBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        custom.backgroundImagePath,
        containerSize.width,
        containerSize.height,
    ) {
        value =
            decodeSampledImageBitmap(
                path = custom.backgroundImagePath,
                reqWidth = containerSize.width.coerceAtLeast(MIN_BACKGROUND_WIDTH_PX),
                reqHeight = containerSize.height.coerceAtLeast(MIN_BACKGROUND_HEIGHT_PX),
            )
    }

    CompositionLocalProvider(LocalNoxColors provides effectiveColors) {
        val homeColors = LocalNoxColors.current
        val searchSurface =
            if (custom.searchBarStyle == "Filled") {
                homeColors.softSurface
            } else {
                homeColors.surface
            }

        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(homeColors.background),
        ) {
            val bitmap = bgBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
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
                                .background(
                                    (
                                        if (homeColors.isNight) {
                                            Color.Black
                                        } else {
                                            Color.White
                                        }
                                    ).copy(alpha = overlayAlpha),
                                ),
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 140.dp),
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = homeColors.surface,
                            border = BorderStroke(1.dp, homeColors.hairline),
                            shadowElevation = 2.dp,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .testTag("home_drawer_button")
                                    .clickable(enabled = interactionsEnabled, onClick = onOpenDrawer),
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
                        val homeExt = LocalExtendedFeatures.current
                        val homeRightIsHistory = settings.addressBarButton == "History"
                        Surface(
                            shape = CircleShape,
                            color = homeColors.surface,
                            border = BorderStroke(1.dp, homeColors.hairline),
                            shadowElevation = 2.dp,
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .testTag("home_right_sidebar_button")
                                    .clickable(enabled = interactionsEnabled) {
                                        if (homeRightIsHistory) {
                                            homeExt.actions.onOpenRightSidebarHistory()
                                        } else {
                                            homeExt.actions.onOpenRightSidebar(true)
                                        }
                                    },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (homeRightIsHistory) {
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
                        }
                    }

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

                    if (custom.searchPartShow) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Surface(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("home_search_bar")
                                    .clickable(enabled = interactionsEnabled, onClick = onSearchClick),
                            shape = RoundedCornerShape(searchCorner),
                            color = searchSurface,
                            border =
                                BorderStroke(
                                    width =
                                        custom.searchBorderWidthPx
                                            .coerceIn(
                                                MIN_BORDER_WIDTH_PX,
                                                MAX_BORDER_WIDTH_PX,
                                            ).dp,
                                    color = homeColors.hairline,
                                ),
                            shadowElevation = 2.dp,
                        ) {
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
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = homeColors.muted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Recent Searches Section (Room-backed)
                    val ext = LocalExtendedFeatures.current
                    val recentSearches = ext.state.searchHistory.take(MAX_RECENT_SEARCHES)
                    if (recentSearches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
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
                            TextButton(
                                onClick = ext.actions.onClearSearchHistory,
                                enabled = interactionsEnabled,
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
                        recentSearches.forEach { item ->
                            NoxRowItem(
                                title = item.query,
                                leadingIcon = Icons.Outlined.History,
                                showChevron = false,
                                enabled = interactionsEnabled,
                                onClick = { ext.actions.onSubmitSearchQuery(item.query) },
                                trailing = {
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
                                },
                            )
                        }
                    }

                    // Favorites Section
                    Spacer(modifier = Modifier.height(24.dp))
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
                        TextButton(
                            onClick = onOpenDrawer,
                            enabled = interactionsEnabled,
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
                    Spacer(modifier = Modifier.height(4.dp))
                    if (favorites.isEmpty()) {
                        Text(
                            text = "Belum ada favorit. Ketuk ikon bookmark di kiri atas untuk menyimpan URL.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = homeColors.muted,
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            favorites.take(MAX_HOME_FAVORITES).forEach { fav ->
                                Surface(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .testTag("home_favorite_chip")
                                            .clickable(enabled = interactionsEnabled) { onOpenUrl(fav.url, fav.title) },
                                    shape = RoundedCornerShape(favCorner),
                                    color = homeColors.surface,
                                    border = BorderStroke(1.dp, homeColors.hairline),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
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
                            }
                        }
                    }

                    // Recent History Section
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.section_recent),
                        style = MaterialTheme.typography.labelLarge,
                        color = homeColors.muted,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (recentHistory.isEmpty()) {
                        Text(
                            text = "Halaman yang kamu buka akan muncul di sini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = homeColors.muted,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        recentHistory.take(2).forEach { item ->
                            NoxRowItem(
                                title = item.title,
                                subtitle = item.domain,
                                value = UrlHelper.formatTimestamp(item.visitedAt),
                                onClick = { onOpenUrl(item.url, item.title) },
                                enabled = interactionsEnabled,
                            )
                        }
                    }

                    // Other Section
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.section_other),
                        style = MaterialTheme.typography.labelLarge,
                        color = homeColors.muted,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    NoxRowItem(
                        title = stringResource(R.string.action_open_incognito),
                        leadingIcon = Icons.Outlined.VisibilityOff,
                        onClick = onOpenIncognito,
                        modifier = Modifier.testTag("home_open_incognito"),
                        enabled = interactionsEnabled,
                    )
                    NoxRowItem(
                        title = stringResource(R.string.action_view_downloads),
                        leadingIcon = Icons.Outlined.Download,
                        onClick = onOpenDownloads,
                        modifier = Modifier.testTag("home_open_downloads"),
                        enabled = interactionsEnabled,
                    )
                    NoxRowItem(
                        title = stringResource(R.string.action_settings),
                        leadingIcon = Icons.Outlined.Settings,
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_open_settings"),
                        enabled = interactionsEnabled,
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "com.onlasdan.nox",
                        fontSize = 12.sp,
                        color = homeColors.muted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

internal suspend fun decodeSampledImageBitmap(
    path: String,
    reqWidth: Int,
    reqHeight: Int,
): ImageBitmap? =
    withContext(Dispatchers.IO) {
        if (path.isBlank()) {
            return@withContext null
        }
        runCatching {
            val file = File(path)
            if (!file.exists()) {
                return@withContext null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) {
                return@withContext null
            }
            var sampleSize = 1
            if (rawH > reqHeight || rawW > reqWidth) {
                val halfH = rawH / 2
                val halfW = rawW / 2
                while (halfH / sampleSize >= reqHeight && halfW / sampleSize >= reqWidth) {
                    sampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
        }.getOrNull()
    }
