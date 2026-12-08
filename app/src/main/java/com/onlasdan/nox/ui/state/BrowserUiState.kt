package com.onlasdan.nox.ui.state

import kotlinx.serialization.Serializable

enum class PillPanelMode {
    COLLAPSED,
    TABS,
    MENU,
    SETTINGS,
}

enum class MenuSheetAnchor {
    Expanded,
    Half,
    Dismissed,
}

@Serializable
sealed interface PillNavRoute {
    @Serializable
    data object MainContent : PillNavRoute

    @Serializable
    data object Tabs : PillNavRoute

    @Serializable
    data object Menu : PillNavRoute

    @Serializable
    data object Settings : PillNavRoute
}

sealed interface MorphSheet {
    val stackKey: String
    val isRootDockTab: Boolean get() = false

    data object Tabs : MorphSheet {
        override val stackKey = "tabs"
        override val isRootDockTab = true
    }

    data object Menu : MorphSheet {
        override val stackKey = "menu"
        override val isRootDockTab = true
    }

    data object Settings : MorphSheet {
        override val stackKey = "settings"
        override val isRootDockTab = true
    }

    data object Tools : MorphSheet {
        override val stackKey = "tools"
    }

    data object Bookmarks : MorphSheet {
        override val stackKey = "bookmarks"
    }

    data object History : MorphSheet {
        override val stackKey = "history"
    }

    data object Downloads : MorphSheet {
        override val stackKey = "downloads"
    }

    data object SavedPages : MorphSheet {
        override val stackKey = "saved_pages"
    }

    data object ResourceSniffer : MorphSheet {
        override val stackKey = "resource_sniffer"
    }

    data object NetworkLog : MorphSheet {
        override val stackKey = "network_log"
    }

    data object AdBlocking : MorphSheet {
        override val stackKey = "ad_blocking"
    }

    data object Scripts : MorphSheet {
        override val stackKey = "scripts"
    }

    data object WebDavSync : MorphSheet {
        override val stackKey = "webdav_sync"
    }

    data object ClearData : MorphSheet {
        override val stackKey = "clear_data"
    }

    data object SiteConfig : MorphSheet {
        override val stackKey = "site_config"
    }

    data object ReaderMode : MorphSheet {
        override val stackKey = "reader_mode"
    }

    data object Toolbars : MorphSheet {
        override val stackKey = "toolbars"
    }

    data object Privacy : MorphSheet {
        override val stackKey = "privacy"
    }

    data object Advanced : MorphSheet {
        override val stackKey = "advanced"
    }

    data object PasswordManager : MorphSheet {
        override val stackKey = "password_manager"
    }

    data object Customization : MorphSheet {
        override val stackKey = "customization"
    }

    data object CustomizeMenu : MorphSheet {
        override val stackKey = "customize_menu"
    }

    data object CustomizeContextMenu : MorphSheet {
        override val stackKey = "customize_context_menu"
    }

    data object ProxySettings : MorphSheet {
        override val stackKey = "proxy_settings"
    }

    data object DnsSettings : MorphSheet {
        override val stackKey = "dns_settings"
    }

    data object FontSettings : MorphSheet {
        override val stackKey = "font_settings"
    }

    data object ThemeSettings : MorphSheet {
        override val stackKey = "theme_settings"
    }

    data object About : MorphSheet {
        override val stackKey = "about"
    }

    data class Picker(val sheet: NoxSheet) : MorphSheet {
        override val stackKey = "picker_${sheet::class.simpleName}"
    }
}

@Serializable
sealed interface NoxRoute {
    @Serializable data object Browser : NoxRoute

    @Serializable data object Home : NoxRoute

    @Serializable data object Tabs : NoxRoute

    @Serializable data object Menu : NoxRoute

    @Serializable data object Tools : NoxRoute

    @Serializable data object Bookmarks : NoxRoute

    @Serializable data object History : NoxRoute

    @Serializable data object Downloads : NoxRoute

    @Serializable data object SavedPages : NoxRoute

    @Serializable data object ResourceSniffer : NoxRoute

    @Serializable data object NetworkLog : NoxRoute

    @Serializable data object AdBlocking : NoxRoute

    @Serializable data object Scripts : NoxRoute

    @Serializable data object WebDavSync : NoxRoute

    @Serializable data object Settings : NoxRoute

    @Serializable data object ClearData : NoxRoute

    @Serializable data object SiteConfig : NoxRoute

    @Serializable data object ReaderMode : NoxRoute

    @Serializable data object Toolbars : NoxRoute

    @Serializable data object Privacy : NoxRoute

    @Serializable data object Advanced : NoxRoute

    @Serializable data object PasswordManager : NoxRoute

    @Serializable data object Customization : NoxRoute

    @Serializable data object CustomizeMenu : NoxRoute

    @Serializable data object CustomizeContextMenu : NoxRoute

    @Serializable data object ProxySettings : NoxRoute

    @Serializable data object DnsSettings : NoxRoute

    @Serializable data object FontSettings : NoxRoute

    @Serializable data object ThemeSettings : NoxRoute

    @Serializable data object About : NoxRoute
}

