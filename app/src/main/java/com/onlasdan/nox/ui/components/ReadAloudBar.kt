package com.onlasdan.nox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import java.util.Locale

/** Displays the read aloud bar row. */
@Composable
internal fun ReadAloudBarRow(state: ReadAloudState, actions: ReadAloudActions) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReadAloudBarIcon()
        Spacer(Modifier.width(8.dp))
        ReadAloudBarTitle(state)
        ReadAloudRateButton(state, actions.onCycleRate)
        ReadAloudBarControls(state, actions)
    }
}

/** Displays the read aloud bar icon. */
@Composable
private fun ReadAloudBarIcon() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
        contentDescription = null,
        tint = LocalNoxColors.current.accentTextOnDark,
        modifier = Modifier.size(18.dp),
    )
}

/** Displays the read aloud bar title and progress. */
@Composable
private fun RowScope.ReadAloudBarTitle(state: ReadAloudState) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = state.title.ifBlank { "Read aloud" },
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = readAloudProgressText(state),
            color = NoxPalette.GlassMutedText,
            fontSize = 11.sp,
        )
    }
}

/** Returns the read aloud progress text. */
private fun readAloudProgressText(state: ReadAloudState): String =
    if (state.totalChunks > 0) {
        "Bagian ${state.currentChunk}/${state.totalChunks}"
    } else {
        "Menyiapkan suara…"
    }

/** Displays the read aloud speech rate button. */
@Composable
private fun ReadAloudRateButton(state: ReadAloudState, onCycleRate: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White.copy(alpha = 0.1f),
        modifier = Modifier.height(44.dp).clickable(onClick = onCycleRate),
    ) {
        Text(
            text = String.format(Locale.US, "%.2gx", state.speechRate),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier =
                Modifier.fillMaxHeight().wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 8.dp),
        )
    }
}

/** Displays the read aloud playback controls. */
@Composable
private fun RowScope.ReadAloudBarControls(state: ReadAloudState, actions: ReadAloudActions) {
    IconButton(onClick = actions.onPrev, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.SkipPrevious, contentDescription = "Sebelumnya", tint = Color.White)
    }
    ReadAloudPlayPauseButton(state, actions)
    IconButton(onClick = actions.onNext, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.SkipNext, contentDescription = "Berikutnya", tint = Color.White)
    }
    IconButton(onClick = actions.onStop, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Hentikan Read aloud", tint = NoxPalette.GlassMutedText)
    }
}

/** The play/pause button of the read-aloud bar, showing the resume icon while paused. */
@Composable
private fun RowScope.ReadAloudPlayPauseButton(state: ReadAloudState, actions: ReadAloudActions) {
    IconButton(onClick = actions.onTogglePlayPause, modifier = Modifier.size(44.dp)) {
        Icon(
            if (state.isPaused) {
                Icons.Default.PlayArrow
            } else {
                Icons.Default.Pause
            },
            contentDescription =
                if (state.isPaused) {
                    "Lanjutkan"
                } else {
                    "Jeda"
                },
            tint = LocalNoxColors.current.accentTextOnDark,
        )
    }
}
