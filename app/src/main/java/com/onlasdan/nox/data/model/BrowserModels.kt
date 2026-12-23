package com.onlasdan.nox.data.model

import kotlinx.serialization.Serializable

/** Duplicated string literals extracted as constants. */
private const val MENU_ITEM_ADD_BOOKMARK = "Add bookmark"
private const val POPUP_MODE_ASK_FIRST_LABEL = "Ask first"
private const val MENU_LABEL_BOOKMARKS = "Bookmarks"
private const val HOMEPAGE_MODE_DEFAULT_LABEL = "Default"
private const val MENU_ITEM_SHARE = "Share"

private const val DEFAULT_TEXT_SIZE_PERCENT = 100
private const val DEFAULT_LOGO_HEIGHT_PX = 127
private const val DEFAULT_SEARCH_CORNER_RADIUS_PERCENT = 100
private const val DEFAULT_SEARCH_BORDER_WIDTH_PX = 3
private const val DEFAULT_SEARCH_BORDER_OPACITY_PERCENT = 25
private const val DEFAULT_FAVORITE_WIDTH_PX = 36
private const val DEFAULT_FAVORITE_CORNER_RADIUS_PERCENT = 40
private const val DEFAULT_TAB_GROUP_COLOR_HEX = 0xFFE4572E
private const val DEFAULT_READER_TEXT_SIZE_SP = 17
private const val DEFAULT_PROXY_PORT = 8080
private const val DEFAULT_UI_FONT_SCALE_PERCENT = 100
private const val TERANG_BG: Long = 0xFFFFFFFF
private const val TERANG_FG: Long = 0xFF191919
private const val TERANG_MUTED: Long = 0xFF54575B
private const val GELAP_BG: Long = 0xFF17191C
private const val GELAP_FG: Long = 0xFFECE9E2
private const val GELAP_MUTED: Long = 0xFF9AA0A6
private const val SEPIA_BG: Long = 0xFFF5EFE0
private const val SEPIA_FG: Long = 0xFF3A3226
private const val SEPIA_MUTED: Long = 0xFF6B5F4C
private const val ARANG_BG: Long = 0xFF20242A
private const val ARANG_FG: Long = 0xFFE8E6E1
private const val ARANG_MUTED: Long = 0xFF9AA0A6
private const val KERTAS_BG: Long = 0xFFFBF8F1
private const val KERTAS_FG: Long = 0xFF26221C
private const val KERTAS_MUTED: Long = 0xFF6B655B

/**
 * The class options.
 * @param label The label.
 */
@Serializable
public enum class HomepageMode(public val label: String) {
    /**
     * The default entry.
     */
    DEFAULT(HOMEPAGE_MODE_DEFAULT_LABEL),

    /**
     * The blank entry.
     */
    BLANK("Blank page"),

    /**
     * The bookmarks entry.
     */
    BOOKMARKS(MENU_LABEL_BOOKMARKS),

    /**
     * The webpage entry.
     */
    WEBPAGE("Webpage"),
}

/**
 * The class options.
 * @param label The label.
 */
@Serializable
public enum class UrlFieldContent(public val label: String) {
    /**
     * The domain entry.
     */
    DOMAIN("Domain"),

    /**
     * The full url entry.
     */
    FULL_URL("Full URL"),
}

/**
 * The class options.
 */
@Serializable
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
    /**
     * The system of the dnsprovidermode.
     */
    SYSTEM(
        id = "system",
        displayName = "System Default",
        description = "Gunakan DNS jaringan atau Private DNS Android",
        dohUrl = "",
    ),

    /**
     * The cloudflare of the dnsprovidermode.
     */
    CLOUDFLARE(
        id = "cloudflare",
        displayName = "Cloudflare (1.1.1.1)",
        description = "Cepat & fokus privasi · cloudflare-dns.com",
        dohUrl = "https://cloudflare-dns.com/dns-query",
    ),

    /**
     * The google of the dnsprovidermode.
     */
    GOOGLE(
        id = "google",
        displayName = "Google (8.8.8.8)",
        description = "Global & stabil · dns.google",
        dohUrl = "https://dns.google/dns-query",
    ),

    /**
     * The quad9 of the dnsprovidermode.
     */
    QUAD9(
        id = "quad9",
        displayName = "Quad9 (9.9.9.9)",
        description = "Blokir domain berbahaya · dns.quad9.net",
        dohUrl = "https://dns.quad9.net/dns-query",
    ),

    /**
     * The adguard of the dnsprovidermode.
     */
    ADGUARD(
        id = "adguard",
        displayName = "AdGuard DNS",
        description = "Blokir iklan & pelacak tingkat DNS · dns.adguard-dns.com",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
    ),

    /**
     * The custom of the dnsprovidermode.
     */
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
    public fun resolveEndpoint(customUrl: String): String =
        if (this == CUSTOM) {
            customUrl.trim()
        } else {
            dohUrl
        }
}

