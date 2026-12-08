package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.PasswordCrypto
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.network.AdBlockerEngine
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxCheckboxRow
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.components.NoxToggleSwitch
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Grouped parameters for [AdBlockingScreen].
 */
public data class AdBlockingScreenState(
    /**
     * The settings of the adblockingscreenstate.
     */
    public val settings: NoxSettings = NoxSettings(),
    /**
     * The subscriptions of the adblockingscreenstate.
     */
    public val subscriptions: List<AdFilterSubscriptionEntity> = emptyList(),
    /**
     * The blocked session count of the adblockingscreenstate.
     */
    public val blockedSessionCount: Int = 0,
    /**
     * The active rule count of the adblockingscreenstate.
     */
    public val activeRuleCount: Int = 0,
    /**
     * Whether it is updating filters.
     */
    public val isUpdatingFilters: Boolean = false,
    /**
     * The active tab blocked count of the adblockingscreenstate.
     */
    public val activeTabBlockedCount: Int = 0,
    /**
     * The total ads blocked of the adblockingscreenstate.
     */
    public val totalAdsBlocked: Long = 0L,
    /**
     * The in sheet of the adblockingscreenstate.
     */
    public val inSheet: Boolean = false,
)

/**
 * Grouped parameters for [AdBlockingScreen].
 */
public data class AdBlockingScreenActions(
    /**
     * Callback invoked when back.
     */
    public val onBack: () -> Unit = {},
    /**
     * Callback invoked when toggle enabled.
     */
    public val onToggleEnabled: () -> Unit = {},
    /**
     * Callback invoked when toggle builtin.
     */
    public val onToggleBuiltin: () -> Unit = {},
    /**
     * Callback invoked when add custom filter.
     */
    public val onAddCustomFilter: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when remove custom filter.
     */
    public val onRemoveCustomFilter: (String) -> Unit = { _ -> },
    /**
     * Callback invoked when remove cosmetic selector.
     */
    public val onRemoveCosmeticSelector: (String, String) -> Unit = { _, _ -> },
    /**
     * Callback invoked when add subscription.
     */
    public val onAddSubscription: (String, String) -> Unit = { _, _ -> },
    /**
     * Callback invoked when toggle subscription.
     */
    public val onToggleSubscription: (Long, Boolean) -> Unit = { _, _ -> },
    /**
     * Callback invoked when delete subscription.
     */
    public val onDeleteSubscription: (Long) -> Unit = { _ -> },
    /**
     * Callback invoked when update all subscriptions.
     */
    public val onUpdateAllSubscriptions: () -> Unit = {},
    /**
     * Callback invoked when start mark as ad.
     */
    public val onStartMarkAsAd: () -> Unit = {},
    /**
     * Callback invoked when close sheet.
     */
    public val onCloseSheet: (() -> Unit)? = null,
)

/**
 * Displays the ad blocking screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun AdBlockingScreen(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    if (!state.inSheet) {
        BackHandler { actions.onBack() }
    }

    var showAddSubDialog by remember { mutableStateOf(false) }
    var subFields by remember { mutableStateOf(AdBlockingSubFields("", "")) }

    AdBlockingContent(
        state = state,
        actions = actions,
        onShowAddSubDialog = { showAddSubDialog = true },
    )

    if (showAddSubDialog) {
        AdBlockingAddSubscriptionDialog(
            input = AdBlockingSubDialogInput(subFields, { subFields = it }),
            onDismiss = { showAddSubDialog = false },
            onAddSubscription = actions.onAddSubscription,
        )
    }
}

@Composable
private fun BlockerStatChip(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.surface.takeIf { highlighted } ?: colors.background.copy(alpha = 0.65f)
    val borderColor = colors.accent.copy(alpha = 0.45f).takeIf { highlighted } ?: colors.hairline
    val valueColor = colors.accentLabel.takeIf { highlighted } ?: colors.ink
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        BlockerStatChipTexts(label = label, value = value, valueColor = valueColor)
    }
}

/** Renders the value and label of a blocker stat chip. */
@Composable
private fun BlockerStatChipTexts(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = valueColor,
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = LocalNoxColors.current.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Displays the scripts screen.
 */
@Composable
public fun ScriptsScreen(
    settings: NoxSettings,
    scripts: List<UserScriptEntity>,
    isUpdatingScripts: Boolean,
    onBack: () -> Unit,
    onToggleScriptsEnabled: () -> Unit,
    onCycleUpdateInterval: () -> Unit,
    onUpdateAllScripts: () -> Unit,
    onSaveScript: (UserScriptEntity) -> Unit,
    onToggleScript: (Long, Boolean) -> Unit,
    onDeleteScript: (Long) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ScriptsContent(
        data = ScriptsScreenData(settings, scripts, isUpdatingScripts),
        actions =
            ScriptsScreenActions(
                onToggleScriptsEnabled = onToggleScriptsEnabled,
                onCycleUpdateInterval = onCycleUpdateInterval,
                onUpdateAllScripts = onUpdateAllScripts,
                onSaveScript = onSaveScript,
                onToggleScript = onToggleScript,
                onDeleteScript = onDeleteScript,
            ),
        chrome = ScriptsScreenChrome(inSheet, onBack, onCloseSheet),
    )
}

/**
 * Displays the web dav sync screen.
 */
@Composable
public fun WebDavSyncScreen(
    settings: NoxSettings,
    isSyncing: Boolean,
    onBack: () -> Unit,
    onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    onUploadSync: (WebDavSyncSettings, String) -> Unit,
    onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    onExportFullDataUri: (Uri) -> Unit,
    onImportFullDataUri: (Uri) -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    WebDavSyncContent(
        cfg = settings.webDavSync,
        isSyncing = isSyncing,
        actions =
            WebDavSyncActions(
                onSaveWebDavConfig = onSaveWebDavConfig,
                onUploadSync = onUploadSync,
                onDownloadSync = onDownloadSync,
                onExportFullDataUri = onExportFullDataUri,
                onImportFullDataUri = onImportFullDataUri,
            ),
        chrome = WebDavSyncChrome(inSheet, onBack, onCloseSheet),
    )
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) {
        return "Belum diperbarui"
    }
    return SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ms))
}

