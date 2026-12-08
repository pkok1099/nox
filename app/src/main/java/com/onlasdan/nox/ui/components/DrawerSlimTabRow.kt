package com.onlasdan.nox.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

private const val DRAGGING_Z_INDEX = 10f

/** Resolves the display title for a tab. */
@Composable
internal fun resolveTabTitle(tab: BrowserTab): String {
    val homepageLabel = stringResource(R.string.sidebar_tab_homepage)
    val newTabLabel = stringResource(R.string.sidebar_tab_new)
    return remember(tab.title, tab.domain, tab.isHomepage) {
        when {
            tab.title.isNotBlank() -> tab.title
            tab.domain.isNotBlank() -> tab.domain
            tab.isHomepage -> homepageLabel
            else -> newTabLabel
        }
    }
}

/** Close button shared by slim rows and grid cards. */
@Composable
internal fun TabCloseButton(
    tabId: Long,
    onClose: () -> Unit,
    colors: NoxColors,
) {
    IconButton(
        onClick = onClose,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("tab_close_$tabId"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.sidebar_close_tab),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Title text of a slim tab row. */
@Composable
private fun RowScope.SlimTabRowTitle(
    titleText: String,
    isActive: Boolean,
    colors: NoxColors,
) {
    Text(
        text = titleText,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight =
            if (isActive) {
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

/** Arguments for the content row of a slim tab row. */
internal data class SlimTabRowContentArgs(
    val titleText: String,
    val favicon: Bitmap?,
    val isActive: Boolean,
    val tabId: Long,
    val colors: NoxColors,
    val onClose: () -> Unit,
)

/** Arguments for a slim tab row. */
internal data class SlimTabRowArgs(
    val tab: BrowserTab,
    val isActive: Boolean,
    val groupColorHex: Long?,
    val onSelect: () -> Unit,
    val onClose: () -> Unit,
    val favicon: Bitmap? = null,
    val isDragging: Boolean = false,
    val dragOffsetYProvider: () -> Float = { 0f },
    val reorderShiftY: Float = 0f,
    val isDropTargetForGroup: Boolean = false,
    val isDropTargetForReorder: Boolean = false,
    val onBoundsChanged: (Float, Float) -> Unit = { _, _ -> },
    val onDragStart: () -> Unit = {},
    val onDragDelta: (Float) -> Unit = {},
    val onDragEnd: (Boolean) -> Unit = {},
)

/** Content row of a slim tab row. */
@Composable
private fun SlimTabRowContent(args: SlimTabRowContentArgs) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoxTabFavicon(
            letter = args.titleText.firstOrNull()?.toString() ?: "N",
            favicon = args.favicon,
            highlighted = args.isActive,
            sizeDp = 28,
        )
        SlimTabRowTitle(titleText = args.titleText, isActive = args.isActive, colors = args.colors)
        TabCloseButton(tabId = args.tabId, onClose = args.onClose, colors = args.colors)
    }
}

/** Dragging elevation order for a slim tab row. */
private fun slimTabDraggingZIndex(isDragging: Boolean): Float =
    if (isDragging) {
        DRAGGING_Z_INDEX
    } else {
        0f
    }

/** Start indent for slim rows that belong to a group. */
private fun Modifier.slimTabGroupIndent(groupColorHex: Long?): Modifier =
    then(
        if (groupColorHex != null) {
            Modifier.padding(start = 12.dp)
        } else {
            Modifier
        },
    )

/** Surface and content of a slim tab row. */
@Composable
private fun SlimTabRowSurface(
    modifier: Modifier,
    tab: BrowserTab,
    onClose: () -> Unit,
    favicon: Bitmap? = null,
    isActive: Boolean = false,
    isDragging: Boolean = false,
    isDropTargetForGroup: Boolean = false,
    isDropTargetForReorder: Boolean = false,
    groupColorHex: Long? = null,
    colors: NoxColors = LocalNoxColors.current,
) {
    val borderColor =
        slimTabBorderColor(
            SlimTabBorderArgs(
                isDragging,
                isDropTargetForGroup,
                isDropTargetForReorder,
                isActive,
                groupColorHex,
                colors,
            ),
        )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = slimTabBackgroundColor(isDropTargetForGroup, isActive, colors),
        border =
            BorderStroke(width = slimTabBorderWidth(isDropTargetForGroup, isActive, isDragging), color = borderColor),
    ) {
        SlimTabRowContent(SlimTabRowContentArgs(resolveTabTitle(tab), favicon, isActive, tab.id, colors, onClose))
    }
}

/** Modifier chain of a slim tab row, with drag animation, indent, and gestures. */
@Composable
private fun Modifier.slimTabRowModifier(args: SlimTabRowArgs): Modifier =
    Modifier
        .fillMaxWidth()
        .zIndex(slimTabDraggingZIndex(args.isDragging))
        .slimTabBoundsReporter(args.onBoundsChanged)
        .let {
            Modifier.slimTabAnimatedModifier(
                SlimTabAnimatedArgs(
                    it,
                    args.isDragging,
                    args.dragOffsetYProvider,
                    args.reorderShiftY,
                    args.isDropTargetForGroup,
                ),
            )
        }.slimTabGroupIndent(args.groupColorHex)
        .testTag("tab_row_${args.tab.id}")
        .slimTabDragPointer(
            SlimTabDragPointerArgs(args.tab.id, args.onDragStart, args.onDragDelta, args.onDragEnd),
        ).clickable(onClick = args.onSelect)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SlimTabRow(args: SlimTabRowArgs, colors: NoxColors = LocalNoxColors.current) {
    SlimTabRowSurface(
        modifier = Modifier.slimTabRowModifier(args),
        tab = args.tab,
        favicon = args.favicon,
        isActive = args.isActive,
        isDragging = args.isDragging,
        isDropTargetForGroup = args.isDropTargetForGroup,
        isDropTargetForReorder = args.isDropTargetForReorder,
        groupColorHex = args.groupColorHex,
        colors = colors,
        onClose = args.onClose,
    )
}
