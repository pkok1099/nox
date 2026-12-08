package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.view.View
import kotlinx.coroutines.launch
import java.io.File
import java.net.URL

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
            state.showToast(TOAST_OPEN_PAGE_FIRST)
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
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Sudah ada di Favorit."
                },
            )
        } else {
            state.showToast(
                if (inserted) {
                    "Bookmark ditambahkan."
                } else {
                    "Bookmark sudah tersimpan."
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
            state.showToast(TOAST_OPEN_PAGE_FIRST)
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
                    "Bookmark disimpan."
                } else {
                    "Bookmark dihapus."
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
            state.showToast(TOAST_OPEN_PAGE_FIRST)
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
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Dihapus dari Favorit."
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
                    TOAST_ADDED_TO_FAVORITES
                } else {
                    "Dihapus dari Favorit."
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
            state.showToast("Masukkan alamat URL terlebih dahulu.")
            return
        }
        state.scope.launch {
            val inserted = state.repository.saveManualBookmark(title, trimmed, isFavorite)
            state.showToast(
                when {
                    inserted && isFavorite -> "URL favorit disimpan."
                    inserted -> "Bookmark disimpan."
                    isFavorite -> "Bookmark diperbarui sebagai Favorit."
                    else -> "Bookmark diperbarui."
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
                    "Tag bookmark dihapus."
                } else {
                    "Tag bookmark diperbarui."
                },
            )
        }
    }

    /**
     * Performs the export bookmarks to uri operation.
     * @param context the context.
     * @param uri the uri.
     */
    public fun exportBookmarksToUri(context: Context, uri: Uri) {
        state.scope.launch {
            val exportedCount =
                localDataRefreshHandler.withGlobalLoading("Mengekspor bookmark…") {
                    bookmarksJsonHandler.writeBookmarksJson(context, uri)
                }
            when {
                exportedCount == null -> state.showToast("Gagal mengekspor bookmark.")
                exportedCount == 0 -> state.showToast("File cadangan dibuat (0 bookmark).")
                else -> state.showToast("Berhasil mengekspor $exportedCount bookmark ke JSON.")
            }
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
                localDataRefreshHandler.withGlobalLoading("Mengimpor bookmark…") {
                    bookmarksJsonHandler.importBookmarksJsonText(
                        bookmarksJsonHandler.readTextFromUri(context, uri),
                    )
                }
            bookmarksJsonHandler.showBookmarkImportResult(result)
        }
    }

    // Tools: Find in page, View source, Reader mode
}
