@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.BuildConfig
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxWordmark
import com.onlasdan.nox.ui.theme.NoxColors

/**
 * Holds the about screen state.
 */
internal data class AboutScreenState(
    val colors: NoxColors,
    val onBack: () -> Unit,
    val inSheet: Boolean,
    val onCloseSheet: (() -> Unit)?,
)

/**
 * Displays the about screen content.
 */
@Composable
internal fun AboutContent(state: AboutScreenState) {
    val colors = state.colors
    if (!state.inSheet) {
        BackHandler { state.onBack() }
    }
    Column(
        modifier = Modifier.customizationColumnModifier(state.inSheet, colors),
    ) {
        NoxAdaptiveHeader(
            inSheet = state.inSheet,
            title = stringResource(R.string.about_title),
            onBack = state.onBack,
            onCloseSheet = state.onCloseSheet,
        )
        AboutBodyColumn(state)
    }
}

/**
 * Displays the scrollable body column of the about screen.
 */
@Composable
private fun ColumnScope.AboutBodyColumn(state: AboutScreenState) {
    Column(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AboutHeader(state)
        AboutInfoRows()
    }
}

/**
 * Displays the about screen header.
 */
@Composable
private fun AboutHeader(state: AboutScreenState) {
    val colors = state.colors
    Spacer(
        modifier =
            Modifier.height(
                if (state.inSheet) {
                    12.dp
                } else {
                    24.dp
                },
            ),
    )
    NoxWordmark(fontSize = 48.sp)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.home_tagline),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(24.dp))
}

/**
 * Displays the about screen info rows.
 */
@Composable
private fun AboutInfoRows() {
    NoxRowItem(title = "Versi", value = BuildConfig.VERSION_NAME, showChevron = false)
    NoxRowItem(title = "Package", value = "com.onlasdan.nox", showChevron = false)
    NoxRowItem(title = "Engine", value = "Android System WebView", showChevron = false)
    NoxRowItem(title = "Penyimpanan", value = "Lokal (Room + DataStore)", showChevron = false)
    NoxRowItem(title = "Lisensi", value = "MIT License", showChevron = false)
}
