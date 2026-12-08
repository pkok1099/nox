package com.onlasdan.nox.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.state.NoxSheet
import com.onlasdan.nox.ui.theme.LocalNoxColors

/**
 * Content of the user agent picker sheet.
 */
@Composable
internal fun UserAgentPickerContent(sheet: NoxSheet.UserAgentPicker, userAgent: SheetUserAgentCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = userAgent.onPickUserAgent)
    NoxRowItem(title = "Tambah user-agent kustom…", onClick = userAgent.onOpenCustomUserAgent)
}

/**
 * Content of the custom user agent input sheet.
 */
@Composable
internal fun CustomUserAgentInputContent(userAgent: SheetUserAgentCallbacks) {
    var input by remember { mutableStateOf("") }
    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        placeholder = { Text("Mozilla/5.0 …", color = LocalNoxColors.current.muted) },
        singleLine = true,
        colors = sheetTextFieldColors(),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("custom_ua_input"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(
        onClick = { userAgent.onSaveCustomUserAgent(input) },
        label = stringResource(R.string.action_save),
        fillWidth = true,
    )
}

/**
 * Content of the search engine picker sheet.
 */
@Composable
internal fun SearchEnginePickerContent(sheet: NoxSheet.SearchEnginePicker, searchEngine: SheetSearchEngineCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = searchEngine.onPickSearchEngine)
    NoxRowItem(
        title = stringResource(R.string.search_engine_add_custom),
        onClick = searchEngine.onOpenCustomSearchEngine,
    )
}

/**
 * Content of the custom search engine input sheet.
 */
@Composable
internal fun CustomSearchEngineInputContent(inputs: SheetInputCallbacks) {
    var name by remember { mutableStateOf("") }
    var urlTemplate by remember { mutableStateOf("https://www.ecosia.org/search?q=%s") }
    var shortcut by remember { mutableStateOf("") }
    val nameLabel = stringResource(R.string.search_engine_name_label)
    val urlLabel = stringResource(R.string.search_engine_url_label)
    val shortcutLabel = stringResource(R.string.search_engine_shortcut_label)
    val onSave = { inputs.onSaveCustomSearchEngine(name, urlTemplate, shortcut) }
    SheetTextField(value = name, onValueChange = { name = it }, label = nameLabel)
    Spacer(modifier = Modifier.height(8.dp))
    SheetTextField(value = urlTemplate, onValueChange = { urlTemplate = it }, label = urlLabel)
    Spacer(modifier = Modifier.height(8.dp))
    SheetTextField(value = shortcut, onValueChange = { shortcut = it }, label = shortcutLabel)
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(onClick = onSave, label = stringResource(R.string.action_save), fillWidth = true)
}

/**
 * Content of the homepage picker sheet.
 */
@Composable
internal fun HomepagePickerContent(sheet: NoxSheet.HomepagePicker, inputs: SheetInputCallbacks) {
    OptionPickerRows(options = sheet.options, current = sheet.current, onPick = inputs.onPickHomepage)
}

/**
 * Content of the custom homepage url input sheet.
 */
@Composable
internal fun CustomHomepageUrlInputContent(sheet: NoxSheet.CustomHomepageUrlInput, inputs: SheetInputCallbacks) {
    var url by remember(sheet.currentUrl) { mutableStateOf(sheet.currentUrl) }
    SheetTextField(
        value = url,
        onValueChange = { url = it },
        label = stringResource(R.string.homepage_url_label),
    )
    Spacer(modifier = Modifier.height(12.dp))
    SheetPrimaryButton(
        onClick = { inputs.onSaveCustomHomepageUrl(url) },
        label = stringResource(R.string.action_save),
        fillWidth = true,
    )
}

/**
 * Content of the download manager picker sheet.
 */
@Composable
internal fun DownloadManagerPickerContent(sheet: NoxSheet.DownloadManagerPicker, options: SheetOptionCallbacks) {
    OptionPickerRows(
        options = listOf("Bawaan", "Sistem", "1DM"),
        current = sheet.current,
        onPick = options.onPickDownloadManager,
    )
}

/**
 * Handles a picked custom download folder: keeps its permission and stores it.
 */
private fun handleDownloadFolderPicked(
    uri: Uri?,
    context: Context,
    ext: ExtendedFeaturesBundle,
) {
    if (uri != null) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (_: Throwable) {
        }
        ext.actions.onSelectCustomDownloadFolder(uri)
    }
}

/**
 * Content of the download location picker sheet.
 */
@Composable
internal fun DownloadLocationContent(sheet: NoxSheet.DownloadLocationPicker, options: SheetOptionCallbacks) {
    val context = LocalContext.current
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    val folderPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
        ) { uri ->
            handleDownloadFolderPicked(uri = uri, context = context, ext = ext)
        }
    val defaultLocationLabel = stringResource(R.string.download_location_default)
    PickerRow(
        label = defaultLocationLabel,
        selected = sheet.current == defaultLocationLabel,
        onClick = { options.onPickDownloadLocation(defaultLocationLabel) },
    )
    PickerRow(
        label = stringResource(R.string.download_location_choose_folder),
        selected = sheet.current != defaultLocationLabel,
        onClick = { folderPicker.launch(null) },
    )
}
