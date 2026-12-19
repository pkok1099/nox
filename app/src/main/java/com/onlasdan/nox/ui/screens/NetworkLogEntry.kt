package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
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
import com.onlasdan.nox.ui.state.NetworkLogEntry
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import java.text.SimpleDateFormat
import java.util.Date

/** Renders one network log entry card. */
@Composable
internal fun NetworkLogEntryCard(
    entry: NetworkLogEntry,
    timeFmt: SimpleDateFormat,
    actions: NetworkLogActions,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.accentSoft.takeIf { entry.blocked } ?: colors.softSurface,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f).takeIf { entry.blocked } ?: colors.hairline),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { actions.onCopyUrl(entry.url) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NetworkLogEntryCardTexts(entry = entry, timeFmt = timeFmt)
            if (!entry.blocked && entry.domain.isNotBlank()) {
                NetworkLogBlockButton(entry = entry, onBlockDomain = actions.onBlockDomain)
            }
        }
    }
}

/** Renders the method, type, time and URL texts of a network log entry card. */
@Composable
private fun RowScope.NetworkLogEntryCardTexts(entry: NetworkLogEntry, timeFmt: SimpleDateFormat) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NetworkLogEntryCardMeta(entry = entry, timeFmt = timeFmt)
        Text(
            text = entry.url,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Renders the method, type and time row of a network log entry card. */
@Composable
private fun NetworkLogEntryCardMeta(entry: NetworkLogEntry, timeFmt: SimpleDateFormat) {
    val colors = LocalNoxColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetworkLogEntryMethodText(entry)
        Text(text = entry.resourceType, fontSize = 12.sp, color = colors.muted)
        Text(
            text = timeFmt.format(Date(entry.timestamp)),
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the method or blocked badge text of a network log entry card. */
@Composable
private fun NetworkLogEntryMethodText(entry: NetworkLogEntry) {
    val colors = LocalNoxColors.current
    Text(
        text =
            if (entry.blocked) {
                stringResource(R.string.data_network_log_blocked_badge).uppercase()
            } else {
                entry.method
            },
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = colors.accentLabel.takeIf { entry.blocked } ?: colors.ink,
    )
}

/** Renders the block-domain button of a network log entry card. */
@Composable
private fun NetworkLogBlockButton(entry: NetworkLogEntry, onBlockDomain: (String) -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = { onBlockDomain(entry.domain) }, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.Block,
            contentDescription = stringResource(R.string.data_network_log_block_domain, entry.domain),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
