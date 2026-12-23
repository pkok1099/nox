package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import com.onlasdan.nox.data.local.UserScriptEntity
import com.onlasdan.nox.data.model.NoxSettings
import com.onlasdan.nox.data.model.WebDavSyncSettings
import com.onlasdan.nox.data.repository.FullBackupSelection
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.viewmodel.PendingBackupConfirmation
import java.text.SimpleDateFormat
import java.util.Date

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
    /**
     * The last blocked request of the current session, when any.
     */
    public val lastBlocked: AdBlockLastHit? = null,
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
    /**
     * Callback invoked when the filter update interval row is tapped.
     */
    public val onCycleFilterUpdateInterval: () -> Unit = {},
    /**
     * Callback invoked with the chosen destination uri for a configuration export.
     */
    public val onExportConfigUri: (Uri) -> Unit = { _ -> },
    /**
     * Callback invoked with the chosen source uri for a configuration import.
     */
    public val onImportConfigUri: (Uri) -> Unit = { _ -> },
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
    val configLaunchers = rememberAdBlockConfigLaunchers(actions.onExportConfigUri, actions.onImportConfigUri)

    AdBlockingContent(
        state = state,
        actions = actions,
        onShowAddSubDialog = { showAddSubDialog = true },
        onExportConfigClick = configLaunchers.onExport,
        onImportConfigClick = configLaunchers.onImport,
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
internal fun BlockerStatChip(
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
    onBack: () -> Unit = {},
    onToggleScriptsEnabled: () -> Unit = {},
    onCycleUpdateInterval: () -> Unit = {},
    onUpdateAllScripts: () -> Unit = {},
    onSaveScript: (UserScriptEntity) -> Unit = { _ -> },
    onToggleScript: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteScript: (Long) -> Unit = { _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    ScriptsScreenImpl(
        ScriptsScreenArgs(
            settings = settings,
            scripts = scripts,
            isUpdatingScripts = isUpdatingScripts,
            onBack = onBack,
            onToggleScriptsEnabled = onToggleScriptsEnabled,
            onCycleUpdateInterval = onCycleUpdateInterval,
            onUpdateAllScripts = onUpdateAllScripts,
            onSaveScript = onSaveScript,
            onToggleScript = onToggleScript,
            onDeleteScript = onDeleteScript,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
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
    onSaveWebDavConfig: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    onUploadSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    onDownloadSync: (WebDavSyncSettings, String) -> Unit = { _, _ -> },
    pendingBackupConfirmation: PendingBackupConfirmation? = null,
    onConfirmPendingBackupImport: () -> Unit = {},
    onDismissPendingBackupImport: () -> Unit = {},
    onRetryPendingBackupImport: () -> Unit = {},
    pendingLocalBackupConfirmation: PendingBackupConfirmation? = null,
    onConfirmLocalBackupRestore: () -> Unit = {},
    onDismissLocalBackupRestore: () -> Unit = {},
    onRetryLocalBackupRestore: () -> Unit = {},
    onExportFullDataUri: (Uri, FullBackupSelection) -> Unit = { _, _ -> },
    onImportFullDataUri: (Uri, FullBackupSelection) -> Unit = { _, _ -> },
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    WebDavSyncScreenImpl(
        WebDavSyncScreenArgs(
            settings = settings,
            isSyncing = isSyncing,
            onBack = onBack,
            onSaveWebDavConfig = onSaveWebDavConfig,
            onUploadSync = onUploadSync,
            onDownloadSync = onDownloadSync,
            pendingBackupConfirmation = pendingBackupConfirmation,
            onConfirmPendingBackupImport = onConfirmPendingBackupImport,
            onDismissPendingBackupImport = onDismissPendingBackupImport,
            onRetryPendingBackupImport = onRetryPendingBackupImport,
            pendingLocalBackupConfirmation = pendingLocalBackupConfirmation,
            onConfirmLocalBackupRestore = onConfirmLocalBackupRestore,
            onDismissLocalBackupRestore = onDismissLocalBackupRestore,
            onRetryLocalBackupRestore = onRetryLocalBackupRestore,
            onExportFullDataUri = onExportFullDataUri,
            onImportFullDataUri = onImportFullDataUri,
            inSheet = inSheet,
            onCloseSheet = onCloseSheet,
        ),
    )
}

@Composable
internal fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) {
        return stringResource(R.string.data_timestamp_never_updated)
    }
    val locale = LocalLocale.current.platformLocale
    return SimpleDateFormat("dd MMM HH:mm", locale).format(Date(ms))
}
