package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the custom filters section of the ad blocking screen. */
@Composable
internal fun AdBlockingCustomFiltersSection(
    state: AdBlockingScreenState,
    actions: AdBlockingScreenActions,
    filterInput: AdBlockingFilterInput,
) {
    val colors = LocalNoxColors.current
    Text(
        text = stringResource(R.string.data_adblocking_custom_filters_title),
        style = MaterialTheme.typography.titleSmall,
        color = colors.ink,
        fontWeight = FontWeight.SemiBold,
    )
    AdBlockingAddRuleRow(filterInput, actions)
    AdBlockingCustomFiltersList(state, actions)
}

/** Renders the custom filter and marked-ad rows of the ad blocking screen. */
@Composable
private fun AdBlockingCustomFiltersList(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    if (state.settings.customAdFilters.isEmpty() && state.settings.customCosmeticAdSelectors.isEmpty()) {
        Text(
            text = stringResource(R.string.adblock_no_custom_filters),
            fontSize = 12.sp,
            color = colors.muted,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    } else {
        state.settings.customAdFilters.forEach { rule ->
            AdBlockingCustomFilterRow(rule, actions.onRemoveCustomFilter)
        }
        AdBlockingCosmeticFiltersList(
            state.settings.customCosmeticAdSelectors,
            actions.onRemoveCosmeticSelector,
        )
    }
}

/** Renders the marked-ad rows of the ad blocking screen. */
@Composable
private fun AdBlockingCosmeticFiltersList(
    selectorsByDomain: Map<String, List<String>>,
    onRemove: (String, String) -> Unit,
) {
    selectorsByDomain.forEach { (domain, selectors) ->
        selectors.forEach { sel ->
            AdBlockingCosmeticFilterRow(domain, sel, onRemove)
        }
    }
}

/** Builds the shared modifier of a custom filter row. */
@Composable
private fun Modifier.customFilterRowModifier(): Modifier {
    val colors = LocalNoxColors.current
    return fillMaxWidth()
        .background(colors.softSurface, RoundedCornerShape(4.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp)
}

/** Renders one custom filter row. */
@Composable
private fun AdBlockingCustomFilterRow(rule: String, onRemove: (String) -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.customFilterRowModifier(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rule,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DeleteIconButton(description = stringResource(R.string.data_adblocking_delete_filter)) { onRemove(rule) }
    }
}

/** Renders one marked-ad row. */
@Composable
private fun AdBlockingCosmeticFilterRow(
    domain: String,
    selector: String,
    onRemove: (String, String) -> Unit,
) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.customFilterRowModifier(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$domain##$selector",
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.accentLabel,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DeleteIconButton(
            description = stringResource(R.string.data_adblocking_delete_marked_ad),
        ) { onRemove(domain, selector) }
    }
}

/** Renders a 44dp delete icon button. */
@Composable
internal fun DeleteIconButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = description,
            tint = LocalNoxColors.current.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}
