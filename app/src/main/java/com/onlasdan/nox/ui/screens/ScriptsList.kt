package com.onlasdan.nox.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Renders the script list of the scripts screen, or an empty state when there is none. */
internal fun LazyListScope.scriptsListItems(
    scripts: List<UserScriptEntity>,
    actions: ScriptsScreenActions,
    onEditScript: (UserScriptEntity) -> Unit,
) {
    if (scripts.isEmpty()) {
        item { ScriptsEmptyState() }
    } else {
        items(scripts, key = { it.id }) { script ->
            ScriptCard(
                script = script,
                actions =
                    ScriptCardActions(
                        { actions.onToggleScript(script.id, it) },
                        { actions.onDeleteScript(script.id) },
                        { onEditScript(script) },
                    ),
            )
        }
    }
}

/** Renders the empty state of the scripts screen. */
@Composable
private fun ScriptsEmptyState() {
    val colors = LocalNoxColors.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Outlined.Code,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(24.dp),
            )
            ScriptsEmptyTexts()
        }
    }
}

/** Renders the title and hint of the scripts empty state. */
@Composable
private fun ScriptsEmptyTexts() {
    val colors = LocalNoxColors.current
    Text(
        stringResource(R.string.scripts_empty_title),
        fontWeight = FontWeight.SemiBold,
        color = colors.ink,
        textAlign = TextAlign.Center,
    )
    Text(
        stringResource(R.string.scripts_empty_hint),
        fontSize = 12.sp,
        color = colors.muted,
        textAlign = TextAlign.Center,
    )
}

/** Renders one userscript card. */
@Composable
private fun ScriptCard(script: UserScriptEntity, actions: ScriptCardActions) {
    val colors = LocalNoxColors.current
    val deleteLabel = stringResource(R.string.data_scripts_delete)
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
            ScriptCardTexts(
                script = script,
                onClick = actions.onEditScript,
                modifier = Modifier.weight(1f),
            )
            ScriptCardToggle(script = script, actions = actions)
            DeleteIconButton(description = deleteLabel, onClick = actions.onDeleteScript)
        }
    }
}

/** Renders the enable toggle of a script card with its own switch label. */
@Composable
private fun ScriptCardToggle(script: UserScriptEntity, actions: ScriptCardActions) {
    val activateLabel = stringResource(R.string.a11y_activate_item, script.name)
    NoxToggleSwitch(
        checked = script.enabled,
        onCheckedChange = actions.onToggleScript,
        modifier = Modifier.semantics { contentDescription = activateLabel },
    )
}

/** Renders the name and match pattern of a userscript card as the edit target. */
@Composable
private fun ScriptCardTexts(
    script: UserScriptEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    Column(modifier = modifier.heightIn(min = 48.dp).clickable(onClick = onClick)) {
        Text(
            script.name,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.data_scripts_match_meta, script.matchPattern),
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Returns the title resource of the script editor dialog. */
internal fun scriptEditorTitleRes(editingScript: UserScriptEntity?): Int =
    R.string.scripts_editor_add_title.takeIf { editingScript == null }
        ?: R.string.scripts_editor_edit_title
