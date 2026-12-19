package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Retry button of the page load error card.
 */
@Composable
internal fun BrowserWebViewErrorRetryButton(onReload: () -> Unit) {
    val colors = LocalNoxColors.current
    Button(
        onClick = onReload,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.height(48.dp),
    ) {
        Text(stringResource(R.string.action_reload))
    }
}

/**
 * Content of the page load error card: title, message and reload button.
 */
@Composable
internal fun BrowserWebViewErrorContent(
    errorMessage: String,
    onReload: () -> Unit,
    errorDetail: String? = null,
) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.error_page_failed_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
        NoxTechnicalDetails(detail = errorDetail.orEmpty())
        BrowserWebViewErrorRetryButton(onReload)
    }
}

/**
 * Modifier of the page load error card box: absorbs touches so they do not
 * reach the WebView beneath it.
 */
@Composable
internal fun Modifier.errorCardBoxModifier(): Modifier {
    val colors = LocalNoxColors.current
    return fillMaxSize()
        .background(colors.background)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb clicks so touches don't hit WebView beneath error card */ }
        .padding(16.dp)
}

/**
 * Page load error card shown above the WebView, absorbing touches so they do
 * not reach the WebView beneath it.
 */
@Composable
internal fun BrowserWebViewErrorCard(scope: BrowserWebViewScope, actions: BrowserScreenActions) {
    val colors = LocalNoxColors.current
    val errorMessage = scope.activeTab.errorMessage ?: return
    val errorDetail = scope.activeTab.errorDetail
    Box(
        modifier = Modifier.errorCardBoxModifier(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = colors.softSurface,
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            BrowserWebViewErrorContent(
                errorMessage = errorMessage,
                onReload = actions.onReload,
                errorDetail = errorDetail,
            )
        }
    }
}
