package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.HomepageMode
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [HomepageContent]. */
internal data class HomepageContentArgs(
    val settings: NoxSettings,
    val tabCount: Int = 0,
    val favorites: List<BookmarkEntity>,
    val recentHistory: List<HistoryEntity>,
    val onSearchClick: () -> Unit,
    val onOpenUrl: (String, String) -> Unit,
    val onOpenIncognito: () -> Unit,
    val onOpenDownloads: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenDrawer: () -> Unit = {},
    val isEditingAddress: Boolean = false,
    val hasOverlayOpen: Boolean = false,
    val modifier: Modifier = Modifier,
)

/** Implementation of [HomepageContent]. */
@Composable
internal fun HomepageContentImpl(args: HomepageContentArgs) {
    val state =
        HomepageContentState(
            settings = args.settings,
            tabCount = args.tabCount,
            favorites = args.favorites,
            recentHistory = args.recentHistory,
            onSearchClick = args.onSearchClick,
            onOpenUrl = args.onOpenUrl,
            onOpenIncognito = args.onOpenIncognito,
            onOpenDownloads = args.onOpenDownloads,
            onOpenSettings = args.onOpenSettings,
            onOpenDrawer = args.onOpenDrawer,
            isEditingAddress = args.isEditingAddress,
            hasOverlayOpen = args.hasOverlayOpen,
            modifier = args.modifier,
        )
    HomepageContentBody(state)
}

/**
 * Builds the modifier for the homepage scrollable content column.
 */
@Composable
private fun Modifier.homeContentColumnModifier(): Modifier =
    Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())

/**
 * Builds the modifier for the homepage width-constrained content column.
 */
private fun Modifier.homeContentWidthModifier(): Modifier =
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
            modifier = Modifier.homeContentColumnModifier(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.homeContentWidthModifier(),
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
