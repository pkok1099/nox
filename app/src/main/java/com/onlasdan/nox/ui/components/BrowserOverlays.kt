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
import androidx.compose.foundation.layout.RowScope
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
    val actions = ReadAloudActions(onPrev, onTogglePlayPause, onNext, onStop)
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("read_aloud_bar"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 10.dp,
    ) {
        ReadAloudBarRow(state, actions, onCycleRate)
    }
}

/** The read aloud bar callbacks. */
private data class ReadAloudActions(
    /** The previous chunk callback. */
    val onPrev: () -> Unit,
    /** The play/pause toggle callback. */
    val onTogglePlayPause: () -> Unit,
    /** The next chunk callback. */
    val onNext: () -> Unit,
    /** The stop callback. */
    val onStop: () -> Unit,
)

/** Displays the read aloud bar row. */
@Composable
private fun ReadAloudBarRow(
    state: ReadAloudState,
    actions: ReadAloudActions,
    onCycleRate: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReadAloudBarIcon()
        Spacer(Modifier.width(8.dp))
        ReadAloudBarTitle(state)
        ReadAloudRateButton(state, onCycleRate)
        ReadAloudBarControls(state, actions)
    }
}

/** Displays the read aloud bar icon. */
@Composable
private fun ReadAloudBarIcon() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
        contentDescription = null,
        tint = LocalNoxColors.current.accentTextOnDark,
        modifier = Modifier.size(18.dp),
    )
}

/** Displays the read aloud bar title and progress. */
@Composable
private fun RowScope.ReadAloudBarTitle(state: ReadAloudState) {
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
            text = readAloudProgressText(state),
            color = NoxPalette.GlassMutedText,
            fontSize = 11.sp,
        )
    }
}

/** Returns the read aloud progress text. */
private fun readAloudProgressText(state: ReadAloudState): String =
    if (state.totalChunks > 0) {
        "Bagian ${state.currentChunk}/${state.totalChunks}"
    } else {
        "Menyiapkan suara…"
    }

/** Displays the read aloud speech rate button. */
@Composable
private fun ReadAloudRateButton(state: ReadAloudState, onCycleRate: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color.White.copy(alpha = 0.1f),
        modifier = Modifier.height(44.dp).clickable(onClick = onCycleRate),
    ) {
        Text(
            text = String.format(Locale.US, "%.2gx", state.speechRate),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier =
                Modifier.fillMaxHeight().wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 8.dp),
        )
    }
}

/** Displays the read aloud playback controls. */
@Composable
private fun RowScope.ReadAloudBarControls(state: ReadAloudState, actions: ReadAloudActions) {
    IconButton(onClick = actions.onPrev, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.SkipPrevious, contentDescription = "Sebelumnya", tint = Color.White)
    }
    ReadAloudPlayPauseButton(state, actions)
    IconButton(onClick = actions.onNext, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.SkipNext, contentDescription = "Berikutnya", tint = Color.White)
    }
    IconButton(onClick = actions.onStop, modifier = Modifier.size(44.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Hentikan Read aloud", tint = NoxPalette.GlassMutedText)
    }
}

/** The play/pause button of the read-aloud bar, showing the resume icon while paused. */
@Composable
private fun RowScope.ReadAloudPlayPauseButton(state: ReadAloudState, actions: ReadAloudActions) {
    IconButton(onClick = actions.onTogglePlayPause, modifier = Modifier.size(44.dp)) {
        Icon(
            if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
            contentDescription = if (state.isPaused) "Lanjutkan" else "Jeda",
            tint = LocalNoxColors.current.accentTextOnDark,
        )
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
        modifier = modifier.height(44.dp).clickable(onClick = onClick).testTag("floating_sniffer_badge"),
        shape = RoundedCornerShape(999.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, LocalNoxColors.current.accent.copy(alpha = 0.7f)),
        shadowElevation = 8.dp,
    ) {
        SnifferBadgeContent(mediaCount)
    }
}

