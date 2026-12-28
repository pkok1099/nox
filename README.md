# Nox

A lightweight Android browser built with Kotlin, Jetpack Compose, and Android WebView. Designed around a minimal instrument-style interface with a floating pill navigation bar, slide-out sidebars, and no Google Play Services dependencies.



## Specifications

| Property | Value |
| :--- | :--- |
| Package ID | `com.onlasdan.nox.rbplux` |
| Minimum Android | Android 12 (API 31) |
| Target / Compile SDK | API 37 |
| Supported ABI | `arm64-v8a` |
| Rendering Engine | Android System WebView (`androidx.webkit`) |
| Google Play Services | None |
| License | [MIT](LICENSE) |

---

## Navigation & Layout

Nox keeps navigation out of the way until you need it:

- **Floating Pill Navbar**: Houses Back, Forward, Home, Tabs/History, and Menu in a single bottom dock that automatically hides when scrolling down (`autoHideToolbars`). The Tabs/History button opens a bottom sheet with the open tabs and, when available, a **Recently closed** section (up to 10 non-incognito tabs) with one-tap restore; depending on the **Address bar button** setting, this button shows History instead of Tabs.
- **Left Sidebar (Bookmarks)**: Open it with the bookmarks button on the left of the address bar (or on the home screen). It provides quick save for the active page, an add-URL action, search, **Favorites** / **All** filters, and the bookmark list. Bookmark folders are not supported; tags are managed on the **Bookmarks** screen. Swipe only closes the drawer.
- **Right Sidebar (Tab Switcher)**: Open it with the button on the right of the address bar (or on the home screen) to switch between open tabs in **List** view (favicon + title) or **Grid** view (thumbnails), search tabs, drag to reorder, and organize tabs into color-coded, collapsible **Tab Groups** (long-press for tab/group actions). Set **Address bar button** to **Tab** or **History** to choose what the right button opens; the History view includes the JSON/CSV export actions. Swipe only closes the drawer.
- **Customizable Menu**: Search the bottom menu grid, long-press-drag to reorder, or toggle items in **Settings > Browser & interface > Customize menu**. Long-pressing page content opens the **Context Menu** (open in background/incognito, image actions, picture mode, reload, copy URL, and more); its items can be toggled under **Customize context menu**.
- **Settings Search**: The Settings panel has a search field that matches titles, subtitles, keywords, and section names, including controls inside sub-screens, and shows a match count while filtering.



---

## Using Key Features

### Bookmarks & History
- **Bookmarks**: Save pages or add URLs manually; filter by **Favorites** / **All** and edit tags on the **Bookmarks** screen. Import accepts Nox JSON and Netscape bookmark HTML (folder headings are ignored; existing URLs get matching tags merged instead of being duplicated). Export as JSON (favorites, tags, and timestamps) or flat Netscape HTML.
- **History**: Grouped into **Today**, **Yesterday**, **Last 7 days**, and **Older**, with search and per-entry delete. **Export all history** ignores the search filter and writes JSON (history + search history) or RFC 4180 CSV (`title,url,domain,visitedAt`). Standalone **Import history** accepts those Nox JSON and CSV exports additively, deduplicating history by URL (keeping the newer visit) and search queries case-insensitively while preserving import timestamps.
- **Recently Closed**: Closed normal tabs are kept in memory (up to 10, newest first) and listed under **Recently closed** in the Tabs sheet with a restore button; an optional Undo toast reopens the most recently closed tab. Incognito tabs are excluded, and **Clear data** or **Clear Data on Exit** can clear the list.