/**
 * The class options.
 */
@Serializable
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
    /**
     * The terang entry.
     */
    TERANG("Terang", TERANG_BG, TERANG_FG, TERANG_MUTED),

    /**
     * The gelap entry.
     */
    GELAP("Gelap", GELAP_BG, GELAP_FG, GELAP_MUTED),

    /**
     * The sepia entry.
     */
    SEPIA("Sepia", SEPIA_BG, SEPIA_FG, SEPIA_MUTED),

    /**
     * The arang entry.
     */
    ARANG("Arang", ARANG_BG, ARANG_FG, ARANG_MUTED),

    /**
     * The kertas entry.
     */
    KERTAS("Kertas", KERTAS_BG, KERTAS_FG, KERTAS_MUTED),
}

/**
 * The search engine.
 */
@Serializable
public data class SearchEngine(
    /**
     * The name of the search.
     */
    val name: String,
    /**
     * The shortcut of the search.
     */
    val shortcut: String,
    /**
     * The search url template.
     */
    val searchUrlTemplate: String,
    /**
     * Whether it is custom.
     */
    val isCustom: Boolean = false,
)

/**
 * The user agent preset.
 */
@Serializable
public data class UserAgentPreset(
    /**
     * The name of the user agent preset.
     */
    val name: String,
    /**
     * The user agent string of the user agent preset.
     */
    val userAgentString: String,
    /**
     * Whether it is custom.
     */
    val isCustom: Boolean = false,
)

/**
 * The site config.
 */
@Serializable
public data class SiteConfig(
    /**
     * The text size percent of the site.
     */
    val textSizePercent: Int = DEFAULT_TEXT_SIZE_PERCENT,
    /**
     * The user agent name of the site.
     */
    val userAgentName: String = HOMEPAGE_MODE_DEFAULT_LABEL,
    /**
     * Whether it has desktop site.
     */
    val desktopSite: Boolean = false,
    /**
     * Whether it has images allowed.
     */
    val imagesAllowed: Boolean = true,
    /**
     * Whether it has javascript allowed.
     */
    val javascriptAllowed: Boolean = true,
    /**
     * The cookies mode of the site.
     */
    val cookiesMode: String = "Allowed, except third party",
    /**
     * The popups mode of the site.
     */
    val popupsMode: String = POPUP_MODE_ASK_FIRST_LABEL,
    /**
     * Whether it has ad blocking.
     */
    val adBlocking: Boolean = true,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val clipboardAllowed: Boolean = true,
    /**
     * The open app mode of the site.
     */
    val openAppMode: String = POPUP_MODE_ASK_FIRST_LABEL,
    /**
     * Whether it has location allowed.
     */
    val locationAllowed: Boolean = false,
    /**
     * Whether it has camera allowed.
     */
    val cameraAllowed: Boolean = false,
    /**
     * Whether it has microphone allowed.
     */
    val microphoneAllowed: Boolean = false,
    /**
     * The page redirection mode of the site.
     */
    val pageRedirectionMode: String = POPUP_MODE_ASK_FIRST_LABEL,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val vibrateAllowed: Boolean = false,
    /**
     * Whether it has go back without reloading.
     */
    val goBackWithoutReloading: Boolean = true,
)

/**
 * The privacy settings.
 */
