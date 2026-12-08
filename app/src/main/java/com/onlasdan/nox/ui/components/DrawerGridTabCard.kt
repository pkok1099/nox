package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Border color for a grid tab card. */
private fun gridTabBorderColor(
    isActive: Boolean,
    groupColorHex: Long?,
    colors: NoxColors,
): Color =
    when {
        isActive -> colors.accent
        groupColorHex != null -> Color(groupColorHex).copy(alpha = 0.55f)
        else -> colors.divider
    }

/** Title text of a grid tab card header. */
@Composable
private fun RowScope.GridTabCardTitle(
    titleText: String,
    isActive: Boolean,
    colors: NoxColors,
) {
    Text(
        text = titleText,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (isActive) {
            FontWeight.Bold
        } else {
            FontWeight.Medium
        },
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Arguments for the header row of a grid tab card. */
internal data class GridTabCardHeaderArgs(
    val titleText: String,
    val favicon: Bitmap?,
    val isActive: Boolean,
    val tabId: Long,
    val colors: NoxColors,
    val onClose: () -> Unit,
)

/** Arguments for the thumbnail area of a grid tab card. */
internal data class GridTabCardThumbnailArgs(
    val thumbnail: Bitmap?,
    val titleText: String,
    val favicon: Bitmap?,
    val isActive: Boolean,
    val colors: NoxColors,
)

/** Arguments for a grid tab card. */
internal data class GridTabCardArgs(
    val tab: BrowserTab,
    val favicon: Bitmap?,
    val thumbnail: Bitmap?,
    val isActive: Boolean,
    val groupColorHex: Long?,
    val onSelect: () -> Unit,
    val onLongPress: () -> Unit,
    val onClose: () -> Unit,
)

/** Header row of a grid tab card. */
@Composable
private fun GridTabCardHeader(args: GridTabCardHeaderArgs) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NoxTabFavicon(
            letter = args.titleText.firstOrNull()?.toString() ?: "N",
            favicon = args.favicon,
            highlighted = args.isActive,
            sizeDp = 20,
        )
        GridTabCardTitle(titleText = args.titleText, isActive = args.isActive, colors = args.colors)
        TabCloseButton(tabId = args.tabId, onClose = args.onClose, colors = args.colors)
    }
}

/** Thumbnail area of a grid tab card. */
@Composable
private fun ColumnScope.GridTabCardThumbnail(args: GridTabCardThumbnailArgs) {
    Box(
        modifier = Modifier.weight(1f).fillMaxWidth().background(args.colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        if (args.thumbnail != null && !args.thumbnail.isRecycled) {
            val img = remember(args.thumbnail) { args.thumbnail.asImageBitmap() }
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            NoxTabFavicon(
                letter = args.titleText.firstOrNull()?.toString() ?: "N",
                favicon = args.favicon,
                highlighted = args.isActive,
                sizeDp = 36,
            )
        }
    }
}

/** Background color of a grid tab card. */
private fun gridTabCardBackgroundColor(isActive: Boolean, colors: NoxColors): Color =
    if (isActive) {
        colors.accentSoft
    } else {
        colors.surface
    }

/** Border width of a grid tab card. */
private fun gridTabCardBorderWidth(isActive: Boolean): Dp =
    if (isActive) {
        1.5.dp
    } else {
        1.dp
    }

/** Body column of a grid tab card. */
@Composable
private fun GridTabCardBody(
    tab: BrowserTab,
    thumbnail: Bitmap?,
    onClose: () -> Unit,
    favicon: Bitmap? = null,
    isActive: Boolean = false,
    colors: NoxColors = LocalNoxColors.current,
) {
    val titleText = resolveTabTitle(tab)
    Column(modifier = Modifier.fillMaxSize()) {
        GridTabCardHeader(
            GridTabCardHeaderArgs(
                titleText = titleText,
                favicon = favicon,
                isActive = isActive,
                tabId = tab.id,
                colors = colors,
                onClose = onClose,
            ),
        )
        HorizontalDivider(thickness = 1.dp, color = colors.divider)
        GridTabCardThumbnail(
            GridTabCardThumbnailArgs(
                thumbnail = thumbnail,
                titleText = titleText,
                favicon = favicon,
                isActive = isActive,
                colors = colors,
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GridTabCard(
    args: GridTabCardArgs,
    modifier: Modifier = Modifier,
    colors: NoxColors = LocalNoxColors.current,
) {
    val borderColor = gridTabBorderColor(args.isActive, args.groupColorHex, colors)
    Surface(
        modifier =
            modifier
                .height(148.dp)
                .testTag("tab_grid_card_${args.tab.id}")
                .combinedClickable(onClick = args.onSelect, onLongClick = args.onLongPress),
        shape = RoundedCornerShape(8.dp),
        color = gridTabCardBackgroundColor(args.isActive, colors),
        border = BorderStroke(width = gridTabCardBorderWidth(args.isActive), color = borderColor),
    ) {
        GridTabCardBody(
            tab = args.tab,
            favicon = args.favicon,
            thumbnail = args.thumbnail,
            isActive = args.isActive,
            colors = colors,
            onClose = args.onClose,
        )
    }
}
