package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Displays the web context menu dialog surface. */
@Composable
internal fun ContextMenuDialogSurface(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    Dialog(
        onDismissRequest = callbacks.onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ContextMenuDialogPanel(data, callbacks)
    }
}

/** The panel of the web context menu dialog. */
@Composable
private fun ContextMenuDialogPanel(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
    Surface(
        modifier =
            Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("web_context_menu_dialog"),
        shape = RoundedCornerShape(4.dp),
        color = colors.surface,
        contentColor = colors.ink,
        tonalElevation = 8.dp,
        shadowElevation = 18.dp,
        border = BorderStroke(1.dp, colors.divider),
    ) {
        ContextMenuDialogColumn(data, callbacks)
    }
}

/** Displays the web context menu dialog column. */
@Composable
private fun ContextMenuDialogColumn(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        ContextMenuHeader(data, callbacks)
        HorizontalDivider(color = colors.divider)
        ContextMenuActionsList(data, callbacks)
        HorizontalDivider(color = colors.divider)
        ContextMenuFooter(callbacks)
    }
}

/** Displays the web context menu dialog header. */
@Composable
private fun ContextMenuHeader(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.softSurface)
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ContextMenuHeaderBadge(data.headerIcon, data.hitTypeLabel)
        ContextMenuHeaderTexts(data)
        if (data.quickCopyActionId != null) {
            ContextMenuQuickCopyButton(data.quickCopyActionId, data.target, callbacks)
        }
    }
}

/** Displays the web context menu dialog header badge. */
@Composable
private fun ContextMenuHeaderBadge(icon: ImageVector, label: String) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.accentSoft),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Displays the web context menu dialog header texts. */
@Composable
private fun RowScope.ContextMenuHeaderTexts(data: ContextMenuData) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = data.previewTitle ?: data.hitTypeLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ContextMenuHeaderUrl(data)
    }
}

/** Displays the web context menu dialog header url. */
@Composable
private fun ContextMenuHeaderUrl(data: ContextMenuData) {
    val colors = LocalNoxColors.current
    if (data.previewUrl.isNotBlank()) {
        Text(
            text = data.previewUrl,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = colors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        Text(
            text = data.hitTypeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
        )
    }
}

/** Displays the web context menu quick copy button. */
@Composable
private fun ContextMenuQuickCopyButton(
    actionId: String,
    target: WebContextMenuTarget,
    callbacks: ContextMenuCallbacks,
) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = {
            callbacks.onDismiss()
            callbacks.onAction(actionId, target)
        },
        modifier = Modifier.size(48.dp).testTag("context_menu_copy_preview"),
    ) {
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.browser_context_copy_address),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
