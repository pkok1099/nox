package com.onlasdan.nox.ui.state

import kotlinx.serialization.Serializable

/**
 * The class options.
 */
public enum class PillPanelMode {
    COLLAPSED,
    TABS,
    MENU,
    SETTINGS,
}

/**
 * The class options.
 */
public enum class MenuSheetAnchor {
    Expanded,
    Half,
    Dismissed,
}

@Serializable
/**
 * Defines the contract for pill nav route.
 */
public sealed interface PillNavRoute {
    @Serializable
    /**
     * The main content singleton.
     */
    public data object MainContent : PillNavRoute

    @Serializable
    /**
     * The tabs singleton.
     */
    public data object Tabs : PillNavRoute

    @Serializable
    /**
     * The menu singleton.
     */
    public data object Menu : PillNavRoute

    @Serializable
    /**
     * The settings singleton.
     */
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
     */
    public data object History : MorphSheet {
        override val stackKey: String = "history"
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
     */
    public data class Picker(val sheet: NoxSheet) : MorphSheet {
        override val stackKey: String = "picker_${sheet::class.simpleName}"
    }
}

@Serializable
/**
 * Defines the contract for nox route.
 */
public sealed interface NoxRoute {
    @Serializable public data object Browser : NoxRoute

    @Serializable public data object Home : NoxRoute

    @Serializable public data object Tabs : NoxRoute

    @Serializable public data object Menu : NoxRoute

    @Serializable public data object Tools : NoxRoute

    @Serializable public data object Bookmarks : NoxRoute

    @Serializable public data object History : NoxRoute

    @Serializable public data object Downloads : NoxRoute

    @Serializable public data object SavedPages : NoxRoute

    @Serializable public data object ResourceSniffer : NoxRoute

    @Serializable public data object NetworkLog : NoxRoute

    @Serializable public data object AdBlocking : NoxRoute

    @Serializable public data object Scripts : NoxRoute

    @Serializable public data object WebDavSync : NoxRoute

    @Serializable public data object Settings : NoxRoute

    @Serializable public data object ClearData : NoxRoute

    @Serializable public data object SiteConfig : NoxRoute

    @Serializable public data object ReaderMode : NoxRoute

    @Serializable public data object Toolbars : NoxRoute

    @Serializable public data object Privacy : NoxRoute

    @Serializable public data object Advanced : NoxRoute

    @Serializable public data object PasswordManager : NoxRoute

    @Serializable public data object Customization : NoxRoute

    @Serializable public data object CustomizeMenu : NoxRoute

    @Serializable public data object CustomizeContextMenu : NoxRoute

    @Serializable public data object ProxySettings : NoxRoute

    @Serializable public data object DnsSettings : NoxRoute

    @Serializable public data object FontSettings : NoxRoute

    @Serializable public data object ThemeSettings : NoxRoute

