package com.onlasdan.nox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Displays the nox adaptive header.
 */
@Composable
public fun NoxAdaptiveHeader(
    inSheet: Boolean,
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onCloseSheet: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    if (inSheet) {
        NoxSheetPanelHeader(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            onClose = onCloseSheet,
            trailing = trailing,
        )
    } else {
        NoxScreenHeader(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            trailing = trailing,
        )
    }
}

/**
 * Input style of the search field: placeholder and text colors.
 */
internal data class SearchFieldInputStyle(
    val placeholder: String,
    val textColor: Color,
    val cursorColor: Color,
)

/**
 * Clear button style of the search field.
 */
internal data class SearchFieldClearStyle(
    val clearTestTag: String?,
    val clearContentDescription: String,
    val mutedColor: Color,
)

/**
 * Displays the nox search field.
 */
@Composable
public fun NoxSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    clearTestTag: String? = null,
    clearContentDescription: String = "Clear search",
    containerColor: Color = LocalNoxColors.current.softSurface,
    borderColor: Color = LocalNoxColors.current.hairline,
    textColor: Color = LocalNoxColors.current.ink,
    mutedColor: Color = LocalNoxColors.current.muted,
    iconTint: Color = mutedColor,
    cursorColor: Color = LocalNoxColors.current.accent,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val rowModifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp)
    Box(modifier = modifier.fillMaxWidth()) {
        SearchFieldSurface(containerColor = containerColor, borderColor = borderColor) {
            Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
                SearchFieldLeadingIcon(iconTint = iconTint)
                Spacer(modifier = Modifier.width(8.dp))
                SearchFieldInputArea(
                    query = query,
                    onQueryChange = onQueryChange,
                    style = SearchFieldInputStyle(placeholder, textColor, cursorColor),
                    mutedColor = mutedColor,
                    inputTestTag = inputTestTag,
                )
                SearchFieldActions(
                    query = query,
                    onQueryChange = onQueryChange,
                    trailingContent = trailingContent,
                    clearStyle = SearchFieldClearStyle(clearTestTag, clearContentDescription, mutedColor),
                )
            }
        }
    }
}

/**
 * Surface of the search field.
 */
@Composable
private fun SearchFieldSurface(
    containerColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

/**
 * Leading search icon of the search field.
 */
@Composable
private fun SearchFieldLeadingIcon(iconTint: Color) {
    Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
    )
}
