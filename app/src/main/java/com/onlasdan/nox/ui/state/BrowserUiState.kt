package com.onlasdan.nox.ui.state

import com.onlasdan.nox.R
import com.onlasdan.nox.webview.HttpsOnlyCodes
import com.onlasdan.nox.webview.HttpsOnlyOrigins
import kotlinx.serialization.Serializable

private const val DEFAULT_PROGRESS = 100

/**
 * The class options.
 */
public enum class PillPanelMode {
    /**
     * The collapsed entry.
     */
    COLLAPSED,

    /**
     * The tabs entry.
     */
    TABS,

    /**
     * The menu entry.
     */
    MENU,

    /**
     * The settings entry.
     */
    SETTINGS,
}

/**
 * The class options.
 */
public enum class MenuSheetAnchor {
    /**
     * The expanded of the menusheetanchor.
     */
    Expanded,

    /**
     * The half of the menusheetanchor.
     */
    Half,

    /**
     * The dismissed of the menusheetanchor.
     */
    Dismissed,
}

/**
 * Defines the contract for pill nav route.
 */
@Serializable
public sealed interface PillNavRoute {
    /**
     * The main content singleton.
     */
    @Serializable
    public data object MainContent : PillNavRoute

    /**
     * The tabs singleton.
     */
    @Serializable
    public data object Tabs : PillNavRoute

    /**
     * The menu singleton.
     */
    @Serializable
    public data object Menu : PillNavRoute

    /**
     * The settings singleton.
     */
    @Serializable
    public data object Settings : PillNavRoute
}

/**
 * Defines the contract for morph sheet.
 */
public sealed interface MorphSheet {
    /**
     * The stack key.
     */
    public val stackKey: String

    /**
     * Whether is root dock tab.
     */
    public val isRootDockTab: Boolean get() = false

    /**
     * The tabs singleton.
     */
    public data object Tabs : MorphSheet {
        override val stackKey: String = "tabs"
        override val isRootDockTab: Boolean = true
    }

    /**
     * The menu singleton.
     */
    public data object Menu : MorphSheet {
        override val stackKey: String = "menu"
        override val isRootDockTab: Boolean = true
    }

    /**
     * The settings singleton.
     */
    public data object Settings : MorphSheet {
        override val stackKey: String = "settings"
        override val isRootDockTab: Boolean = true
    }

    /**
     * The tools singleton.
     */
    public data object Tools : MorphSheet {
        override val stackKey: String = "tools"
    }

    /**
     * The bookmarks singleton.
     */
    public data object Bookmarks : MorphSheet {
        override val stackKey: String = "bookmarks"
    }

    /**
     * The history singleton.
     *
     * A root dock tab: the dock button opens History as a morph sheet when the
     * address-bar-button setting assigns History to the dock (the sidebar then
     * holds Tabs). No History stack transition exists in the code, so this does
     * not change any Settings stack behaviour.
     */
    public data object History : MorphSheet {
        override val stackKey: String = "history"
        override val isRootDockTab: Boolean = true
    }

    /**
     * The downloads singleton.
     */
    public data object Downloads : MorphSheet {
        override val stackKey: String = "downloads"
    }

    /**
     * The saved pages singleton.
     */
    public data object SavedPages : MorphSheet {
        override val stackKey: String = "saved_pages"
    }

    /**
     * The resource sniffer singleton.
     */
    public data object ResourceSniffer : MorphSheet {
        override val stackKey: String = "resource_sniffer"
    }

    /**
     * The network log singleton.
     */
    public data object NetworkLog : MorphSheet {
        override val stackKey: String = "network_log"
    }

    /**
     * The ad blocking singleton.
     */
    public data object AdBlocking : MorphSheet {
        override val stackKey: String = "ad_blocking"
    }

    /**
     * The scripts singleton.
     */
    public data object Scripts : MorphSheet {
        override val stackKey: String = "scripts"
    }

