package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.content.Intent
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.WebContextMenuTarget
import java.net.URLEncoder

/** Ad-filter actions used when marking an image or link host as an ad. */
internal data class ContextMenuAdActions(
    val addCustomAdFilter: (String) -> Unit,
    val startMarkAsAd: () -> Unit,
)

internal fun shareRawText(
    context: Context,
    text: String,
    title: String,
) {
    if (text.isBlank()) {
        return
    }
    try {
        val i =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
        context.startActivity(
            Intent.createChooser(i, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: Throwable) {
    }
}

/**
 * Handles context-menu actions that operate on the target image.
 */
internal class ContextMenuImageHandler(
    private val openOrSwitchToUrl: (String, String?, Boolean) -> Unit,
    private val onDownloadRequested: (String, String, String, String) -> Unit,
    private val adActions: ContextMenuAdActions,
    private val copyTextToClipboard: (Context, String, String) -> Unit,
    private val feedback: ContextMenuFeedback,
) {
    /**
     * Searches the web by an image url.
     * @param img the image url.
     */
    private fun searchImageByUrl(img: String) {
        val enc = URLEncoder.encode(img, CHARSET_UTF_8)
        openOrSwitchToUrl(
            "https://lens.google.com/uploadbyurl?url=$enc",
            feedback.localize(R.string.msg_search_by_image),
            true,
        )
    }

    /**
     * Handles the image-opening context menu actions.
     * @param actionId the menu action id.
     * @param img the image url, may be blank.
     */
    private fun handleImageOpenMenuAction(actionId: String, img: String?) {
        if (img.isNullOrBlank()) {
            return
        }
        when (actionId) {
            MENU_ACTION_VIEW_IMAGE, MENU_ACTION_PICTURE_MODE -> {
                openOrSwitchToUrl(img, feedback.localize(R.string.msg_image_title), true)
            }

            MENU_ACTION_DOWNLOAD_IMAGE, MENU_ACTION_SAVE_IMAGE -> {
                onDownloadRequested(img, "", "", "image/*")
            }

            MENU_ACTION_SEARCH_IMAGE -> {
                searchImageByUrl(img)
            }
        }
    }

    /**
     * Marks the context menu image or link host as an ad.
     * @param img the image url, may be null.
     * @param link the link url, may be null.
     */
    private fun markAdFromContextMenu(img: String?, link: String?) {
        val adHost = UrlHelper.extractDomain(img ?: link ?: "")
        if (adHost.isNotBlank()) {
            adActions.addCustomAdFilter("||$adHost^")
        } else {
            adActions.startMarkAsAd()
        }
    }

    /**
     * Handles the image-sharing context menu actions.
     * @param context the context for clipboard and share intents.
     * @param actionId the menu action id.
     * @param img the image url, may be null.
     * @param link the link url, may be null.
     */
    private fun handleImageShareMenuAction(
        context: Context,
        actionId: String,
        img: String? = null,
        link: String? = null,
    ) {
        when (actionId) {
            MENU_ACTION_COPY_IMAGE -> {
                if (!img.isNullOrBlank()) {
                    copyTextToClipboard(context, feedback.localize(R.string.msg_clipboard_image_url_label), img)
                }
            }

            MENU_ACTION_SHARE_IMAGE -> {
                if (!img.isNullOrBlank()) {
                    shareRawText(context, img, feedback.localize(R.string.msg_share_image_title))
                }
            }

            MENU_ACTION_MARK_AD -> {
                markAdFromContextMenu(img, link)
            }
        }
    }

    /** Handles context-menu actions that operate on the target image. */
    public fun handleImageContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val img = target.imageUrl
        when (actionId) {
            in IMAGE_OPEN_MENU_ACTIONS -> {
                handleImageOpenMenuAction(actionId, img)
            }

            in IMAGE_SHARE_MENU_ACTIONS -> {
                handleImageShareMenuAction(context, actionId, img, target.linkUrl)
            }
        }
    }
}
