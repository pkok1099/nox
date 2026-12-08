package com.onlasdan.nox.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.onlasdan.nox.R
import com.onlasdan.nox.data.model.ContextMenuItem
import com.onlasdan.nox.ui.state.GlobalLoadingState
import com.onlasdan.nox.ui.state.PendingPasswordSave
import com.onlasdan.nox.ui.state.ReadAloudState
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import com.onlasdan.nox.ui.theme.JetBrainsMono
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxPalette
import java.util.Locale

/**
 * Displays the read aloud floating bar.
 */
@Composable
public fun ReadAloudFloatingBar(
    state: ReadAloudState,
    onPrev: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRate: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive) {
        return
    }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("read_aloud_bar"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                tint = LocalNoxColors.current.accentTextOnDark,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "Read aloud" },
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        if (state.totalChunks >
                            0
                        ) {
                            "Bagian ${state.currentChunk}/${state.totalChunks}"
                        } else {
                            "Menyiapkan suara…"
                        },
                    color = NoxPalette.GlassMutedText,
                    fontSize = 11.sp,
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.White.copy(alpha = 0.1f),
                modifier =
                    Modifier
                        .height(44.dp)
                        .clickable(onClick = onCycleRate),
            ) {
                Text(
                    text = String.format(Locale.US, "%.2gx", state.speechRate),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .wrapContentHeight(Alignment.CenterVertically)
                            .padding(horizontal = 8.dp),
                )
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Sebelumnya", tint = Color.White)
            }
            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(44.dp)) {
                Icon(
                    if (state.isPaused) {
                        Icons.Default.PlayArrow
                    } else {
                        Icons.Default.Pause
                    },
                    contentDescription =
                        if (state.isPaused) {
                            "Lanjutkan"
                        } else {
                            "Jeda"
                        },
                    tint = LocalNoxColors.current.accentTextOnDark,
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Berikutnya", tint = Color.White)
            }
            IconButton(onClick = onStop, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Hentikan Read aloud", tint = NoxPalette.GlassMutedText)
            }
        }
    }
}

/**
 * Displays the sniffer floating badge.
 */