    /**
     * The web dav sync singleton.
     */
    public data object WebDavSync : MorphSheet {
        override val stackKey: String = "webdav_sync"
    }

    /**
     * The clear data singleton.
     */
    public data object ClearData : MorphSheet {
        override val stackKey: String = "clear_data"
    }

    /**
     * The site config singleton.
     */
    public data object SiteConfig : MorphSheet {
        override val stackKey: String = "site_config"
    }

    /**
     * The reader mode singleton.
     */
    public data object ReaderMode : MorphSheet {
        override val stackKey: String = "reader_mode"
    }

    /**
     * The toolbars singleton.
     */
    public data object Toolbars : MorphSheet {
        override val stackKey: String = "toolbars"
    }

    /**
     * The privacy singleton.
     */
    public data object Privacy : MorphSheet {
        override val stackKey: String = "privacy"
    }

    /**
     * The advanced singleton.
     */
    public data object Advanced : MorphSheet {
        override val stackKey: String = "advanced"
    }

    /**
     * The password manager singleton.
     */
    public data object PasswordManager : MorphSheet {
        override val stackKey: String = "password_manager"
    }

    /**
     * The customization singleton.
     */
    public data object Customization : MorphSheet {
        override val stackKey: String = "customization"
    }

    /**
     * The customize menu singleton.
     */
    public data object CustomizeMenu : MorphSheet {
        override val stackKey: String = "customize_menu"
    }

    /**
     * The customize context menu singleton.
     */
    public data object CustomizeContextMenu : MorphSheet {
        override val stackKey: String = "customize_context_menu"
    }

    /**
     * The proxy settings singleton.
     */
    public data object ProxySettings : MorphSheet {
        override val stackKey: String = "proxy_settings"
    }

    /**
     * The dns settings singleton.
     */
    public data object DnsSettings : MorphSheet {
        override val stackKey: String = "dns_settings"
    }

    /**
     * The font settings singleton.
     */
    public data object FontSettings : MorphSheet {
        override val stackKey: String = "font_settings"
    }

    /**
     * The theme settings singleton.
     */
    public data object ThemeSettings : MorphSheet {
        override val stackKey: String = "theme_settings"
    }

    /**
     * The about singleton.
     */
    public data object About : MorphSheet {
        override val stackKey: String = "about"
    }

    /**
     * The picker.
     * @param sheet The sheet.
     */
    public data class Picker(val sheet: NoxSheet) : MorphSheet {
        override val stackKey: String = "picker_${sheet::class.simpleName}"
    }
}

/**
 * Defines the contract for nox route.
 */
@Serializable
public sealed interface NoxRoute {
    /**
     * The browser route.
     */
    @Serializable public data object Browser : NoxRoute

    /**
     * The home route.
     */
    @Serializable public data object Home : NoxRoute

    /**
     * The tabs route.
     */
    @Serializable public data object Tabs : NoxRoute

    /**
     * The menu route.
     */
    @Serializable public data object Menu : NoxRoute

    /**
     * The tools route.
     */
    @Serializable public data object Tools : NoxRoute

    /**
     * The bookmarks route.
     */
    @Serializable public data object Bookmarks : NoxRoute

    /**
     * The history route.
     */
    @Serializable public data object History : NoxRoute

    /**
     * The downloads route.
     */
    @Serializable public data object Downloads : NoxRoute

    /**
     * The saved pages route.
     */
    @Serializable public data object SavedPages : NoxRoute

    /**
     * The resource sniffer route.
     */
    @Serializable public data object ResourceSniffer : NoxRoute

    /**
     * The network log route.
     */
    @Serializable public data object NetworkLog : NoxRoute

    /**
     * The ad blocking route.
     */
    @Serializable public data object AdBlocking : NoxRoute

    /**
     * The scripts route.
     */
    @Serializable public data object Scripts : NoxRoute

