package com.onlasdan.nox.ui.viewmodel

import kotlinx.coroutines.launch

/**
 * Deletes history and search history entries.
 */
internal class HistoryHandler(private val state: BrowserState) {
    /**
     * Deletes the search history item.
     * @param id the id.
     */
    public fun deleteSearchHistoryItem(id: Long) {
        state.scope.launch {
            state.repository.deleteSearchHistoryItem(id)
        }
    }

    /**
     * Deletes the search history.
     */
    public fun clearSearchHistory() {
        state.scope.launch {
            state.repository.clearSearchHistory()
            state.showToast("Riwayat pencarian dihapus.")
        }
    }

    /**
     * Deletes the history.
     */
    public fun clearHistory() {
        state.scope.launch {
            state.repository.clearHistory()
        }
    }

    /**
     * Deletes the history item.
     * @param id the id.
     */
    public fun deleteHistoryItem(id: Long) {
        state.scope.launch {
            state.repository.deleteHistoryItem(id)
        }
    }

    /**
     * Deletes the bookmark.
     * @param id the id.
     */
    public fun deleteBookmark(id: Long) {
        state.scope.launch {
            state.repository.deleteBookmark(id)
            state.showToast("Bookmark dihapus.")
        }
    }
}
