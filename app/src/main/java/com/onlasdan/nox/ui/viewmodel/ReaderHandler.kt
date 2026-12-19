package com.onlasdan.nox.ui.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.launch

/**
 * Largest view-source string copied to the clipboard, in characters. This is
 * separate from [com.onlasdan.nox.webview.MAX_VIEW_SOURCE_CHARS] and stays far
 * below the Binder transaction buffer even after UTF-16 encoding.
 */
internal const val MAX_VIEW_SOURCE_CLIPBOARD_CHARS = 200_000

/**
 * Caps view-source before it is placed on the clipboard. Values at or below
 * [maxChars] are kept as-is; larger values are truncated to [maxChars].
 */
internal fun capViewSourceForClipboard(html: String, maxChars: Int = MAX_VIEW_SOURCE_CLIPBOARD_CHARS): String =
    html.take(maxChars)

/**
 * Returns whether [html] exceeds the clipboard cap and will be truncated when copied.
 */
internal fun isViewSourceTruncated(html: String): Boolean = html.length > MAX_VIEW_SOURCE_CLIPBOARD_CHARS

/** Records a clipboard failure with its original detail. */
internal fun recordCopyFailure(failure: Throwable) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.UI_ACTION,
        code = "copy_view_source_failed",
        detail = NoxErrorMapper.throwableDetail(failure),
    )
}

/**
 * Opens the reader mode, the view source and the find-in-page state.
 */
internal class ReaderHandler(private val state: BrowserState) {
    /**
     * Opens the reader mode.
     */
    public fun openReaderMode() {
        launchReaderMode(force = false)
    }

    private fun launchReaderMode(force: Boolean) {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage) {
            state.showToast(state.localizedString(R.string.msg_reader_available_article))
            return
        }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        if (!force && state.settings.value.readerRequireConfirmation) {
            state.pendingReaderConfirmMutable.value = true
        } else {
            state.pendingReaderConfirmMutable.value = false
            state.isLoadingReaderMutable.value = true
            state.webViewPool?.extractReaderContent(tab.id) { content ->
                state.isLoadingReaderMutable.value = false
                state.readerContentMutable.value = content
            }
        }
    }

    /**
     * Performs the confirm reader mode operation.
     */
    public fun confirmReaderMode() {
        launchReaderMode(force = true)
    }

    /**
     * Performs the dismiss reader confirm operation.
     */
    public fun dismissReaderConfirm() {
        state.pendingReaderConfirmMutable.value = false
    }

    /**
     * Closes the reader mode.
     */
    public fun closeReaderMode() {
        state.readerContentMutable.value = null
        state.isLoadingReaderMutable.value = false
        state.pendingReaderConfirmMutable.value = false
    }

    /**
     * Toggles the reader serif font.
     */
    public fun toggleReaderSerifFont() {
        state.scope.launch {
            state.repository.updateSettings { it.copy(readerUseSerif = !it.readerUseSerif) }
        }
    }

    // Padam + Clear Data

    /**
     * Opens the view source.
     */
    public fun openViewSource() {
        val tab = state.activeTab.value ?: return
        if (tab.isHomepage) {
            state.showToast(state.localizedString(R.string.msg_view_source_unavailable))
            return
        }
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
        state.webViewPool?.extractSource(tab.id) { html ->
            state.viewSourceHtmlMutable.value = html
        }
    }

    /**
     * Closes the view source.
     */
    public fun closeViewSource() {
        state.viewSourceHtmlMutable.value = null
    }

    /**
     * Performs the copy view source operation.
     * @param context the context.
     */
    public fun copyViewSource(context: Context) {
        val html = state.viewSourceHtmlMutable.value ?: return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = capViewSourceForClipboard(html)
        val copied =
            runCatching {
                clipboard.setPrimaryClip(
                    ClipData.newPlainText(state.localizedString(R.string.msg_clipboard_html_source_label), text),
                )
            }
        copied.exceptionOrNull()?.let { failure -> recordCopyFailure(failure) }
        if (copied.isSuccess) {
            val message =
                if (isViewSourceTruncated(html)) {
                    state.localizedString(R.string.view_source_copied_truncated)
                } else {
                    state.localizedString(R.string.msg_view_source_copied)
                }
            state.showToast(message)
        } else {
            state.showToast(state.localizedString(R.string.msg_view_source_copy_failed))
        }
    }
}