    /**
     * The web dav sync route.
     */
    @Serializable public data object WebDavSync : NoxRoute

    /**
     * The settings route.
     */
    @Serializable public data object Settings : NoxRoute

    /**
     * The clear data route.
     */
    @Serializable public data object ClearData : NoxRoute

    /**
     * The site config route.
     */
    @Serializable public data object SiteConfig : NoxRoute

    /**
     * The reader mode route.
     */
    @Serializable public data object ReaderMode : NoxRoute

    /**
     * The toolbars route.
     */
    @Serializable public data object Toolbars : NoxRoute

    /**
     * The privacy route.
     */
    @Serializable public data object Privacy : NoxRoute

    /**
     * The advanced route.
     */
    @Serializable public data object Advanced : NoxRoute

    /**
     * The password manager route.
     */
    @Serializable public data object PasswordManager : NoxRoute

    /**
     * The customization route.
     */
    @Serializable public data object Customization : NoxRoute

    /**
     * The customize menu route.
     */
    @Serializable public data object CustomizeMenu : NoxRoute

    /**
     * The customize context menu route.
     */
    @Serializable public data object CustomizeContextMenu : NoxRoute

    /**
     * The proxy settings route.
     */
    @Serializable public data object ProxySettings : NoxRoute

    /**
     * The dns settings route.
     */
    @Serializable public data object DnsSettings : NoxRoute

    /**
     * The font settings route.
     */
    @Serializable public data object FontSettings : NoxRoute

    /**
     * The theme settings route.
     */
    @Serializable public data object ThemeSettings : NoxRoute

    /**
     * The about route.
     */
    @Serializable public data object About : NoxRoute
}

/**
 * The browser tab.
 */
public data class BrowserTab(
    /**
     * The unique id.
     */
    val id: Long,
    /**
     * The title of the browser tab.
     */
    val title: String,
    /**
     * The URL of the browser tab.
     */
    val url: String,
    /**
     * The domain of the browser tab.
     */
    val domain: String,
    /**
     * Whether it is homepage.
     */
    val isHomepage: Boolean = true,
    /**
     * Whether it is incognito.
     */
    val isIncognito: Boolean = false,
    /**
     * Whether it is desktop site.
     */
    val isDesktopSite: Boolean = false,
    /**
     * Whether it has can go back.
     */
    val canGoBack: Boolean = false,
    /**
     * Whether it has can go forward.
     */
    val canGoForward: Boolean = false,
    /**
     * The progress of the browser tab.
     */
    val progress: Int = DEFAULT_PROGRESS,
    /**
     * Whether it is loading.
     */
    val isLoading: Boolean = false,
    /**
     * The error message of the browser tab.
     */
    val errorMessage: String? = null,
    /**
     * The technical detail of a page load failure, for diagnostics.
     */
    val errorDetail: String? = null,
    /**
     * The last HTTPS-only block of this tab, when a navigation was refused.
     */
    val httpsOnlyBlock: HttpsOnlyPageBlock? = null,
    /**
     * Whether an HTTP to HTTPS upgrade of this tab failed.
     */
    val httpsOnlyUpgradeFailed: Boolean = false,
    /**
     * The original HTTP URL of a failed upgrade, kept only in memory for explicit recovery.
     */
    val httpsOnlyUpgradeFailedUrl: String? = null,
)

/**
 * A navigation blocked by the HTTPS-only policy.
 *
 * The code is a stable diagnostic code and [url] is kept only for the
 * in-memory recovery actions of this tab. It is not part of settings or backup.
 */
public data class HttpsOnlyPageBlock(
    /**
     * The stable diagnostic code of the block.
     */
    val code: String,
    /**
     * The blocked URL, kept only for a user-initiated retry.
     */
    val url: String,
    /**
     * The canonical blocked host, bracketed for IPv6.
     */
    val host: String,
    /**
     * The blocked HTTP port, or zero when the URL had no usable origin.
     */
    val port: Int,
)

