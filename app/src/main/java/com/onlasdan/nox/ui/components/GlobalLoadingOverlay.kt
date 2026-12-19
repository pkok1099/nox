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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.GlobalLoadingState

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
internal fun iconForContextAction(id: String): ImageVector = contextActionIcons[id] ?: Icons.Outlined.Public

/**
 * Displays the global loading overlay.
 * @param state the state.
 * @param modifier the modifier.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun GlobalLoadingOverlay(state: GlobalLoadingState, modifier: Modifier = Modifier) {
    val fallbackLabel = stringResource(R.string.browser_loading_processing)
    val label = state.message.ifBlank { fallbackLabel }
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
