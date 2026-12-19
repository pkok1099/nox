@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

@Composable
internal fun IncognitoModeToggleCard(
    isIncognitoMode: Boolean,
    incognitoCount: Int,
    actions: IncognitoToggleActions,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentSoft.takeIf { isIncognitoMode } ?: colors.surface
    val borderColor = colors.accent.copy(alpha = 0.55f).takeIf { isIncognitoMode } ?: colors.divider
    Surface(
        modifier = modifier.fillMaxWidth().testTag("tabs_incognito_toggle_card"),
        shape = RoundedCornerShape(4.dp),
        color = surfaceColor,
        border = BorderStroke(width = 1.dp, color = borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            IncognitoToggleMainRow(isIncognitoMode, incognitoCount, actions.onToggleIncognito)
            IncognitoCloseAllSection(incognitoCount, actions.onCloseAllIncognito)
        }
    }
}

/** Toggle and close-all callbacks of the incognito toggle card. */
internal data class IncognitoToggleActions(
    val onToggleIncognito: () -> Unit,
    val onCloseAllIncognito: () -> Unit,
)

/** Renders the main row of the incognito toggle card. */
@Composable
private fun IncognitoToggleMainRow(
    isIncognitoMode: Boolean,
    incognitoCount: Int,
    onToggleIncognito: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onToggleIncognito)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IncognitoToggleIcon(isIncognitoMode)
        IncognitoToggleTexts(isIncognitoMode, incognitoCount)
        IncognitoToggleSwitch(isIncognitoMode, onToggleIncognito)
    }
}

/** Renders the incognito icon badge of the incognito toggle card. */
@Composable
private fun IncognitoToggleIcon(isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    val iconBackground = colors.accentDeep.takeIf { isIncognitoMode } ?: colors.softSurface
    val iconTint = Color.White.takeIf { isIncognitoMode } ?: colors.muted
    Box(
        modifier = Modifier.size(36.dp).clip(CircleShape).background(iconBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the title and subtitle of the incognito toggle card. */
@Composable
private fun RowScope.IncognitoToggleTexts(isIncognitoMode: Boolean, incognitoCount: Int) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IncognitoToggleTitle(incognitoCount, isIncognitoMode)
        IncognitoToggleSubtitle(isIncognitoMode)
    }
}

/** Renders the title row of the incognito toggle card. */
@Composable
private fun IncognitoToggleTitle(incognitoCount: Int, isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.tabs_incognito_toggle_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (incognitoCount > 0) {
            TabMetaChip(label = "$incognitoCount aktif", highlighted = isIncognitoMode)
        }
    }
}

/** Renders the subtitle of the incognito toggle card. */
@Composable
private fun IncognitoToggleSubtitle(isIncognitoMode: Boolean) {
    val colors = LocalNoxColors.current
    val labelRes =
        if (isIncognitoMode) {
            R.string.tabs_incognito_toggle_on
        } else {
            R.string.tabs_incognito_toggle_off
        }
    val subtitleColor = colors.accentLabel.takeIf { isIncognitoMode } ?: colors.muted
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.bodySmall,
        color = subtitleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Renders the on/off switch of the incognito toggle card. */
@Composable
private fun IncognitoToggleSwitch(isIncognitoMode: Boolean, onToggleIncognito: () -> Unit) {
    NoxToggleSwitch(
        checked = isIncognitoMode,
        onCheckedChange = { onToggleIncognito() },
        modifier =
            Modifier
                .semantics {
                    contentDescription = "Mode Incognito"
                    stateDescription =
                        if (isIncognitoMode) {
                            "Aktif"
                        } else {
                            "Nonaktif"
                        }
                }.testTag("tabs_incognito_toggle"),
    )
}