/**
 * Returns this tab showing the friendly page error [message] and its technical [detail].
 * @param message the already-localized friendly message.
 * @param detail the original technical detail, if available.
 */
public fun BrowserTab.withPageError(message: String, detail: String?): BrowserTab =
    copy(
        isLoading = false,
        progress = DEFAULT_PROGRESS,
        errorMessage = message,
        errorDetail = detail,
        httpsOnlyBlock = null,
    )

/**
 * Returns this tab showing an HTTPS-only block plus its safe diagnostic [detail].
 * @param message the already-localized friendly message.
 * @param block the blocked navigation metadata.
 */
public fun BrowserTab.withHttpsOnlyBlock(message: String, block: HttpsOnlyPageBlock): BrowserTab =
    copy(
        isLoading = false,
        progress = DEFAULT_PROGRESS,
        errorMessage = message,
        errorDetail = block.code,
        httpsOnlyBlock = block,
        httpsOnlyUpgradeFailed = false,
        httpsOnlyUpgradeFailedUrl = null,
    )

/**
 * Returns the recovery metadata of this tab: the blocked navigation or the
 * original HTTP URL of a failed upgrade, whichever applies.
 */
internal fun BrowserTab.httpsOnlyRecoveryBlock(): HttpsOnlyPageBlock? = httpsOnlyBlock ?: failedUpgradeRecovery()

/**
 * Returns this tab without an HTTPS-only error card, keeping ordinary page errors intact.
 *
 * Turning the policy off clears only the block/upgrade recovery state and the
 * error it produced; unrelated load errors keep their existing behavior.
 */
internal fun BrowserTab.withoutHttpsOnlyRecovery(): BrowserTab =
    if (httpsOnlyBlock != null || httpsOnlyUpgradeFailed) {
        clearPageError()
    } else {
        this
    }

private fun BrowserTab.failedUpgradeRecovery(): HttpsOnlyPageBlock? =
    httpsOnlyUpgradeFailedUrl
        ?.takeIf { httpsOnlyUpgradeFailed && it.isNotBlank() }
        ?.let { url ->
            HttpsOnlyOrigins.httpOrigin(url)?.let { origin ->
                HttpsOnlyPageBlock(
                    code = HttpsOnlyCodes.HTTP_BLOCKED,
                    url = url,
                    host = origin.host,
                    port = origin.port,
                )
            }
        }

/**
 * Returns this tab with its page error message and technical detail cleared.
 */
public fun BrowserTab.clearPageError(): BrowserTab =
    copy(
        errorMessage = null,
        errorDetail = null,
        httpsOnlyBlock = null,
        httpsOnlyUpgradeFailed = false,
        httpsOnlyUpgradeFailedUrl = null,
    )

/**
 * The closed tab snapshot.
 */
public data class ClosedTabSnapshot(
    /**
     * The tab of the closed tab snapshot.
     */
    val tab: BrowserTab,
    /**
     * The index of the closed tab snapshot.
     */
    val index: Int,
)

/**
 * The class options.
 * @param label The label.
 */
public enum class SniffedCategory(public val label: String) {
    /**
     * The video entry.
     */
    VIDEO("Video"),

    /**
     * The audio entry.
     */
    AUDIO("Audio"),

    /**
     * The image entry.
     */
    IMAGE("Gambar"),

    /**
     * The other entry.
     */
    OTHER("Lainnya"),
}

/**
 * The sniffed resource.
 */
public data class SniffedResource(
    /**
     * The unique id.
     */
    val id: String,
    /**
     * The tab id of the sniffed resource.
     */
    val tabId: Long,
    /**
     * The URL of the sniffed resource.
     */
    val url: String,
    /**
     * The title of the sniffed resource.
     */
    val title: String,
    /**
     * The category of the sniffed resource.
     */
    val category: SniffedCategory,
    /**
     * The mime hint of the sniffed resource.
     */
    val mimeHint: String = "",
    /**
     * The detected at of the sniffed resource.
     */
    val detectedAt: Long = System.currentTimeMillis(),
)