data class BrowserTab(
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

data class ClosedTabSnapshot(
    val tab: BrowserTab,
    val index: Int,
)

enum class SniffedCategory(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    IMAGE("Gambar"),
    OTHER("Lainnya"),
}

data class SniffedResource(
    val id: String,
    val tabId: Long,
    val url: String,
    val title: String,
    val category: SniffedCategory,
    val mimeHint: String = "",
    val detectedAt: Long = System.currentTimeMillis(),
)

data class NetworkLogEntry(
    val id: Long,
    val tabId: Long,
    val method: String,
    val url: String,
    val domain: String,
    val resourceType: String,
    val blocked: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

data class ReadAloudState(
    val isActive: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val title: String = "",
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val speechRate: Float = 1.0f,
)

data class WebContextMenuTarget(
    val linkUrl: String? = null,
    val imageUrl: String? = null,
    val extraText: String? = null,
    val hitTypeLabel: String = "Halaman",
    val pageUrl: String? = null,
    val pageTitle: String? = null,
)

data class PendingPasswordSave(
    val domain: String,
    val url: String,
    val username: String,
    val password: String,
)

sealed interface NoxSheet {
    val title: String
    val subtitle: String?

    data class PadamConfirm(
        val tabCount: Int,
        override val title: String = "Padam sesi?",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class ClearOnExit(
        override val title: String = "Clear data on exit",
        override val subtitle: String? = "Pilih data yang akan dihapus sebelum keluar.",
    ) : NoxSheet

    data class UserAgentPicker(
        val current: String,
        val options: List<String>,
        override val title: String = "User-agent",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class CustomUserAgentInput(
        override val title: String = "User-agent kustom",
        override val subtitle: String? = "Ditambahkan ke daftar User-agent.",
    ) : NoxSheet

    data class SearchEnginePicker(
        val current: String,
        val options: List<String>,
        override val title: String = "Search settings",
        override val subtitle: String? = "Keyword shortcut per mesin (gg, bd, bn, yh, sp, dd, yx)",
    ) : NoxSheet

    data class CustomSearchEngineInput(
        override val title: String = "Mesin pencari kustom",
        override val subtitle: String? = "Format URL menggunakan %s untuk kueri.",
    ) : NoxSheet

    data class HomepagePicker(
        val current: String,
        val options: List<String>,
        override val title: String = "Homepage",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class CustomHomepageUrlInput(
        val currentUrl: String,
        override val title: String = "URL Homepage",
        override val subtitle: String? = "Masukkan alamat web yang dibuka sebagai Homepage.",
    ) : NoxSheet

    data class DownloadManagerPicker(
        val current: String,
        override val title: String = "Download manager",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class DownloadLocationPicker(
        val current: String,
        override val title: String = "Download location",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class RightSidebarPicker(
        val current: String,
        override val title: String = "Right sidebar",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class AddressBarButtonPicker(
        val current: String,
        override val title: String = "Address bar button",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class TabDisplayFormPicker(
        val current: String,
        override val title: String = "Tab display",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class VideoPlayerPicker(
        val current: String,
        override val title: String = "External video player",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class AdBlockingPreview(
        override val title: String = "Ad blocking",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class TextSizeQuickPicker(
        val currentPercent: Int,
        override val title: String = "Text size",
        override val subtitle: String? = "Ukuran teks halaman web",
    ) : NoxSheet

    data class OrientationPicker(
        val current: String,
        override val title: String = "Orientation",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class LanguagePicker(
        val current: String,
        override val title: String = "Language",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class FontPicker(
        val current: String,
        override val title: String = "Font",
        override val subtitle: String? = null,
    ) : NoxSheet

    data class TranslatePicker(
        val currentLang: String,
        override val title: String = "Translate halaman",
        override val subtitle: String? = "Pilih bahasa tujuan terjemahan",
    ) : NoxSheet

    data class ReportAbuseSheet(
        val url: String,
        val domain: String,
        override val title: String = "Report abuse",
        override val subtitle: String? = "Laporkan situs berbahaya atau blokir domain",
    ) : NoxSheet

    data class PageInfoSheet(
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

data class NoxToastState(
    val id: Long = 0L,
    val message: String,
    val canUndo: Boolean = false,
)

enum class ReaderBlockType {
    HEADING,
    SUBHEADING,
    PARAGRAPH,
    QUOTE,
    LIST_ITEM,
    CODE,
}

data class ReaderBlock(
    val type: ReaderBlockType,
    val text: String,
)

data class ReaderContent(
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

data class DnsTestState(
    val isLoading: Boolean = false,
    val domain: String = "",
    val addresses: List<String> = emptyList(),
    val latencyMs: Long = 0L,
    val endpointLabel: String = "",
    val error: String? = null,
)

data class GlobalLoadingState(
    val isLoading: Boolean = false,
    val message: String = "",
    val blocksInput: Boolean = true,
)

data class CustomVideoViewState(
    val tabId: Long,
    val view: android.view.View,
    val callback: android.webkit.WebChromeClient.CustomViewCallback,
)

data class PendingFileChooserRequest(
    val id: Long,
    val params: android.webkit.WebChromeClient.FileChooserParams?,
)

data class PendingPopupRequest(
    val sourceTabId: Long,
    val isIncognito: Boolean,
    val url: String,
)

data class PendingWebPermissionRequest(
    val id: Long,
    val androidPermissions: List<String>,
    val onResult: (Map<String, Boolean>) -> Unit,
)

data class PendingExternalAppRequest(
    val tabId: Long,
    val url: String,
)
