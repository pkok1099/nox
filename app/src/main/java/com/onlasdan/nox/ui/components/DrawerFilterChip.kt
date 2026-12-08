package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.theme.LocalNoxColors

@Composable
internal fun DrawerFilterChip(data: DrawerFilterChipData, modifier: Modifier = Modifier) {
    val colors = LocalNoxColors.current
    val containerColor =
        if (data.selected) {
            colors.accentSoft
        } else {
            colors.softSurface
        }
    val borderColor =
        if (data.selected) {
            colors.accentLabel
        } else {
            colors.hairline
        }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
        modifier = modifier.height(44.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = data.onClick),
    ) {
        DrawerFilterChipContent(data)
    }
}

/** Displays the drawer filter chip content. */
@Composable
private fun DrawerFilterChipContent(data: DrawerFilterChipData) {
    val colors = LocalNoxColors.current
    val iconTint =
        if (data.selected) {
            colors.accentLabel
        } else {
            colors.muted
        }
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = data.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        DrawerFilterChipLabel(data)
    }
}

/** Displays the drawer filter chip label. */
@Composable
private fun DrawerFilterChipLabel(data: DrawerFilterChipData) {
    val colors = LocalNoxColors.current
    Text(
        text = data.label,
        fontSize = 12.sp,
        fontWeight =
            if (data.selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        color =
            if (data.selected) {
                colors.accentLabel
            } else {
                colors.ink
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