/**
 * The network log entry.
 */
public data class NetworkLogEntry(
    /**
     * The unique id.
     */
    val id: Long,
    /**
     * The tab id of the network log entry.
     */
    val tabId: Long,
    /**
     * The method of the network log entry.
     */
    val method: String,
    /**
     * The URL of the network log entry.
     */
    val url: String,
    /**
     * The domain of the network log entry.
     */
    val domain: String,
    /**
     * The resource type of the network log entry.
     */
    val resourceType: String,
    /**
     * Whether it has blocked.
     */
    val blocked: Boolean,
    /**
     * The timestamp of the network log entry.
     */
    val timestamp: Long = System.currentTimeMillis(),
)

/**
 * The read aloud state.
 */
public data class ReadAloudState(
    /**
     * Whether it is active.
     */
    val isActive: Boolean = false,
    /**
     * Whether it is speaking.
     */
    val isSpeaking: Boolean = false,
    /**
     * Whether it is paused.
     */
    val isPaused: Boolean = false,
    /**
     * The title of the read aloud.
     */
    val title: String = "",
    /**
     * The current chunk of the read aloud.
     */
    val currentChunk: Int = 0,
    /**
     * The total chunks of the read aloud.
     */
    val totalChunks: Int = 0,
    /**
     * The speech rate of the read aloud.
     */
    val speechRate: Float = 1.0f,
)

/**
 * The web context menu target.
 */
public data class WebContextMenuTarget(
    /**
     * The link url of the web context menu target.
     */
    val linkUrl: String? = null,
    /**
     * The image url of the web context menu target.
     */
    val imageUrl: String? = null,
    /**
     * The extra text of the web context menu target.
     */
    val extraText: String? = null,
    /**
     * The hit type label of the web context menu target.
     */
    val hitTypeLabel: String = "Halaman",
    /**
     * The page url of the web context menu target.
     */
    val pageUrl: String? = null,
    /**
     * The page title of the web context menu target.
     */
    val pageTitle: String? = null,
)

/**
 * The pending password save.
 */
public data class PendingPasswordSave(
    /**
     * The domain of the pending password save.
     */
    val domain: String,
    /**
     * The URL of the pending password save.
     */
    val url: String,
    /**
     * The username of the pending password save.
     */
    val username: String,
    /**
     * The password of the pending password save.
     */
    val password: String,
)

/**
 * Defines the contract for nox sheet.
 */
public sealed interface NoxSheet {
    /**
     * The title.
     */
    public val title: String

    /**
     * The subtitle.
     */
    public val subtitle: String?

    /**
     * The title string resource that is rendered for this sheet.
     */
    public val titleRes: Int

    /**
     * The subtitle string resource that is rendered for this sheet, or null when it has none.
     */
    public val subtitleRes: Int?

    /**
     * The padam confirm.
     */
    public data class PadamConfirm(
        /**
         * The tab count of the padam confirm.
         */
        val tabCount: Int,
        override val title: String = "Padam sesi?",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_padam_title

        override val subtitleRes: Int? = null
    }

    /**
     * The clear on exit.
     */
    public data class ClearOnExit(
        override val title: String = "Clear data on exit",
        override val subtitle: String? = "Pilih data yang akan dihapus sebelum keluar.",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_clear_on_exit_title

        override val subtitleRes: Int? = R.string.browser_sheet_clear_on_exit_subtitle
    }

    /**
     * The user agent picker.
     */
    public data class UserAgentPicker(
        /**
         * The current of the user agent picker.
         */
        val current: String,
        /**
         * The list of options.
         */
        val options: List<String>,
        override val title: String = "User-agent",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_menu_user_agent

        override val subtitleRes: Int? = null
    }

