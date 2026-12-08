package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.local.SavedPasswordEntity
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders one saved password entry card. */
@Composable
internal fun PasswordEntryCard(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PasswordEntryCardHeader(entry, isRevealed, actions)
            PasswordEntryPasswordText(entry, isRevealed, actions)
        }
    }
}

/** Renders the icon, title, username and action buttons of a saved password entry card. */
@Composable
private fun PasswordEntryCardHeader(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Outlined.Key,
            contentDescription = null,
            tint = colors.accentLabel,
            modifier = Modifier.size(18.dp),
        )
        PasswordEntryCardTitles(entry)
        PasswordRevealButton(isRevealed, actions.onToggleReveal)
        PasswordCopyButton(entry, actions.onCopyText)
        PasswordDeleteButton(entry, actions.onDeletePassword)
    }
}

/** Renders the title and username texts of a saved password entry card. */
@Composable
private fun RowScope.PasswordEntryCardTitles(entry: SavedPasswordEntity) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f).padding(start = 12.dp),
    ) {
        Text(
            entry.title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            entry.username.ifBlank { entry.domain },
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the decrypted password text of a saved password entry card. */
@Composable
private fun PasswordEntryPasswordText(
    entry: SavedPasswordEntity,
    isRevealed: Boolean,
    actions: PasswordEntryActions,
) {
    val colors = LocalNoxColors.current
    val decrypted =
        remember(entry.encryptedPassword, isRevealed) {
            if (isRevealed) {
                PasswordCrypto.decrypt(entry.encryptedPassword)
            } else {
                "••••••••••"
            }
        }
    val copyUsernameLabel = stringResource(R.string.vault_copy_username)
    Text(
        text = decrypted,
        fontFamily = JetBrainsMono,
        fontSize = 12.sp,
        color = colors.ink,
        modifier = Modifier.padding(start = 28.dp).clickable { actions.onCopyText(copyUsernameLabel, entry.username) },
    )
}

/** Renders the reveal/hide button of a saved password entry card. */
@Composable
private fun PasswordRevealButton(isRevealed: Boolean, onToggleReveal: () -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = onToggleReveal, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.VisibilityOff.takeIf { isRevealed } ?: Icons.Outlined.Visibility,
            contentDescription = stringResource(R.string.vault_view_password),
            tint = colors.ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the copy-password button of a saved password entry card. */
@Composable
private fun PasswordCopyButton(entry: SavedPasswordEntity, onCopyText: (label: String, text: String) -> Unit) {
    val colors = LocalNoxColors.current
    val passwordLabel = stringResource(R.string.vault_password_label)
    IconButton(
        onClick = { onCopyText(passwordLabel, PasswordCrypto.decrypt(entry.encryptedPassword)) },
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.vault_copy_password_desc),
            tint = colors.ink,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the delete button of a saved password entry card. */
@Composable
private fun PasswordDeleteButton(entry: SavedPasswordEntity, onDeletePassword: (Long) -> Unit) {
    val colors = LocalNoxColors.current
    IconButton(onClick = { onDeletePassword(entry.id) }, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.vault_delete_password),
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the never-save domains section of the password manager screen. */
@Composable
internal fun NeverSaveSection(
    domains: List<String>,
    onRemoveDomain: (String) -> Unit,
    onShowDialog: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.vault_never_save_title, domains.size),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onShowDialog) {
            Text(stringResource(R.string.vault_never_save_add), color = colors.accentLabel)
        }
    }
    if (domains.isEmpty()) {
        Text(stringResource(R.string.vault_never_save_empty), fontSize = 12.sp, color = colors.muted)
    } else {
        domains.forEach { dom ->
            NeverSaveDomainRow(dom, onRemoveDomain)
        }
    }
}

/** Renders one never-save domain row. */
@Composable
private fun NeverSaveDomainRow(domain: String, onRemoveDomain: (String) -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.softSurface, RoundedCornerShape(4.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(domain, fontSize = 13.sp, color = colors.ink, modifier = Modifier.weight(1f))
        IconButton(onClick = { onRemoveDomain(domain) }, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.vault_remove_never_save),
                tint = colors.muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
