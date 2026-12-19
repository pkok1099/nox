package com.onlasdan.nox.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.onlasdan.nox.R
import com.onlasdan.nox.data.repository.UrlHelper
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.WebContextMenuTarget

/**
 * Handles context-menu actions that operate on the target link.
 */
internal class ContextMenuLinkHandler(
    private val state: TabNavigationState,
    private val web: TabNavigationWeb,
    private val openOrSwitchToUrl: (String, String?, Boolean) -> Unit,
    private val copyTextToClipboard: (Context, String, String) -> Unit,
    private val feedback: ContextMenuFeedback,
) {
    private fun openLinkInIncognitoTab(link: String) {
        val dom = UrlHelper.extractDomain(link)
        val incTab =
            BrowserTab(
                id = state.nextTabId(),
                title = dom.ifBlank { feedback.localize(R.string.msg_incognito_tab_title) },
                url = link,
                domain = dom,
                isHomepage = false,
                isIncognito = true,
                isDesktopSite = web.settings.value.desktopSiteGlobal,
            )
        state.tabs.value = state.tabs.value + incTab
        state.activeTabId.value = incTab.id
        web.getWebViewPool()?.loadUrl(incTab, link, web.effectiveSettings())
        feedback.toast(R.string.msg_link_opened_incognito)
    }

    /**
     * Opens a link in a new background tab.
     * @param link the link url.
     */
    private fun openLinkInBackgroundTab(link: String) {
        val dom = UrlHelper.extractDomain(link)
        val bgTab =
            BrowserTab(
                id = state.nextTabId(),
                title = dom,
                url = link,
                domain = dom,
                isHomepage = false,
                isIncognito = state.activeTab.value?.isIncognito == true,
                isDesktopSite = web.settings.value.desktopSiteGlobal,
            )
        state.tabs.value = state.tabs.value + bgTab
        web.getWebViewPool()?.loadUrl(bgTab, link, web.effectiveSettings())
        state.onPersistTabs()
        feedback.toast(R.string.msg_link_opened_background)
    }

    /**
     * Opens a link with an external app.
     * @param context the context for starting the activity.
     * @param link the link url.
     */
    private fun openLinkExternally(context: Context, link: String) {
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW, link.toUri()).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(intent)
            }.isSuccess
        if (!opened) {
            feedback.toast(R.string.msg_no_app_open_link)
        }
    }

    /**
     * Handles the link-opening context menu actions.
     * @param context the context for starting external activities.
     * @param actionId the menu action id.
     * @param link the link url, may be blank.
     */
    private fun handleLinkOpenMenuAction(
        context: Context,
        actionId: String,
        link: String?,
    ) {
        if (link.isNullOrBlank()) {
            return
        }
        when (actionId) {
            MENU_ACTION_OPEN_NEW -> openOrSwitchToUrl(link, null, true)
            MENU_ACTION_OPEN_INCOGNITO -> openLinkInIncognitoTab(link)
            MENU_ACTION_OPEN_BACKGROUND -> openLinkInBackgroundTab(link)
            MENU_ACTION_OPEN_EXTERNAL -> openLinkExternally(context, link)
        }
    }

    /**
     * Handles the link-copying context menu actions.
     * @param context the context for clipboard access.
     * @param actionId the menu action id.
     * @param link the link url, may be blank.
     * @param extraText the link text, may be null.
     */
    private fun handleLinkCopyMenuAction(
        context: Context,
        actionId: String,
        link: String? = null,
        extraText: String? = null,
    ) {
        when (actionId) {
            MENU_ACTION_COPY_LINK -> {
                if (!link.isNullOrBlank()) {
                    copyTextToClipboard(context, feedback.localize(R.string.msg_clipboard_link_label), link)
                }
            }

            MENU_ACTION_COPY_LINK_TEXT -> {
                copyTextToClipboard(
                    context,
                    feedback.localize(R.string.msg_clipboard_link_text_label),
                    extraText ?: link.orEmpty(),
                )
            }
        }
    }

    /** Handles context-menu actions that operate on the target link. */
    public fun handleLinkContextMenuAction(
        context: Context,
        actionId: String,
        target: WebContextMenuTarget,
    ) {
        val link = target.linkUrl
        when (actionId) {
            in LINK_OPEN_MENU_ACTIONS -> {
                handleLinkOpenMenuAction(context, actionId, link)
            }

            in LINK_COPY_MENU_ACTIONS -> {
                handleLinkCopyMenuAction(context, actionId, link, target.extraText)
            }
        }
    }
}
