package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the scoped configuration export/import section of the ad blocking screen. */
@Composable
internal fun AdBlockingConfigSection(onExport: () -> Unit, onImport: () -> Unit) {
    AdBlockingConfigIntro()
    AdBlockingConfigRows(onExport = onExport, onImport = onImport)
}

/** Renders the title and scope explanation of the configuration section. */
@Composable
private fun AdBlockingConfigIntro() {
    val colors = LocalNoxColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.adblock_config_section_title),
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.adblock_config_section_description),
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the export and import configuration rows. */
@Composable
private fun AdBlockingConfigRows(onExport: () -> Unit, onImport: () -> Unit) {
    NoxRowItem(
        title = stringResource(R.string.adblock_config_export),
        leadingIcon = Icons.Outlined.Upload,
        onClick = onExport,
        modifier = Modifier.testTag("adblock_config_export_row"),
    )
    NoxRowItem(
        title = stringResource(R.string.adblock_config_import),
        leadingIcon = Icons.Outlined.Download,
        onClick = onImport,
        modifier = Modifier.testTag("adblock_config_import_row"),
    )
}
