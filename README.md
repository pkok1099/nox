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

- **Floating Pill Navbar**: Houses Back, Forward, Home, Tabs/History, and Menu in a single bottom dock that automatically hides when scrolling down (`autoHideToolbars`).
- **Left Sidebar (Bookmarks)**: Open it with the bookmarks button on the left of the address bar (or on the home screen). It provides quick save for the active page, an add-URL action, search, **Favorites** / **All** filters, and the bookmark list. Bookmark folders are not supported; tags are managed on the **Bookmarks** screen. Swipe only closes the drawer.
- **Right Sidebar (Tab Switcher)**: Open it with the tab/history button on the right of the address bar (or on the home screen) to switch between open tabs in **List** view (favicon + title) or **Grid** view (thumbnails), and organize tabs into color-coded, collapsible **Tab Groups**. Depending on the button setting, the drawer can show History instead of tabs. Swipe only closes the drawer.
- **Customizable Menu**: Rearrange or toggle items in the bottom menu grid and long-press **Context Menu** (open in background, open in incognito, image actions, picture mode, reload, copy URL).



---

## Using Key Features

### Ad Blocking & Content Filtering
Enable or configure ad blocking in **Settings > Storage & privacy > Ad blocking**:
- **Built-in Rules**: Blocks common ad hosts and tracking URL patterns out of the box.
- **Filter Subscriptions**: Add external filter lists (such as EasyList or EasyPrivacy) and refresh them on demand.
- **Custom Rules & Cosmetic Filtering**: Add custom host/URL rules, `$removeparam` query-stripping rules, or per-domain CSS selectors to hide page elements.

### Userscripts
Run custom JavaScript per site from **Settings > Storage & privacy > Scripts**:
- Add scripts locally or by URL.
- Configure automatic script update intervals (e.g., daily).

### Reader Mode & Night Mode
- **Reader Mode**: Strips page clutter into a clean reading view with adjustable text size, optional serif typography, custom CSS, and 5 themes (`Light`, `Dark`, `Sepia`, `Charcoal`, `Paper`).
- **Night Mode**: Darkens web pages (`forceDarkWeb`) without double-inverting photos and media.

### Privacy, Security, DNS-over-HTTPS (DoH) & Proxy
Configure privacy and network protections in **Settings > Storage & privacy > Privacy**; DNS and proxy settings are in **Settings > Downloads & system**. **Clear Data on Exit** is in **Settings > Preferences**.

- **HTTPS-only (opt-in, WebView-only)**: Off by default. When on, Nox blocks cleartext HTTP navigations and page resources in its WebView. HTTP navigation is allowed only for an exact `host:port` in your allowlist or an origin you opened with **Open once**; HTTP page resources are allowed only from that same allowed origin. Some public HTTP navigations are tried over HTTPS first. The allowlist is exact and user-managed, not a wildcard; subdomains and `www` are separate. Captive portals are not detected automatically; use **Open once** or add the portal's exact `host:port`. Nox's manifest still permits cleartext traffic, and downloads, other apps, and non-WebView clients are not covered, so this is not an OS-level network guarantee. The address bar and page info show the real state: HTTPS, allowed HTTP, unencrypted HTTP, blocked, failed HTTPS upgrade, or TLS-warning states.
- **Clear Data on Exit**: Selectively clear cache, cookies, history, form data, web storage, or closed tabs. Selected data is cleared when Nox is left (Home, recents, or the back button); Android force-stops cannot be guaranteed to run the clear.
- **Next-launch cache cleanup**: Opt-in and off by default. Choose Daily, 3 days, or Weekly. Once the interval has passed, Nox clears only WebView cache and app cache the next time it opens. If there is no earlier schedule, the first launch after you enable it only starts the interval and removes nothing. It is not a background scheduler and does not run while Nox is closed; force-stopping Nox does not trigger it, and the cleanup is evaluated on the next open. Cleared cache cannot be recovered. Bookmarks, passwords, history, cookies, tabs, downloads, saved pages, and search history are not touched. Its opt-in, interval, and last-run state stay on this device and are not part of backups or WebDAV sync.
- **Private DNS (DoH)**: Choose between `System Default`, `Cloudflare (1.1.1.1)`, `Google (8.8.8.8)`, `Quad9 (9.9.9.9)`, `AdGuard DNS`, or a **Custom DoH** RFC 8484 endpoint.
- **Proxy**: Route browser traffic through a custom HTTP host and port.
- **Tracking & Data**: Toggle Do Not Track, WebRTC disable, and Do Not Sell/Share; Incognito mode is available from the menu.
- **Per-Site Overrides**: Override JavaScript, images, cookies, pop-ups, desktop site mode, User-Agent presets, and hardware permissions per domain.

### Password Vault & Page Inspector
- **Password Vault**: Locally encrypted credential storage (`PasswordCrypto`) with per-domain "never save" exclusions.
- **Page Inspector & Sniffer**: Inspect page resources and media URLs directly from the browser tools.

### WebDAV Sync
Sync favorites, bookmarks, settings, scripts, ad filters, history, tabs, downloads, saved pages, and search history across devices in **Settings > Storage & privacy > Sync & backup (WebDAV)**. Saved-password records can be included, but they stay bound to this device (see the limitation below):
1. Enter your WebDAV server URL, username, and password (stored encrypted locally).
2. Choose which data categories to sync (Favorites, Bookmarks, Settings, Scripts, Ad filters, History, Tabs, Downloads, Saved passwords, Saved pages, Search history) and toggle Auto-Sync.
3. Optionally enable **End-to-end encryption (PQE)** and set a passphrase. The backup payload is encrypted, so the server stores ciphertext; the passphrase is the only recovery key, so keep it and an offline copy of the backup safe.
- **Saved-password limitation**: saved-password entries are encrypted with a key held by this device's Android Keystore. They can travel in a sync or backup only as opaque records; on another device, a new install, or after a factory reset they cannot be decrypted and appear empty. Other categories are not affected.