@Serializable
public data class PrivacySettings(
    /**
     * Whether it has do not track.
     */
    val doNotTrack: Boolean = true,
    /**
     * Whether it has disable web rtc.
     */
    val disableWebRtc: Boolean = true,
    /**
     * Whether it has do not sell or share data.
     */
    val doNotSellOrShareData: Boolean = true,
    /**
     * Whether HTTP navigations and mixed content are blocked inside the WebView.
     *
     * This is opt-in and off by default. It only covers WebView navigation and
     * subresources on this device; downloads and other clients are outside its scope.
     */
    val httpsOnly: Boolean = false,
    /**
     * Exact HTTP origins the user explicitly allowed while HTTPS-only is on.
     *
     * Each entry is a canonical `host:port` (lowercase, punycode, bracketed IPv6,
     * effective HTTP port). Entries are never wildcards and never match subdomains,
     * `www.` variants or other ports. They are never added from a URL automatically.
     */
    val httpAllowlist: List<String> = emptyList(),
)

/**
 * The advanced settings.
 */
@Serializable
public data class AdvancedSettings(
    /**
     * Whether it has save data.
     */
    val saveData: Boolean = true,
    /**
     * Whether it has show sniffer button.
     */
    val showSnifferButton: Boolean = true,
    /**
     * Whether it has enable webpage debugging.
     */
    val enableWebpageDebugging: Boolean = false,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val disablePredictiveBackGesture: Boolean = true,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val disableCustomTabs: Boolean = false,
    /**
     * Whether it has disable safe browsing.
     */
    val disableSafeBrowsing: Boolean = false,
    /**
     * Whether it has ignore ssl warnings.
     */
    val ignoreSslWarnings: Boolean = false,
)

/**
 * Holds the data for a clear data selection.
 */
@Serializable
public data class ClearDataSelection(
    /**
     * Whether it has cache.
     */
    val cache: Boolean = true,
    /**
     * Whether it has form data.
     */
    val formData: Boolean = false,
    /**
     * Whether it has history.
     */
    val history: Boolean = false,
    /**
     * Whether it has closed tabs.
     */
    val closedTabs: Boolean = false,
    /**
     * Whether it has web storage.
     */
    val webStorage: Boolean = true,
    /**
     * Whether it has cookies.
     */
    val cookies: Boolean = false,
    /**
     * Whether it has app cache.
     */
    val appCache: Boolean = true,
)

/**
 * Returns the checked count.
 * @return the count.
 */
public fun ClearDataSelection.checkedCount(): Int =
    listOf(
        cache,
        formData,
        history,
        closedTabs,
        webStorage,
        cookies,
        appCache,
    ).count { it }

/**
 * The customization settings.
 */
@Serializable
public data class CustomizationSettings(
    /**
     * The logo width mode of the customization.
     */
    val logoWidthMode: String = "Adaptive",
    /**
     * The logo height px of the customization.
     */
    val logoHeightPx: Int = DEFAULT_LOGO_HEIGHT_PX,
    /**
     * The logo corner radius percent of the customization.
     */
    val logoCornerRadiusPercent: Int = 0,
    /**
     * The search corner radius percent of the customization.
     */
    val searchCornerRadiusPercent: Int = DEFAULT_SEARCH_CORNER_RADIUS_PERCENT,
    /**
     * The search opacity percent of the customization.
     */
    val searchOpacityPercent: Int = 0,
    /**
     * The search border width px of the customization.
     */
    val searchBorderWidthPx: Int = DEFAULT_SEARCH_BORDER_WIDTH_PX,
    /**
     * The search border opacity percent of the customization.
     */
    val searchBorderOpacityPercent: Int = DEFAULT_SEARCH_BORDER_OPACITY_PERCENT,
    /**
     * The search bar style of the customization.
     */
    val searchBarStyle: String = "Line",
    /**
     * The background theme color of the customization.
     */
    val backgroundThemeColor: String = "Light",
    /**
     * The background opacity percent of the customization.
     */
    val backgroundOpacityPercent: Int = 0,
    /**
     * The background image path of the customization.
     */
    val backgroundImagePath: String = "",
    /**
     * The favorite width px of the customization.
     */
    val favoriteWidthPx: Int = DEFAULT_FAVORITE_WIDTH_PX,
    /**
     * The favorite height mode of the customization.
     */
    val favoriteHeightMode: String = "Adaptive",
    /**
     * The favorite corner radius percent of the customization.
     */
    val favoriteCornerRadiusPercent: Int = DEFAULT_FAVORITE_CORNER_RADIUS_PERCENT,
    /**
     * The favorite icon style of the customization.
     */
    val favoriteIconStyle: String = "Text",
    /**
     * The favorite icon color of the customization.
     */
    val favoriteIconColor: String = "Transparent",
    /**
     * The search location of the customization.
     */
    val searchLocation: String = "Top",
    /**
     * The bar effect of the customization.
     */
    val barEffect: String = "Transparent",
    /**
     * The backdrop style of the customization.
     */
    val backdropStyle: String = "Solid",
    /**
     * Whether it has search part show.
     */
    val searchPartShow: Boolean = true,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val customCss: String = "",
)

