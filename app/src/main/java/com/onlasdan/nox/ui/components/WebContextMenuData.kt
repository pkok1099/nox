package com.onlasdan.nox.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import com.onlasdan.nox.data.model.ContextMenuItem
import com.onlasdan.nox.ui.state.WebContextMenuTarget

internal data class ContextActionRow(
    /**
     * The id of the context action row.
     */
    val id: String,
    /**
     * The stored fallback label of the context action row.
     */
    val label: String,
    /**
     * The icon of the context action row.
     */
    val icon: ImageVector,
    /**
     * The display string resource of the context action row, or null for a stored fallback.
     */
    val labelRes: Int? = null,
)

internal const val ACTION_COPY_LINK = "copy_link"

internal const val ACTION_COPY_IMAGE = "copy_img"

internal const val ACTION_COPY_PAGE_URL = "copy_page_url"

/** The web context menu dialog data. */
internal data class ContextMenuData(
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
    /** The localized hit type label. */
    val hitTypeLabel: String,
)

/** The web context menu dialog callbacks. */
internal data class ContextMenuCallbacks(
    /** The action callback. */
    val onAction: (String, WebContextMenuTarget) -> Unit,
    /** The dismiss callback. */
    val onDismiss: () -> Unit,
)

/** The context menu target visibility flags. */
internal data class ContextVisibilityFlags(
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
internal fun rememberContextMenuData(
    target: WebContextMenuTarget,
    contextItems: List<ContextMenuItem>,
): ContextMenuData {
    val flags = contextMenuFlags(target)
    val actions = rememberContextActions(target, contextItems, flags)
    val headerIcon = contextMenuHeaderIcon(target.hitTypeLabel)
    val previewTitle = contextMenuPreviewTitle(target, flags.isPlainPage)
    val previewUrl = target.linkUrl ?: target.imageUrl ?: target.pageUrl ?: ""
    val quickCopyActionId = contextMenuQuickCopyActionId(flags)
    val hitTypeLabel = hitTypeLabelText(target.hitTypeLabel)
    return ContextMenuData(target, actions, headerIcon, previewTitle, previewUrl, quickCopyActionId, hitTypeLabel)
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
                add(
                    ContextActionRow(
                        "copy_text",
                        "",
                        Icons.Outlined.ContentCopy,
                        contextMenuLabelRes("copy_text"),
                    ),
                )
            }
            contextItems.forEach { item ->
                addVisibleContextItem(this, item, filter)
            }
        }
    }

/** Returns the actions for a special scheme context menu target. */
private fun specialSchemeActions(target: WebContextMenuTarget): List<ContextActionRow> =
    listOf(
        ContextActionRow(
            "open_external",
            "",
            Icons.Outlined.OpenInBrowser,
            contextMenuLabelRes("open_external"),
        ),
        ContextActionRow(
            ACTION_COPY_LINK,
            "",
            Icons.Outlined.ContentCopy,
            contextCopyLabelRes(target.hitTypeLabel),
        ),
        ContextActionRow("share", "", Icons.Outlined.Share, contextMenuLabelRes("share")),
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
        actions.add(
            ContextActionRow(
                item.id,
                item.label,
                iconForContextAction(item.id),
                contextMenuLabelRes(item.id),
            ),
        )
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