/** Filter input state of the add-custom-filter row. */
private data class AdBlockingFilterInput(
    val rule: String,
    val onRuleChange: (String) -> Unit,
)

/** Add-subscription dialog field values. */
private data class AdBlockingSubFields(
    val name: String,
    val url: String,
)

/** Add-subscription dialog field values plus their change callback. */
private data class AdBlockingSubDialogInput(
    val fields: AdBlockingSubFields,
    val onFieldsChange: (AdBlockingSubFields) -> Unit,
)

/** One preset subscription chip state. */
private data class AdBlockingPreset(
    val name: String,
    val url: String,
    val alreadyAdded: Boolean,
    val isUpdatingFilters: Boolean,
)

/** Builds the outer modifier of the ad blocking screen. */
@Composable
private fun adBlockingOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Builds the centered scrollable content modifier of the ad blocking screen. */
@Composable
private fun ColumnScope.adBlockingContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp)

/** Renders the body of the ad blocking screen. */
@Composable
private fun AdBlockingContent(
    state: AdBlockingScreenState,
    actions: AdBlockingScreenActions,
    onShowAddSubDialog: () -> Unit,
) {
    var newFilterRule by remember { mutableStateOf("") }
    val filterInput = AdBlockingFilterInput(newFilterRule, { newFilterRule = it })
    Column(modifier = adBlockingOuterModifier(state.inSheet)) {
        AdBlockingHeader(state, actions)
        Column(modifier = adBlockingContentModifier(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdBlockingMasterCard(state, actions)
            AdBlockingBuiltinRow(state, actions)
            AdBlockingMarkAsAdRow(actions)
            Spacer(modifier = Modifier.height(4.dp))
            AdBlockingCustomFiltersSection(state, actions, filterInput)
            HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
            AdBlockingSubscriptionsHeader(state, onShowAddSubDialog)
            AdBlockingPresetFlowRow(state, actions)
            AdBlockingSubscriptionsList(state, actions)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Renders the header of the ad blocking screen. */
@Composable
private fun AdBlockingHeader(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    NoxAdaptiveHeader(
        inSheet = state.inSheet,
        title = "Ad blocking",
        onBack = actions.onBack,
        onCloseSheet = actions.onCloseSheet,
        trailing = {
            IconButton(
                onClick = actions.onUpdateAllSubscriptions,
                enabled = !state.isUpdatingFilters && state.subscriptions.isNotEmpty(),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Perbarui filter", tint = colors.ink)
            }
        },
    )
}

/** Renders the master toggle card of the ad blocking screen. */
@Composable
private fun AdBlockingMasterCard(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    val surfaceColor = colors.accentSoft.takeIf { state.settings.adBlockingEnabled } ?: colors.softSurface
    val borderColor = colors.accent.copy(alpha = 0.45f).takeIf { state.settings.adBlockingEnabled } ?: colors.hairline
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AdBlockingMasterHeader(state, actions)
            AdBlockingStatsRow(state)
        }
    }
}

/** Renders the icon, titles and toggle of the ad blocking master card. */
@Composable
private fun AdBlockingMasterHeader(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = colors.accentLabel.takeIf { state.settings.adBlockingEnabled } ?: colors.muted,
            modifier = Modifier.size(24.dp),
        )
        AdBlockingMasterTitles(state)
        NoxToggleSwitch(
            checked = state.settings.adBlockingEnabled,
            onCheckedChange = { actions.onToggleEnabled() },
            modifier = Modifier.testTag("adblock_master_toggle"),
        )
    }
}