@Composable
public fun SnifferFloatingBadge(
    mediaCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mediaCount <= 0) {
        return
    }
    Surface(
        modifier =
            modifier
                .height(44.dp)
                .clickable(onClick = onClick)
                .testTag("floating_sniffer_badge"),
        shape = RoundedCornerShape(999.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, LocalNoxColors.current.accent.copy(alpha = 0.7f)),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = "Resource sniffer",
                tint = LocalNoxColors.current.accentTextOnDark,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "$mediaCount media",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Displays the save password banner.
 */
@Composable
public fun SavePasswordBanner(
    pending: PendingPasswordSave,
    onSave: () -> Unit,
    onNever: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("save_password_banner"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Outlined.Key,
                    contentDescription = null,
                    tint = LocalNoxColors.current.accentTextOnDark,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.password_save_prompt, pending.domain),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (pending.username.isNotBlank()) {
                        Text(pending.username, color = NoxPalette.GlassMutedText, fontSize = 12.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onNever, modifier = Modifier.height(44.dp)) {
                    Text(
                        stringResource(R.string.password_save_never),
                        color = NoxPalette.GlassMutedText,
                        fontSize = 12.sp,
                    )
                }
                TextButton(onClick = onDismiss, modifier = Modifier.height(44.dp)) {
                    Text(stringResource(R.string.password_save_later), color = Color.White, fontSize = 12.sp)
                }
                TextButton(onClick = onSave, modifier = Modifier.height(44.dp)) {
                    Text(
                        stringResource(R.string.action_save),
                        color = LocalNoxColors.current.accentTextOnDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

private data class ContextActionRow(
    /**
     * The id of the context action row.
     */
    val id: String,
    /**
     * The label of the context action row.
     */
    val label: String,
    /**
     * The icon of the context action row.
     */
    val icon: ImageVector,
)

/**
 * Displays the web context menu dialog.
 */
@Composable
public fun WebContextMenuDialog(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
    onAction: (id: String, target: WebContextMenuTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalNoxColors.current
    val enabledIds = contextItems.filter { it.enabled }.map { it.id }.toSet()
    val hasLink = !target.linkUrl.isNullOrBlank()
    val hasImage = !target.imageUrl.isNullOrBlank()
    val isSpecialScheme =
        target.linkUrl?.let {
            it.startsWith("mailto:", ignoreCase = true) ||
                it.startsWith("tel:", ignoreCase = true) ||
                it.startsWith("geo:", ignoreCase = true)
        } == true
    val isPlainPage = !hasLink && !hasImage

    val actions =
        remember(target, contextItems) {
            buildList {
                if (isSpecialScheme) {
                    add(ContextActionRow("open_external", "Buka dengan aplikasi", Icons.Outlined.OpenInBrowser))
                    add(
                        ContextActionRow(
                            "copy_link",
                            "Salin ${target.hitTypeLabel.lowercase(Locale.ROOT)}",
                            Icons.Outlined.ContentCopy,
                        ),
                    )
                    add(ContextActionRow("share", "Bagikan", Icons.Outlined.Share))
                    return@buildList
                }

                if (isPlainPage && !target.extraText.isNullOrBlank()) {
                    add(ContextActionRow("copy_text", "Salin teks", Icons.Outlined.ContentCopy))
                }

                contextItems.forEach { item ->
                    if (item.id !in enabledIds) {
                        return@forEach
                    }
                    val visible =
                        when (item.id) {
                            "open_bg", "open_new", "open_incognito", "copy_link" -> hasLink

                            "copy_link_text" -> hasLink && !target.extraText.isNullOrBlank()

                            "view_img", "dl_img", "copy_img", "share_img", "search_img", "save_img",
                            "pic_mode",
                            -> hasImage

                            "copy_page_url" -> isPlainPage && !target.pageUrl.isNullOrBlank()

                            "reload_page", "bookmark_page", "reader_mode" -> isPlainPage

                            else -> true
                        }
                    if (visible) {
                        add(ContextActionRow(item.id, item.label, iconForContextAction(item.id)))
                    }
                }
            }
        }

    val headerIcon =
        when (target.hitTypeLabel) {
            "Tautan" -> Icons.Outlined.Link
            "Gambar", "Gambar & Tautan" -> Icons.Outlined.Image
            "Email" -> Icons.Outlined.Email
            "Telepon" -> Icons.Outlined.Phone
            "Lokasi" -> Icons.Outlined.LocationOn
            "Media" -> Icons.Outlined.PlayCircle
            else -> Icons.Outlined.Public
        }
    val previewTitle =
        target.extraText?.takeIf { it.isNotBlank() }
            ?: if (isPlainPage) {
                target.pageTitle
            } else {
                null
            }
    val previewUrl = target.linkUrl ?: target.imageUrl ?: target.pageUrl ?: ""
    val quickCopyActionId =
        when {
            hasLink -> "copy_link"
            hasImage -> "copy_img"
            !target.pageUrl.isNullOrBlank() -> "copy_page_url"
            else -> null
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("web_context_menu_dialog"),
            shape = RoundedCornerShape(4.dp),
            color = colors.surface,
            contentColor = colors.ink,
            tonalElevation = 8.dp,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, colors.divider),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header with badge, title, URL preview, and quick-copy button
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(colors.softSurface)
                            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = target.hitTypeLabel,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = previewTitle ?: target.hitTypeLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (previewUrl.isNotBlank()) {
                            Text(
                                text = previewUrl,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = colors.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = target.hitTypeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                            )
                        }
                    }
                    if (quickCopyActionId != null) {
                        IconButton(
                            onClick = {
                                onDismiss()
                                onAction(quickCopyActionId, target)
                            },
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .testTag("context_menu_copy_preview"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Salin alamat",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                ) {
                    if (actions.isEmpty()) {
                        Text(
                            text = "Semua item menu dinonaktifkan di Customize context menu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        )
                    }
                    actions.forEachIndexed { idx, action ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onDismiss()
                                        onAction(action.id, target)
                                    }.padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("context_menu_item_${action.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (idx < actions.lastIndex) {
                            HorizontalDivider(
                                color = colors.divider.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(44.dp).testTag("context_menu_close_button"),
                    ) {
                        Text(
                            text = "Tutup",
                            color = colors.accentLabel,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

private fun iconForContextAction(id: String): ImageVector =
    when (id) {
        "open_bg" -> Icons.Outlined.Tab
        "open_new" -> Icons.AutoMirrored.Outlined.OpenInNew
        "open_incognito" -> Icons.Outlined.VisibilityOff
        "open_external" -> Icons.Outlined.OpenInBrowser
        "view_img", "pic_mode" -> Icons.Outlined.Image
        "dl_img", "save_img" -> Icons.Outlined.Download
        "copy_img", "copy_link", "copy_link_text", "copy_text" -> Icons.Outlined.ContentCopy
        "copy_page_url" -> Icons.Outlined.Link
        "share_img", "share" -> Icons.Outlined.Share
        "search_img" -> Icons.Outlined.ImageSearch
        "page_info" -> Icons.Outlined.Info
        "mark_ad" -> Icons.Outlined.Block
        "select_text" -> Icons.Outlined.SelectAll
        "reload_page" -> Icons.Outlined.Refresh
        "bookmark_page" -> Icons.Outlined.BookmarkAdd
        "reader_mode" -> Icons.Outlined.Book
        else -> Icons.Outlined.Public
    }

/**
 * Displays the global loading overlay.
 * @param state the state.
 * @param modifier the modifier.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun GlobalLoadingOverlay(state: GlobalLoadingState, modifier: Modifier = Modifier) {
    val label = state.message.ifBlank { "Memproses…" }
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = state.isLoading,
        enter = fadeIn(motionScheme.fastEffectsSpec()),
        exit = fadeOut(motionScheme.fastEffectsSpec()),
        modifier = modifier.fillMaxSize(),
    ) {
        if (state.blocksInput) {
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {},
                        ).semantics { contentDescription = label }
                        .testTag("global_loading_overlay"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .widthIn(min = 180.dp, max = 280.dp)
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.size(40.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                        .semantics { contentDescription = label }
                        .testTag("global_loading_overlay"),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