/**
 * The context menu item.
 */
@Serializable
public data class ContextMenuItem(
    /**
     * The unique id.
     */
    val id: String,
    /**
     * The label of the context menu.
     */
    val label: String,
    /**
     * Whether it has enabled.
     */
    val enabled: Boolean,
)

/**
 * The web dav sync settings.
 */
@Serializable
public data class WebDavSyncSettings(
    /**
     * The server url of the web dav sync.
     */
    val serverUrl: String = "",
    /**
     * The username of the web dav sync.
     */
    val username: String = "",
    /**
     * The encrypted password of the web dav sync.
     */
    val encryptedPassword: String = "",
    /**
     * Whether it has auto sync.
     */
    val autoSync: Boolean = true,
    /**
     * Whether it has sync favorites.
     */
    val syncFavorites: Boolean = true,
    /**
     * Whether it has sync bookmarks.
     */
    val syncBookmarks: Boolean = true,
    /**
     * Whether it has sync settings.
     */
    val syncSettings: Boolean = true,
    /**
     * Whether it has sync user scripts.
     */
    val syncScripts: Boolean = false,
    /**
     * Whether it has sync ad filters.
     */
    val syncAdFilters: Boolean = false,
    /**
     * Whether it has sync history.
     */
    val syncHistory: Boolean = false,
    /**
     * Whether it has sync tabs.
     */
    val syncTabs: Boolean = false,
    /**
     * Whether it has sync downloads.
     */
    val syncDownloads: Boolean = false,
    /**
     * Whether it has sync saved passwords.
     */
    val syncSavedPasswords: Boolean = false,
    /**
     * Whether it has sync saved pages.
     */
    val syncSavedPages: Boolean = false,
    /**
     * Whether it has sync search history.
     */
    val syncSearchHistory: Boolean = false,
    /**
     * Whether the backup payload is post-quantum end-to-end encrypted.
     */
    val encryptBackup: Boolean = false,
    /**
     * The backup passphrase, encrypted with the device keystore key.
     */
    val encryptedBackupPassphrase: String = "",
    /**
     * The opaque identifier of this device in encrypted backup freshness fields.
     */
    val backupDeviceId: String = "",
    /**
     * The counter of the last encrypted backup this device uploaded.
     */
    val backupCounter: Long = 0L,
    /**
     * The highest backup counter successfully decrypted per writer device id.
     */
    val lastSeenBackupCounters: Map<String, Long> = emptyMap(),
    /**
     * The last sync at of the web dav sync.
     */
    val lastSyncAt: Long = 0L,
    /**
     * The last sync status of the web dav sync.
     */
    val lastSyncStatus: String = "Belum pernah sinkron",
    /**
     * The stable code of the last sync status, rendered in the active app
     * language from this code and [lastSyncStatusArgs]. Empty for legacy
     * settings that only carry [lastSyncStatus].
     */
    val lastSyncStatusCode: String = "",
    /**
     * The safe numeric arguments of [lastSyncStatusCode]. It never contains
     * URLs, credentials, response bodies or exception text.
     */
    val lastSyncStatusArgs: List<Long> = emptyList(),
)

/**
 * The tab group.
 */
