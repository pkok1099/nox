package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import com.onlasdan.nox.R
import com.onlasdan.nox.ui.state.WebContextMenuTarget

/** Localized labels and resource-based toasts shared by the context-menu handlers. */
internal data class ContextMenuFeedback(
    val localize: (Int) -> String,
    val toast: (Int) -> Unit,
)

internal data class ContextMenuPageActions(
    val reloadActiveTab: () -> Unit,
    val addActiveTabToBookmarks: () -> Unit,
    val openReaderMode: () -> Unit,
    val openPageInfoSheet: () -> Unit,
    val copyTextToClipboard: (Context, String, String) -> Unit,
)

internal data class ContextMenuDispatch(
    val onLinkAction: (Context, String, WebContextMenuTarget) -> Unit,
    val onImageAction: (Context, String, WebContextMenuTarget) -> Unit,
)

/**
 * Handles page-level context-menu actions and dispatches link and image
 * actions to their handlers.
 */
internal class ContextMenuPageHandler(
    private val state: TabNavigationState,
    private val web: TabNavigationWeb,
    private val actions: ContextMenuPageActions,
    private val dispatch: ContextMenuDispatch,
    private val feedback: ContextMenuFeedback,
) {
    /**
     * Handles the page-level context menu actions.
     * @param actionId the menu action id.
     */
    private fun handlePageMenuAction(actionId: String) {
        when (actionId) {
            "reload_page" -> {
                actions.reloadActiveTab()
            }

            "bookmark_page" -> {
                actions.addActiveTabToBookmarks()
            }

            "reader_mode" -> {
                actions.openReaderMode()
            }

            "page_info" -> {
                actions.openPageInfoSheet()
            }

            "select_text" -> {
                web.getWebViewPool()?.enableNextNativeTextSelection()
                feedback.toast(R.string.msg_hold_text_to_select)
            }
        }
    }

    /**
     * Resolves the text shared from a context menu target.
     * @param target the context menu target.
     * @param pageUrl the page url, may be null.
     */
    private fun copyLabeled(
        context: Context,
        @StringRes labelRes: Int,
        text: String,
    ) {
        actions.copyTextToClipboard(context, feedback.localize(labelRes), text)
    }

    private fun contextMenuShareText(target: WebContextMenuTarget, pageUrl: String?): String =
        target.linkUrl ?: target.imageUrl ?: pageUrl.orEmpty()

    /**
     * Handles the page copy and share context menu actions.
     * @param context the context for clipboard and share intents.
     * @param actionId the menu action id.
     * @param target the context menu target.
     * @param pageUrl the page url, may be null.
     */
    private fun handlePageCopyShareMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
        pageUrl: String? = null,
    ) {
        when (actionId) {
            "copy_page_url" -> {
                if (!pageUrl.isNullOrBlank()) {
                    copyLabeled(context, R.string.msg_clipboard_page_url_label, pageUrl)
                }
            }

            "copy_text" -> {
                if (!target.extraText.isNullOrBlank()) {
                    copyLabeled(context, R.string.msg_clipboard_text_label, target.extraText)
                }
            }

            "share" -> {
                shareRawText(
                    context,
                    contextMenuShareText(target, pageUrl),
                    feedback.localize(R.string.msg_share_title),
                )
            }
        }
    }

    /**
     * Resolves the page url of a context menu target.
     * @param target the context menu target.
     */
    private fun contextMenuPageUrl(target: WebContextMenuTarget): String? = target.pageUrl ?: state.activeTab.value?.url

    /**
     * Applies the context menu action.
     */
    public fun handleContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val pageUrl = contextMenuPageUrl(target)
        when (actionId) {
            in LINK_MENU_ACTIONS -> {
                dispatch.onLinkAction(context, actionId, target)
            }

            in IMAGE_MENU_ACTIONS -> {
                dispatch.onImageAction(context, actionId, target)
            }

            in PAGE_MENU_ACTIONS -> {
                handlePageMenuAction(actionId)
            }

            in PAGE_COPY_SHARE_MENU_ACTIONS -> {
                handlePageCopyShareMenuAction(context, actionId, target, pageUrl)
            }
        }
    }
}
