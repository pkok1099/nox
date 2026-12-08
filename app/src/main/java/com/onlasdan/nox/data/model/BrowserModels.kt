package com.onlasdan.nox.data.model

import kotlinx.serialization.Serializable

@Serializable
/**
 * The class options.
 */
public enum class HomepageMode(public val label: String) {
    DEFAULT("Default"),
    BLANK("Blank page"),
    BOOKMARKS("Bookmarks"),
    WEBPAGE("Webpage"),
}

@Serializable
/**
 * The class options.
 */
public enum class UrlFieldContent(public val label: String) {
    DOMAIN("Domain"),
    FULL_URL("Full URL"),
}

@Serializable
/**
 * The class options.
 */
public enum class DnsProviderMode(
    /**
     * The unique id.
     */
    public val id: String,
    /**
     * The display name.
     */
    public val displayName: String,
    /**
     * The description.
     */
    public val description: String,
    /**
     * The doh url.
     */
    public val dohUrl: String,
) {
    SYSTEM(
        id = "system",
        displayName = "System Default",
        description = "Gunakan DNS jaringan atau Private DNS Android",
        dohUrl = "",
    ),
    CLOUDFLARE(
        id = "cloudflare",
        displayName = "Cloudflare (1.1.1.1)",
        description = "Cepat & fokus privasi · cloudflare-dns.com",
        dohUrl = "https://cloudflare-dns.com/dns-query",
    ),
    GOOGLE(
        id = "google",
        displayName = "Google (8.8.8.8)",
        description = "Global & stabil · dns.google",
        dohUrl = "https://dns.google/dns-query",
    ),
    QUAD9(
        id = "quad9",
        displayName = "Quad9 (9.9.9.9)",
        description = "Blokir domain berbahaya · dns.quad9.net",
        dohUrl = "https://dns.quad9.net/dns-query",
    ),
    ADGUARD(
        id = "adguard",
        displayName = "AdGuard DNS",
        description = "Blokir iklan & pelacak tingkat DNS · dns.adguard-dns.com",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom DoH",
        description = "Endpoint DNS-over-HTTPS RFC 8484 kustom",
        dohUrl = "",
    ),
    ;

    /**
     * Returns the resolve endpoint.
     * @param customUrl the custom url.
     * @return the endpoint.
     */
    public fun resolveEndpoint(customUrl: String): String = if (this == CUSTOM) customUrl.trim() else dohUrl
}

@Serializable
/**
 * The class options.
 */
public enum class ReaderTheme(
    /**
     * The display name.
     */
    public val displayName: String,
    /**
     * The bg hex.
     */
    public val bgHex: Long,
    /**
     * The fg hex.
     */
    public val fgHex: Long,
    /**
     * The muted hex.
     */
    public val mutedHex: Long,
) {
    TERANG("Terang", 0xFFFFFFFF, 0xFF191919, 0xFF54575B),
    GELAP("Gelap", 0xFF17191C, 0xFFECE9E2, 0xFF9AA0A6),
    SEPIA("Sepia", 0xFFF5EFE0, 0xFF3A3226, 0xFF6B5F4C),
    ARANG("Arang", 0xFF20242A, 0xFFE8E6E1, 0xFF9AA0A6),
    KERTAS("Kertas", 0xFFFBF8F1, 0xFF26221C, 0xFF6B655B),
}

@Serializable
/**
 * The search engine.
 */
public data class SearchEngine(
    val name: String,
    val shortcut: String,
    val searchUrlTemplate: String,
    val isCustom: Boolean = false,
)

@Serializable
/**
 * The user agent preset.
 */
public data class UserAgentPreset(
    val name: String,
    val userAgentString: String,
    val isCustom: Boolean = false,
)

@Serializable
/**
 * The site config.
 */
public data class SiteConfig(
    val textSizePercent: Int = 100,
    val userAgentName: String = "Default",
    val desktopSite: Boolean = false,
    val imagesAllowed: Boolean = true,
    val javascriptAllowed: Boolean = true,
    val cookiesMode: String = "Allowed, except third party",
    val popupsMode: String = "Ask first",
    val adBlocking: Boolean = true,
    val clipboardAllowed: Boolean = true,
    val openAppMode: String = "Ask first",
    val locationAllowed: Boolean = false,
    val cameraAllowed: Boolean = false,
    val microphoneAllowed: Boolean = false,
    val pageRedirectionMode: String = "Ask first",
    val vibrateAllowed: Boolean = false,
    val goBackWithoutReloading: Boolean = true,
)

