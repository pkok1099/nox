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
Enable or configure ad blocking in **Settings > Ad Block & Scripts**:
- **Built-in Rules**: Blocks common ad hosts and tracking URL patterns out of the box.
- **Filter Subscriptions**: Add external filter lists (such as EasyList or EasyPrivacy) and refresh them on demand.
- **Custom Rules & Cosmetic Filtering**: Add custom host/URL rules, `$removeparam` query-stripping rules, or per-domain CSS selectors to hide page elements.

### Userscripts
Run custom JavaScript per site from **Settings > Ad Block & Scripts**:
- Add scripts locally or by URL.
- Configure automatic script update intervals (e.g., daily).

### Reader Mode & Night Mode
- **Reader Mode**: Strips page clutter into a clean reading view with adjustable text size, optional serif typography, custom CSS, and 5 themes (`Terang`, `Gelap`, `Sepia`, `Arang`, `Kertas`).
- **Night Mode**: Darkens web pages (`forceDarkWeb`) without double-inverting photos and media.

### Privacy, DNS-over-HTTPS (DoH) & Proxy
Configure network and tracking protections in **Settings > Privacy** and **DNS Settings**:
- **Private DNS (DoH)**: Choose between `System Default`, `Cloudflare (1.1.1.1)`, `Google (8.8.8.8)`, `Quad9 (9.9.9.9)`, `AdGuard DNS`, or a **Custom DoH** RFC 8484 endpoint.
- **Proxy**: Route browser traffic through a custom HTTP host and port.
- **Tracking & Data**: Toggle Do Not Track, WebRTC disable, and Do Not Sell/Share in **Settings > Privacy**; Incognito mode is available from the menu. Enable **Clear Data on Exit** under **Settings > Preferences** to selectively clear cache, cookies, history, form data, web storage, or closed tabs. Selected data is cleared when Nox is left (Home, recents, or the back button), but Android force-stops cannot be guaranteed to run the clear.
- **Per-Site Overrides**: Override JavaScript, images, cookies, pop-ups, desktop site mode, User-Agent presets, and hardware permissions per domain.

### Password Vault & Page Inspector
- **Password Vault**: Locally encrypted credential storage (`PasswordCrypto`) with per-domain "never save" exclusions.
- **Page Inspector & Sniffer**: Inspect page resources and media URLs directly from the browser tools.

### WebDAV Sync
Sync favorites, bookmarks, settings, scripts, ad filters, history, tabs, downloads, saved passwords, saved pages, and search history across devices in **Settings > WebDAV Sync**:
1. Enter your WebDAV server URL, username, and password (stored encrypted locally).
2. Choose which data categories to sync (Favorites, Bookmarks, Settings, Scripts, Ad filters, History, Tabs, Downloads, Saved passwords, Saved pages, Search history) and toggle Auto-Sync.

### Downloads & Appearance
- **Downloads**: Use the built-in download manager and pick any folder via Android's Storage Access Framework (SAF).
- **Search Engines**: Switch between DuckDuckGo, Bing, Yahoo, StartPage, Baidu, Yandex, or add custom `%s` search templates with quick shortcuts.
- **Appearance**: Customize home screen layout, search bar style/position, favorite icon radius, and UI font scale.
- **Language**: Nox supports **Indonesian (default)** and **English**. Switch the interface language in **Settings > Unduhan & sistem > Bahasa** (English UI: **Settings > Downloads & system > Language**).

---

## Known Limitations

- HTTPS-only browsing is not available.
- Bookmark import/export supports only Nox's JSON format; Netscape HTML bookmark files are not supported. Import/export of browsing history is not available.
- **Clear Data on Exit** runs when the app is left (Home, recents, or back) and cannot be guaranteed on an Android force-stop.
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
