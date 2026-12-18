package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxConfirmAction
import com.onlasdan.nox.ui.components.NoxConfirmActionArgs
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Renders the close-all-incognito row of the incognito toggle card, when any
 * incognito tabs exist. Tapping the row opens a confirmation dialog.
 */
@Composable
internal fun IncognitoCloseAllSection(incognitoCount: Int, onCloseAllIncognito: () -> Unit) {
    if (incognitoCount <= 0) {
        return
    }
    val colors = LocalNoxColors.current
    HorizontalDivider(thickness = 1.dp, color = colors.divider.copy(alpha = 0.7f))
    val message = pluralStringResource(R.plurals.close_incognito_tabs_confirm_message, incognitoCount, incognitoCount)
    NoxConfirmAction(
        args =
            NoxConfirmActionArgs(
                title = stringResource(R.string.close_incognito_tabs_confirm_title),
                message = message,
                confirmLabel = stringResource(R.string.tabs_close_all),
                confirmTestTag = "confirm_close_incognito_tabs_button",
                onConfirm = onCloseAllIncognito,
            ),
        trigger = { onClick -> IncognitoCloseAllRow(incognitoCount, onClick) },
    )
}

/** Renders the clickable close-all-incognito row. */
@Composable
private fun IncognitoCloseAllRow(incognitoCount: Int, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("tabs_close_incognito_button")
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IncognitoCloseAllContent(incognitoCount)
    }
}

/** Renders the icon and label of the close-all-incognito row. */
@Composable
private fun IncognitoCloseAllContent(incognitoCount: Int) {
    val colors = LocalNoxColors.current
    Icon(
        imageVector = Icons.Outlined.DeleteOutline,
        contentDescription = null,
        tint = colors.accentLabel,
        modifier = Modifier.size(18.dp),
    )
    Text(
        text = pluralStringResource(R.plurals.tabs_incognito_close_all, incognitoCount, incognitoCount),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.accentLabel,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