@Serializable
public data class TabGroup(
    /**
     * The unique id.
     */
    val id: Long,
    /**
     * The name of the tab group.
     */
    val name: String,
    /**
     * The color hex of the tab group.
     */
    val colorHex: Long = DEFAULT_TAB_GROUP_COLOR_HEX,
    /**
     * The list of member tab ids.
     */
    val memberTabIds: List<Long> = emptyList(),
    /**
     * Whether it is collapsed.
     */
    val isCollapsed: Boolean = false,
)

/**
 * The nox settings.
 */
@Serializable
public data class NoxSettings(
    /**
     * Whether it has follow system dark mode.
     */
    val followSystemDarkMode: Boolean = true,
    /**
     * Whether it has night mode.
     */
    val nightMode: Boolean = false,
    /**
     * Whether it has dynamic color enabled.
     */
    val dynamicColorEnabled: Boolean = false,
    /**
     * Whether it has force dark web.
     */
    val forceDarkWeb: Boolean = true,
    /**
     * Whether it has show images.
     */
    val showImages: Boolean = true,
    /**
     * The user agent name of the nox.
     */
    val userAgentName: String = HOMEPAGE_MODE_DEFAULT_LABEL,
    /**
     * Whether it has user agent reduction.
     */
    val userAgentReduction: Boolean = true,
    /**
     * Whether it has desktop site global.
     */
    val desktopSiteGlobal: Boolean = false,
    /**
     * The list of custom user agents.
     */
    val customUserAgents: List<UserAgentPreset> = emptyList(),
    /**
     * The search engine name of the nox.
     */
    val searchEngineName: String = "DuckDuckGo",
    /**
     * The list of custom search engines.
     */
    val customSearchEngines: List<SearchEngine> = emptyList(),
    /**
     * Whether it has search suggestions enabled.
     */
    val searchSuggestionsEnabled: Boolean = true,
    /**
     * Whether it has search toolbar enabled.
     */
    val searchToolbarEnabled: Boolean = true,
    /**
     * The homepage mode of the nox.
     */
    val homepageMode: HomepageMode = HomepageMode.DEFAULT,
    /**
     * The custom homepage url of the nox.
     */
    val customHomepageUrl: String = "https://developer.android.com",
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val downloadManager: String = "Bawaan",
    /**
     * The download location of the nox.
     */
    val downloadLocation: String = "Default location",
    /**
     * The download location tree uri of the nox.
     */
    val downloadLocationTreeUri: String = "",
    /**
     * The external video player of the nox.
     */
    val externalVideoPlayer: String = "Berbagi sistem",
    /**
     * Whether it has reader require confirmation.
     */
    val readerRequireConfirmation: Boolean = false,
    /**
     * The reader theme of the nox.
     */
    val readerTheme: ReaderTheme = ReaderTheme.TERANG,
    /**
     * The reader text size sp of the nox.
     */
    val readerTextSizeSp: Int = DEFAULT_READER_TEXT_SIZE_SP,
    /**
     * Whether it has reader use serif.
     */
    val readerUseSerif: Boolean = false,
    /**
     * The reader custom css of the nox.
     */
    val readerCustomCss: String = "",
    /**
     * The toolbar ui mode of the nox.
     */
    val toolbarUiMode: String = "Sandwich",
    /**
     * Whether it has auto hide toolbars.
     */
    val autoHideToolbars: Boolean = true,
    /**
     * Whether it has enable tab bar.
     */
    val enableTabBar: Boolean = false,
    /**
     * The url field content of the nox.
     */
    val urlFieldContent: UrlFieldContent = UrlFieldContent.DOMAIN,
    /**
     * Deprecated: tidak lagi dipakai; dipertahankan untuk kompatibilitas backup/WebDAV.
     */
    val colorModeAutoAdjust: Boolean = true,
    /**
     * Whether it has show undo close tab toast.
     */
    val showUndoCloseTabToast: Boolean = true,
    /**
     * Whether it has clear data on exit enabled.
     */
    val clearDataOnExitEnabled: Boolean = false,
    /**
     * The clear data selection of the nox.
     */
    val clearDataSelection: ClearDataSelection = ClearDataSelection(),
    /**
     * Whether it has offer to save passwords.
     */
    val offerToSavePasswords: Boolean = true,
    /**
     * The list of never save password domains.
     */
    val neverSavePasswordDomains: List<String> = emptyList(),
    /**
     * Whether it has ad blocking enabled.
     */
    val adBlockingEnabled: Boolean = true,
    /**
     * Whether it has ad block builtin filters.
     */
    val adBlockBuiltinFilters: Boolean = true,
    /**
     * The list of custom ad filters.
     */
    val customAdFilters: List<String> = emptyList(),
    /**
     * The custom cosmetic ad selectors of the nox.
     */
    val customCosmeticAdSelectors: Map<String, List<String>> = emptyMap(),
    /**
     * Whether it has scripts enabled.
     */
    val scriptsEnabled: Boolean = true,
    /**
     * The ad filter update interval of the nox.
     *
     * Uses the same stored labels as [scriptsUpdateInterval]. The two intervals are
     * independent: changing one never changes the other.
     */
    val adFilterUpdateInterval: String = "Every day",
    /**
     * The scripts update interval of the nox.
     */
    val scriptsUpdateInterval: String = "Every day",
    /**
     * The web dav sync of the nox.
     */
    val webDavSync: WebDavSyncSettings = WebDavSyncSettings(),
    /**
     * The translate target lang of the nox.
     */
    val translateTargetLang: String = "id",
    /**
     * The privacy of the nox.
     */
    val privacy: PrivacySettings = PrivacySettings(),
    /**
     * The advanced of the nox.
     */
    val advanced: AdvancedSettings = AdvancedSettings(),
    /**
     * The site config of the nox.
     */
    val siteConfig: SiteConfig = SiteConfig(),
    /**
     * The site config overrides of the nox.
     */
    val siteConfigOverrides: Map<String, SiteConfig> = emptyMap(),
    /**
     * The customization of the nox.
     */
    val customization: CustomizationSettings = CustomizationSettings(),
    /**
     * The list of active menu items.
     */
    val activeMenuItems: List<String> = DEFAULT_MVP_MENU_ITEMS,
    /**
     * The list of context menu items.
     */
    val contextMenuItems: List<ContextMenuItem> = DEFAULT_CONTEXT_MENU_ITEMS,
    /**
     * Whether it has proxy enabled.
     */
    val proxyEnabled: Boolean = false,
    /**
     * The proxy host of the nox.
     */
    val proxyHost: String = "",
    /**
     * The proxy port of the nox.
     */
    val proxyPort: Int = DEFAULT_PROXY_PORT,
    /**
     * The dns provider of the nox.
     */
    val dnsProvider: DnsProviderMode = DnsProviderMode.SYSTEM,
    /**
     * The custom doh url of the nox.
     */
    val customDohUrl: String = "",
    /**
     * The language setting of the nox: `"Indonesian"` or `"English"`.
     *
     * Kept as a plain string for backup/WebDAV compatibility. Unknown values fall back to
     * Indonesian when the locale is resolved.
     */
    val language: String = "Indonesian",
    /**
     * The orientation of the nox.
     */
    val orientation: String = "System",
    /**
     * The font choice of the nox.
     */
    val fontChoice: String = "Plus Jakarta Sans",
    /**
     * The ui font scale percent of the nox.
     */
    val uiFontScalePercent: Int = DEFAULT_UI_FONT_SCALE_PERCENT,
    /**
     * The right sidebar content of the nox.
     */
    val rightSidebarContent: String = "Tab Switcher",
    /**
     * The address bar button of the nox.
     */
    val addressBarButton: String = "Tab",
    /**
     * The list of tab groups.
     */
    val tabGroups: List<TabGroup> = emptyList(),
    /**
     * The tab display form of the nox.
     */
    val tabDisplayForm: String = "List",
)