/** Displays the sniffer badge content. */
@Composable
private fun SnifferBadgeContent(mediaCount: Int) {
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
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("save_password_banner"),
        shape = RoundedCornerShape(4.dp),
        color = NoxPalette.Glass,
        border = BorderStroke(1.dp, NoxPalette.GlassBorder),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SavePasswordBannerHeader(pending)
            SavePasswordBannerActions(onSave, onNever, onDismiss)
        }
    }
}

/** Displays the save password banner header. */
@Composable
private fun SavePasswordBannerHeader(pending: PendingPasswordSave) {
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
}

/** Displays the save password banner actions. */
@Composable
private fun SavePasswordBannerActions(
    onSave: () -> Unit,
    onNever: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onNever, modifier = Modifier.height(44.dp)) {
            Text(stringResource(R.string.password_save_never), color = NoxPalette.GlassMutedText, fontSize = 12.sp)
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
    val data = rememberContextMenuData(target, contextItems)
    val callbacks = ContextMenuCallbacks(onAction, onDismiss)
    ContextMenuDialogSurface(data, callbacks)
}

private const val ACTION_COPY_LINK = "copy_link"
private const val ACTION_COPY_IMAGE = "copy_img"
private const val ACTION_COPY_PAGE_URL = "copy_page_url"

/** The web context menu dialog data. */
private data class ContextMenuData(
    /** The context menu target. */
    val target: WebContextMenuTarget,
    /** The visible context actions. */
    val actions: List<ContextActionRow>,
    /** The header icon. */
    val headerIcon: ImageVector,
    /** The preview title. */
    val previewTitle: String?,
    /** The preview url. */
    val previewUrl: String,
    /** The quick copy action id. */
    val quickCopyActionId: String?,
)

/** The web context menu dialog callbacks. */
private data class ContextMenuCallbacks(
    /** The action callback. */
    val onAction: (String, WebContextMenuTarget) -> Unit,
    /** The dismiss callback. */
    val onDismiss: () -> Unit,
)

/** The context menu target visibility flags. */
private data class ContextVisibilityFlags(
    /** Whether the target has a link. */
    val hasLink: Boolean,
    /** Whether the target has an image. */
    val hasImage: Boolean,
    /** Whether the target is a plain page. */
    val isPlainPage: Boolean,
    /** Whether the target has extra text. */
    val hasExtraText: Boolean,
    /** Whether the target has a page url. */
    val hasPageUrl: Boolean,
    /** Whether the copy link text action is visible. */
    val copyLinkTextVisible: Boolean,
    /** Whether the copy page url action is visible. */
    val copyPageUrlVisible: Boolean,
    /** Whether the target link uses a special scheme (mailto/tel/geo). */
    val isSpecialScheme: Boolean,
)

/** The context menu item filter. */
private data class ContextItemFilter(
    /** The enabled item ids. */
    val enabledIds: Set<String>,
    /** The target visibility flags. */
    val flags: ContextVisibilityFlags,
)

/** Remembers the web context menu dialog data. */
@Composable
private fun rememberContextMenuData(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
): ContextMenuData {
    val flags = contextMenuFlags(target)
    val actions = rememberContextActions(target, contextItems, flags)
    val headerIcon = contextMenuHeaderIcon(target.hitTypeLabel)
    val previewTitle = contextMenuPreviewTitle(target, flags.isPlainPage)
    val previewUrl = target.linkUrl ?: target.imageUrl ?: target.pageUrl ?: ""
    val quickCopyActionId = contextMenuQuickCopyActionId(flags)
    return ContextMenuData(target, actions, headerIcon, previewTitle, previewUrl, quickCopyActionId)
}

/** Returns the visibility flags for a context menu target. */
private fun contextMenuFlags(target: WebContextMenuTarget): ContextVisibilityFlags {
    val hasLink = !target.linkUrl.isNullOrBlank()
    val hasImage = !target.imageUrl.isNullOrBlank()
    val isSpecialScheme =
        target.linkUrl?.let {
            it.startsWith("mailto:", ignoreCase = true) ||
                it.startsWith("tel:", ignoreCase = true) ||
                it.startsWith("geo:", ignoreCase = true)
        } == true
    val isPlainPage = !hasLink && !hasImage
    val hasExtraText = !target.extraText.isNullOrBlank()
    val hasPageUrl = !target.pageUrl.isNullOrBlank()
    return ContextVisibilityFlags(
        hasLink = hasLink,
        hasImage = hasImage,
        isPlainPage = isPlainPage,
        hasExtraText = hasExtraText,
        hasPageUrl = hasPageUrl,
        copyLinkTextVisible = hasLink && hasExtraText,
        copyPageUrlVisible = isPlainPage && hasPageUrl,
        isSpecialScheme = isSpecialScheme,
    )
}