/** Renders the title and subtitle of the ad blocking master card. */
@Composable
private fun RowScope.AdBlockingMasterTitles(state: AdBlockingScreenState) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text =
                stringResource(
                    R.string.blocker_active_title.takeIf { state.settings.adBlockingEnabled }
                        ?: R.string.blocker_inactive_title,
                ),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.blocker_interception_subtitle, state.activeRuleCount),
            fontSize = 12.sp,
            color = colors.muted,
        )
    }
}

/** Renders the tab, session and total stat chips of the ad blocking screen. */
@Composable
private fun AdBlockingStatsRow(state: AdBlockingScreenState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BlockerStatChip(
            label = stringResource(R.string.blocker_stat_tab),
            value = state.activeTabBlockedCount.toString(),
            highlighted = state.settings.adBlockingEnabled && state.activeTabBlockedCount > 0,
            modifier = Modifier.weight(1f),
        )
        BlockerStatChip(
            label = stringResource(R.string.blocker_stat_session),
            value = state.blockedSessionCount.toString(),
            highlighted = state.settings.adBlockingEnabled && state.blockedSessionCount > 0,
            modifier = Modifier.weight(1f),
        )
        AdBlockingTotalChip(state)
    }
}

/** Renders the total blocked count chip of the ad blocking screen. */
@Composable
private fun RowScope.AdBlockingTotalChip(state: AdBlockingScreenState) {
    BlockerStatChip(
        label = stringResource(R.string.blocker_stat_total),
        value = state.totalAdsBlocked.toString(),
        highlighted = false,
        modifier = Modifier.weight(1f),
    )
}

/** Renders the built-in filters row of the ad blocking screen. */
@Composable
private fun AdBlockingBuiltinRow(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    NoxRowItem(
        title = "Enable built-in filters",
        subtitle =
            "Blokir iklan & pelacak umum " +
                "(${AdBlockerEngine.BUILTIN_AD_HOSTS.size + AdBlockerEngine.BUILTIN_URL_PATTERNS.size} aturan)",
        leadingIcon = Icons.Outlined.Block,
        showChevron = false,
        trailing = {
            NoxToggleSwitch(
                checked = state.settings.adBlockBuiltinFilters,
                onCheckedChange = { actions.onToggleBuiltin() },
                modifier = Modifier.testTag("adblock_builtin_toggle"),
            )
        },
    )
}

/** Renders the mark-the-ad row of the ad blocking screen. */
@Composable
private fun AdBlockingMarkAsAdRow(actions: AdBlockingScreenActions) {
    NoxRowItem(
        title = "Mark as ad (pilih elemen di halaman)",
        subtitle = "Ketuk langsung elemen iklan pada tab aktif untuk menyembunyikannya",
        leadingIcon = Icons.Outlined.Edit,
        onClick = actions.onStartMarkAsAd,
        modifier = Modifier.testTag("adblock_mark_as_ad_row"),
    )
}

/** Renders the add-custom-filter row of the ad blocking screen. */
@Composable
private fun AdBlockingAddRuleRow(filterInput: AdBlockingFilterInput, actions: AdBlockingScreenActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AdBlockingRuleInput(filterInput)
        AdBlockingAddRuleButton(filterInput, actions)
    }
}

/** Renders the custom-filter input of the ad blocking screen. */
@Composable
private fun RowScope.AdBlockingRuleInput(filterInput: AdBlockingFilterInput) {
    val colors = LocalNoxColors.current
    OutlinedTextField(
        value = filterInput.rule,
        onValueChange = filterInput.onRuleChange,
        placeholder = { Text(stringResource(R.string.adblock_rule_placeholder), fontSize = 12.sp) },
        singleLine = true,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = colors.ink),
        modifier = Modifier.weight(1f).testTag("adblock_custom_rule_input"),
    )
}

/** Renders the add-custom-filter button of the ad blocking screen. */
@Composable
private fun AdBlockingAddRuleButton(filterInput: AdBlockingFilterInput, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
    Button(
        onClick = {
            if (filterInput.rule.isNotBlank()) {
                actions.onAddCustomFilter(filterInput.rule.trim())
                filterInput.onRuleChange("")
            }
        },
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.height(48.dp).testTag("adblock_add_rule_button"),
    ) {
        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.adblock_add_rule))
    }
}

