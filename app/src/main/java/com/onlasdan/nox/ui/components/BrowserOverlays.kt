package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ContextMenuItem
import com.onlasdan.nox.ui.state.PendingPasswordSave
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Displays the read aloud floating bar.
 */
@Composable
public fun ReadAloudFloatingBar(
    state: ReadAloudState,
    onPrev: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRate: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReadAloudFloatingBar(
        state = state,
        actions = ReadAloudActions(onPrev, onTogglePlayPause, onNext, onStop, onCycleRate),
        modifier = modifier,
    )
}

/** Displays the read aloud floating bar with grouped callbacks. */
@Composable
internal fun ReadAloudFloatingBar(
    state: ReadAloudState,
    actions: ReadAloudActions,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive) {
        return
    }
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("read_aloud_bar"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 10.dp,
    ) {
        ReadAloudBarRow(state, actions)
    }
}

/** The read aloud bar callbacks. */
internal data class ReadAloudActions(
    /** The previous chunk callback. */
    val onPrev: () -> Unit,
    /** The play/pause toggle callback. */
    val onTogglePlayPause: () -> Unit,
    /** The next chunk callback. */
    val onNext: () -> Unit,
    /** The stop callback. */
    val onStop: () -> Unit,
    /** The playback-rate cycle callback. */
    val onCycleRate: () -> Unit,
)

/**
 * Displays the save password banner.
 */
@Composable
public fun SavePasswordBanner(
    pending: PendingPasswordSave,
    onSave: () -> Unit,
    onNever: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SavePasswordBanner(
        pending = pending,
        actions = SavePasswordActions(onSave, onNever, onDismiss),
        modifier = modifier,
    )
}

/** Displays the save password banner with grouped callbacks. */
@Composable
internal fun SavePasswordBanner(
    pending: PendingPasswordSave,
    actions: SavePasswordActions,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("save_password_banner"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SavePasswordBannerHeader(pending)
            SavePasswordBannerActions(actions.onSave, actions.onNever, actions.onDismiss)
        }
    }
}

/** The save password banner callbacks. */
internal data class SavePasswordActions(
    /** The save callback. */
    val onSave: () -> Unit,
    /** The never-save callback. */
    val onNever: () -> Unit,
    /** The dismiss callback. */
    val onDismiss: () -> Unit,
)

/** Displays the save password banner header. */
@Composable
private fun SavePasswordBannerHeader(pending: PendingPasswordSave) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            Icons.Outlined.Key,
            contentDescription = null,
            tint = LocalNoxColors.current.accentTextOnDark,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.password_save_prompt, pending.domain),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (pending.username.isNotBlank()) {
                Text(pending.username, color = NoxPalette.GlassMutedText, fontSize = 12.sp)
            }
        }
    }
}

/** Displays the save password banner actions. */
@Composable
private fun SavePasswordBannerActions(
    onSave: () -> Unit,
    onNever: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onNever, modifier = Modifier.height(44.dp)) {
            Text(stringResource(R.string.password_save_never), color = NoxPalette.GlassMutedText, fontSize = 12.sp)
        }
        TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
            Text(stringResource(R.string.password_save_later), color = Color.White, fontSize = 12.sp)
        }
        TextButton(onClick = onSave, modifier = Modifier.height(44.dp)) {
            Text(
                stringResource(R.string.action_save),
                color = LocalNoxColors.current.accentTextOnDark,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
    }
}

/**
 * Displays the web context menu dialog.
 */
@Composable
public fun WebContextMenuDialog(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
    onAction: (id: String, target: WebContextMenuTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    WebContextMenuDialog(
        target = target,
        contextItems = contextItems,
        callbacks = ContextMenuCallbacks(onAction, onDismiss),
    )
}

/** Displays the web context menu dialog with grouped callbacks. */
@Composable
internal fun WebContextMenuDialog(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
    callbacks: ContextMenuCallbacks,
) {
    val data = rememberContextMenuData(target, contextItems)
    ContextMenuDialogSurface(data, callbacks)
}
