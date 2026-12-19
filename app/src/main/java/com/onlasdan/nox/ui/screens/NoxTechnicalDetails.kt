package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Shows a collapsible technical-detail block below an error message.
 * @param detail the technical detail; nothing is rendered when it is blank.
 * @param modifier the layout modifier.
 */
@Composable
internal fun NoxTechnicalDetails(detail: String, modifier: Modifier = Modifier) {
    if (detail.isBlank()) {
        return
    }
    var expanded by remember { mutableStateOf(false) }
    val labelRes =
        if (expanded) {
            R.string.error_hide_detail
        } else {
            R.string.error_show_detail
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(labelRes))
        }
        if (expanded) {
            NoxTechnicalDetailText(detail = detail)
        }
    }
}

/** Renders the selectable monospace technical detail text. */
@Composable
private fun NoxTechnicalDetailText(detail: String) {
    val colors = LocalNoxColors.current
    SelectionContainer {
        Text(
            text = detail,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}
