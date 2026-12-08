package com.onlasdan.nox.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import com.onlasdan.nox.data.local.BookmarkEntity
import com.onlasdan.nox.data.local.HistoryEntity
import com.onlasdan.nox.data.model.CustomizationSettings
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.NightNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal const val PERCENT_MAX = 100

internal const val PERCENT_MAX_FLOAT = 100f

internal const val SEARCH_CORNER_RADIUS_FACTOR = 0.28f

internal const val FAVORITE_CORNER_RADIUS_FACTOR = 0.2f

private const val MIN_BACKGROUND_WIDTH_PX = 1080

private const val MIN_BACKGROUND_HEIGHT_PX = 1920

internal const val MIN_BORDER_WIDTH_PX = 1

internal const val MAX_BORDER_WIDTH_PX = 3

internal const val MAX_HOME_RECENT_SEARCHES = 5

internal const val MAX_HOME_FAVORITES = 4

internal const val MIN_FAVORITE_WIDTH_PX = 32

internal const val MAX_FAVORITE_WIDTH_PX = 44

/**
 * Displays the homepage content.
 */
@Composable
public fun HomepageContent(
    settings: NoxSettings,
    tabCount: Int = 0,
    favorites: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    onSearchClick: () -> Unit = {},
    onOpenUrl: (String, String) -> Unit = { _, _ -> },
    onOpenIncognito: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    isEditingAddress: Boolean = false,
    hasOverlayOpen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    HomepageContentImpl(
        HomepageContentArgs(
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
        ),
    )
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
    val sampleSize =
        if (file.exists()) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val rawSize = IntSize(bounds.outWidth, bounds.outHeight)
            if (rawSize.width > 0 && rawSize.height > 0) {
                sampleSizeFor(rawSize, IntSize(reqWidth, reqHeight))
            } else {
                null
            }
        } else {
            null
        }
    if (sampleSize == null) {
        return null
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}

/**
 * State shared by the homepage content sections.
 */
internal data class HomepageContentState(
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
internal fun effectiveHomeColors(custom: CustomizationSettings, colors: NoxColors): NoxColors =
    if (custom.backgroundThemeColor == "Dark" && !colors.isNight) {
        NightNoxColors
    } else {
        colors
    }

/**
 * Draws the blank homepage background.
 */
@Composable
internal fun BlankHomepage(colors: NoxColors, modifier: Modifier) {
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
internal fun rememberHomeBackgroundBitmap(backgroundImagePath: String, containerSize: IntSize): ImageBitmap? {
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
internal fun backgroundOverlayColor(isNight: Boolean): Color =
    if (isNight) {
        Color.Black
    } else {
        Color.White
    }
