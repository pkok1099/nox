package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.SniffedCategory
import com.onlasdan.nox.ui.state.SniffedResource
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the category chip and title row of a sniffed resource card. */
@Composable
internal fun SniffedResourceCardHeader(item: SniffedResource) {
    val colors = LocalNoxColors.current
    val fallbackTitle = stringResource(sniffedCategoryLabelRes(item.category))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SniffedCategoryChip(item.category)
        Text(
            text = item.title.ifBlank { fallbackTitle },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Renders the uppercase category chip of a sniffed resource card. */
@Composable
private fun SniffedCategoryChip(category: SniffedCategory) {
    val colors = LocalNoxColors.current
    val label = stringResource(sniffedCategoryLabelRes(category))
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.accentSoft,
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accentLabel,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Renders the play, copy and download buttons of a sniffed resource card. */
@Composable
internal fun SniffedResourceCardActions(item: SniffedResource, actions: SnifferResourceActions) {
    val colors = LocalNoxColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        if (item.category == SniffedCategory.VIDEO || item.category == SniffedCategory.AUDIO) {
            SniffedAccentActionButton(
                Icons.Outlined.PlayCircle,
                stringResource(R.string.data_sniffer_play_external),
            ) { actions.onPlayExternal(item) }
        }
        SniffedPlainActionButton(
            Icons.Outlined.ContentCopy,
            stringResource(R.string.data_sniffer_copy_url),
            onClick = { actions.onCopyUrl(item.url) },
            iconSize = 18.dp,
        )
        SniffedPlainActionButton(
            Icons.Outlined.Download,
            stringResource(R.string.data_webdav_download),
            onClick = { actions.onDownloadResource(item) },
        )
    }
}

/** Renders an accent-tinted 44dp icon button in a sniffed resource card. */
@Composable
private fun SniffedAccentActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = description, tint = colors.accentLabel, modifier = Modifier.size(20.dp))
    }
}

/** Renders a plain 44dp icon button in a sniffed resource card. */
@Composable
private fun SniffedPlainActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = description, tint = colors.ink, modifier = Modifier.size(iconSize))
    }
}
