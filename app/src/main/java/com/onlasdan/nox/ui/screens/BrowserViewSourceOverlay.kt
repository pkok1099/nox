package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.NoxPalette

/**
 * Input gate of the view source overlay: consumes all pointer input for a
 * short delay after opening, so the tap that opened it cannot interact with
 * the source text.
 */
internal fun Modifier.viewSourceInputGateModifier(sourceAcceptsInput: Boolean): Modifier =
    if (!sourceAcceptsInput) {
        pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                }
            }
        }
    } else {
        this
    }

/**
 * Modifier of the view source overlay box: night background, input gate,
 * and touch absorption so clicks do not pass through to the WebView.
 */
@Composable
internal fun Modifier.viewSourceBoxModifier(sourceAcceptsInput: Boolean): Modifier =
    fillMaxSize()
        .background(NoxPalette.NightBg)
        .then(Modifier.viewSourceInputGateModifier(sourceAcceptsInput))
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb touches so clicks don't pass through to WebView */ }
        .statusBarsPadding()
        .navigationBarsPadding()

/**
 * Copy and close actions of the view source header.
 */
@Composable
internal fun ViewSourceHeaderActions(actions: BrowserScreenActions) {
    IconButton(onClick = actions.onCopyViewSource, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = stringResource(R.string.browser_copy_source),
            tint = Color.White,
        )
    }
    IconButton(onClick = actions.onCloseViewSource, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.browser_close_source),
            tint = Color.White,
        )
    }
}

/**
 * Header row of the view source overlay: title and actions.
 */
@Composable
internal fun ViewSourceHeaderRow(state: BrowserScreenState, actions: BrowserScreenActions) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.browser_view_source_title, state.activeTab?.domain.orEmpty()),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ViewSourceHeaderActions(actions)
    }
}

/**
 * Source text of the view source overlay: monospace, scrollable.
 */
@Composable
internal fun ViewSourceText(html: String) {
    Text(
        text = html,
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = NoxPalette.NightInk,
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
    )
}

/**
 * View source overlay of [BrowserScreen].
 */
@Composable
internal fun BrowserScreenViewSourceOverlay(state: BrowserScreenState, actions: BrowserScreenActions) {
    val html = state.viewSourceHtml ?: return
    var sourceAcceptsInput by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sourceAcceptsInput = false
        kotlinx.coroutines.delay(SOURCE_INPUT_DELAY_MS)
        sourceAcceptsInput = true
    }
    Box(modifier = Modifier.viewSourceBoxModifier(sourceAcceptsInput)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewSourceHeaderRow(state, actions)
            HorizontalDivider(color = NoxPalette.NightBorder)
            ViewSourceText(html)
        }
    }
}
