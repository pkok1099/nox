package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.NoxToastState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Displays the nox toast overlay.
 */
@Composable
public fun NoxToastOverlay(
    toast: NoxToastState?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (toast == null) {
        return
    }
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(start = 16.dp, end = 16.dp, bottom = 86.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ToastCard(toast = toast, onUndo = onUndo, onDismiss = onDismiss)
    }
}

/**
 * Toast card with the message, an optional undo action and a dismiss button.
 */
@Composable
private fun ToastCard(
    toast: NoxToastState,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth().testTag("nox_toast"),
        color = NoxPalette.Glass,
        contentColor = Color.White,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToastMessage(message = toast.message)
            if (toast.canUndo) {
                ToastUndoButton(onUndo = onUndo)
            }
            ToastDismissButton(onDismiss = onDismiss)
        }
    }
}

/**
 * Message text of the toast card.
 */
@Composable
private fun RowScope.ToastMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        modifier = Modifier.weight(1f),
    )
}

/**
 * Undo action button of the toast card.
 */
@Composable
private fun ToastUndoButton(onUndo: () -> Unit) {
    TextButton(
        onClick = onUndo,
        modifier = Modifier.testTag("toast_undo_button"),
    ) {
        Text(
            text = stringResource(R.string.action_undo),
            color = LocalNoxColors.current.accentTextOnDark,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Dismiss button of the toast card.
 */
@Composable
private fun ToastDismissButton(onDismiss: () -> Unit) {
    IconButton(
        onClick = onDismiss,
        modifier =
            Modifier
                .size(44.dp)
                .testTag("toast_dismiss_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.browser_toast_dismiss),
            tint = NoxPalette.NightMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
