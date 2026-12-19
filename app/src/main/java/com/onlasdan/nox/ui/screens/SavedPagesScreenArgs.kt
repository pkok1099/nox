package com.onlasdan.nox.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.ui.components.NoxAdaptiveHeader
import com.onlasdan.nox.ui.components.NoxRowItem
import com.onlasdan.nox.ui.state.LocalExtendedFeatures
import com.onlasdan.nox.ui.theme.LocalNoxColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Arguments of [SavedPagesScreen]. */
internal data class SavedPagesScreenArgs(
    val savedPages: List<SavedPageEntity>,
    val onBack: () -> Unit,
    val onOpenSavedPage: (SavedPageEntity) -> Unit,
    val onDeleteSavedPage: (SavedPageEntity) -> Unit,
    val inSheet: Boolean = false,
    val onCloseSheet: (() -> Unit)? = null,
)

/** Implementation of [SavedPagesScreen]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavedPagesScreenImpl(args: SavedPagesScreenArgs) {
    if (!args.inSheet) {
        BackHandler { args.onBack() }
    }
    SavedPagesContent(
        savedPages = args.savedPages,
        actions = SavedPageActions(args.onOpenSavedPage, args.onDeleteSavedPage),
        chrome = ScreenChrome(args.inSheet, args.onBack, args.onCloseSheet),
    )
}

/** Renders the body of the saved pages screen. */
@Composable
private fun SavedPagesContent(
    savedPages: List<SavedPageEntity>,
    actions: SavedPageActions,
    chrome: ScreenChrome,
) {
    Column(modifier = Modifier.inspectorOuterModifier(chrome.inSheet)) {
        NoxAdaptiveHeader(
            inSheet = chrome.inSheet,
            title = stringResource(R.string.data_saved_pages_title),
            onBack = chrome.onBack,
            onCloseSheet = chrome.onCloseSheet,
        )
        SavedPagesRefreshBox(savedPages = savedPages, actions = actions)
    }
}

/** Renders the pull-to-refresh list box of the saved pages screen. */
@Composable
private fun ColumnScope.SavedPagesRefreshBox(savedPages: List<SavedPageEntity>, actions: SavedPageActions) {
    val ext = LocalExtendedFeatures.current
    val refreshLabel = stringResource(R.string.data_saved_pages_title)
    PullToRefreshBox(
        isRefreshing = ext.state.isRefreshingLocalData,
        onRefresh = { ext.actions.onRefreshLocalData(refreshLabel) },
        modifier =
            Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .testTag("saved_pages_pull_refresh"),
    ) {
        SavedPagesList(savedPages = savedPages, actions = actions)
    }
}

/** Renders the lazy list of saved pages, or an empty state when there is none. */
@Composable
private fun SavedPagesList(savedPages: List<SavedPageEntity>, actions: SavedPageActions) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (savedPages.isEmpty()) {
            item(key = "saved_empty", contentType = "saved_empty") {
                BoxEmptyState(
                    icon = Icons.Outlined.Bookmarks,
                    title = stringResource(R.string.data_saved_pages_empty_title),
                    subtitle = stringResource(R.string.data_saved_pages_empty_hint),
                )
            }
        } else {
            items(savedPages, key = { it.id }, contentType = { "saved_page_item" }) { page ->
                SavedPageRow(page = page, dateFmt = dateFmt, actions = actions)
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Renders one saved page row. */
@Composable
private fun SavedPageRow(
    page: SavedPageEntity,
    dateFmt: SimpleDateFormat,
    actions: SavedPageActions,
) {
    val colors = LocalNoxColors.current
    val sizeKb = (page.sizeBytes / BYTES_PER_KB).coerceAtLeast(1L)
    val dateStr = dateFmt.format(Date(page.savedAt))
    NoxRowItem(
        title = page.title,
        subtitle = stringResource(R.string.data_saved_pages_meta, page.domain, sizeKb, dateStr),
        leadingLetter = page.domain.firstOrNull()?.uppercase() ?: "S",
        showChevron = false,
        onClick = { actions.onOpenSavedPage(page) },
        colors = colors,
        content = {
            IconButton(onClick = { actions.onDeleteSavedPage(page) }) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.data_saved_pages_delete),
                    tint = colors.muted,
                )
            }
        },
    )
}