/** Renders the custom filters section of the ad blocking screen. */
@Composable
private fun AdBlockingCustomFiltersSection(
    state: AdBlockingScreenState,
    actions: AdBlockingScreenActions,
    filterInput: AdBlockingFilterInput,
) {
    val colors = LocalNoxColors.current
    Text(
        text = "Custom filters & marked ads",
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
private fun customFilterRowModifier(): Modifier {
    val colors = LocalNoxColors.current
    return Modifier
        .fillMaxWidth()
        .background(colors.softSurface, RoundedCornerShape(4.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp)
}

/** Renders one custom filter row. */
@Composable
private fun AdBlockingCustomFilterRow(rule: String, onRemove: (String) -> Unit) {
    val colors = LocalNoxColors.current
    Row(
        modifier = customFilterRowModifier(),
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
        DeleteIconButton(description = "Hapus filter") { onRemove(rule) }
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
        modifier = customFilterRowModifier(),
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
        DeleteIconButton(description = "Hapus marked ad") { onRemove(domain, selector) }
    }
}

/** Renders a 44dp delete icon button. */
@Composable
private fun DeleteIconButton(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = description,
            tint = LocalNoxColors.current.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Renders the subscriptions header of the ad blocking screen. */
@Composable
private fun AdBlockingSubscriptionsHeader(state: AdBlockingScreenState, onShowAddSubDialog: () -> Unit) {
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
            text = "Filter subscriptions (Adblock Plus)",
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onShowAddSubDialog,
            modifier = Modifier.testTag("adblock_add_subscription_button"),
        ) {
            Text("+ Tambah URL", color = colors.accentLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Renders the filter-updating text of the subscriptions header when updating. */
@Composable
private fun AdBlockingUpdatingText(state: AdBlockingScreenState, colors: NoxColors) {
    if (state.isUpdatingFilters) {
        Text(
            text = "Mengunduh daftar filter…",
            fontSize = 12.sp,
            color = colors.accentLabel,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** Renders the preset subscription chips of the ad blocking screen. */
@Composable
private fun AdBlockingPresetFlowRow(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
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
    Text(
        text = "✓ ${preset.name}".takeIf { preset.alreadyAdded } ?: "+ ${preset.name}",
        fontSize = 12.sp,
        color = textColor,
        modifier =
            Modifier
                .fillMaxHeight()
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = 12.dp),
    )
}

/** Renders the subscription cards of the ad blocking screen. */
@Composable
private fun AdBlockingSubscriptionsList(state: AdBlockingScreenState, actions: AdBlockingScreenActions) {
    state.subscriptions.forEach { sub ->
        AdBlockingSubscriptionCard(sub, actions)
    }
}

/** Renders one filter subscription card. */
@Composable
private fun AdBlockingSubscriptionCard(sub: AdFilterSubscriptionEntity, actions: AdBlockingScreenActions) {
    val colors = LocalNoxColors.current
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
private fun AdBlockingAddSubscriptionDialog(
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

/** Data of the scripts screen. */
private data class ScriptsScreenData(
    val settings: NoxSettings,
    val scripts: List<UserScriptEntity>,
    val isUpdatingScripts: Boolean,
)

/** Callbacks of the scripts screen. */
private data class ScriptsScreenActions(
    val onToggleScriptsEnabled: () -> Unit,
    val onCycleUpdateInterval: () -> Unit,
    val onUpdateAllScripts: () -> Unit,
    val onSaveScript: (UserScriptEntity) -> Unit,
    val onToggleScript: (Long, Boolean) -> Unit,
    val onDeleteScript: (Long) -> Unit,
)

/** Sheet chrome of the scripts screen. */
private data class ScriptsScreenChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Callbacks of one userscript card. */
private data class ScriptCardActions(
    val onToggleScript: (Boolean) -> Unit,
    val onDeleteScript: () -> Unit,
    val onEditScript: () -> Unit,
)

/** Editor field values of the script editor dialog. */
private data class ScriptEditorFields(
    val name: String,
    val match: String,
    val sourceUrl: String,
    val code: String,
    val editingScript: UserScriptEntity?,
)

/** Editor state of the scripts screen. */
private class ScriptEditorState {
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
private fun scriptsOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Builds the centered scrollable content modifier of the scripts screen. */
@Composable
private fun ColumnScope.scriptsContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)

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
    ScriptsColumn(data, actions, chrome, editor)
    if (editor.isEditorOpen) {
        ScriptEditorDialog(editor.editingScript, { editor.closeEditor() }, actions.onSaveScript)
    }
}

/** Renders the column of the scripts screen. */
@Composable
private fun ScriptsColumn(
    data: ScriptsScreenData,
    actions: ScriptsScreenActions,
    chrome: ScriptsScreenChrome,
    editor: ScriptEditorState,
) {
    Column(modifier = scriptsOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = "Scripts",
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
            trailing = {
                ScriptsHeaderTrailing(data, actions) { editor.openEditor(null) }
            },
        )
        Column(modifier = scriptsContentModifier(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScriptsTopRows(data, actions)
            Spacer(modifier = Modifier.height(8.dp))
            ScriptsListSection(data.scripts, actions) { editor.openEditor(it) }
            Spacer(modifier = Modifier.height(24.dp))
        }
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
        TextButton(
            onClick = actions.onUpdateAllScripts,
            enabled = !data.isUpdatingScripts,
            modifier = Modifier.testTag("scripts_update_button"),
        ) {
            Text(
                text = "…".takeIf { data.isUpdatingScripts } ?: "UPDATE",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentLabel,
            )
        }
        IconButton(
            onClick = onAddScript,
            modifier = Modifier.testTag("scripts_add_button"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Tambah userscript", tint = colors.ink)
        }
    }
}

/** Renders the enable and update-interval rows of the scripts screen. */
@Composable
private fun ScriptsTopRows(data: ScriptsScreenData, actions: ScriptsScreenActions) {
    NoxRowItem(
        title = "Enable scripts",
        subtitle = "Jalankan userscript JavaScript yang cocok di setiap halaman",
        leadingIcon = Icons.Outlined.Code,
        showChevron = false,
        trailing = {
            NoxToggleSwitch(
                checked = data.settings.scriptsEnabled,
                onCheckedChange = { actions.onToggleScriptsEnabled() },
                modifier = Modifier.testTag("scripts_master_toggle"),
            )
        },
    )
    NoxRowItem(
        title = stringResource(R.string.scripts_update_interval),
        value = data.settings.scriptsUpdateInterval,
        leadingIcon = Icons.Outlined.Refresh,
        onClick = actions.onCycleUpdateInterval,
        modifier = Modifier.testTag("scripts_interval_row"),
    )
}

/** Renders the script list of the scripts screen, or an empty state when there is none. */
@Composable
private fun ScriptsListSection(
    scripts: List<UserScriptEntity>,
    actions: ScriptsScreenActions,
    onEditScript: (UserScriptEntity) -> Unit,
) {
    if (scripts.isEmpty()) {
        ScriptsEmptyState()
    } else {
        scripts.forEach { script ->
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
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = colors.softSurface,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.clickable { actions.onEditScript() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScriptCardTexts(script)
            NoxToggleSwitch(
                checked = script.enabled,
                onCheckedChange = actions.onToggleScript,
            )
            DeleteIconButton(description = "Hapus script", onClick = actions.onDeleteScript)
        }
    }
}

/** Renders the name and match pattern of a userscript card. */
@Composable
private fun RowScope.ScriptCardTexts(script: UserScriptEntity) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.weight(1f)) {
        Text(
            script.name,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = colors.ink,
        )
        Text(
            text = "@match ${script.matchPattern}",
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            color = colors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Returns the title resource of the script editor dialog. */
private fun scriptEditorTitleRes(editingScript: UserScriptEntity?): Int =
    R.string.scripts_editor_add_title.takeIf { editingScript == null }
        ?: R.string.scripts_editor_edit_title

/** Renders the script editor dialog. */
@Composable
private fun ScriptEditorDialog(
    editingScript: UserScriptEntity?,
    onDismiss: () -> Unit,
    onSaveScript: (UserScriptEntity) -> Unit,
) {
    var fields by remember(editingScript) {
        mutableStateOf(
            ScriptEditorFields(
                name = editingScript?.name.orEmpty(),
                match = editingScript?.matchPattern ?: "*://*/*",
                sourceUrl = editingScript?.sourceUrl.orEmpty(),
                code = editingScript?.code.orEmpty(),
                editingScript = editingScript,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(scriptEditorTitleRes(editingScript))) },
        text = { ScriptEditorDialogFields(fields) { fields = it } },
        confirmButton = { ScriptEditorConfirmButton(fields, onSaveScript, onDismiss) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Renders the fields of the script editor dialog. */
@Composable
private fun ScriptEditorDialogFields(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScriptNameField(fields, onFieldsChange)
        ScriptMatchField(fields, onFieldsChange)
        ScriptSourceUrlField(fields, onFieldsChange)
        ScriptCodeField(fields, onFieldsChange)
    }
}

/** Renders the name field of the script editor dialog. */
@Composable
private fun ScriptNameField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.name,
        onValueChange = { onFieldsChange(fields.copy(name = it)) },
        label = { Text(stringResource(R.string.scripts_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the match pattern field of the script editor dialog. */
@Composable
private fun ScriptMatchField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.match,
        onValueChange = { onFieldsChange(fields.copy(match = it)) },
        label = { Text(stringResource(R.string.scripts_match_label)) },
        placeholder = { Text("*://*.example.com/*") },
        singleLine = true,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the source URL field of the script editor dialog. */
@Composable
private fun ScriptSourceUrlField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.sourceUrl,
        onValueChange = { onFieldsChange(fields.copy(sourceUrl = it)) },
        label = { Text(stringResource(R.string.scripts_source_url_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the code field of the script editor dialog. */
@Composable
private fun ScriptCodeField(fields: ScriptEditorFields, onFieldsChange: (ScriptEditorFields) -> Unit) {
    OutlinedTextField(
        value = fields.code,
        onValueChange = { onFieldsChange(fields.copy(code = it)) },
        label = { Text(stringResource(R.string.scripts_code_label)) },
        minLines = 5,
        maxLines = 10,
        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the save button of the script editor dialog. */
@Composable
private fun ScriptEditorConfirmButton(
    fields: ScriptEditorFields,
    onSaveScript: (UserScriptEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val canSave = fields.name.isNotBlank() && (fields.code.isNotBlank() || fields.sourceUrl.startsWith("http"))
    TextButton(
        onClick = {
            if (canSave) {
                onSaveScript(
                    UserScriptEntity(
                        id = fields.editingScript?.id ?: 0L,
                        name = fields.name.trim(),
                        matchPattern = fields.match.trim().ifBlank { "*://*/*" },
                        code = fields.code,
                        sourceUrl = fields.sourceUrl.trim(),
                        enabled = fields.editingScript?.enabled ?: true,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                onDismiss()
            }
        },
    ) { Text(stringResource(R.string.action_save)) }
}

/** Callbacks of the WebDAV sync screen. */
private data class WebDavSyncActions(
    val onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit,
    val onUploadSync: (WebDavSyncSettings, String) -> Unit,
    val onDownloadSync: (WebDavSyncSettings, String) -> Unit,
    val onExportFullDataUri: (Uri) -> Unit,
    val onImportFullDataUri: (Uri) -> Unit,
)

/** Sheet chrome of the WebDAV sync screen. */
private data class WebDavSyncChrome(
    val inSheet: Boolean,
    val onBack: () -> Unit,
    val onCloseSheet: (() -> Unit)?,
)

/** Mutable credential states of the WebDAV form. */
private data class WebDavCredentialsStates(
    val serverUrl: MutableState<String>,
    val username: MutableState<String>,
    val plainPassword: MutableState<String>,
    val showPassword: MutableState<Boolean>,
)

/** Mutable sync-flag states of the WebDAV form. */
private data class WebDavFlagStates(
    val autoSync: MutableState<Boolean>,
    val syncFavorites: MutableState<Boolean>,
    val syncBookmarks: MutableState<Boolean>,
    val syncSettings: MutableState<Boolean>,
)

/** Mutable form state of the WebDAV sync screen. */
private class WebDavForm(
    val credentials: WebDavCredentialsStates,
    val flags: WebDavFlagStates,
) {
    /** Builds the draft settings from the current form values. */
    fun currentDraft(cfg: WebDavSyncSettings): WebDavSyncSettings =
        cfg.copy(
            serverUrl = credentials.serverUrl.value.trim(),
            username = credentials.username.value.trim(),
            autoSync = flags.autoSync.value,
            syncFavorites = flags.syncFavorites.value,
            syncBookmarks = flags.syncBookmarks.value,
            syncSettings = flags.syncSettings.value,
        )
}

/** Launchers of the WebDAV backup section. */
private data class WebDavLaunchers(
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
)

/** Operation context of the WebDAV form sections. */
private data class WebDavSyncOps(
    val cfg: WebDavSyncSettings,
    val isSyncing: Boolean,
    val actions: WebDavSyncActions,
    val exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    val importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
)

/** Creates and remembers the WebDAV form state, resetting fields when their setting changes. */
@Composable
private fun rememberWebDavForm(cfg: WebDavSyncSettings): WebDavForm {
    val credentials =
        WebDavCredentialsStates(
            serverUrl = remember(cfg.serverUrl) { mutableStateOf(cfg.serverUrl) },
            username = remember(cfg.username) { mutableStateOf(cfg.username) },
            plainPassword =
                remember(cfg.encryptedPassword) {
                    mutableStateOf(PasswordCrypto.decrypt(cfg.encryptedPassword))
                },
            showPassword = remember { mutableStateOf(false) },
        )
    val flags =
        WebDavFlagStates(
            autoSync = remember(cfg.autoSync) { mutableStateOf(cfg.autoSync) },
            syncFavorites = remember(cfg.syncFavorites) { mutableStateOf(cfg.syncFavorites) },
            syncBookmarks = remember(cfg.syncBookmarks) { mutableStateOf(cfg.syncBookmarks) },
            syncSettings = remember(cfg.syncSettings) { mutableStateOf(cfg.syncSettings) },
        )
    return WebDavForm(credentials, flags)
}

/** Creates and remembers the WebDAV backup launchers. */
@Composable
private fun rememberWebDavLaunchers(
    onExportFullDataUri: (Uri) -> Unit,
    onImportFullDataUri: (Uri) -> Unit,
): WebDavLaunchers {
    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportFullDataUri(uri)
            }
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onImportFullDataUri(uri)
            }
        }
    return WebDavLaunchers(exportLauncher, importLauncher)
}

/** Builds the outer modifier of the WebDAV sync screen. */
@Composable
private fun webDavOuterModifier(inSheet: Boolean): Modifier {
    val colors = LocalNoxColors.current
    return if (inSheet) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    }
}

/** Builds the centered scrollable content modifier of the WebDAV sync screen. */
@Composable
private fun ColumnScope.webDavContentModifier(): Modifier =
    Modifier
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp)

/** Renders the body of the WebDAV sync screen. */
@Composable
private fun WebDavSyncContent(
    cfg: WebDavSyncSettings,
    isSyncing: Boolean,
    actions: WebDavSyncActions,
    chrome: WebDavSyncChrome,
) {
    if (!chrome.inSheet) {
        BackHandler { chrome.onBack() }
    }
    val form = rememberWebDavForm(cfg)
    val launchers = rememberWebDavLaunchers(actions.onExportFullDataUri, actions.onImportFullDataUri)
    val ops =
        WebDavSyncOps(
            cfg = cfg,
            isSyncing = isSyncing,
            actions = actions,
            exportLauncher = launchers.exportLauncher,
            importLauncher = launchers.importLauncher,
        )
    Column(modifier = webDavOuterModifier(chrome.inSheet)) {
        WebDavSyncHeader(chrome)
        WebDavSyncColumn(form, ops)
    }
}

/** The content column of the WebDAV sync screen. */
@Composable
private fun ColumnScope.WebDavSyncColumn(form: WebDavForm, ops: WebDavSyncOps) {
    Column(modifier = webDavContentModifier(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WebDavFormFields(form)
        WebDavFormActions(form, ops)
        HorizontalDivider(color = LocalNoxColors.current.divider, modifier = Modifier.padding(vertical = 8.dp))
        WebDavBackupSection(ops)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** Renders the header of the WebDAV sync screen. */
@Composable
private fun WebDavSyncHeader(chrome: WebDavSyncChrome) {
    NoxAdaptiveHeader(
        inSheet = chrome.inSheet,
        title = "Sync & Backup",
        onBack = chrome.onBack,
        onCloseSheet = chrome.onCloseSheet,
    )
}

/** Renders the WebDAV server fields and sync options. */
@Composable
private fun WebDavFormFields(form: WebDavForm) {
    Text(
        text = "WebDAV Sync",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = LocalNoxColors.current.ink,
    )
    WebDavServerUrlField(form)
    WebDavUsernameField(form)
    WebDavPasswordField(form)
    WebDavAutoSyncRow(form)
    WebDavSyncCheckboxes(form)
}

/** Renders the sync-content checkboxes of the WebDAV form. */
@Composable
private fun WebDavSyncCheckboxes(form: WebDavForm) {
    NoxCheckboxRow(
        label = "Favorites",
        checked = form.flags.syncFavorites.value,
        onToggle = { form.flags.syncFavorites.value = !form.flags.syncFavorites.value },
    )
    NoxCheckboxRow(
        label = "Bookmarks",
        checked = form.flags.syncBookmarks.value,
        onToggle = { form.flags.syncBookmarks.value = !form.flags.syncBookmarks.value },
    )
    NoxCheckboxRow(
        label = "Settings",
        checked = form.flags.syncSettings.value,
        onToggle = { form.flags.syncSettings.value = !form.flags.syncSettings.value },
    )
}

/** Renders the WebDAV server URL field. */
@Composable
private fun WebDavServerUrlField(form: WebDavForm) {
    OutlinedTextField(
        value = form.credentials.serverUrl.value,
        onValueChange = { form.credentials.serverUrl.value = it },
        label = { Text("Server URL WebDAV") },
        placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/Nox") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("webdav_url_input"),
    )
}

/** Renders the WebDAV username field. */
@Composable
private fun WebDavUsernameField(form: WebDavForm) {
    OutlinedTextField(
        value = form.credentials.username.value,
        onValueChange = { form.credentials.username.value = it },
        label = { Text("Username") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the WebDAV password field. */
@Composable
private fun WebDavPasswordField(form: WebDavForm) {
    OutlinedTextField(
        value = form.credentials.plainPassword.value,
        onValueChange = { form.credentials.plainPassword.value = it },
        label = { Text("Password / App token") },
        singleLine = true,
        visualTransformation =
            VisualTransformation.None.takeIf { form.credentials.showPassword.value } ?: PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { form.credentials.showPassword.value = !form.credentials.showPassword.value }) {
                Icon(
                    imageVector =
                        Icons.Outlined.VisibilityOff.takeIf { form.credentials.showPassword.value }
                            ?: Icons.Outlined.Visibility,
                    contentDescription = "Tampilkan password",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Renders the auto-sync row of the WebDAV form. */
@Composable
private fun WebDavAutoSyncRow(form: WebDavForm) {
    NoxRowItem(
        title = "Auto sync",
        subtitle = "Sinkronkan otomatis saat konfigurasi WebDAV terisi",
        showChevron = false,
        trailing = {
            NoxToggleSwitch(checked = form.flags.autoSync.value, onCheckedChange = { form.flags.autoSync.value = it })
        },
    )
}

/** Renders the status, sync buttons and save button of the WebDAV form. */
@Composable
private fun ColumnScope.WebDavFormActions(form: WebDavForm, ops: WebDavSyncOps) {
    WebDavStatusText(ops.cfg)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WebDavUploadButton(form, ops)
        WebDavDownloadButton(form, ops)
    }
    TextButton(
        onClick = {
            ops.actions.onSaveWebDavConfig(form.currentDraft(ops.cfg), form.credentials.plainPassword.value)
        },
        modifier = Modifier.align(Alignment.End),
    ) {
        Text("Simpan pengaturan WebDAV", color = LocalNoxColors.current.accentLabel)
    }
}

/** Renders the last-sync status text of the WebDAV form. */
@Composable
private fun WebDavStatusText(cfg: WebDavSyncSettings) {
    val colors = LocalNoxColors.current
    val syncTime = " · ${formatTimestamp(cfg.lastSyncAt)}".takeIf { cfg.lastSyncAt > 0L } ?: ""
    Text(
        text = "Status: ${cfg.lastSyncStatus}$syncTime",
        fontSize = 12.sp,
        color = colors.muted,
    )
}

/** Renders the WebDAV upload button. */
@Composable
private fun RowScope.WebDavUploadButton(form: WebDavForm, ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    Button(
        onClick = { ops.actions.onUploadSync(form.currentDraft(ops.cfg), form.credentials.plainPassword.value) },
        enabled =
            !ops.isSyncing &&
                form.credentials.serverUrl.value
                    .trim()
                    .startsWith("http"),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = colors.accentDeep,
                contentColor = Color.White,
            ),
        modifier = Modifier.weight(1f).height(48.dp).testTag("webdav_upload_button"),
    ) {
        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        WebDavUploadButtonLabel(ops.isSyncing)
    }
}

/** The label of the WebDAV upload button. */
@Composable
private fun WebDavUploadButtonLabel(isSyncing: Boolean) {
    Text(
        text = if (isSyncing) "Sync…" else "Unggah",
    )
}

/** Renders the WebDAV download button. */
@Composable
private fun RowScope.WebDavDownloadButton(form: WebDavForm, ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    OutlinedButton(
        onClick = { ops.actions.onDownloadSync(form.currentDraft(ops.cfg), form.credentials.plainPassword.value) },
        enabled =
            !ops.isSyncing &&
                form.credentials.serverUrl.value
                    .trim()
                    .startsWith("http"),
        modifier = Modifier.weight(1f).height(48.dp).testTag("webdav_download_button"),
    ) {
        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Unduh")
    }
}

/** Renders the local backup and restore section of the WebDAV screen. */
@Composable
private fun WebDavBackupSection(ops: WebDavSyncOps) {
    val colors = LocalNoxColors.current
    Text(
        text = "Backup & Restore Lokal",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.ink,
    )
    Text(
        text = "Mencakup bookmarks, favorites, settings, userscripts, dan ad filters dalam satu file JSON.",
        fontSize = 12.sp,
        color = colors.muted,
    )
    WebDavExportRow(ops)
    WebDavImportRow(ops)
}

/** Renders the export backup row of the WebDAV screen. */
@Composable
private fun WebDavExportRow(ops: WebDavSyncOps) {
    NoxRowItem(
        title = "Export data",
        subtitle = "Simpan bookmarks, settings, scripts, ad filters",
        leadingIcon = Icons.Outlined.Upload,
        onClick = { ops.exportLauncher.launch("nox-backup.json") },
        modifier = Modifier.testTag("export_full_data_row"),
    )
}

/** Renders the import backup row of the WebDAV screen. */
@Composable
private fun WebDavImportRow(ops: WebDavSyncOps) {
    NoxRowItem(
        title = "Import data",
        subtitle = "Pulihkan dari file backup JSON Nox",
        leadingIcon = Icons.Outlined.Download,
        onClick = { ops.importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        modifier = Modifier.testTag("import_full_data_row"),
    )
}