@Serializable
/**
 * The privacy settings.
 */
public data class PrivacySettings(
    val doNotTrack: Boolean = true,
    val disableWebRtc: Boolean = true,
    val doNotSellOrShareData: Boolean = true,
)

@Serializable
/**
 * The advanced settings.
 */
public data class AdvancedSettings(
    val saveData: Boolean = true,
    val showSnifferButton: Boolean = true,
    val enableWebpageDebugging: Boolean = false,
    val disablePredictiveBackGesture: Boolean = true,
    val disableCustomTabs: Boolean = false,
    val disableSafeBrowsing: Boolean = false,
    val ignoreSslWarnings: Boolean = false,
)

@Serializable
/**
 * Holds the data for a clear data selection.
 */
public data class ClearDataSelection(
    val cache: Boolean = true,
    val formData: Boolean = false,
    val history: Boolean = false,
    val closedTabs: Boolean = false,
    val webStorage: Boolean = true,
    val cookies: Boolean = false,
    val appCache: Boolean = true,
) {
    /**
     * Returns the checked count.
     * @return the count.
     */
    public fun checkedCount(): Int =
        listOf(
            cache,
            formData,
            history,
            closedTabs,
            webStorage,
            cookies,
            appCache,
        ).count { it }
}

@Serializable
/**
 * The customization settings.
 */
public data class CustomizationSettings(
    val logoWidthMode: String = "Adaptive",
    val logoHeightPx: Int = 127,
    val logoCornerRadiusPercent: Int = 0,
    val searchCornerRadiusPercent: Int = 100,
    val searchOpacityPercent: Int = 0,
    val searchBorderWidthPx: Int = 3,
    val searchBorderOpacityPercent: Int = 25,
    val searchBarStyle: String = "Line",
    val backgroundThemeColor: String = "Light",
    val backgroundOpacityPercent: Int = 0,
    val backgroundImagePath: String = "",
    val favoriteWidthPx: Int = 36,
    val favoriteHeightMode: String = "Adaptive",
    val favoriteCornerRadiusPercent: Int = 40,
    val favoriteIconStyle: String = "Text",
    val favoriteIconColor: String = "Transparent",
    val searchLocation: String = "Top",
    val barEffect: String = "Transparent",
    val backdropStyle: String = "Solid",
    val searchPartShow: Boolean = true,
    val customCss: String = "",
)

@Serializable
/**
 * The context menu item.
 */
public data class ContextMenuItem(
    val id: String,
    val label: String,
    val enabled: Boolean,
)

@Serializable
/**
 * The web dav sync settings.
 */
public data class WebDavSyncSettings(
    val serverUrl: String = "",
    val username: String = "",
    val encryptedPassword: String = "",
    val autoSync: Boolean = true,
    val syncFavorites: Boolean = true,
    val syncBookmarks: Boolean = true,
    val syncSettings: Boolean = true,
    val lastSyncAt: Long = 0L,
    val lastSyncStatus: String = "Belum pernah sinkron",
)

@Serializable
/**
 * The tab group.
 */
public data class TabGroup(
    val id: Long,
    val name: String,
    val colorHex: Long = 0xFFE4572E,
    val memberTabIds: List<Long> = emptyList(),
    val isCollapsed: Boolean = false,
)

@Serializable
/**
 * The nox settings.
 */