### Backup & Restore
The same screen has **Local Backup & Restore** and WebDAV import. A full-backup restore is preview first, confirm second.

- **Local backup**: Choose which data types to include and write a single JSON file to a destination you pick through Android's Storage Access Framework. A backup can include bookmarks, settings, scripts, ad filters, history, tabs, download records, saved-page records, search history, and saved passwords. Saved passwords are included only in encrypted form using a device-bound key, so they cannot be decrypted on another device; the file is not encrypted as a whole; treat every backup as sensitive.
- **Preview before restore**: For both a local file and a WebDAV download, Nox reads and validates the backup before changing anything and shows a summary (format version, available timestamps and device, item counts, and whether settings are included). The dialog warns when the backup contains sensitive data, and nothing is restored until you confirm.
- **Retry and real phases**: If applying a restore fails, retry uses the same in-memory backup and preview, and items already stored are not duplicated. The dialog shows the real phase: Preparing backup…, Validating backup…, Applying backup…, or Refreshing data….
- **WebDAV status after a language change**: The last WebDAV status is stored as a structured code with safe arguments, so switching the app language re-renders it in the active language instead of leaving the previous text. Errors keep a stable code and a safe message.
- **Safety on restore**: A restored backup cannot turn Clear Data on Exit on or off, change its selected categories, change HTTPS-only, or change its HTTP allowlist; the values already set on this device are kept. The WebDAV settings on this device are not changed. Other safety-related preferences — password-save offers and never-save domains, download location, and ad-block/script switches — still follow the imported settings; review them after restoring an untrusted backup. Exported settings redact the WebDAV password and reset the HTTPS-only/allowlist and Clear Data on Exit settings to safe defaults.
- **Encryption and format limits**: WebDAV sync can add end-to-end encryption with a passphrase; the backup payload is encrypted, and an encrypted backup cannot be opened without that passphrase. WebDAV passwords and backup passphrases are not written to a backup in plaintext. A WebDAV backup with an unknown envelope version or encryption suite is rejected with an update message.

### Export
- **Bookmarks**: Import and export Nox JSON or Netscape HTML from the **Bookmarks** screen (export is also available in its morph sheet). Export is a full snapshot; import adds new bookmarks and merges tags for existing URLs.
- **History**: Export JSON (browsing and search history) or CSV (browsing history) from the **History** screen, the morph sheet, or the right drawer when it shows History. The export menu notes that it includes all history and that the search filter does not limit the export.
- **User-initiated and SAF**: These bookmark and history exports are user-initiated full snapshots; Nox asks for the destination through Android's Storage Access Framework. Exported files contain URLs, titles, and timestamps (and search queries in history JSON), so handle them as sensitive.

### Downloads & Appearance
- **Downloads**: Use the built-in download manager and pick any folder via Android's Storage Access Framework (SAF).
- **Search Engines**: Switch between DuckDuckGo, Bing, Yahoo, StartPage, Baidu, Yandex, or add custom `%s` search templates with quick shortcuts.
- **Appearance**: Customize home screen layout, search bar style/position, favorite icon radius, and UI font scale.
- **Language**: Nox supports **Indonesian (default)** and **English**. Switch the interface language in **Settings > Unduhan & sistem > Bahasa** (English UI: **Settings > Downloads & system > Language**).

---

## Known Limitations

- **HTTPS-only is opt-in and WebView-only, not an OS-level guarantee.** It is off by default. When on, it blocks cleartext HTTP in Nox's WebView navigation and page resources except for exact `host:port` allowlist entries you add (no wildcards; subdomains and `www` are separate) and one-time **Open once** grants; some public HTTP URLs are tried over HTTPS first. The manifest still permits cleartext traffic; downloads, other apps, and non-WebView clients are not covered. The address bar and page info show the real connection state. Captive portals are not detected automatically; use **Open once** or add the exact `host:port`.
- **Exports are user-initiated full snapshots.** Bookmark import/export supports Nox JSON and Netscape HTML; history export supports JSON (browsing and search history) and CSV (browsing history). The history search filter does not limit the export, and these exports only run when you start them. History export is available on the History screen, in the morph sheet, and in the right drawer when it shows History.
- **Clear Data on Exit** runs when the app is left (Home, recents, or back) and cannot be guaranteed on an Android force-stop.
- **Next-launch cache cleanup** is not background work: it runs only when Nox is opened after the selected interval, clears only cache and app cache, and cannot recover cleared cache. It is off by default.
- Custom CSS is available only in **Reader Mode**, not as a global Appearance option.
- Both sidebars open from their buttons; there is no edge-swipe to open them (swipe only closes an open drawer).

---

## Permissions

All hardware permissions are optional (`android:required="false"`) and only requested when a feature or website asks for them:

| Permission | Purpose |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Web browsing, DoH resolution, filter updates, and WebDAV sync |
| `CAMERA` | Websites requesting camera access (controlled per site) |
| `RECORD_AUDIO` | Websites requesting microphone access (controlled per site) |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Websites requesting geolocation (disabled by default per site) |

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

> **Signing note:** `assembleDebug` uses `debug.keystore` at the project root (`debugConfig` in `app/build.gradle.kts`). The `release` build type enables R8 (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) without a default signing config—configure your own `signingConfig` before distributing a release APK.

Output APKs are generated under `app/build/outputs/apk/`.

---

## License

Licensed under the [MIT License](LICENSE).
