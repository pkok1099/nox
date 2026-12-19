package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors

/** Renders the subscriptions header of the ad blocking screen. */
@Composable
internal fun AdBlockingSubscriptionsHeader(state: AdBlockingScreenState, onShowAddSubDialog: () -> Unit) {
    val colors = LocalNoxColors.current
    AdBlockingSubscriptionsHeaderRow(onShowAddSubDialog, colors)
    AdBlockingUpdatingText(state, colors)
}

/** Renders the title and add button of the subscriptions header. */
@Composable
private fun AdBlockingSubscriptionsHeaderRow(onShowAddSubDialog: () -> Unit, colors: NoxColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.data_adblocking_subscriptions_title),
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onShowAddSubDialog,
            modifier = Modifier.testTag("adblock_add_subscription_button"),
        ) {
            Text(
                stringResource(R.string.data_adblocking_add_url),
                color = colors.accentLabel,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** Renders the filter-updating text of the subscriptions header when updating. */
@Composable
private fun AdBlockingUpdatingText(state: AdBlockingScreenState, colors: NoxColors) {
    if (state.isUpdatingFilters) {
        Text(
            text = stringResource(R.string.data_adblocking_downloading_filters),
            fontSize = 12.sp,
            color = colors.accentLabel,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Renders the preset subscription chips of the ad blocking screen. */
@Composable
internal fun AdBlockingPresetFlowRow(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AdBlockerEngine.PRESET_SUBSCRIPTIONS.forEach { (name, url) ->
            AdBlockingPresetChip(
                preset =
                    AdBlockingPreset(
                        name = name,
                        url = url,
                        alreadyAdded = state.subscriptions.any { it.url == url },
                        isUpdatingFilters = state.isUpdatingFilters,
                    ),
                onAdd = { actions.onAddSubscription(name, url) },
            )
        }
    }
}

/** Renders one preset subscription chip. */
@Composable
private fun AdBlockingPresetChip(preset: AdBlockingPreset, onAdd: () -> Unit) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentSoft.takeIf { preset.alreadyAdded } ?: colors.softSurface
    val borderColor = colors.accent.takeIf { preset.alreadyAdded } ?: colors.hairline
    val textColor = colors.accentLabel.takeIf { preset.alreadyAdded } ?: colors.ink
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier =
            Modifier.height(44.dp).clickable(enabled = !preset.alreadyAdded && !preset.isUpdatingFilters) {
                onAdd()
            },
    ) {
        AdBlockingPresetChipLabel(preset, textColor)
    }
}

/** The label of an ad blocking preset chip. */
@Composable
private fun AdBlockingPresetChipLabel(preset: AdBlockingPreset, textColor: Color) {
    val labelRes =
        R.string.data_adblocking_preset_added.takeIf { preset.alreadyAdded }
            ?: R.string.data_adblocking_preset_add
    Text(
        text = stringResource(labelRes, preset.name),
        fontSize = 12.sp,
        color = textColor,
        modifier =
            Modifier
                .fillMaxHeight()
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = 12.dp),
    )
}