/**
 * Returns the effective site config for.
 * @param domain the domain.
 * @return the site config for.
 */
public fun NoxSettings.effectiveSiteConfigFor(domain: String?): SiteConfig {
    if (domain.isNullOrBlank()) {
        return siteConfig
    }
    return siteConfigOverrides[domain.lowercase()] ?: siteConfig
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
                HOMEPAGE_MODE_DEFAULT_LABEL,
                "Mozilla/5.0 (Linux; Android 14; Mobile) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            ),
            UserAgentPreset(
                "Android (Phone)",
                "Mozilla/5.0 (Linux; Android 14; Mobile) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            ),
            UserAgentPreset(
                "Android (Tablet)",
                "Mozilla/5.0 (Linux; Android 14; Tablet) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
            UserAgentPreset(
                "Windows (Chrome)",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            ),
            UserAgentPreset(
                "Windows (IE 11)",
                "Mozilla/5.0 (Windows NT 10.0; WOW64; Trident/7.0; rv:11.0) like Gecko",
            ),
            UserAgentPreset(
                "macOS",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) " +
                    "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
            ),
            UserAgentPreset(
                "iPhone",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS " +
                    "X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
            ),
            UserAgentPreset(
                "iPad",
                "Mozilla/5.0 (iPad; CPU OS 18_0 like Mac OS X) " +
                    "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
            ),
            UserAgentPreset(
                "Symbian",
                "Mozilla/5.0 (SymbianOS/9.4; Series60/5.0 Nokia5800d-1/60.0.003; Profile/MIDP-2.1 " +
                    "Configuration/CLDC-1.1 ) AppleWebKit/533.4 (KHTML, like Gecko) " +
                    "NokiaBrowser/7.3.1.33 Mobile Safari/533.4",
            ),
            UserAgentPreset(
                "samsung",
                "Mozilla/5.0 (Linux; Android 14; SAMSUNG SM-S928B) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/26.0 Chrome/125.0.0.0 Mobile Safari/537.36",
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
            MENU_LABEL_BOOKMARKS,
            "History",
            "Downloads",
            "Incognito mode",
            MENU_ITEM_SHARE,
            MENU_ITEM_ADD_BOOKMARK,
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
        MENU_LABEL_BOOKMARKS,
        "History",
        "Downloads",
        "Incognito mode",
        MENU_ITEM_SHARE,
        MENU_ITEM_ADD_BOOKMARK,
        "Desktop site",
        "Tools",
        "Settings",
    )

/**
 * Removes unknown and duplicate menu labels from [items], falling back to
 * [DEFAULT_MVP_MENU_ITEMS] when nothing valid remains.
 * @param items the active menu labels to sanitize.
 * @return the sanitized active menu labels.
 */
public fun sanitizeActiveMenuItems(items: List<String>): List<String> {
    val knownItems = NoxDefaults.allCustomizeMenuItems.toSet()
    val sanitized = items.filter { it in knownItems }.distinct()
    return sanitized.ifEmpty { DEFAULT_MVP_MENU_ITEMS }
}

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
        ContextMenuItem("bookmark_page", MENU_ITEM_ADD_BOOKMARK, true),
        ContextMenuItem("reader_mode", "Reader mode", true),
        ContextMenuItem("page_info", "Page info", true),
        ContextMenuItem("mark_ad", "Mark as ad", true),
        ContextMenuItem("select_text", "Select text", true),
        ContextMenuItem("copy_link", "Copy link", true),
        ContextMenuItem("share", MENU_ITEM_SHARE, true),
        ContextMenuItem("save_img", "Save image", false),
        ContextMenuItem("copy_link_text", "Copy link text", true),
    )

/**
 * The suggestion item.
 */
public data class SuggestionItem(
    /**
     * The unique id.
     */
    val id: String,
    /**
     * The title of the suggestion.
     */
    val title: String,
    /**
     * The URL of the suggestion.
     */
    val url: String,
    /**
     * The domain of the suggestion.
     */
    val domain: String,
    /**
     * The source label of the suggestion.
     */
    val sourceLabel: String,
    /**
     * The existing tab id of the suggestion.
     */
    val existingTabId: Long? = null,
    /**
     * Whether it is search query.
     */
    val isSearchQuery: Boolean = false,
    /**
     * The query text of the suggestion.
     */
    val queryText: String? = null,
    /**
     * Whether it is remote suggestion.
     */
    val isRemoteSuggestion: Boolean = false,
)
