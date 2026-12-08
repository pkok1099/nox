package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/** Resolved colors and icon for the incognito toggle. */
private data class IncognitoToggleStyle(
    val background: Color,
    val border: Color,
    val icon: ImageVector,
    val tint: Color,
)

/** Resolves the incognito toggle style for the current mode. */
private fun incognitoToggleStyle(isIncognitoMode: Boolean, colors: NoxColors): IncognitoToggleStyle =
    if (isIncognitoMode) {
        IncognitoToggleStyle(colors.accent, colors.accent, Icons.Filled.VisibilityOff, NoxPalette.Ink)
    } else {
        IncognitoToggleStyle(colors.softSurface, colors.hairline, Icons.Outlined.VisibilityOff, colors.ink)
    }

/** Centered icon of the incognito toggle. */
@Composable
private fun IncognitoToggleIcon(style: IncognitoToggleStyle) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = style.icon,
            contentDescription = stringResource(R.string.sidebar_incognito),
            tint = style.tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Incognito toggle in the drawer top bar. */
@Composable
internal fun DrawerIncognitoToggleButton(
    isIncognitoMode: Boolean,
    onToggle: () -> Unit,
    colors: NoxColors,
) {
    val style = incognitoToggleStyle(isIncognitoMode, colors)
    Surface(
        shape = CircleShape,
        color = style.background,
        border = BorderStroke(1.dp, style.border),
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .testTag("tabs_incognito_toggle")
                .clickable(onClick = onToggle),
    ) {
        IncognitoToggleIcon(style = style)
    }
}
