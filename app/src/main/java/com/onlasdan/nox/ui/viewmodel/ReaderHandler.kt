package com.onlasdan.nox.ui.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.NoxErrorMapper
import com.onlasdan.nox.ui.error.NoxReaderErrorMapper
import com.onlasdan.nox.ui.error.ReaderFallbackReason
import com.onlasdan.nox.ui.reader.formatReaderHtml
import com.onlasdan.nox.ui.reader.formatReaderMarkdown
import com.onlasdan.nox.ui.state.NoxRoute
import com.onlasdan.nox.ui.state.ReaderContent
import com.onlasdan.nox.webview.recordReaderFailure
import kotlinx.coroutines.launch
import java.io.OutputStream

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
 * Opens the reader mode for the active tab, optionally skipping the
 * confirmation dialog and showing the extraction loading overlay.
 */
internal fun launchReaderMode(state: BrowserState, force: Boolean) {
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
 * Handles the reader mode, its share/export actions and the view source state.
 */
internal class ReaderHandler(internal val state: BrowserState) {
    /**
     * Opens the reader mode.
     */
    public fun openReaderMode() {
        launchReaderMode(state = state, force = false)
    }

    /**
     * Performs the confirm reader mode operation.
     */
    public fun confirmReaderMode() {
        launchReaderMode(state = state, force = true)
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
     * Retries the reader extraction without the confirmation dialog, showing
     * the existing loading overlay until the new content arrives. Does nothing
     * when there is no active article tab or no WebView to extract from.
     */
    public fun retryReaderMode() {
        val tab = state.activeTab.value
        if (tab == null || tab.isHomepage) {
            return
        }
        val pool = state.webViewPool
        if (pool == null) {
            recordReaderFailure(reason = ReaderFallbackReason.NO_ACTIVE_PAGE, detail = "retry_no_active_page")
            state.showToast(
                state.localizedString(
                    NoxReaderErrorMapper.mapFallback(reason = ReaderFallbackReason.NO_ACTIVE_PAGE).messageRes,
                ),
            )
            return
        }
        state.pendingReaderConfirmMutable.value = false
        state.readerContentMutable.value = null
        state.isLoadingReaderMutable.value = true
        pool.extractReaderContent(tab.id) { content ->
            state.isLoadingReaderMutable.value = false
            state.readerContentMutable.value = content
        }
    }

    /**
     * Shares the current reader article as Markdown through the system share
     * sheet. Failures are recorded under [NoxErrorArea.UI_ACTION] and reported
     * with a localized toast instead of crashing.
     */
    public fun shareReader(context: Context) {
        val sendIntent = buildReaderShareIntent(content = state.readerContentMutable.value)
        if (sendIntent == null) {
            state.showToast(state.localizedString(R.string.reader_share_unavailable))
            return
        }
        val chooser =
            Intent.createChooser(sendIntent, state.localizedString(R.string.reader_share_action)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        val started = runCatching { context.startActivity(chooser) }
        started.exceptionOrNull()?.let { failure ->
            recordReaderActionFailure(code = "reader_share_failed", failure = failure)
            state.showToast(state.localizedString(R.string.reader_share_failed))
        }
    }

    /**
     * Exports the current reader article as standalone, sanitized HTML to
     * [uri]. File failures are recorded by the shared URI writer and reported
     * with a localized toast.
     */
    public fun exportReaderToUri(context: Context, uri: Uri) {
        val result =
            writeReaderExportHtml(
                content = state.readerContentMutable.value,
                openOutputStream = { context.contentResolver.openOutputStream(uri) },
            )
        when (result) {
            ReaderExportResult.EMPTY -> state.showToast(state.localizedString(R.string.reader_export_unavailable))
            ReaderExportResult.SUCCESS -> state.showToast(state.localizedString(R.string.reader_export_success))
            ReaderExportResult.FAILURE -> state.showToast(state.localizedString(R.string.error_file_write_failed))
        }
    }
}

/**
 * Closes the view source.
 */
internal fun ReaderHandler.closeViewSource() {
    state.viewSourceHtmlMutable.value = null
}

/**
 * Performs the copy view source operation.
 * @param context the context.
 */
internal fun ReaderHandler.copyViewSource(context: Context) {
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

/** Outcome of writing a reader HTML export. */
internal enum class ReaderExportResult {
    /** There is no extracted article to export. */
    EMPTY,

    /** The HTML was written successfully. */
    SUCCESS,

    /** Writing the HTML failed and a file I/O diagnostic was recorded. */
    FAILURE,
}

/**
 * Builds the text share intent for [content], or null when the content is a
 * fallback or has no shareable article text.
 */
internal fun buildReaderShareIntent(content: ReaderContent?): Intent? {
    val markdown = content?.let { formatReaderMarkdown(it) }.orEmpty()
    if (content == null || markdown.isBlank()) {
        return null
    }
    return Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, content.title)
        putExtra(Intent.EXTRA_TEXT, markdown)
    }
}

/**
 * Writes the sanitized HTML of [content] through [openOutputStream]. Returns
 * [ReaderExportResult.EMPTY] when there is no extracted article, and
 * [ReaderExportResult.FAILURE] when the shared URI writer records an error.
 */
internal fun writeReaderExportHtml(
    content: ReaderContent?,
    openOutputStream: () -> OutputStream?,
): ReaderExportResult {
    val html = content?.let { formatReaderHtml(it) }.orEmpty()
    if (html.isBlank()) {
        return ReaderExportResult.EMPTY
    }
    val written = writeTextToUri(openOutputStream = openOutputStream, text = html)
    return if (written) {
        ReaderExportResult.SUCCESS
    } else {
        ReaderExportResult.FAILURE
    }
}

/** Records a reader UI action failure with its original technical detail. */
internal fun recordReaderActionFailure(code: String, failure: Throwable) {
    NoxErrorDiagnostics.record(
        area = NoxErrorArea.UI_ACTION,
        code = code,
        detail = NoxErrorMapper.throwableDetail(failure),
    )
}
