package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.onlasdan.nox.R
import kotlinx.coroutines.launch

/**
 * Adds, toggles and exports bookmarks.
 */
internal class BookmarkHandler(
    private val state: BrowserState,
    private val bookmarksJsonHandler: BookmarksJsonHandler,
    private val localDataRefreshHandler: LocalDataRefreshHandler,
) {
    /**
     * Inserts the active tab to bookmarks.
     * @param asFavorite the as favorite.
     */
    public fun addActiveTabToBookmarks(asFavorite: Boolean = false) {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        state.scope.launch {
            val inserted =
                state.repository.addBookmark(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                    isFavorite = asFavorite,
                )
            showBookmarkAddedToast(asFavorite, inserted)
        }
    }

    /**
     * Shows the toast for adding the active tab to bookmarks.
     * @param asFavorite whether it was added as a favorite.
     * @param inserted whether the bookmark was newly inserted.
     */
    private fun showBookmarkAddedToast(asFavorite: Boolean, inserted: Boolean) {
        if (asFavorite) {
            state.showToast(
                if (inserted) {
                    state.localizedString(TOAST_ADDED_TO_FAVORITES)
                } else {
                    state.localizedString(R.string.msg_already_favorite)
                },
            )
        } else {
            state.showToast(
                if (inserted) {
                    state.localizedString(R.string.msg_bookmark_added)
                } else {
                    state.localizedString(R.string.msg_bookmark_already_saved)
                },
            )
        }
    }

    /**
     * Toggles the bookmark for active tab.
     */
    public fun toggleBookmarkForActiveTab() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        state.scope.launch {
            val saved =
                state.repository.toggleBookmark(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                )
            state.showToast(
                if (saved) {
                    state.localizedString(R.string.msg_bookmark_saved)
                } else {
                    state.localizedString(R.string.msg_bookmark_deleted)
                },
            )
        }
    }

    /**
     * Toggles the favorite for active tab.
     */
    public fun toggleFavoriteForActiveTab() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage || tab.url.isBlank()) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        state.scope.launch {
            val isNowFavorite =
                state.repository.toggleFavoriteByUrl(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                )
            state.showToast(
                if (isNowFavorite) {
                    state.localizedString(TOAST_ADDED_TO_FAVORITES)
                } else {
                    state.localizedString(R.string.msg_removed_from_favorites)
                },
            )
        }
    }

    /**
     * Sets the bookmark favorite.
     * @param id the id.
     * @param isFavorite the is favorite.
     */
    public fun setBookmarkFavorite(id: Long, isFavorite: Boolean) {
        state.scope.launch {
            state.repository.setBookmarkFavorite(id, isFavorite)
            state.showToast(
                if (isFavorite) {
                    state.localizedString(TOAST_ADDED_TO_FAVORITES)
                } else {
                    state.localizedString(R.string.msg_removed_from_favorites)
                },
            )
        }
    }

    /**
     * Updates the manual bookmark.
     */
    public fun saveManualBookmark(
        title: String,
        rawUrl: String,
        isFavorite: Boolean,
    ) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            state.showToast(state.localizedString(R.string.msg_bookmark_url_required))
            return
        }
        state.scope.launch {
            val inserted = state.repository.saveManualBookmark(title, trimmed, isFavorite)
            state.showToast(
                when {
                    inserted && isFavorite -> state.localizedString(R.string.msg_favorite_url_saved)
                    inserted -> state.localizedString(R.string.msg_bookmark_saved)
                    isFavorite -> state.localizedString(R.string.msg_bookmark_updated_as_favorite)
                    else -> state.localizedString(R.string.msg_bookmark_updated)
                },
            )
        }
    }

    /**
     * Updates the bookmark tags.
     * @param bookmarkId the bookmark id.
     * @param tags the tags.
     */
    public fun updateBookmarkTags(bookmarkId: Long, tags: List<String>) {
        state.scope.launch {
            state.repository.updateBookmarkTags(bookmarkId, tags)
            state.showToast(
                if (tags.isEmpty()) {
                    state.localizedString(R.string.msg_bookmark_tags_cleared)
                } else {
                    state.localizedString(R.string.msg_bookmark_tags_updated)
                },
            )
        }
    }

    /**
     * Performs the export bookmarks to uri operation.
     * @param context the context.
     * @param uri the uri.
     * @param html whether to export Netscape bookmark HTML instead of JSON.
     */
    public fun exportBookmarksToUri(
        context: Context,
        uri: Uri,
        html: Boolean = false,
    ) {
        state.scope.launch {
            val exportingMessage =
                state.localizedString(
                    if (html) {
                        R.string.bookmarks_html_exporting
                    } else {
                        R.string.msg_exporting_bookmarks
                    },
                )
            val exportedCount =
                localDataRefreshHandler.withGlobalLoading(exportingMessage) {
                    bookmarksJsonHandler.writeBookmarksDocument(context, uri, html)
                }
            state.showToast(
                bookmarkExportToastMessage(state = state, exportedCount = exportedCount, html = html),
            )
        }
    }

    /**
     * Performs the import bookmarks from uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun importBookmarksFromUri(context: Context, uri: Uri) {
        state.scope.launch {
            val result =
                localDataRefreshHandler.withGlobalLoading(state.localizedString(R.string.msg_importing_bookmarks)) {
                    bookmarksJsonHandler.importBookmarksJsonText(
                        bookmarksJsonHandler.readTextFromUri(context, uri),
                    )
                }
            bookmarksJsonHandler.showBookmarkImportResult(result)
        }
    }

    // Tools: Find in page, View source, Reader mode
}

/** Returns the localized toast text for a bookmark export result. */
internal fun bookmarkExportToastMessage(
    state: BrowserState,
    exportedCount: Int?,
    html: Boolean,
): String =
    when {
        exportedCount == null -> {
            state.localizedString(R.string.msg_bookmark_export_failed)
        }

        exportedCount == 0 -> {
            state.localizedString(R.string.msg_bookmark_export_empty)
        }

        html -> {
            state.localizedQuantityString(
                R.plurals.bookmarks_html_exported,
                exportedCount,
                exportedCount,
            )
        }

        else -> {
            state.localizedQuantityString(
                R.plurals.msg_bookmarks_exported,
                exportedCount,
                exportedCount,
            )
        }
    }
