package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Holds the reader info chip arguments.
 */
internal data class ReaderInfoChipArgs(
    val text: String,
    val bg: Color,
    val fg: Color,
    val border: Color,
    val leadingIcon: ImageVector? = null,
)

/**
 * Displays a reader info chip.
 */
@Composable
internal fun ReaderInfoChip(args: ReaderInfoChipArgs) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = args.bg,
        border = BorderStroke(1.dp, args.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (args.leadingIcon != null) {
                ReaderInfoChipLeadingIcon(args.leadingIcon, args.fg)
            }
            Text(
                text = args.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = args.fg,
                maxLines = 1,
            )
        }
    }
}

/**
 * Displays the reader info chip leading icon.
 */
@Composable
private fun ReaderInfoChipLeadingIcon(leadingIcon: ImageVector, fg: Color) {
    Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
    )
}