/** Remembers the visible context menu actions. */
@Composable
private fun rememberContextActions(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
    flags: ContextVisibilityFlags,
): List<ContextActionRow> {
    val filter = ContextItemFilter(contextItems.filter { it.enabled }.map { it.id }.toSet(), flags)
    return remember(target, contextItems) {
        buildContextActions(target, contextItems, filter)
    }
}

/** Builds the visible context menu actions. */
private fun buildContextActions(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
    filter: ContextItemFilter,
): List<ContextActionRow> =
    buildList {
        if (filter.flags.isSpecialScheme) {
            addAll(specialSchemeActions(target))
        } else {
            if (filter.flags.isPlainPage && filter.flags.hasExtraText) {
                add(ContextActionRow("copy_text", "Salin teks", Icons.Outlined.ContentCopy))
            }
            contextItems.forEach { item ->
                addVisibleContextItem(this, item, filter)
            }
        }
    }

/** Returns the actions for a special scheme context menu target. */
private fun specialSchemeActions(target: WebContextMenuTarget): List<ContextActionRow> =
    listOf(
        ContextActionRow("open_external", "Buka dengan aplikasi", Icons.Outlined.OpenInBrowser),
        ContextActionRow(
            ACTION_COPY_LINK,
            "Salin ${target.hitTypeLabel.lowercase(Locale.ROOT)}",
            Icons.Outlined.ContentCopy,
        ),
        ContextActionRow("share", "Bagikan", Icons.Outlined.Share),
    )

/** Adds a context menu item to the list when it is enabled and visible. */
private fun addVisibleContextItem(
    actions: MutableList<ContextActionRow>,
    item: ContextMenuItem,
    filter: ContextItemFilter,
) {
    if (item.id !in filter.enabledIds) {
        return
    }
    if (isContextItemVisible(item, filter.flags)) {
        actions.add(ContextActionRow(item.id, item.label, iconForContextAction(item.id)))
    }
}

/** Returns whether a context menu item is visible for the target. */
private fun isContextItemVisible(item: ContextMenuItem, flags: ContextVisibilityFlags): Boolean =
    when (item.id) {
        "open_bg", "open_new", "open_incognito", ACTION_COPY_LINK -> flags.hasLink
        "copy_link_text" -> flags.copyLinkTextVisible
        "view_img", "dl_img", ACTION_COPY_IMAGE, "share_img", "search_img", "save_img", "pic_mode" -> flags.hasImage
        ACTION_COPY_PAGE_URL -> flags.copyPageUrlVisible
        "reload_page", "bookmark_page", "reader_mode" -> flags.isPlainPage
        else -> true
    }

/** The header icon by context menu hit type label. */
private val contextMenuHeaderIcons: Map<String, ImageVector> =
    mapOf(
        "Tautan" to Icons.Outlined.Link,
        "Gambar" to Icons.Outlined.Image,
        "Gambar & Tautan" to Icons.Outlined.Image,
        "Email" to Icons.Outlined.Email,
        "Telepon" to Icons.Outlined.Phone,
        "Lokasi" to Icons.Outlined.LocationOn,
        "Media" to Icons.Outlined.PlayCircle,
    )

/** Returns the header icon for a context menu hit type. */
private fun contextMenuHeaderIcon(hitTypeLabel: String): ImageVector =
    contextMenuHeaderIcons[hitTypeLabel] ?: Icons.Outlined.Public

/** Returns the preview title for a context menu target. */
private fun contextMenuPreviewTitle(target: WebContextMenuTarget, isPlainPage: Boolean): String? =
    target.extraText?.takeIf { it.isNotBlank() }
        ?: if (isPlainPage) {
            target.pageTitle
        } else {
            null
        }