    @Serializable public data object About : NoxRoute
}

/**
 * The browser tab.
 */
public data class BrowserTab(
    val id: Long,
    val title: String,
    val url: String,
    val domain: String,
    val isHomepage: Boolean = true,
    val isIncognito: Boolean = false,
    val isDesktopSite: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * The closed tab snapshot.
 */
public data class ClosedTabSnapshot(
    val tab: BrowserTab,
    val index: Int,
)

/**
 * The class options.
 */
public enum class SniffedCategory(public val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    IMAGE("Gambar"),
    OTHER("Lainnya"),
}

/**
 * The sniffed resource.
 */
public data class SniffedResource(
    val id: String,
    val tabId: Long,
    val url: String,
    val title: String,
    val category: SniffedCategory,
    val mimeHint: String = "",
    val detectedAt: Long = System.currentTimeMillis(),
)

/**
 * The network log entry.
 */
public data class NetworkLogEntry(
    val id: Long,
    val tabId: Long,
    val method: String,
    val url: String,
    val domain: String,
    val resourceType: String,
    val blocked: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

/**
 * The read aloud state.
 */
public data class ReadAloudState(
    val isActive: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val title: String = "",
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val speechRate: Float = 1.0f,
)

/**
 * The web context menu target.
 */
public data class WebContextMenuTarget(
    val linkUrl: String? = null,
    val imageUrl: String? = null,
    val extraText: String? = null,
    val hitTypeLabel: String = "Halaman",
    val pageUrl: String? = null,
    val pageTitle: String? = null,
)

/**
 * The pending password save.
 */
public data class PendingPasswordSave(
    val domain: String,
    val url: String,
    val username: String,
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
     * The padam confirm.
     */
    public data class PadamConfirm(
        val tabCount: Int,
        override val title: String = "Padam sesi?",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The clear on exit.
     */
    public data class ClearOnExit(
        override val title: String = "Clear data on exit",
        override val subtitle: String? = "Pilih data yang akan dihapus sebelum keluar.",
    ) : NoxSheet

    /**
     * The user agent picker.
     */
    public data class UserAgentPicker(
        val current: String,
        val options: List<String>,
        override val title: String = "User-agent",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The custom user agent input.
     */
    public data class CustomUserAgentInput(
        override val title: String = "User-agent kustom",
        override val subtitle: String? = "Ditambahkan ke daftar User-agent.",
    ) : NoxSheet

    /**
     * The search engine picker.
     */
    public data class SearchEnginePicker(
        val current: String,
        val options: List<String>,
        override val title: String = "Search settings",
        override val subtitle: String? = "Keyword shortcut per mesin (gg, bd, bn, yh, sp, dd, yx)",
    ) : NoxSheet

    /**
     * The custom search engine input.
     */
    public data class CustomSearchEngineInput(
        override val title: String = "Mesin pencari kustom",
        override val subtitle: String? = "Format URL menggunakan %s untuk kueri.",
    ) : NoxSheet

    /**
     * The homepage picker.
     */
    public data class HomepagePicker(
        val current: String,
        val options: List<String>,
        override val title: String = "Homepage",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The custom homepage url input.
     */
    public data class CustomHomepageUrlInput(
        val currentUrl: String,
        override val title: String = "URL Homepage",
        override val subtitle: String? = "Masukkan alamat web yang dibuka sebagai Homepage.",
    ) : NoxSheet

    /**
     * The download manager picker.
     */
    public data class DownloadManagerPicker(
        val current: String,
        override val title: String = "Download manager",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The download location picker.
     */
    public data class DownloadLocationPicker(
        val current: String,
        override val title: String = "Download location",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The right sidebar picker.
     */
    public data class RightSidebarPicker(
        val current: String,
        override val title: String = "Right sidebar",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The address bar button picker.
     */
    public data class AddressBarButtonPicker(
        val current: String,
        override val title: String = "Address bar button",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The tab display form picker.
     */
    public data class TabDisplayFormPicker(
        val current: String,
        override val title: String = "Tab display",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The video player picker.
     */
    public data class VideoPlayerPicker(
        val current: String,
        override val title: String = "External video player",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The ad blocking preview.
     */
    public data class AdBlockingPreview(
        override val title: String = "Ad blocking",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The text size quick picker.
     */
    public data class TextSizeQuickPicker(
        val currentPercent: Int,
        override val title: String = "Text size",
        override val subtitle: String? = "Ukuran teks halaman web",
    ) : NoxSheet

    /**
     * The orientation picker.
     */
    public data class OrientationPicker(
        val current: String,
        override val title: String = "Orientation",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The language picker.
     */
    public data class LanguagePicker(
        val current: String,
        override val title: String = "Language",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The font picker.
     */
    public data class FontPicker(
        val current: String,
        override val title: String = "Font",
        override val subtitle: String? = null,
    ) : NoxSheet

    /**
     * The translate picker.
     */
    public data class TranslatePicker(
        val currentLang: String,
        override val title: String = "Translate halaman",
        override val subtitle: String? = "Pilih bahasa tujuan terjemahan",
    ) : NoxSheet

    /**
     * The report abuse sheet.
     */
    public data class ReportAbuseSheet(
        val url: String,
        val domain: String,
        override val title: String = "Report abuse",
        override val subtitle: String? = "Laporkan situs berbahaya atau blokir domain",
    ) : NoxSheet

    /**
     * The page info sheet.
     */
    public data class PageInfoSheet(
        val pageTitle: String,
        val url: String,
        val domain: String,
        val isHttps: Boolean,
        val blockedCount: Int,
        val sessionBlockedCount: Int = 0,
        val isAdBlockActive: Boolean = true,
        override val title: String = "Page info",
        override val subtitle: String? = null,
    ) : NoxSheet
}

/**
 * The nox toast state.
 */
public data class NoxToastState(
    val id: Long = 0L,
    val message: String,
    val canUndo: Boolean = false,
)

/**
 * The class options.
 */
public enum class ReaderBlockType {
    HEADING,
    SUBHEADING,
    PARAGRAPH,
    QUOTE,
    LIST_ITEM,
    CODE,
}

/**
 * The reader block.
 */
public data class ReaderBlock(
    val type: ReaderBlockType,
    val text: String,
)

/**
 * The reader content.
 */
public data class ReaderContent(
    val title: String,
    val byline: String,
    val paragraphs: List<String>,
    val blocks: List<ReaderBlock> = paragraphs.map { ReaderBlock(ReaderBlockType.PARAGRAPH, it) },
    val siteName: String = "",
    val publishedTime: String = "",
    val wordCount: Int = 0,
    val estimatedReadMinutes: Int = 1,
    val strippedClutterCount: Int = 0,
    val isArticleExtracted: Boolean = true,
)

/**
 * The dns test state.
 */
public data class DnsTestState(
    val isLoading: Boolean = false,
    val domain: String = "",
    val addresses: List<String> = emptyList(),
    val latencyMs: Long = 0L,
    val endpointLabel: String = "",
    val error: String? = null,
)

/**
 * The global loading state.
 */
public data class GlobalLoadingState(
    val isLoading: Boolean = false,
    val message: String = "",
    val blocksInput: Boolean = true,
)

/**
 * The custom video view state.
 */
public data class CustomVideoViewState(
    val tabId: Long,
    val view: android.view.View,
    val callback: android.webkit.WebChromeClient.CustomViewCallback,
)

/**
 * The pending file chooser request.
 */
public data class PendingFileChooserRequest(
    val id: Long,
    val params: android.webkit.WebChromeClient.FileChooserParams?,
)

/**
 * The pending popup request.
 */
public data class PendingPopupRequest(
    val sourceTabId: Long,
    val isIncognito: Boolean,
    val url: String,
)

/**
 * The pending web permission request.
 */
public data class PendingWebPermissionRequest(
    val id: Long,
    val androidPermissions: List<String>,
    val onResult: (Map<String, Boolean>) -> Unit,
)

/**
 * The pending external app request.
 */
public data class PendingExternalAppRequest(
    val tabId: Long,
    val url: String,
)
