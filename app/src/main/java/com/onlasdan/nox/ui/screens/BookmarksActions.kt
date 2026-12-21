@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.onlasdan.nox.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.components.expandedStateLabelRes
import com.onlasdan.nox.ui.motion.noxMotion

/**
 * Displays the bookmark trailing actions.
 */
@Composable
internal fun BookmarksTrailingActions(state: BookmarksScreenState) {
    Box {
        SplitButtonLayout(
            leadingButton = { BookmarksExportLeadingButton(state) },
            trailingButton = { BookmarksSplitMenuTrailingButton(state) },
        )
        BookmarksSplitMenu(state)
    }
}

/**
 * Displays the bookmark export leading button.
 */
@Composable
private fun BookmarksExportLeadingButton(state: BookmarksScreenState) {
    SplitButtonDefaults.TonalLeadingButton(
        onClick = { launchBookmarkExport(state.exportLauncher) },
        modifier = Modifier.testTag("bookmarks_export_button"),
    ) {
        Text(
            text = stringResource(R.string.action_export),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Displays the bookmark split menu trailing button.
 */
@Composable
private fun BookmarksSplitMenuTrailingButton(state: BookmarksScreenState) {
    SplitButtonDefaults.TonalTrailingButton(
        checked = state.splitMenuExpanded.value,
        onCheckedChange = { state.splitMenuExpanded.value = it },
        modifier = Modifier.bookmarkSplitMenuButtonModifier(state.splitMenuExpanded.value),
    ) {
        val rotation = bookmarkSplitChevronRotation(state.splitMenuExpanded.value)
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            modifier =
                Modifier
                    .size(SplitButtonDefaults.TrailingIconSize)
                    .graphicsLayer { rotationZ = rotation },
        )
    }
}

/**
 * Remembers the bookmark split chevron rotation.
 */
@Composable
private fun bookmarkSplitChevronRotation(expanded: Boolean): Float {
    val motion = noxMotion()
    val rotation by animateFloatAsState(
        targetValue =
            if (expanded) {
                EXPANDED_CHEVRON_ROTATION
            } else {
                0f
            },
        animationSpec = motion.spatialFast(),
        label = "bookmark_split_chevron",
    )
    return rotation
}

/**
 * Builds the bookmark split menu button modifier.
 */
@Composable
private fun Modifier.bookmarkSplitMenuButtonModifier(expanded: Boolean): Modifier {
    val stateLabel = stringResource(expandedStateLabelRes(expanded = expanded))
    val moreOptionsLabel = stringResource(R.string.data_bookmarks_more_options)
    return semantics {
        stateDescription = stateLabel
        contentDescription = moreOptionsLabel
    }.testTag("bookmarks_split_menu_button")
}

/**
 * Displays the bookmark split menu.
 */
@Composable
private fun BookmarksSplitMenu(state: BookmarksScreenState) {
    DropdownMenu(
        expanded = state.splitMenuExpanded.value,
        onDismissRequest = { state.splitMenuExpanded.value = false },
    ) {
        BookmarksSplitMenuAddItem(state)
        BookmarksSplitMenuImportItem(state)
        BookmarksSplitMenuExportItem(state)
        if (state.showHtmlExport) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.reader_export_action)) },
                leadingIcon = { Icon(Icons.Outlined.Upload, contentDescription = null) },
                onClick = {
                    state.splitMenuExpanded.value = false
                    launchTimestampedDocument(state.htmlExportLauncher, "nox-bookmarks", "html")
                },
                modifier = Modifier.testTag("bookmarks_export_html_button"),
            )
        }
    }
}

/**
 * Displays the bookmark split menu add item.
 */
@Composable
private fun BookmarksSplitMenuAddItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.drawer_add_favorite_url)) },
        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            state.showAddBookmarkDialog.value = true
        },
        modifier = Modifier.testTag("bookmarks_add_manual_button"),
    )
}

/**
 * Displays the bookmark split menu import item.
 */
@Composable
private fun BookmarksSplitMenuImportItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.action_import)) },
        leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            state.importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
        },
        modifier = Modifier.testTag("bookmarks_import_button"),
    )
}

/**
 * Displays the bookmark split menu export item.
 */
@Composable
private fun BookmarksSplitMenuExportItem(state: BookmarksScreenState) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.action_export)) },
        leadingIcon = { Icon(Icons.Outlined.Upload, contentDescription = null) },
        onClick = {
            state.splitMenuExpanded.value = false
            launchBookmarkExport(state.exportLauncher)
        },
    )
}
