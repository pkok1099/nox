package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the subscription cards of the ad blocking screen. */
@Composable
internal fun AdBlockingSubscriptionsList(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    state.subscriptions.forEach { sub ->
        AdBlockingSubscriptionCard(sub, actions)
    }
}

/** Renders one filter subscription card. */
@Composable
private fun AdBlockingSubscriptionCard(sub: AdFilterSubscriptionEntity, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    val activateLabel = stringResource(R.string.a11y_activate_item, sub.name)
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdBlockingSubscriptionTexts(sub)
            NoxToggleSwitch(
                checked = sub.enabled,
                onCheckedChange = { actions.onToggleSubscription(sub.id, it) },
                modifier = Modifier.semantics { contentDescription = activateLabel },
            )
            DeleteIconButton(description = "Hapus langganan") { actions.onDeleteSubscription(sub.id) }
        }
    }
}

/** Renders the name and rule count of a filter subscription card. */
@Composable
private fun RowScope.AdBlockingSubscriptionTexts(sub: AdFilterSubscriptionEntity) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(sub.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
        Text(
            text = "${sub.ruleCount} aturan · ${formatTimestamp(sub.lastUpdatedAt)}",
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the add-subscription dialog of the ad blocking screen. */
@Composable
internal fun AdBlockingAddSubscriptionDialog(
    input: AdBlockingSubDialogInput,
    onDismiss: () -> Unit,
    onAddSubscription: (String, String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Filter Subscription") },
        text = { AdBlockingSubDialogFields(input.fields, input.onFieldsChange) },
        confirmButton = {
            AdBlockingSubDialogConfirmButton(input, onAddSubscription, onDismiss)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

/** The confirm button of the add-subscription dialog, saving only http(s) URLs. */
@Composable
private fun AdBlockingSubDialogConfirmButton(
    input: AdBlockingSubDialogInput,
    onAddSubscription: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    TextButton(
        onClick = {
            if (input.fields.url
                    .trim()
                    .startsWith("http")
            ) {
                onAddSubscription(
                    input.fields.name
                        .trim()
                        .ifBlank { "Custom List" },
                    input.fields.url.trim(),
                )
                input.onFieldsChange(AdBlockingSubFields("", ""))
                onDismiss()
            }
        },
    ) { Text("Unduh & Simpan") }
}

/** Renders the fields of the add-subscription dialog. */
@Composable
private fun AdBlockingSubDialogFields(fields: AdBlockingSubFields, onFieldsChange: (AdBlockingSubFields) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = fields.name,
            onValueChange = { onFieldsChange(fields.copy(name = it)) },
            label = { Text("Nama daftar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = fields.url,
            onValueChange = { onFieldsChange(fields.copy(url = it)) },
            label = { Text("URL (.txt Adblock Plus / hosts)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
