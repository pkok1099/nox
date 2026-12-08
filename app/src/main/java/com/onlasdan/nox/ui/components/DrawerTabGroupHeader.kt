package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.TabGroup
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Color dot of a group header. */
@Composable
private fun TabGroupHeaderDot(group: TabGroup) {
    Box(
        modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(group.colorHex)),
    )
}

/** Group name text in a group header. */
@Composable
private fun RowScope.TabGroupHeaderName(group: TabGroup, colors: NoxColors) {
    Text(
        text = group.name,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Member count text in a group header. */
@Composable
private fun TabGroupHeaderCount(tabCount: Int, colors: NoxColors) {
    Text(
        text = "$tabCount",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.muted,
    )
}

/** Chevron showing whether a group is collapsed. */
@Composable
private fun TabGroupHeaderCollapseIcon(isCollapsed: Boolean, colors: NoxColors) {
    val icon =
        if (isCollapsed) {
            Icons.AutoMirrored.Filled.KeyboardArrowRight
        } else {
            Icons.Default.KeyboardArrowDown
        }
    val description =
        if (isCollapsed) {
            stringResource(R.string.sidebar_expand)
        } else {
            stringResource(R.string.sidebar_collapse)
        }
    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = colors.muted,
        modifier = Modifier.size(18.dp),
    )
}

/** Content row inside a group header surface. */
@Composable
private fun TabGroupHeaderContentRow(
    group: TabGroup,
    tabCount: Int,
    colors: NoxColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabGroupHeaderDot(group)
        TabGroupHeaderName(group = group, colors = colors)
        TabGroupHeaderCount(tabCount = tabCount, colors = colors)
        TabGroupHeaderCollapseIcon(isCollapsed = group.isCollapsed, colors = colors)
    }
}

/** Arguments for a group header row. */
internal data class TabGroupHeaderRowArgs(
    val group: TabGroup,
    val tabCount: Int,
    val onToggleCollapse: () -> Unit,
    val onLongPress: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TabGroupHeaderRow(args: TabGroupHeaderRowArgs, colors: NoxColors = LocalNoxColors.current) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("tab_group_header_${args.group.id}")
                .combinedClickable(
                    onClick = args.onToggleCollapse,
                    onLongClick = args.onLongPress,
                ),
        shape = RoundedCornerShape(8.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, Color(args.group.colorHex).copy(alpha = 0.45f)),
    ) {
        TabGroupHeaderContentRow(group = args.group, tabCount = args.tabCount, colors = colors)
    }
}
