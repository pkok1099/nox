package com.onlasdan.nox.ui.viewmodel

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.onlasdan.nox.MainActivity
import com.onlasdan.nox.R
import com.onlasdan.nox.markExternalLaunch
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.NoxRoute
import kotlinx.coroutines.launch
import java.net.URLEncoder

/**
 * Shares, prints and opens the active page, and copies text.
 */
internal class PageActionHandler(
    private val state: BrowserState,
    private val tabAddressHandler: TabAddressHandler,
    private val tabOpenHandler: TabOpenHandler,
) {
    /**
     * Performs the share active page operation.
     * @param context the context.
     */
    public fun shareActivePage(context: Context) {
        val tab = state.activeTab.value
        val urlToShare = tab?.url?.takeIf { it.isNotBlank() && !tab.isHomepage } ?: "https://nox.browser"
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(state.localizedString(R.string.msg_clipboard_nox_url_label), urlToShare),
        )
        state.showToast(state.localizedString(R.string.msg_link_copied_clipboard))

        try {
            val sendIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, tab?.title ?: state.localizedString(R.string.app_name))
                    putExtra(Intent.EXTRA_TEXT, urlToShare)
                }
            val chooser =
                Intent.createChooser(sendIntent, state.localizedString(R.string.action_share_link)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(chooser)
        } catch (_: Throwable) {
        }
    }

    /**
     * Performs the print active page operation.
     * @param activity the activity.
     */
    public fun printActivePage(activity: Activity) {
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(R.string.msg_print_no_page))
            return
        }
        val started = state.webViewPool?.printPage(tab.id, activity) == true
        if (!started) {
            state.showToast(state.localizedString(R.string.msg_print_unavailable))
        }
    }

    /**
     * Opens the active page externally.
     * @param context the context.
     */
    public fun openActivePageExternally(context: Context) {
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        val opened =
            runCatching {
                val intent =
                    Intent(Intent.ACTION_VIEW, tab.url.toUri()).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                context.startActivity(
                    Intent.createChooser(intent, state.localizedString(R.string.msg_open_with)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }.isSuccess
        if (!opened) {
            state.showToast(state.localizedString(R.string.msg_no_external_app_open_link))
        }
    }

    /**
     * Performs the translate active page operation.
     * @param targetLang the target lang.
     */
    public fun translateActivePage(targetLang: String) {
        val tab =
            state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() && !it.url.startsWith("file://") }
        if (tab == null) {
            state.showToast(state.localizedString(R.string.msg_translate_no_page))
            return
        }
        state.scope.launch {
            state.repository.updateSettings { it.copy(translateTargetLang = targetLang) }
        }
        val encoded = URLEncoder.encode(tab.url, CHARSET_UTF_8)
        val translateUrl = "https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded"
        tabAddressHandler.loadUrlInTab(
            tab.id,
            translateUrl,
            state.localizedString(R.string.msg_translate_tab_title, tab.title),
        )
        state.collapsePillPanel()
        state.navigateEventMutable.value = NoxRoute.Browser
    }

    /**
     * Inserts the active page to home screen.
     * @param context the context.
     */
    public fun addActivePageToHomeScreen(context: Context) {
        val tab = state.activeTab.value?.takeIf { !it.isHomepage && it.url.isNotBlank() }
        if (tab == null) {
            state.showToast(state.localizedString(TOAST_OPEN_PAGE_FIRST))
            return
        }
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            state.showToast(state.localizedString(R.string.msg_shortcut_pin_unsupported))
            return
        }
        val shortcut = buildHomeScreenShortcut(context, tab)
        markExternalLaunch(context as? Activity)
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        state.showToast(state.localizedString(R.string.msg_shortcut_pin_requested))
    }

    /**
     * Builds the home screen shortcut for the active page.
     * @param context the context for the shortcut.
     * @param tab the active tab.
     */
    private fun buildHomeScreenShortcut(context: Context, tab: BrowserTab): ShortcutInfoCompat {
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = tab.url.toUri()
            }
        return ShortcutInfoCompat
            .Builder(context, "nox_${tab.url.hashCode()}")
            .setShortLabel(tab.title.take(MAX_SHORTCUT_LABEL_LENGTH).ifBlank { tab.domain })
            .setLongLabel(tab.title.ifBlank { tab.domain })
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
    }

    /**
     * Performs the copy text to clipboard operation.
     */
    public fun copyTextToClipboard(
        context: Context,
        label: String,
        text: String,
    ) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        state.showToast(state.localizedString(R.string.msg_clipboard_copied, label))
    }

    /**
     * Opens the safe browsing report.
     * @param url the url.
     */
    public fun openSafeBrowsingReport(url: String) {
        val encoded = URLEncoder.encode(url, CHARSET_UTF_8)
        tabOpenHandler.openOrSwitchToUrl(
            url = "https://safebrowsing.google.com/safebrowsing/report_badware/?url=$encoded",
            title = state.localizedString(R.string.msg_report_abuse_title),
            forceNewTab = true,
        )
    }
}
