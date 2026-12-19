package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.LocalNoxColors

/** Arguments of [ScriptsScreen]. */
internal data class ScriptsScreenArgs(
    val settings: NoxSettings,
    val scripts: List<UserScriptEntity>,
    val isUpdatingScripts: Boolean,
    val onBack: () -> Unit,
    val onToggleScriptsEnabled: () -> Unit,
    val onCycleUpdateInterval: () -> Unit,
    val onUpdateAllScripts: () -> Unit,
    val onSaveScript: (UserScriptEntity) -> Unit,
    val onToggleScript: (Long, Boolean) -> Unit,
    val onDeleteScript: (Long) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [ScriptsScreen]. */
@Composable
internal fun ScriptsScreenImpl(args: ScriptsScreenArgs) {
    ScriptsContent(
        data = ScriptsScreenData(args.settings, args.scripts, args.isUpdatingScripts),
        actions =
            ScriptsScreenActions(
                onToggleScriptsEnabled = args.onToggleScriptsEnabled,
                onCycleUpdateInterval = args.onCycleUpdateInterval,
                onUpdateAllScripts = args.onUpdateAllScripts,
                onSaveScript = args.onSaveScript,
                onToggleScript = args.onToggleScript,
                onDeleteScript = args.onDeleteScript,
            ),
        chrome = ScriptsScreenChrome(args.inSheet, args.onBack, args.onCloseSheet),
    )
}

/** Data of the scripts screen. */
internal data class ScriptsScreenData(
    val settings: NoxSettings,
    val scripts: List<UserScriptEntity>,
    val isUpdatingScripts: Boolean,
)

/** Callbacks of the scripts screen. */
internal data class ScriptsScreenActions(
    val onToggleScriptsEnabled: () -> Unit,
    val onCycleUpdateInterval: () -> Unit,
    val onUpdateAllScripts: () -> Unit,
    val onSaveScript: (UserScriptEntity) -> Unit,
    val onToggleScript: (Long, Boolean) -> Unit,
    val onDeleteScript: (Long) -> Unit,
)

/** Sheet chrome of the scripts screen. */
internal data class ScriptsScreenChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Callbacks of one userscript card. */
internal data class ScriptCardActions(
    val onToggleScript: (Boolean) -> Unit,
    val onDeleteScript: () -> Unit,
    val onEditScript: () -> Unit,
)

/** Editor field values of the script editor dialog. */
internal data class ScriptEditorFields(
    val name: String,
    val match: String,
    val sourceUrl: String,
    val code: String,
    val editingScript: UserScriptEntity?,
)

/** Editor state of the scripts screen. */
internal class ScriptEditorState {
    var editingScript by mutableStateOf<UserScriptEntity?>(null)
    var isEditorOpen by mutableStateOf(false)

    /** Opens the editor for a script, or for a new script when null. */
    fun openEditor(script: UserScriptEntity?) {
        editingScript = script
        isEditorOpen = true
    }

    /** Closes the editor. */
    fun closeEditor() {
        isEditorOpen = false
    }
}

/** Builds the outer modifier of the scripts screen. */
@Composable
private fun Modifier.scriptsOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        fillMaxSize()
    } else {
        fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Renders the body of the scripts screen, including the script editor dialog. */
@Composable
private fun ScriptsContent(
    data: ScriptsScreenData,
    actions: ScriptsScreenActions,
    chrome: ScriptsScreenChrome,
) {
    if (!chrome.inSheet) {
        BackHandler { chrome.onBack() }
    }
    val editor = remember { ScriptEditorState() }
    ScriptsColumn(ScriptsColumnArgs(data, actions, chrome, editor))
    if (editor.isEditorOpen) {
        ScriptEditorDialog(editor.editingScript, { editor.closeEditor() }, actions.onSaveScript)
    }
}

/** Arguments of [ScriptsColumn]. */
internal data class ScriptsColumnArgs(
    val data: ScriptsScreenData,
    val actions: ScriptsScreenActions,
    val chrome: ScriptsScreenChrome,
    val editor: ScriptEditorState,
)

/** Renders the column of the scripts screen. */
@Composable
private fun ScriptsColumn(args: ScriptsColumnArgs) {
    val data = args.data
    val actions = args.actions
    val chrome = args.chrome
    val editor = args.editor
    Column(modifier = Modifier.scriptsOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = stringResource(R.string.data_scripts_title),
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            content = {
                ScriptsHeaderTrailing(data, actions) { editor.openEditor(null) }
            },
        )
        ScriptsBodyColumn(args)
    }
}

/** Renders the scrollable body column of the scripts screen. */
@Composable
private fun ColumnScope.ScriptsBodyColumn(args: ScriptsColumnArgs) {
    val data = args.data
    val actions = args.actions
    val editor = args.editor
    LazyColumn(
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { ScriptsTopRows(data, actions) }
        item { Spacer(modifier = Modifier.height(8.dp)) }
        scriptsListItems(data.scripts, actions) { editor.openEditor(it) }
    }
}

/** Renders the update and add buttons of the scripts header. */
@Composable
private fun ScriptsHeaderTrailing(
    data: ScriptsScreenData,
    actions: ScriptsScreenActions,
    onAddScript: () -> Unit,
) {
    val colors = LocalNoxColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        ScriptsUpdateButton(data, actions)
        IconButton(
            onClick = onAddScript,
            modifier = Modifier.testTag("scripts_add_button"),
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = stringResource(R.string.scripts_editor_add_title),
                tint = colors.ink,
            )
        }
    }
}

/** Renders the update button of the scripts header. */
@Composable
private fun ScriptsUpdateButton(data: ScriptsScreenData, actions: ScriptsScreenActions) {
    val colors = LocalNoxColors.current
    val updateLabel =
        if (data.isUpdatingScripts) {
            stringResource(R.string.data_scripts_updating)
        } else {
            stringResource(R.string.data_scripts_update_button)
        }
    TextButton(
        onClick = actions.onUpdateAllScripts,
        enabled = !data.isUpdatingScripts,
        modifier = Modifier.testTag("scripts_update_button"),
    ) {
        Text(
            text = updateLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.accentLabel,
        )
    }
}

/** Renders the enable and update-interval rows of the scripts screen. */
@Composable
private fun ScriptsTopRows(data: ScriptsScreenData, actions: ScriptsScreenActions) {
    NoxRowItem(
        title = stringResource(R.string.data_scripts_enable_title),
        subtitle = stringResource(R.string.data_scripts_enable_subtitle),
        leadingIcon = Icons.Outlined.Code,
        showChevron = false,
        onClick = { actions.onToggleScriptsEnabled() },
        toggleChecked = data.settings.scriptsEnabled,
        content = {
            NoxToggleSwitch(
                checked = data.settings.scriptsEnabled,
                onCheckedChange = null,
            )
        },
        modifier = Modifier.testTag("scripts_master_toggle"),
    )
    ScriptsIntervalRow(data, actions)
}

/** Renders the update-interval row of the scripts screen. */
@Composable
private fun ScriptsIntervalRow(data: ScriptsScreenData, actions: ScriptsScreenActions) {
    val intervalRes = scriptsIntervalLabelRes(data.settings.scriptsUpdateInterval)
    val intervalLabel =
        if (intervalRes != null) {
            stringResource(intervalRes)
        } else {
            data.settings.scriptsUpdateInterval
        }
    NoxRowItem(
        title = stringResource(R.string.scripts_update_interval),
        value = intervalLabel,
        leadingIcon = Icons.Outlined.Refresh,
        onClick = actions.onCycleUpdateInterval,
        modifier = Modifier.testTag("scripts_interval_row"),
    )
}