public data class NoxSettings(
    val followSystemDarkMode: Boolean = true,
    val nightMode: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val forceDarkWeb: Boolean = true,
    val showImages: Boolean = true,
    val userAgentName: String = "Default",
    val userAgentReduction: Boolean = true,
    val desktopSiteGlobal: Boolean = false,
    val customUserAgents: List<UserAgentPreset> = emptyList(),
    val searchEngineName: String = "DuckDuckGo",
    val customSearchEngines: List<SearchEngine> = emptyList(),
    val searchSuggestionsEnabled: Boolean = true,
    val searchToolbarEnabled: Boolean = true,
    val homepageMode: HomepageMode = HomepageMode.DEFAULT,
    val customHomepageUrl: String = "https://developer.android.com",
    val downloadManager: String = "Bawaan",
    val downloadLocation: String = "Default location",
    val downloadLocationTreeUri: String = "",
    val externalVideoPlayer: String = "Berbagi sistem",
    val readerRequireConfirmation: Boolean = false,
    val readerTheme: ReaderTheme = ReaderTheme.TERANG,
    val readerTextSizeSp: Int = 17,
    val readerUseSerif: Boolean = false,
    val readerCustomCss: String = "",
    val toolbarUiMode: String = "Sandwich",
    val autoHideToolbars: Boolean = true,
    val enableTabBar: Boolean = false,
    val urlFieldContent: UrlFieldContent = UrlFieldContent.DOMAIN,
    val colorModeAutoAdjust: Boolean = true,
    val showUndoCloseTabToast: Boolean = true,
    val clearDataOnExitEnabled: Boolean = false,
    val clearDataSelection: ClearDataSelection = ClearDataSelection(),
    val offerToSavePasswords: Boolean = true,
    val neverSavePasswordDomains: List<String> = emptyList(),
    val adBlockingEnabled: Boolean = true,
    val adBlockBuiltinFilters: Boolean = true,
    val customAdFilters: List<String> = emptyList(),
    val customCosmeticAdSelectors: Map<String, List<String>> = emptyMap(),
    val scriptsEnabled: Boolean = true,
    val scriptsUpdateInterval: String = "Every day",
    val webDavSync: WebDavSyncSettings = WebDavSyncSettings(),
    val translateTargetLang: String = "id",
    val privacy: PrivacySettings = PrivacySettings(),
    val advanced: AdvancedSettings = AdvancedSettings(),
    val siteConfig: SiteConfig = SiteConfig(),
    val siteConfigOverrides: Map<String, SiteConfig> = emptyMap(),
    val customization: CustomizationSettings = CustomizationSettings(),
    val activeMenuItems: List<String> = DEFAULT_MVP_MENU_ITEMS,
    val contextMenuItems: List<ContextMenuItem> = DEFAULT_CONTEXT_MENU_ITEMS,
    val proxyEnabled: Boolean = false,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val dnsProvider: DnsProviderMode = DnsProviderMode.SYSTEM,
    val customDohUrl: String = "",
    val language: String = "English",
    val orientation: String = "System",
    val fontChoice: String = "Plus Jakarta Sans",
    val uiFontScalePercent: Int = 100,
    val rightSidebarContent: String = "Tab Switcher",
    val addressBarButton: String = "Tab",
    val tabGroups: List<TabGroup> = emptyList(),
    val tabDisplayForm: String = "List",
) {
    /**
     * Returns the effective site config for.
     * @param domain the domain.
     * @return the site config for.
     */
    public fun effectiveSiteConfigFor(domain: String?): SiteConfig {
        if (domain.isNullOrBlank()) return siteConfig
        return siteConfigOverrides[domain.lowercase()] ?: siteConfig
    }
}

/**
 * The nox defaults singleton.
 */
public object NoxDefaults {
    /**
     * The list of builtin search engines.
     */
    public val builtinSearchEngines: List<SearchEngine> =
        listOf(
            SearchEngine("DuckDuckGo", "dd", "https://duckduckgo.com/?q=%s"),
            SearchEngine("Baidu", "bd", "https://www.baidu.com/s?wd=%s"),
            SearchEngine("Bing", "bn", "https://www.bing.com/search?q=%s"),
            SearchEngine("Yahoo", "yh", "https://search.yahoo.com/search?p=%s"),
            SearchEngine("StartPage", "sp", "https://www.startpage.com/sp/search?query=%s"),
            SearchEngine("Yandex", "yx", "https://yandex.com/search/?text=%s"),
        )

