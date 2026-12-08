package com.onlasdan.nox.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.ui.graphics.vector.ImageVector
import com.onlasdan.nox.ui.state.WebContextMenuTarget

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
internal fun contextMenuHeaderIcon(hitTypeLabel: String): ImageVector =
    contextMenuHeaderIcons[hitTypeLabel] ?: Icons.Outlined.Public

/** Returns the preview title for a context menu target. */
internal fun contextMenuPreviewTitle(target: WebContextMenuTarget, isPlainPage: Boolean): String? =
    target.extraText?.takeIf { it.isNotBlank() }
        ?: if (isPlainPage) {
            target.pageTitle
        } else {
            null
        }

/** Returns the quick copy action id for a context menu target. */
internal fun contextMenuQuickCopyActionId(flags: ContextVisibilityFlags): String? =
    when {
        flags.hasLink -> ACTION_COPY_LINK
        flags.hasImage -> ACTION_COPY_IMAGE
        flags.hasPageUrl -> ACTION_COPY_PAGE_URL
        else -> null
    }
