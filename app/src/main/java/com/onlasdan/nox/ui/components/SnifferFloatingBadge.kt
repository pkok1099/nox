package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Displays the sniffer floating badge.
 */
@Composable
public fun SnifferFloatingBadge(
    mediaCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mediaCount <= 0) {
        return
    }
    Surface(
        modifier = modifier.height(44.dp).clickable(onClick = onClick).testTag("floating_sniffer_badge"),
        shape = RoundedCornerShape(999.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, LocalNoxColors.current.accent.copy(alpha = 0.7f)),
        shadowElevation = 8.dp,
    ) {
        SnifferBadgeContent(mediaCount)
    }
}

/** Displays the sniffer badge content. */
@Composable
private fun SnifferBadgeContent(mediaCount: Int) {
    Row(
        modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Layers,
            contentDescription = stringResource(R.string.browser_menu_resource_sniffer),
            tint = LocalNoxColors.current.accentTextOnDark,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = pluralStringResource(R.plurals.browser_sniffer_media_count, mediaCount, mediaCount),
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