    /**
     * The list of builtin user agents.
     */
    public val builtinUserAgents: List<UserAgentPreset> =
        listOf(
            UserAgentPreset(
                "Default",
                "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            ),
            UserAgentPreset(
                "Android (Phone)",
                "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            ),
            UserAgentPreset(
                "Android (Tablet)",
                "Mozilla/5.0 (Linux; Android 14; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
            UserAgentPreset(
                "Windows (Chrome)",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
            UserAgentPreset(
                "Windows (IE 11)",
                "Mozilla/5.0 (Windows NT 10.0; WOW64; Trident/7.0; rv:11.0) like Gecko",
            ),
            UserAgentPreset(
                "macOS",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
            ),
            UserAgentPreset(
                "iPhone",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
            ),
            UserAgentPreset(
                "iPad",
                "Mozilla/5.0 (iPad; CPU OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
            ),
            UserAgentPreset(
                "Symbian",
                "Mozilla/5.0 (SymbianOS/9.4; Series60/5.0 Nokia5800d-1/60.0.003; Profile/MIDP-2.1 Configuration/CLDC-1.1 ) AppleWebKit/533.4 (KHTML, like Gecko) NokiaBrowser/7.3.1.33 Mobile Safari/533.4",
            ),
            UserAgentPreset(
                "samsung",
                "Mozilla/5.0 (Linux; Android 14; SAMSUNG SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/26.0 Chrome/125.0.0.0 Mobile Safari/537.36",
            ),
            UserAgentPreset(
                "1440p",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
            UserAgentPreset(
                "desktop",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
        )

    /**
     * The list of all customize menu items.
     */
    public val allCustomizeMenuItems: List<String> =
        listOf(
            "Night mode",
            "Bookmarks",
            "History",
            "Downloads",
            "Incognito mode",
            "Share",
            "Add bookmark",
            "Desktop site",
            "Tools",
            "Settings",
            "Find in page",
            "Translate",
            "View source",
            "Show images",
            "Resource sniffer",
            "User-agent",
            "Network log",
            "Site configuration",
            "Scripts",
            "Read aloud",
            "Reload",
            "Reader mode",
            "AI",
            "Save",
            "Saved pages",
            "Text size",
            "Print/PDF",
            "Add to home screen",
            "Customize menu",
            "Open with",
            "Add favorite",
            "Report abuse",
            "Full-screen",
            "Mark as ad",
            "Ad blocking",
            "Orientation",
            "Clear data",
            "Game mode",
        )
}

/**
 * The list of default mvp menu items.
 */
public val DEFAULT_MVP_MENU_ITEMS: List<String> =
    listOf(
        "Night mode",
        "Bookmarks",
        "History",
        "Downloads",
        "Incognito mode",
        "Share",
        "Add bookmark",
        "Desktop site",
        "Tools",
        "Settings",
    )

/**
 * The list of default context menu items.
 */
public val DEFAULT_CONTEXT_MENU_ITEMS: List<ContextMenuItem> =
    listOf(
        ContextMenuItem("open_bg", "Open in background", true),
        ContextMenuItem("open_new", "Open in new tab", true),
        ContextMenuItem("open_incognito", "Open in incognito tab", true),
        ContextMenuItem("view_img", "View image", true),
        ContextMenuItem("dl_img", "Download image", true),
        ContextMenuItem("copy_img", "Copy image URL", true),
        ContextMenuItem("share_img", "Share image", true),
        ContextMenuItem("search_img", "Search by image", true),
        ContextMenuItem("pic_mode", "Picture mode", true),
        ContextMenuItem("reload_page", "Reload page", true),
        ContextMenuItem("copy_page_url", "Copy page URL", true),
        ContextMenuItem("bookmark_page", "Add bookmark", true),
        ContextMenuItem("reader_mode", "Reader mode", true),
        ContextMenuItem("page_info", "Page info", true),
        ContextMenuItem("mark_ad", "Mark as ad", true),
        ContextMenuItem("select_text", "Select text", true),
        ContextMenuItem("copy_link", "Copy link", true),
        ContextMenuItem("share", "Share", true),
        ContextMenuItem("save_img", "Save image", false),
        ContextMenuItem("copy_link_text", "Copy link text", true),
    )

/**
 * The suggestion item.
 */
public data class SuggestionItem(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val sourceLabel: String,
    val existingTabId: Long? = null,
    val isSearchQuery: Boolean = false,
    val queryText: String? = null,
    val isRemoteSuggestion: Boolean = false,
)