    /**
     * The custom user agent input.
     */
    public data class CustomUserAgentInput(
        override val title: String = "User-agent kustom",
        override val subtitle: String? = "Ditambahkan ke daftar User-agent.",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_custom_user_agent_title

        override val subtitleRes: Int? = R.string.browser_sheet_custom_user_agent_subtitle
    }

    /**
     * The search engine picker.
     */
    public data class SearchEnginePicker(
        /**
         * The current of the search engine picker.
         */
        val current: String,
        /**
         * The list of options.
         */
        val options: List<String>,
        override val title: String = "Search settings",
        override val subtitle: String? = "Keyword shortcut per mesin (gg, bd, bn, yh, sp, dd, yx)",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_search_settings_title

        override val subtitleRes: Int? = R.string.browser_sheet_search_settings_subtitle
    }

    /**
     * The custom search engine input.
     */
    public data class CustomSearchEngineInput(
        override val title: String = "Mesin pencari kustom",
        override val subtitle: String? = "Format URL menggunakan %s untuk kueri.",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_custom_search_engine_title

        override val subtitleRes: Int? = R.string.browser_sheet_custom_search_engine_subtitle
    }

    /**
     * The homepage picker.
     */
    public data class HomepagePicker(
        /**
         * The current of the homepage picker.
         */
        val current: String,
        /**
         * The list of options.
         */
        val options: List<String>,
        override val title: String = "Homepage",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.tabs_homepage_label

        override val subtitleRes: Int? = null
    }

    /**
     * The custom homepage url input.
     */
    public data class CustomHomepageUrlInput(
        /**
         * The current url of the custom homepage url input.
         */
        val currentUrl: String,
        override val title: String = "URL Homepage",
        override val subtitle: String? = "Masukkan alamat web yang dibuka sebagai Homepage.",
    ) : NoxSheet {
        override val titleRes: Int = R.string.homepage_url_label

        override val subtitleRes: Int? = R.string.browser_sheet_custom_homepage_subtitle
    }

    /**
     * The download location picker.
     */
    public data class DownloadLocationPicker(
        /**
         * The current of the download location picker.
         */
        val current: String,
        override val title: String = "Download location",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_download_location_title

        override val subtitleRes: Int? = null
    }

    /**
     * The right sidebar picker.
     */
    public data class RightSidebarPicker(
        /**
         * The current of the right sidebar picker.
         */
        val current: String,
        override val title: String = "Right sidebar",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_right_sidebar_title

        override val subtitleRes: Int? = null
    }

    /**
     * The address bar button picker.
     */
    public data class AddressBarButtonPicker(
        /**
         * The current of the address bar button picker.
         */
        val current: String,
        override val title: String = "Address bar button",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_address_bar_button_title

        override val subtitleRes: Int? = null
    }

    /**
     * The tab display form picker.
     */
    public data class TabDisplayFormPicker(
        /**
         * The current of the tab display form picker.
         */
        val current: String,
        override val title: String = "Tab display",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_tab_display_title

        override val subtitleRes: Int? = null
    }

    /**
     * The video player picker.
     */
    public data class VideoPlayerPicker(
        /**
         * The current of the video player picker.
         */
        val current: String,
        override val title: String = "External video player",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_video_player_title

        override val subtitleRes: Int? = null
    }

    /**
     * The ad blocking preview.
     */
    public data class AdBlockingPreview(
        override val title: String = "Ad blocking",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_menu_ad_blocking

        override val subtitleRes: Int? = null
    }

    /**
     * The text size quick picker.
     */
    public data class TextSizeQuickPicker(
        /**
         * The current percent of the text size quick picker.
         */
        val currentPercent: Int,
        override val title: String = "Text size",
        override val subtitle: String? = "Ukuran teks halaman web",
    ) : NoxSheet {
        override val titleRes: Int = R.string.settings_text_size

        override val subtitleRes: Int? = R.string.browser_sheet_text_size_subtitle
    }

