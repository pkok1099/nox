package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.NoxFaviconLetter
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.theme.NoxColors
import androidx.compose.material.icons.outlined.ContentCopy as OutlinedContentCopy

/**
 * Modifier of the dropdown card boxes: absorbs taps outside the card rows.
 */
@Composable
internal fun addressCardBoxModifier(testTag: String): Modifier =
    Modifier
        .fillMaxWidth()
        .testTag(testTag)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { /* absorb taps outside the card rows */ }

/**
 * Favicon letter of the active page card.
 */
@Composable
internal fun AddressActivePageFavicon(activeTab: BrowserTab) {
    NoxFaviconLetter(
        letter = activeTab.title.firstOrNull()?.toString() ?: "N",
        highlighted = true,
        sizeDp = 36,
    )
}

/**
 * Title and URL of the active page card.
 */
@Composable
internal fun RowScope.AddressActivePageTitle(activeTab: BrowserTab, glassColors: NoxColors) {
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = activeTab.title.ifBlank { activeTab.domain },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = glassColors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = activeTab.url,
            style = MaterialTheme.typography.bodyMedium,
            color = glassColors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Round action button of the active page card: a circled icon in an
 * IconButton.
 */
@Composable
internal fun AddressActivePageActionButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(48.dp)
                .testTag(testTag),
    ) {
        content()
    }
}

/**
 * Circled icon of an active page action button.
 */
@Composable
internal fun AddressActionIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(18.dp),
    )
}

/**
 * Circled background of an active page action button.
 */
@Composable
internal fun AddressActionCircle(background: Color, content: @Composable () -> Unit) {
    Box(
        modifier =
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(background),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Copy-link button of the active page card.
 */
@Composable
internal fun AddressActivePageCopyButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = {
            editState.finishEditing()
            editState.ext.actions.onCopyText("Tautan", activeTab.url)
            editState.onCancel()
        },
        testTag = "address_copy_button",
    ) {
        AddressActionCircle(glassColors.softSurface) {
            AddressActionIcon(
                imageVector = Icons.Outlined.OutlinedContentCopy,
                contentDescription = stringResource(R.string.action_copy_link),
                tint = glassColors.ink,
            )
        }
    }
}

/**
 * Share button of the active page card.
 */
@Composable
internal fun AddressActivePageShareButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = {
            editState.finishEditing()
            editState.ext.actions.onShareActivePage()
            editState.onCancel()
        },
        testTag = "address_share_button",
    ) {
        AddressActionCircle(glassColors.softSurface) {
            AddressActionIcon(
                imageVector = Icons.Outlined.Share,
                contentDescription = stringResource(R.string.action_share_link),
                tint = glassColors.ink,
            )
        }
    }
}

/**
 * Edit-URL button of the active page card: fills the field with the page URL.
 */
@Composable
internal fun AddressActivePageEditUrlButton(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    AddressActivePageActionButton(
        onClick = { editState.editUrl(activeTab.url) },
        testTag = "address_edit_url_button",
    ) {
        AddressActionCircle(glassColors.accentSoft) {
            AddressActionIcon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.action_edit_address),
                tint = glassColors.accentLabel,
            )
        }
    }
}

/**
 * Copy, share and edit-URL actions of the active page card.
 */
@Composable
internal fun AddressActivePageActions(
    editState: AddressEditState,
    activeTab: BrowserTab,
    glassColors: NoxColors,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AddressActivePageCopyButton(editState, activeTab, glassColors)
        AddressActivePageShareButton(editState, activeTab, glassColors)
        AddressActivePageEditUrlButton(editState, activeTab, glassColors)
    }
}
