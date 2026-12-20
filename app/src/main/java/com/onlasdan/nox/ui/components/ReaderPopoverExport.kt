package com.onlasdan.nox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R

/**
 * Displays the reader HTML export action inside the appearance popover.
 */
@Composable
internal fun ReaderPopoverExportRow(state: ReaderModeOverlayState) {
    Row(
        modifier = Modifier.readerPopoverExportRowModifier(state),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.FileDownload,
            contentDescription = stringResource(R.string.reader_export_action),
            tint = state.colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.reader_export_action),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = state.colors.accentLabel,
        )
    }
}

/**
 * Returns the modifier for the reader export row.
 */
@Composable
private fun Modifier.readerPopoverExportRowModifier(state: ReaderModeOverlayState): Modifier =
    fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(4.dp))
        .testTag("reader_export_button")
        .clickable {
            state.appearanceOpen.value = false
            state.onExportReader()
        }.padding(horizontal = 8.dp, vertical = 8.dp)