    /**
     * The orientation picker.
     */
    public data class OrientationPicker(
        /**
         * The current of the orientation picker.
         */
        val current: String,
        override val title: String = "Orientation",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_menu_orientation

        override val subtitleRes: Int? = null
    }

    /**
     * The language picker.
     */
    public data class LanguagePicker(
        /**
         * The current of the language picker.
         */
        val current: String,
        override val title: String = "Language",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.settings_language_title

        override val subtitleRes: Int? = null
    }

    /**
     * The font picker.
     */
    public data class FontPicker(
        /**
         * The current of the font picker.
         */
        val current: String,
        override val title: String = "Font",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_font_title

        override val subtitleRes: Int? = null
    }

    /**
     * The translate picker.
     */
    public data class TranslatePicker(
        /**
         * The current lang of the translate picker.
         */
        val currentLang: String,
        override val title: String = "Translate halaman",
        override val subtitle: String? = "Pilih bahasa tujuan terjemahan",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_translate_title

        override val subtitleRes: Int? = R.string.browser_sheet_translate_subtitle
    }

    /**
     * The report abuse sheet.
     */
    public data class ReportAbuseSheet(
        /**
         * The URL of the report abuse sheet.
         */
        val url: String,
        /**
         * The domain of the report abuse sheet.
         */
        val domain: String,
        override val title: String = "Report abuse",
        override val subtitle: String? = "Laporkan situs berbahaya atau blokir domain",
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_menu_report_abuse

        override val subtitleRes: Int? = R.string.browser_sheet_report_abuse_subtitle
    }

    /**
     * The page info sheet.
     */
    public data class PageInfoSheet(
        /**
         * The page title of the page info sheet.
         */
        val pageTitle: String,
        /**
         * The URL of the page info sheet.
         */
        val url: String,
        /**
         * The domain of the page info sheet.
         */
        val domain: String,
        /**
         * Whether it is https.
         */
        val isHttps: Boolean,
        /**
         * The blocked count of the page info sheet.
         */
        val blockedCount: Int,
        /**
         * The session blocked count of the page info sheet.
         */
        val sessionBlockedCount: Int = 0,
        /**
         * Whether it is ad block active.
         */
        val isAdBlockActive: Boolean = true,
        /**
         * Whether HTTPS-only is currently enabled.
         */
        val httpsOnlyEnabled: Boolean = false,
        /**
         * Whether the current HTTP page is on the explicit allowlist.
         */
        val httpAllowlisted: Boolean = false,
        /**
         * Whether TLS warnings are being ignored for this HTTPS page.
         */
        val sslBypass: Boolean = false,
        /**
         * Whether the TLS bypass is disabled because HTTPS-only is on.
         */
        val sslBypassBlocked: Boolean = false,
        /**
         * Whether the current tab was blocked by HTTPS-only.
         */
        val blocked: Boolean = false,
        /**
         * Whether an HTTP to HTTPS upgrade of the current tab failed.
         */
        val upgradeFailed: Boolean = false,
        override val title: String = "Page info",
        override val subtitle: String? = null,
    ) : NoxSheet {
        override val titleRes: Int = R.string.browser_sheet_page_info_title

        override val subtitleRes: Int? = null
    }
}

/**
 * The nox toast state.
 */
public data class NoxToastState(
    /**
     * The unique id.
     */
    val id: Long = 0L,
    /**
     * The message of the nox toast.
     */
    val message: String,
    /**
     * Whether it has can undo.
     */
    val canUndo: Boolean = false,
)

/**
 * The class options.
 */
public enum class ReaderBlockType {
    /**
     * The heading entry.
     */
    HEADING,

    /**
     * The subheading entry.
     */
    SUBHEADING,

    /**
     * The paragraph entry.
     */
    PARAGRAPH,