/** Returns the quick copy action id for a context menu target. */
private fun contextMenuQuickCopyActionId(flags: ContextVisibilityFlags): String? =
    when {
        flags.hasLink -> ACTION_COPY_LINK
        flags.hasImage -> ACTION_COPY_IMAGE
        flags.hasPageUrl -> ACTION_COPY_PAGE_URL
        else -> null
    }

/** Displays the web context menu dialog surface. */
@Composable
private fun ContextMenuDialogSurface(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    Dialog(
        onDismissRequest = callbacks.onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ContextMenuDialogPanel(data, callbacks)
    }
}

/** The panel of the web context menu dialog. */
@Composable
private fun ContextMenuDialogPanel(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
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
        ContextMenuDialogColumn(data, callbacks)
    }
}

/** Displays the web context menu dialog column. */
@Composable
private fun ContextMenuDialogColumn(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        ContextMenuHeader(data, callbacks)
        HorizontalDivider(color = colors.divider)
        ContextMenuActionsList(data, callbacks)
        HorizontalDivider(color = colors.divider)
        ContextMenuFooter(callbacks)
    }
}

/** Displays the web context menu dialog header. */
@Composable
private fun ContextMenuHeader(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    val colors = LocalNoxColors.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.softSurface)
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ContextMenuHeaderBadge(data.headerIcon, data.target.hitTypeLabel)
        ContextMenuHeaderTexts(data)
        if (data.quickCopyActionId != null) {
            ContextMenuQuickCopyButton(data.quickCopyActionId, data.target, callbacks)
        }
    }
}

/** Displays the web context menu dialog header badge. */
@Composable
private fun ContextMenuHeaderBadge(icon: ImageVector, label: String) {
    val colors = LocalNoxColors.current
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.accentSoft),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = colors.accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Displays the web context menu dialog header texts. */
@Composable
private fun RowScope.ContextMenuHeaderTexts(data: ContextMenuData) {
    val colors = LocalNoxColors.current
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = data.previewTitle ?: data.target.hitTypeLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ContextMenuHeaderUrl(data)
    }
}

