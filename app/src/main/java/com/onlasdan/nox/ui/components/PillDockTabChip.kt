@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.onlasdan.nox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.state.MorphSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Content color of a dock tab chip.
 */
@Composable
internal fun pillDockTabChipColor(selected: Boolean): Color =
    if (selected) {
        LocalNoxColors.current.accent
    } else {
        Color.White.copy(alpha = 0.78f)
    }

/**
 * Label of a dock tab chip.
 */
@Composable
private fun PillDockTabChipLabel(
    label: String,
    chipContentColor: Color,
    selected: Boolean,
) {
    Text(
        text = label,
        color = chipContentColor,
        fontSize = 12.sp,
        fontWeight =
            if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Content of a dock tab chip: icon plus label.
 */
@Composable
internal fun PillDockTabChipContent(
    config: PillDockTabChipConfig,
    chipContentColor: Color,
    selected: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = config.icon,
            contentDescription = null,
            tint = chipContentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        PillDockTabChipLabel(label = config.label, chipContentColor = chipContentColor, selected = selected)
    }
}

/**
 * Label and icon of a dock tab chip.
 */
internal data class PillDockTabChipConfig(
    val label: String,
    val icon: ImageVector,
)

/**
 * Selects a dock root tab unless it is already active.
 */
internal fun selectDockRootTab(
    activeRootTab: MorphSheet?,
    root: MorphSheet,
    onSelect: (MorphSheet) -> Unit,
) {
    if (activeRootTab != root) {
        onSelect(root)
    }
}