### Ad Blocking & Content Filtering
Enable or configure ad blocking in **Settings > Storage & privacy > Ad blocking**:
- **Built-in Rules**: Blocks common ad hosts and tracking URL patterns; built-in filters can be toggled independently.
- **Filter Subscriptions**: Add presets (EasyList, EasyPrivacy, Peter Lowe's Ad & Tracker List, ABPindo) or custom Adblock Plus/hosts filter-list URLs; enable, disable, delete, or refresh them on demand. The **Filter update interval** (`Every day`, `Every 3 days`, `Every week`, `Manual`) refreshes due subscriptions automatically only on unmetered Wi-Fi while ad blocking is enabled.
- **Custom Rules & Cosmetic Filtering**: Add custom host/URL rules, `$removeparam` query-stripping rules, or per-domain CSS selectors. **Mark as ad** lets you pick an element on the active page to hide.
- **Diagnostics**: Shows the active rule count, per-source rule counts and enabled state, and the last blocked request (target and time) of the current session. Per-site blocking can be toggled from **Page info** (shield button) or **Site configuration**.
- **Configuration Transfer**: Export/import only ad filter rules, cosmetic selectors, subscriptions, and userscripts; it is not a full backup.

### Userscripts
Run custom JavaScript per site from **Settings > Storage & privacy > Scripts**:
- Add scripts locally (name, `@match` URL pattern, optional source URL, JavaScript) or fetch them from an HTTPS source URL; enable, edit, or delete each script.
- Use **UPDATE** to refresh scripts that have a source URL.
- Choose an update interval (`Every day`, `Every 3 days`, `Every week`, `Manual`); script refresh is manual via **UPDATE** (automatic userscript scheduling is not available).

### Reader Mode, Night Mode & Read Aloud
- **Reader Mode**: Strips page clutter into a clean reading view with adjustable text size (12–24), optional serif typography, custom CSS, and 5 themes (`Terang`/Light, `Gelap`/Dark, `Sepia`, `Arang`/Charcoal, `Kertas`/Paper). Optional confirmation before opening; fallback actions retry extraction or return to the original page.
- **Share & Export**: Share the extracted article as Markdown text, or export it as a standalone escaped HTML document (article content capped at about 150,000 characters).
- **Read Aloud**: Reads the extracted article with device TTS, with pause/resume, previous/next part, and speech-rate controls.
- **Night Mode**: Darkens web pages (`forceDarkWeb`) using WebView algorithmic darkening on Android 13+ and the legacy force-dark fallback.

### Translation
- **Translate** (from the menu or Tools) loads the active page through `translate.google.com/translate?...` in the current tab. The picker displays the disclosure: *"The active page will open through translate.google.com. The page URL is sent to Google."*
- Target languages: Indonesian (default), English, Japanese, Korean, Chinese (Simplified), Arabic, Spanish, French, and German.

### Privacy, HTTPS-only, DNS-over-HTTPS (DoH) & Proxy
Configure network and tracking protections in **Settings > Storage & privacy > Privacy** and **Settings > Downloads & system**:
- **HTTPS-only (opt-in, off by default)**: Applies to WebView navigation, subresources, popups, redirects, and service-worker requests on this device. HTTPS is allowed; HTTP on port 80 with a dotted, non-local hostname (not `localhost`, `.local`, or an IP literal) is conservatively upgraded to HTTPS; other HTTP pages are blocked unless the exact `host:port` is on the **Allowed HTTP hosts** allowlist. HTTP subresources are allowed only when same-origin with an allowlisted or one-time page. Malformed URLs, URLs with credentials (userinfo), dangerous schemes, and redirect loops are blocked.
  - Blocked HTTP pages offer **Open once** (ephemeral, not stored), **Allow HTTP for this host** (adds the exact `host:port`), and **Turn off HTTPS-only** (with confirmation); failed HTTPS upgrades can be retried or HTTPS-only can be turned off.
  - The address bar indicator and **Page info** report HTTPS, allowlisted HTTP, insecure HTTP, blocked HTTP, failed HTTPS upgrade, and TLS-bypass state. While HTTPS-only is on, mixed content is disallowed, TLS-warning bypass (`ignoreSslWarnings`) has no effect, and camera/microphone/geolocation prompts from HTTP origins are denied.
  - Scope is WebView on this device; downloads and other apps are not covered. The allowlist stores exact `host:port` entries (no wildcards; subdomains and `www` are separate).
- **Private DNS (DoH)**: Choose between `System Default`, `Cloudflare (1.1.1.1)`, `Google (8.8.8.8)`, `Quad9 (9.9.9.9)`, `AdGuard DNS`, or a **Custom DoH** RFC 8484 endpoint, with a built-in DNS test. When the in-app proxy is active, the local DoH proxy is not used.
- **Proxy**: Route System WebView traffic through a custom HTTP host and port with **In-app proxy** (AndroidX `ProxyController`).
- **Tracking & Data**: Toggle **Do Not Track**, **Disable WebRTC**, and **Do Not Sell/Share Data** (sends Sec-GPC) in **Settings > Storage & privacy > Privacy**; Incognito mode is available from the menu and Tabs sheet. Enable **Clear Data on Exit** under **Settings > Preferences** to clear the options saved in **Clear data** (cache, app cache, cookies, history, form data, web storage, closed tabs) when Nox is left (Home, recents, or the back button).
- **Per-Site Overrides**: Set defaults for all sites and override per domain: text size, desktop site, images, JavaScript, cookies, pop-ups, ad blocking, open-app and page-redirection handling, hardware permissions (location, camera, microphone), and "go back without reloading." User-Agent presets apply globally.

### Password Vault & Page Inspector
- **Password Vault**: Locally encrypted credential storage (`PasswordCrypto`, Android Keystore AES-256-GCM) with an offer-to-save toggle and per-domain "never save" exclusions. Add, reveal, copy, and delete saved passwords; import/export CSV (`name,url,username,password` or `url,username,password`), with a plaintext-export warning.
- **Page Info**: The shield button opens page details (connection state, title, full URL, tab/session blocked counts), the HTTPS-only scope/indicator, and a per-site ad blocking toggle.
- **Network Log**: Live HTTP/HTTPS requests from the active tab with **All** / **Blocked** / **Script/API** / **Media** filters, domain/URL search, copy URL, block domain (adds a custom ad filter), and clear.
- **Resource Sniffer**: Detects video, audio, and image URLs with rescan, clear, copy URL, download, and play-externally actions; an optional floating media button appears when media is detected.

### Saved Pages & Browser Tools
- **Saved Pages**: Save the active page offline as an MHTML archive from the menu; open or delete saved pages from **Saved pages**.
- **Find in Page & View Source**: Find text in the page with result navigation; view the page HTML and copy it (clipboard copy is capped).
- **Menu & Tools Actions**: Print/PDF, Add to home screen, Open with, Report abuse (Google Safe Browsing reporting form or block domain), full-screen, game mode, orientation, and user-agent presets.

### WebDAV Sync & Local Backup
Sync or back up selected categories in **Settings > Storage & privacy > Sync & backup (WebDAV)**:
1. Enter your WebDAV server URL, username, and password/token (stored encrypted locally).
2. Choose categories (Favorites, Bookmarks, Settings, Scripts, Ad filters, History, Tabs, Downloads, Saved passwords, Saved pages, Search history) and use **Upload** / **Download**.
- **End-to-end encryption (optional)**: Encrypted uploads use a post-quantum envelope (ML-KEM-768 + AES-256-GCM, ML-DSA-65 signatures) with a passphrase of at least 4 words and 8 characters; the server only sees ciphertext. Restores are decrypted locally, previewed, and confirmed before applying.
- **Local Backup & Restore**: Exports/imports a single JSON file with selectable categories; saved passwords are included only in encrypted form. Download and saved-page entries transfer as records—downloaded files and MHTML archives stay on the device. Backup restore keeps the device's HTTPS-only opt-in and allowlist, and resets security-sensitive settings such as proxy, SSL-warning bypass, and per-site permission grants.

### Downloads & Appearance
- **Downloads**: Use the built-in download manager with **System** downloads or a custom folder chosen through Android's Storage Access Framework (SAF). The Downloads screen supports pull-to-refresh, search (file name, URL, status), sort (**Newest**, **Oldest**, **Name A–Z**, **Status**), and per-item actions (**Open file**, **Copy URL**, **Retry** for failed downloads, **Delete entry**). Failed downloads retry through DownloadManager or the selected SAF folder; clearing the list or deleting an entry keeps the file on the device.
- **External Video Player**: Choose System share, Video player, 1DM, 1DM browser, or VLC.
- **Search Engines**: Switch between DuckDuckGo, Bing, Yahoo, StartPage, Baidu, Yandex, or add custom `%s` search templates with keyword shortcuts.
- **Appearance**: Customize the home screen (logo, search bar, background image/gallery, favorites styling), theme (light/dark, follow system, dynamic color, blur), font family (Plus Jakarta Sans, JetBrains Mono, System default), UI font scale, webpage text size, and orientation; toolbars, menu, context menu, and site configuration are also customizable.
- **Language**: Nox supports **Indonesian (default)** and **English**; both locales define the same string-resource keys. Switch in **Settings > Downloads & system > Language** (Indonesian UI: **Unduhan & sistem > Bahasa**).

---

## Known Limitations

- **HTTPS-only scope**: Opt-in and limited to WebView navigation and page resources on this device; downloads and other apps are not covered. HTTP is auto-upgraded only for dotted, non-local hostnames on port 80; other HTTP pages are blocked unless the exact `host:port` is allowlisted or opened once. While enabled, mixed content is disallowed, the Advanced **Ignore SSL certificate warnings** toggle has no effect, and permission prompts from HTTP origins are denied.
- **Bookmark formats**: Netscape HTML export is flat and import ignores folder headings; favorites and tags are preserved only in Nox JSON.
- **History import**: Standalone import accepts Nox JSON exports and RFC 4180 CSV files with the documented `title,url,domain,visitedAt` header; other formats and files over the size or entry limits are rejected. History can also be restored through full backup or WebDAV sync.
- **Userscript updates**: The update interval can be selected, but periodic userscript refresh is not scheduled; use **UPDATE** to refresh scripts from their HTTPS source URLs. (Ad filter subscriptions do refresh automatically on unmetered Wi-Fi.)
- **Per-site overrides**: User-Agent presets apply globally; per-site configuration covers JavaScript, images, cookies, pop-ups, ad blocking, desktop site, text size, device permissions, open-app/page-redirection handling, and go-back-without-reload.
- **WebDAV Auto-Sync**: The Auto-Sync toggle is saved, but sync runs from the **Upload** and **Download** buttons.
- **Translation**: Translation is provided by loading the page on `translate.google.com`, sending the page URL to Google; there is no on-device translator.
- **Clear Data on Exit** runs when the app is left (Home, recents, or back) and cannot be guaranteed on an Android force-stop.
- Custom CSS is available only in **Reader Mode**, not as a global Appearance option.
- Both sidebars open from their buttons; there is no edge-swipe to open them (swipe only closes an open drawer).

---

## Permissions

All hardware permissions are optional (`android:required="false"`) and only requested when a feature or website asks for them:

| Permission | Purpose |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Web browsing, DoH resolution, filter updates, and WebDAV sync |
| `CAMERA` | Websites requesting camera access (controlled per site; denied by default) |
| `RECORD_AUDIO` | Websites requesting microphone access (controlled per site; denied by default) |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Websites requesting geolocation (controlled per site; denied by default) |

---

## Build from Source

### Prerequisites
- **JDK 21**
- **Android SDK 37**

### Commands

```bash
# Build a debug APK (signed with the configured debug keystore)
./gradlew assembleDebug

# Build a release APK (R8 minification + resource shrinking enabled)
./gradlew assembleRelease

# Run local unit tests
./gradlew test
```

> **Signing note:** `assembleDebug` uses `debug.keystore` at the project root (`debugConfig` in `app/build.gradle.kts`). The `release` build type enables R8 (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) and never falls back to the debug key. Packaging a release APK requires `NOX_RELEASE_KEYSTORE` to point at a keystore file and non-blank `NOX_RELEASE_STORE_PASSWORD`, `NOX_RELEASE_KEY_ALIAS`, and `NOX_RELEASE_KEY_PASSWORD`; otherwise the release packaging task fails.

Output APKs are generated under `app/build/outputs/apk/`.

---

## License

Licensed under the [MIT License](LICENSE).
