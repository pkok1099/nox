@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Background color of a font family option.
 */
@Composable
private fun fontFamilyOptionBackground(selected: Boolean): Color {
    val colors = LocalNoxColors.current
    return if (selected) {
        colors.accentSoft
    } else {
        colors.surface
    }
}

/**
 * Border of a font family option.
 */
@Composable
private fun fontFamilyOptionBorder(selected: Boolean): BorderStroke {
    val colors = LocalNoxColors.current
    return BorderStroke(
        width =
            if (selected) {
                1.5.dp
            } else {
                1.dp
            },
        color =
            if (selected) {
                colors.accent
            } else {
                colors.divider
            },
    )
}

/**
 * Check mark of a selected font family option.
 */
@Composable
private fun FontFamilyOptionCheckIcon() {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.Verified,
        contentDescription = null,
        tint = colors.accentLabel,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Label of a font family option: name plus a check mark when selected.
 */
@Composable
private fun RowScope.FontFamilyOptionLabel(opt: String, selected: Boolean) {
    val colors = LocalNoxColors.current
    Text(
        text = localizedValue(opt, SettingsDisplayLabels.fontFamily(opt)),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight =
            if (selected) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            },
        color =
            if (selected) {
                colors.accentLabel
            } else {
                colors.ink
            },
        modifier = Modifier.weight(1f),
    )
    if (selected) {
        FontFamilyOptionCheckIcon()
    }
}

/**
 * One font family option row.
 */
@Composable
private fun FontFamilyOptionRow(
    opt: String,
    selected: Boolean,
    onSelect: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("font_family_$opt").clickable { onSelect(opt) },
        shape = RoundedCornerShape(4.dp),
        color = fontFamilyOptionBackground(selected = selected),
        border = fontFamilyOptionBorder(selected = selected),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FontFamilyOptionLabel(opt = opt, selected = selected)
        }
    }
}

/**
 * Font family options of the font settings screen.
 */
@Composable
private fun FontFamilyOptions(
    settings: NoxSettings,
    fontOptions: List<String>,
    onSelectFontFamily: (String) -> Unit,
) {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.prefs_title_font_family),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.muted,
        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fontOptions.forEach { opt ->
            FontFamilyOptionRow(opt = opt, selected = opt == settings.fontChoice, onSelect = onSelectFontFamily)
        }
    }
}

/**
 * Displays the font settings screen.
 */
@Composable
public fun FontSettingsScreen(
    settings: NoxSettings,
    onBack: () -> Unit,
    onSelectFontFamily: (String) -> Unit,
    onUiFontScaleChange: (Int) -> Unit = { _ -> },
    onWebpageTextSizeChange: (Int) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    FontSettingsScreenImpl(
        FontSettingsScreenArgs(
            settings = settings,
            onBack = onBack,
            onSelectFontFamily = onSelectFontFamily,
            onUiFontScaleChange = onUiFontScaleChange,
            onWebpageTextSizeChange = onWebpageTextSizeChange,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

/** Arguments of [FontSettingsScreen]. */
internal data class FontSettingsScreenArgs(
    val settings: NoxSettings,
    val onBack: () -> Unit,
    val onSelectFontFamily: (String) -> Unit,
    val onUiFontScaleChange: (Int) -> Unit,
    val onWebpageTextSizeChange: (Int) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [FontSettingsScreen]. */
@Composable
internal fun FontSettingsScreenImpl(args: FontSettingsScreenArgs) {
    val fontOptions = remember { listOf("Plus Jakarta Sans", "JetBrains Mono", "System Default") }
    SettingsScreenScaffold(
        inSheet = args.inSheet,
        title = stringResource(R.string.prefs_title_font),
        onBack = args.onBack,
        onCloseSheet = args.onCloseSheet,
    ) {
        item { FontSettingsRows(args, fontOptions) }
    }
}

/** The font family and font scale rows of the font settings screen. */
@Composable
private fun FontSettingsRows(args: FontSettingsScreenArgs, fontOptions: List<String>) {
    val uiScale = args.settings.uiFontScalePercent.coerceIn(MIN_UI_FONT_SCALE_PERCENT, MAX_UI_FONT_SCALE_PERCENT)
    val siteTextSize = args.settings.siteConfig.textSizePercent
    val webScale = siteTextSize.coerceIn(MIN_WEB_TEXT_SIZE_PERCENT, MAX_WEB_TEXT_SIZE_PERCENT)
    FontFamilyOptions(
        settings = args.settings,
        fontOptions = fontOptions,
        onSelectFontFamily = args.onSelectFontFamily,
    )
    Spacer(modifier = Modifier.height(16.dp))
    FontScaleSection(
        config = UI_FONT_SCALE_CONFIG,
        scalePercent = uiScale,
        onValueChange = args.onUiFontScaleChange,
    )
    Spacer(modifier = Modifier.height(16.dp))
    FontScaleSection(
        config = WEB_FONT_SCALE_CONFIG,
        scalePercent = webScale,
        onValueChange = args.onWebpageTextSizeChange,
    )
    Spacer(modifier = Modifier.height(16.dp))
}
