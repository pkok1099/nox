package com.onlasdan.nox.ui.viewmodel

import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.local.SavedPageEntity
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.launch
import java.io.File

/**
 * Saves, opens and deletes offline pages.
 */
internal class SavedPageHandler(
    private val state: BrowserState,
    private val tabAddressHandler: TabAddressHandler,
    private val tabOpenHandler: TabOpenHandler,
) {
    /**
     * Updates the active page offline.
     */
    public fun saveActivePageOffline() {
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(R.string.msg_saved_page_no_page))
            return
        }
        val dir = File(state.application.filesDir, "saved_pages").apply { mkdirs() }
        val safeName = tab.domain.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(MAX_SAVED_PAGE_NAME_LENGTH)
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.mht")
        state.webViewPool?.saveWebArchive(tab.id, outFile.absolutePath) { savedPath ->
            recordSavedPageResult(tab, savedPath)
        }
    }

    /**
     * Records a saved offline page or reports its failure.
     * @param tab the saved tab.
     * @param savedPath the saved archive path, may be null.
     */
    private fun recordSavedPageResult(tab: BrowserTab, savedPath: String?) {
        if (savedPath != null) {
            val file = File(savedPath)
            state.scope.launch {
                state.repository.recordSavedPage(
                    title = tab.title,
                    url = tab.url,
                    domain = tab.domain,
                    filePath = savedPath,
                    sizeBytes = file.length(),
                )
                state.showToast(state.localizedString(R.string.msg_page_saved_offline))
            }
        } else {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.SAVED_PAGE,
                code = "save_web_archive_failed",
                detail = "saveWebArchive returned null for ${tab.url}",
            )
            state.showToast(state.localizedString(R.string.msg_page_save_failed))
        }
    }

    /**
     * Opens the saved page offline.
     * @param page the page.
     */
    public fun openSavedPageOffline(page: SavedPageEntity) {
        val file = File(page.filePath)
        if (!file.exists()) {
            NoxErrorDiagnostics.record(
                area = NoxErrorArea.SAVED_PAGE,
                code = "archive_missing",
                detail = "Saved page archive not found: ${page.filePath}",
            )
            state.showToast(state.localizedString(R.string.msg_archive_not_found))
            return
        }
        val fileUri = Uri.fromFile(file).toString()
        val current = state.activeTab.value
        if (current != null) {
            tabAddressHandler.loadUrlInTab(current.id, fileUri, page.title)
        } else {
            tabOpenHandler.openOrSwitchToUrl(fileUri, title = page.title, forceNewTab = true)
        }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Deletes the saved page.
     * @param page the page.
     */
    public fun deleteSavedPage(page: SavedPageEntity) {
        state.scope.launch {
            state.repository.deleteSavedPage(page)
            state.showToast(state.localizedString(R.string.msg_saved_page_deleted))
        }
    }

    // --- Password Manager ---
}