    /**
     * The quote entry.
     */
    QUOTE,

    /**
     * The list item entry.
     */
    LIST_ITEM,

    /**
     * The code entry.
     */
    CODE,
}

/**
 * The reader block.
 */
public data class ReaderBlock(
    /**
     * The type of the reader block.
     */
    val type: ReaderBlockType,
    /**
     * The text of the reader block.
     */
    val text: String,
)

/**
 * The reader content.
 */
public data class ReaderContent(
    /**
     * The title of the reader content.
     */
    val title: String,
    /**
     * The byline of the reader content.
     */
    val byline: String,
    /**
     * The list of paragraphs.
     */
    val paragraphs: List<String>,
    /**
     * The list of blocks.
     */
    val blocks: List<ReaderBlock> = paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) },
    /**
     * The site name of the reader content.
     */
    val siteName: String = "",
    /**
     * The published time of the reader content.
     */
    val publishedTime: String = "",
    /**
     * The word count of the reader content.
     */
    val wordCount: Int = 0,
    /**
     * The estimated read minutes of the reader content.
     */
    val estimatedReadMinutes: Int = 1,
    /**
     * The stripped clutter count of the reader content.
     */
    val strippedClutterCount: Int = 0,
    /**
     * Whether it is article extracted.
     */
    val isArticleExtracted: Boolean = true,
)

/**
 * The dns test state.
 */
public data class DnsTestState(
    /**
     * Whether it is loading.
     */
    val isLoading: Boolean = false,
    /**
     * The domain of the dns test.
     */
    val domain: String = "",
    /**
     * The list of addresses.
     */
    val addresses: List<String> = emptyList(),
    /**
     * The latency ms of the dns test.
     */
    val latencyMs: Long = 0L,
    /**
     * The endpoint label of the dns test.
     */
    val endpointLabel: String = "",
    /**
     * The error of the dns test.
     */
    val error: String? = null,
    /**
     * The technical detail of a dns test failure, for diagnostics.
     */
    val errorDetail: String? = null,
)

/**
 * The global loading state.
 */
public data class GlobalLoadingState(
    /**
     * Whether it is loading.
     */
    val isLoading: Boolean = false,
    /**
     * The message of the global loading.
     */
    val message: String = "",
    /**
     * Whether it has blocks input.
     */
    val blocksInput: Boolean = true,
)

/**
 * The custom video view state.
 */
public data class CustomVideoViewState(
    /**
     * The tab id of the custom video view.
     */
    val tabId: Long,
    /**
     * The view of the custom video view.
     */
    val view: android.view.View,
    /**
     * The callback of the custom video view.
     */
    val callback: android.webkit.WebChromeClient.CustomViewCallback,
)

/**
 * The pending file chooser request.
 */
public data class PendingFileChooserRequest(
    /**
     * The unique id.
     */
    val id: Long,
    /**
     * The params of the pending file chooser request.
     */
    val params: android.webkit.WebChromeClient.FileChooserParams?,
)

/**
 * The pending popup request.
 */
public data class PendingPopupRequest(
    /**
     * The source tab id of the pending popup request.
     */
    val sourceTabId: Long,
    /**
     * Whether it is incognito.
     */
    val isIncognito: Boolean,
    /**
     * The URL of the pending popup request.
     */
    val url: String,
)

/**
 * The pending web permission request.
 */
public data class PendingWebPermissionRequest(
    /**
     * The unique id.
     */
    val id: Long,
    /**
     * The list of android permissions.
     */
    val androidPermissions: List<String>,
    /**
     * The on result of the pending web permission request.
     */
    val onResult: (Map<String, Boolean>) -> Unit,
)

/**
 * The pending external app request.
 */
public data class PendingExternalAppRequest(
    /**
     * The tab id of the pending external app request.
     */
    val tabId: Long,
    /**
     * The URL of the pending external app request.
     */
    val url: String,
)
