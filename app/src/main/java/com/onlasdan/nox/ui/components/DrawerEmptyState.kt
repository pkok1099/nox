package com.onlasdan.nox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import com.onlasdan.nox.ui.theme.NoxPalette

/** Message shown when the drawer has no tabs to list. */
@Composable
private fun DrawerEmptyMessage(
    isIncognitoMode: Boolean,
    searchQuery: String,
    colors: NoxColors,
) {
    Text(
        text =
            if (searchQuery.isNotBlank()) {
                stringResource(R.string.sidebar_no_matching_tabs)
            } else if (isIncognitoMode) {
                stringResource(R.string.sidebar_no_incognito_tabs)
            } else {
                stringResource(R.string.sidebar_no_open_tabs)
            },
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
    )
}

/** Empty state shown when no tabs match. */
@Composable
internal fun DrawerEmptyState(
    isIncognitoMode: Boolean,
    searchQuery: String,
    onNewTab: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrawerEmptyIcon(isIncognitoMode = isIncognitoMode, colors = colors)
        DrawerEmptyMessage(isIncognitoMode = isIncognitoMode, searchQuery = searchQuery, colors = colors)
        DrawerEmptyNewTabButton(onNewTab = onNewTab, colors = colors)
    }
}

/** Icon shown in the drawer empty state. */
@Composable
private fun DrawerEmptyIcon(isIncognitoMode: Boolean, colors: NoxColors) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.softSurface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector =
                if (isIncognitoMode) {
                    Icons.Outlined.VisibilityOff
                } else {
                    Icons.Outlined.Layers
                },
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** New-tab button in the drawer empty state. */
@Composable
private fun DrawerEmptyNewTabButton(onNewTab: () -> Unit, colors: NoxColors) {
    Button(
        onClick = onNewTab,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = NoxPalette.Ink,
            ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.testTag("empty_new_tab_button"),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.sidebar_new_tab),
            fontWeight = FontWeight.SemiBold,
        )
    }
}
