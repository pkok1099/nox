package com.onlasdan.nox.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Displays the ad blocking screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun AdBlockingScreen(
    settings: NoxSettings,
    subscriptions: List<AdFilterSubscriptionEntity>,
    blockedSessionCount: Int,
    activeRuleCount: Int,
    isUpdatingFilters: Boolean,
    activeTabBlockedCount: Int = 0,
    totalAdsBlocked: Long = 0L,
    onBack: () -> Unit,
    onToggleEnabled: () -> Unit,
    onToggleBuiltin: () -> Unit,
    onAddCustomFilter: (String) -> Unit,
    onRemoveCustomFilter: (String) -> Unit,
    onRemoveCosmeticSelector: (String, String) -> Unit,
    onAddSubscription: (String, String) -> Unit,
    onToggleSubscription: (Long, Boolean) -> Unit,
    onDeleteSubscription: (Long) -> Unit,
    onUpdateAllSubscriptions: () -> Unit,
    onStartMarkAsAd: () -> Unit,
    inSheet: Boolean = false,
    onCloseSheet: (() -> Unit)? = null,
) {
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var newFilterRule by remember { mutableStateOf("") }
    var showAddSubDialog by remember { mutableStateOf(false) }
    var subName by remember { mutableStateOf("") }
    var subUrl by remember { mutableStateOf("") }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Ad blocking",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = {
                IconButton(
                    onClick = onUpdateAllSubscriptions,
                    enabled = !isUpdatingFilters && subscriptions.isNotEmpty(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Perbarui filter", tint = colors.ink)
                }
            },
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color =
                    if (settings.adBlockingEnabled) {
                        colors.accentSoft
                    } else {
                        colors.softSurface
                    },
                border =
                    BorderStroke(
                        1.dp,
                        if (settings.adBlockingEnabled) {
                            colors.accent.copy(alpha = 0.45f)
                        } else {
                            colors.hairline
                        },
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint =
                                if (settings.adBlockingEnabled) {
                                    colors.accentLabel
                                } else {
                                    colors.muted
                                },
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text =
                                    stringResource(
                                        if (settings.adBlockingEnabled) {
                                            R.string.blocker_active_title
                                        } else {
                                            R.string.blocker_inactive_title
                                        },
                                    ),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.ink,
                            )
                            Text(
                                text = stringResource(R.string.blocker_interception_subtitle, activeRuleCount),
                                fontSize = 12.sp,
                                color = colors.muted,
                            )
                        }
                        NoxToggleSwitch(
                            checked = settings.adBlockingEnabled,
                            onCheckedChange = { onToggleEnabled() },
                            modifier = Modifier.testTag("adblock_master_toggle"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BlockerStatChip(
                            label = stringResource(R.string.blocker_stat_tab),
                            value = activeTabBlockedCount.toString(),
                            highlighted = settings.adBlockingEnabled && activeTabBlockedCount > 0,
                            modifier = Modifier.weight(1f),
                        )
                        BlockerStatChip(
                            label = stringResource(R.string.blocker_stat_session),
                            value = blockedSessionCount.toString(),
                            highlighted = settings.adBlockingEnabled && blockedSessionCount > 0,
                            modifier = Modifier.weight(1f),
                        )
                        BlockerStatChip(
                            label = stringResource(R.string.blocker_stat_total),
                            value = totalAdsBlocked.toString(),
                            highlighted = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            NoxRowItem(
                title = "Enable built-in filters",
                subtitle =
                    "Blokir iklan & pelacak umum " +
                        "(${AdBlockerEngine.BUILTIN_AD_HOSTS.size + AdBlockerEngine.BUILTIN_URL_PATTERNS.size} aturan)",
                leadingIcon = Icons.Outlined.Block,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.adBlockBuiltinFilters,
                        onCheckedChange = { onToggleBuiltin() },
                        modifier = Modifier.testTag("adblock_builtin_toggle"),
                    )
                },
            )

            NoxRowItem(
                title = "Mark as ad (pilih elemen di halaman)",
                subtitle = "Ketuk langsung elemen iklan pada tab aktif untuk menyembunyikannya",
                leadingIcon = Icons.Outlined.Edit,
                onClick = onStartMarkAsAd,
                modifier = Modifier.testTag("adblock_mark_as_ad_row"),
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Custom filters & marked ads",
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newFilterRule,
                    onValueChange = { newFilterRule = it },
                    placeholder = { Text(stringResource(R.string.adblock_rule_placeholder), fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = colors.ink),
                    modifier =
                        Modifier
                            .weight(1f)
                            .testTag("adblock_custom_rule_input"),
                )
                Button(
                    onClick = {
                        if (newFilterRule.isNotBlank()) {
                            onAddCustomFilter(newFilterRule.trim())
                            newFilterRule = ""
                        }
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accentDeep,
                            contentColor = Color.White,
                        ),
                    modifier =
                        Modifier
                            .height(48.dp)
                            .testTag("adblock_add_rule_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.adblock_add_rule))
                }
            }

            if (settings.customAdFilters.isEmpty() && settings.customCosmeticAdSelectors.isEmpty()) {
                Text(
                    text = stringResource(R.string.adblock_no_custom_filters),
                    fontSize = 12.sp,
                    color = colors.muted,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                settings.customAdFilters.forEach { rule ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(colors.softSurface, RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                        IconButton(onClick = { onRemoveCustomFilter(rule) }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus filter",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                settings.customCosmeticAdSelectors.forEach { (domain, selectors) ->
                    selectors.forEach { sel ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(colors.softSurface, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$domain##$sel",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = colors.accentLabel,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onRemoveCosmeticSelector(domain, sel) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus marked ad",
                                    tint = colors.muted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))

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
                    onClick = { showAddSubDialog = true },
                    modifier = Modifier.testTag("adblock_add_subscription_button"),
                ) {
                    Text("+ Tambah URL", color = colors.accentLabel, fontWeight = FontWeight.SemiBold)
                }
            }

            if (isUpdatingFilters) {
                Text(
                    text = "Mengunduh daftar filter…",
                    fontSize = 12.sp,
                    color = colors.accentLabel,
                    fontWeight = FontWeight.Medium,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdBlockerEngine.PRESET_SUBSCRIPTIONS.forEach { (name, url) ->
                    val alreadyAdded = subscriptions.any { it.url == url }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color =
                            if (alreadyAdded) {
                                colors.accentSoft
                            } else {
                                colors.softSurface
                            },
                        border =
                            BorderStroke(
                                1.dp,
                                if (alreadyAdded) {
                                    colors.accent
                                } else {
                                    colors.hairline
                                },
                            ),
                        modifier =
                            Modifier.height(44.dp).clickable(enabled = !alreadyAdded && !isUpdatingFilters) {
                                onAddSubscription(name, url)
                            },
                    ) {
                        Text(
                            text =
                                if (alreadyAdded) {
                                    "✓ $name"
                                } else {
                                    "+ $name"
                                },
                            fontSize = 12.sp,
                            color =
                                if (alreadyAdded) {
                                    colors.accentLabel
                                } else {
                                    colors.ink
                                },
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .wrapContentHeight(Alignment.CenterVertically)
                                    .padding(horizontal = 12.dp),
                        )
                    }
                }
            }

            subscriptions.forEach { sub ->
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = colors.softSurface,
                    border = BorderStroke(1.dp, colors.hairline),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                            Text(
                                text = "${sub.ruleCount} aturan · ${formatTimestamp(sub.lastUpdatedAt)}",
                                fontSize = 12.sp,
                                color = colors.muted,
                            )
                        }
                        NoxToggleSwitch(
                            checked = sub.enabled,
                            onCheckedChange = { onToggleSubscription(sub.id, it) },
                        )
                        IconButton(onClick = { onDeleteSubscription(sub.id) }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus langganan",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAddSubDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubDialog = false },
            title = { Text("Tambah Filter Subscription") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subName,
                        onValueChange = { subName = it },
                        label = { Text("Nama daftar") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = subUrl,
                        onValueChange = { subUrl = it },
                        label = { Text("URL (.txt Adblock Plus / hosts)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (subUrl.trim().startsWith("http")) {
                            onAddSubscription(subName.trim().ifBlank { "Custom List" }, subUrl.trim())
                            subName = ""
                            subUrl = ""
                            showAddSubDialog = false
                        }
                    },
                ) { Text("Unduh & Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubDialog = false }) { Text("Batal") }
            },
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color =
            if (highlighted) {
                colors.surface
            } else {
                colors.background.copy(alpha = 0.65f)
            },
        border =
            BorderStroke(
                1.dp,
                if (highlighted) {
                    colors.accent.copy(alpha = 0.45f)
                } else {
                    colors.hairline
                },
            ),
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
                color =
                    if (highlighted) {
                        colors.accentLabel
                    } else {
                        colors.ink
                    },
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    var editingScript by remember { mutableStateOf<UserScriptEntity?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        /**
         * The header trailing of the .
         */
        val headerTrailing: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onUpdateAllScripts,
                    enabled = !isUpdatingScripts,
                    modifier = Modifier.testTag("scripts_update_button"),
                ) {
                    Text(
                        text =
                            if (isUpdatingScripts) {
                                "…"
                            } else {
                                "UPDATE"
                            },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentLabel,
                    )
                }
                IconButton(
                    onClick = {
                        editingScript = null
                        isEditorOpen = true
                    },
                    modifier = Modifier.testTag("scripts_add_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Tambah userscript", tint = colors.ink)
                }
            }
        }

        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Scripts",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
            trailing = headerTrailing,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NoxRowItem(
                title = "Enable scripts",
                subtitle = "Jalankan userscript JavaScript yang cocok di setiap halaman",
                leadingIcon = Icons.Outlined.Code,
                showChevron = false,
                trailing = {
                    NoxToggleSwitch(
                        checked = settings.scriptsEnabled,
                        onCheckedChange = { onToggleScriptsEnabled() },
                        modifier = Modifier.testTag("scripts_master_toggle"),
                    )
                },
            )
            NoxRowItem(
                title = stringResource(R.string.scripts_update_interval),
                value = settings.scriptsUpdateInterval,
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onCycleUpdateInterval,
                modifier = Modifier.testTag("scripts_interval_row"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (scripts.isEmpty()) {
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
                }
            } else {
                scripts.forEach { script ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.softSurface,
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier =
                            Modifier.clickable {
                                editingScript = script
                                isEditorOpen = true
                            },
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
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
                            NoxToggleSwitch(
                                checked = script.enabled,
                                onCheckedChange = { onToggleScript(script.id, it) },
                            )
                            IconButton(onClick = { onDeleteScript(script.id) }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus script",
                                    tint = colors.muted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (isEditorOpen) {
        var name by remember(editingScript) { mutableStateOf(editingScript?.name.orEmpty()) }
        var match by remember(editingScript) { mutableStateOf(editingScript?.matchPattern ?: "*://*/*") }
        var sourceUrl by remember(editingScript) { mutableStateOf(editingScript?.sourceUrl.orEmpty()) }
        var code by remember(editingScript) { mutableStateOf(editingScript?.code.orEmpty()) }

        AlertDialog(
            onDismissRequest = { isEditorOpen = false },
            title = {
                Text(
                    if (editingScript ==
                        null
                    ) {
                        stringResource(R.string.scripts_editor_add_title)
                    } else {
                        stringResource(R.string.scripts_editor_edit_title)
                    },
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.scripts_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = match,
                        onValueChange = { match = it },
                        label = { Text(stringResource(R.string.scripts_match_label)) },
                        placeholder = { Text("*://*.example.com/*") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = { sourceUrl = it },
                        label = { Text(stringResource(R.string.scripts_source_url_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(stringResource(R.string.scripts_code_label)) },
                        minLines = 5,
                        maxLines = 10,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank() && (code.isNotBlank() || sourceUrl.startsWith("http"))) {
                            onSaveScript(
                                UserScriptEntity(
                                    id = editingScript?.id ?: 0L,
                                    name = name.trim(),
                                    matchPattern = match.trim().ifBlank { "*://*/*" },
                                    code = code,
                                    sourceUrl = sourceUrl.trim(),
                                    enabled = editingScript?.enabled ?: true,
                                    updatedAt = System.currentTimeMillis(),
                                ),
                            )
                            isEditorOpen = false
                        }
                    },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { isEditorOpen = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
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
    val colors = LocalNoxColors.current
    if (!inSheet) {
        BackHandler { onBack() }
    }

    val cfg = settings.webDavSync
    var serverUrl by remember(cfg.serverUrl) { mutableStateOf(cfg.serverUrl) }
    var username by remember(cfg.username) { mutableStateOf(cfg.username) }
    var plainPassword by remember(cfg.encryptedPassword) {
        mutableStateOf(PasswordCrypto.decrypt(cfg.encryptedPassword))
    }
    var showPassword by remember { mutableStateOf(false) }
    var autoSync by remember(cfg.autoSync) { mutableStateOf(cfg.autoSync) }
    var syncFavorites by remember(cfg.syncFavorites) { mutableStateOf(cfg.syncFavorites) }
    var syncBookmarks by remember(cfg.syncBookmarks) { mutableStateOf(cfg.syncBookmarks) }
    var syncSettings by remember(cfg.syncSettings) { mutableStateOf(cfg.syncSettings) }

    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                onExportFullDataUri(uri)
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                onImportFullDataUri(uri)
            }
        }

    fun currentDraft(): WebDavSyncSettings =
        cfg.copy(
            serverUrl = serverUrl.trim(),
            username = username.trim(),
            autoSync = autoSync,
            syncFavorites = syncFavorites,
            syncBookmarks = syncBookmarks,
            syncSettings = syncSettings,
        )

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .then(
                    if (inSheet) {
                        Modifier
                    } else {
                        Modifier
                            .background(colors.background)
                            .navigationBarsPadding()
                    },
                ),
    ) {
        NoxAdaptiveHeader(
            inSheet = inSheet,
            title = "Sync & Backup",
            onBack = onBack,
            onCloseSheet = onCloseSheet,
        )

        Column(
            modifier =
                Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "WebDAV Sync",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Server URL WebDAV") },
                placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/Nox") },
                singleLine = true,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("webdav_url_input"),
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = plainPassword,
                onValueChange = { plainPassword = it },
                label = { Text("Password / App token") },
                singleLine = true,
                visualTransformation =
                    if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector =
                                if (showPassword) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                            contentDescription = "Tampilkan password",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            NoxRowItem(
                title = "Auto sync",
                subtitle = "Sinkronkan otomatis saat konfigurasi WebDAV terisi",
                showChevron = false,
                trailing = { NoxToggleSwitch(checked = autoSync, onCheckedChange = { autoSync = it }) },
            )
            NoxCheckboxRow(label = "Favorites", checked = syncFavorites, onToggle = { syncFavorites = !syncFavorites })
            NoxCheckboxRow(label = "Bookmarks", checked = syncBookmarks, onToggle = { syncBookmarks = !syncBookmarks })
            NoxCheckboxRow(label = "Settings", checked = syncSettings, onToggle = { syncSettings = !syncSettings })

            Text(
                text = "Status: ${cfg.lastSyncStatus}${if (cfg.lastSyncAt > 0L) {
                    " · ${formatTimestamp(
                        cfg.lastSyncAt,
                    )}"
                } else {
                    ""
                }}",
                fontSize = 12.sp,
                color = colors.muted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onUploadSync(currentDraft(), plainPassword) },
                    enabled = !isSyncing && serverUrl.trim().startsWith("http"),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = colors.accentDeep,
                            contentColor = Color.White,
                        ),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("webdav_upload_button"),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isSyncing) {
                            "Sync…"
                        } else {
                            "Unggah"
                        },
                    )
                }
                OutlinedButton(
                    onClick = { onDownloadSync(currentDraft(), plainPassword) },
                    enabled = !isSyncing && serverUrl.trim().startsWith("http"),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("webdav_download_button"),
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Unduh")
                }
            }

            TextButton(
                onClick = { onSaveWebDavConfig(currentDraft(), plainPassword) },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Simpan pengaturan WebDAV", color = colors.accentLabel)
            }

            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))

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
            NoxRowItem(
                title = "Export data",
                subtitle = "Simpan bookmarks, settings, scripts, ad filters",
                leadingIcon = Icons.Outlined.Upload,
                onClick = { exportLauncher.launch("nox-backup.json") },
                modifier = Modifier.testTag("export_full_data_row"),
            )
            NoxRowItem(
                title = "Import data",
                subtitle = "Pulihkan dari file backup JSON Nox",
                leadingIcon = Icons.Outlined.Download,
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.testTag("import_full_data_row"),
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) {
        return "Belum diperbarui"
    }
    return SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ms))
}
