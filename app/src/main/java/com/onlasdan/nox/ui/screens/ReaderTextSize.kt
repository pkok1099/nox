@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.ReaderTheme
import com.onlasdan.nox.ui.theme.LocalNoxColors
import kotlin.math.roundToInt

/**
 * Title and range labels of the reader text size header.
 */
@Composable
private fun RowScope.ReaderTextSizeLabels() {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            stringResource(R.string.settings_text_size),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.ink,
        )
        Text(
            stringResource(R.string.settings_reader_text_size_range),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
    }
}

/**
 * Header of the reader text size section: title, range, and current value.
 */
@Composable
private fun ReaderTextSizeHeader(textSizeSp: Int) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReaderTextSizeLabels()
        Text(
            text = stringResource(R.string.prefs_value_px, textSizeSp),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
        )
    }
}

/**
 * Text size slider section of the reader mode screen.
 */
@Composable
private fun ReaderTextSizeSection(settings: NoxSettings, onTextSizeChange: (Int) -> Unit) {
    val colors = LocalNoxColors.current
    ReaderTextSizeHeader(textSizeSp = settings.readerTextSizeSp)
    val valueRange = MIN_READER_TEXT_SIZE_SP.toFloat()..MAX_READER_TEXT_SIZE_SP.toFloat()
    val sliderState =
        remember(valueRange) {
            SliderState(value = settings.readerTextSizeSp.toFloat(), steps = 11, trackRange = valueRange)
        }
    sliderState.value = settings.readerTextSizeSp.toFloat()
    Slider(
        state = sliderState,
        onValueChange = { onTextSizeChange(it.roundToInt()) },
        colors =
            SliderDefaults.colors(
                thumbColor = colors.accentLabel,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.hairline,
                activeTickColor = colors.surface,
                inactiveTickColor = colors.muted,
            ),
    )
}

/**
 * Title text of the reader preview.
 */
@Composable
private fun ReaderPreviewTitle(settings: NoxSettings, previewTheme: ReaderTheme) {
    Text(
        text = stringResource(R.string.prefs_reader_preview_title),
        fontSize = (settings.readerTextSizeSp + PREVIEW_TITLE_FONT_SIZE_DELTA_SP).sp,
        fontWeight = FontWeight.Bold,
        color = Color(previewTheme.fgHex),
    )
}

/**
 * Body text of the reader preview.
 */
@Composable
private fun ReaderPreviewBody(settings: NoxSettings, previewTheme: ReaderTheme) {
    Text(
        text =
            stringResource(
                R.string.prefs_reader_preview_body,
                stringResource(SettingsDisplayLabels.readerTheme(previewTheme)),
                settings.readerTextSizeSp,
            ),
        fontSize = settings.readerTextSizeSp.sp,
        lineHeight = (settings.readerTextSizeSp * PREVIEW_LINE_HEIGHT_FACTOR).sp,
        color = Color(previewTheme.fgHex),
    )
}

/**
 * Byline text of the reader preview.
 */
@Composable
private fun ReaderPreviewByline(settings: NoxSettings, previewTheme: ReaderTheme) {
    Text(
        text = stringResource(R.string.prefs_reader_preview_byline),
        fontSize =
            (settings.readerTextSizeSp - PREVIEW_BYLINE_FONT_SIZE_DELTA_SP)
                .coerceAtLeast(
                    MIN_READER_TEXT_SIZE_SP,
                ).sp,
        color = Color(previewTheme.mutedHex),
    )
}

/**
 * Article preview of the reader mode screen.
 */
@Composable
private fun ReaderPreview(settings: NoxSettings) {
    val colors = LocalNoxColors.current
    val previewTheme = settings.readerTheme
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        shape = RoundedCornerShape(4.dp),
        color = Color(previewTheme.bgHex),
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ReaderPreviewTitle(settings = settings, previewTheme = previewTheme)
            Spacer(modifier = Modifier.height(8.dp))
            ReaderPreviewBody(settings = settings, previewTheme = previewTheme)
            Spacer(modifier = Modifier.height(8.dp))
            ReaderPreviewByline(settings = settings, previewTheme = previewTheme)
        }
    }
}

/**
 * Displays the reader mode screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun ReaderModeScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onToggleConfirm: () -> Unit,
    onSelectTheme: (ReaderTheme) -> Unit = { _ -> },
    onTextSizeChange: (Int) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ReaderModeScreenImpl(
        ReaderModeScreenArgs(
            settings = settings,
            onBack = onBack,
            onToggleConfirm = onToggleConfirm,
            onSelectTheme = onSelectTheme,
            onTextSizeChange = onTextSizeChange,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [ReaderModeScreen]. */
internal data class ReaderModeScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onToggleConfirm: () -> Unit,
    val onSelectTheme: (ReaderTheme) -> Unit,
    val onTextSizeChange: (Int) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ReaderModeScreen]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderModeScreenImpl(args: ReaderModeScreenArgs) {
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.reader_mode_title),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item {
            SettingsToggleRow(
                title = stringResource(R.string.prefs_title_require_reader_confirm),
                checked = args.settings.readerRequireConfirmation,
                onToggle = args.onToggleConfirm,
            )
        }
        item { ReaderAppearanceHeader() }
        item { ReaderThemeButtons(settings = args.settings, onSelectTheme = args.onSelectTheme) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { ReaderTextSizeSection(settings = args.settings, onTextSizeChange = args.onTextSizeChange) }
        item { ReaderPreview(settings = args.settings) }
        item { ReaderCssSection(settings = args.settings) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