/** Displays the web context menu dialog header url. */
@Composable
private fun ContextMenuHeaderUrl(data: ContextMenuData) {
    val colors = LocalNoxColors.current
    if (data.previewUrl.isNotBlank()) {
        Text(
            text = data.previewUrl,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = colors.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        Text(
            text = data.target.hitTypeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
        )
    }
}

/** Displays the web context menu quick copy button. */
@Composable
private fun ContextMenuQuickCopyButton(
    actionId: String,
    target: WebContextMenuTarget,
    callbacks: ContextMenuCallbacks,
) {
    val colors = LocalNoxColors.current
    IconButton(
        onClick = {
            callbacks.onDismiss()
            callbacks.onAction(actionId, target)
        },
        modifier = Modifier.size(48.dp).testTag("context_menu_copy_preview"),
    ) {
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = "Salin alamat",
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Displays the web context menu actions list. */
@Composable
private fun ContextMenuActionsList(data: ContextMenuData, callbacks: ContextMenuCallbacks) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
    ) {
        if (data.actions.isEmpty()) {
            ContextMenuEmptyState()
        }
        data.actions.forEachIndexed { idx, action ->
            ContextMenuActionItem(
                action = action,
                showDivider = idx < data.actions.lastIndex,
                onClick = {
                    callbacks.onDismiss()
                    callbacks.onAction(action.id, data.target)
                },
            )
        }
    }
}

/** Displays the empty web context menu actions state. */
@Composable
private fun ContextMenuEmptyState() {
    Text(
        text = "Semua item menu dinonaktifkan di Customize context menu.",
        style = MaterialTheme.typography.bodyMedium,
        color = LocalNoxColors.current.muted,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
    )
}

/** Displays one web context menu action with its divider. */
@Composable
private fun ContextMenuActionItem(
    action: ContextActionRow,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    ContextMenuActionRow(action = action, onClick = onClick)
    if (showDivider) {
        ContextMenuActionDivider()
    }
}

/** Displays the divider between context menu actions. */
@Composable
private fun ContextMenuActionDivider() {
    HorizontalDivider(
        color = LocalNoxColors.current.divider.copy(alpha = 0.6f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/** Displays one web context menu action row. */
@Composable
private fun ContextMenuActionRow(action: ContextActionRow, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("context_menu_item_${action.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ContextMenuActionRowContent(action)
    }
}

/** Displays the icon and label of one web context menu action row. */
@Composable
private fun RowScope.ContextMenuActionRowContent(action: ContextActionRow) {
    Icon(
        imageVector = action.icon,
        contentDescription = null,
        tint = LocalNoxColors.current.muted,
        modifier = Modifier.size(20.dp),
    )
    Text(
        text = action.label,
        style = MaterialTheme.typography.bodyLarge,
        color = LocalNoxColors.current.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
}

/** Displays the web context menu dialog footer. */
@Composable
private fun ContextMenuFooter(callbacks: ContextMenuCallbacks) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            onClick = callbacks.onDismiss,
            modifier = Modifier.height(44.dp).testTag("context_menu_close_button"),
        ) {
            Text(
                text = "Tutup",
                color = LocalNoxColors.current.accentLabel,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** The icon by context menu action id. */
private val contextActionIcons: Map<String, ImageVector> =
    mapOf(
        "open_bg" to Icons.Outlined.Tab,
        "open_new" to Icons.AutoMirrored.Outlined.OpenInNew,
        "open_incognito" to Icons.Outlined.VisibilityOff,
        "open_external" to Icons.Outlined.OpenInBrowser,
        "view_img" to Icons.Outlined.Image,
        "pic_mode" to Icons.Outlined.Image,
        "dl_img" to Icons.Outlined.Download,
        "save_img" to Icons.Outlined.Download,
        ACTION_COPY_IMAGE to Icons.Outlined.ContentCopy,
        ACTION_COPY_LINK to Icons.Outlined.ContentCopy,
        "copy_link_text" to Icons.Outlined.ContentCopy,
        "copy_text" to Icons.Outlined.ContentCopy,
        ACTION_COPY_PAGE_URL to Icons.Outlined.Link,
        "share_img" to Icons.Outlined.Share,
        "share" to Icons.Outlined.Share,
        "search_img" to Icons.Outlined.ImageSearch,
        "page_info" to Icons.Outlined.Info,
        "mark_ad" to Icons.Outlined.Block,
        "select_text" to Icons.Outlined.SelectAll,
        "reload_page" to Icons.Outlined.Refresh,
        "bookmark_page" to Icons.Outlined.BookmarkAdd,
        "reader_mode" to Icons.Outlined.Book,
    )

/** Returns the icon for a context menu action id. */
private fun iconForContextAction(id: String): ImageVector = contextActionIcons[id] ?: Icons.Outlined.Public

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
            GlobalLoadingBlockingOverlay(label)
        } else {
            GlobalLoadingTopBanner(label)
        }
    }
}

/** Displays the blocking global loading overlay. */
@Composable
private fun GlobalLoadingBlockingOverlay(label: String) {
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
        GlobalLoadingBlockingCard(label)
    }
}

/** Displays the blocking global loading card. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlobalLoadingBlockingCard(label: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.widthIn(min = 180.dp, max = 280.dp).padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LoadingIndicator(
                modifier = Modifier.size(40.dp),
                color = MaterialTheme.colorScheme.primary,
            )
            GlobalLoadingBlockingLabel(label)
        }
    }
}

/** Displays the blocking global loading label. */
@Composable
private fun GlobalLoadingBlockingLabel(label: String) {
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

/** Displays the non-blocking global loading top banner. */
@Composable
private fun GlobalLoadingTopBanner(label: String) {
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
        GlobalLoadingBannerCard(label)
    }
}

/** Displays the non-blocking global loading banner card. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlobalLoadingBannerCard(label: String) {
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
            GlobalLoadingBannerLabel(label)
        }
    }
}

/** Displays the non-blocking global loading banner label. */
@Composable
private fun GlobalLoadingBannerLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
