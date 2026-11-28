<div align="center">

# 📱 Mono Browser 1.11

**Browse without the clutter.**

[![Version](https://img.shields.io/badge/Version-1.11-FFFFFF?style=for-the-badge&labelColor=101010)](CHANGELOG.md)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-101010?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-Apache%202.0-222222?style=for-the-badge)](LICENSE)
[![Built With](https://img.shields.io/badge/Jetpack%20Compose-Material%203-292929?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Open Source](https://img.shields.io/badge/100%25%20Free-Zero%20Ads%20%7C%20Zero%20Telemetry-181818?style=for-the-badge)](#-about-the-app)

</div>

---

## 🆕 What's New in Mono Browser 1.11

- **🐛 Bug Fixes (v1.11)** — Fixed Google Sign-In and third-party OAuth login compatibility (`"This browser or app may not be secure"`), sign-in session cookies, and `window.open` login popup handling.

### Included from Update 1.1:

- **👤 Multiple Browser Profiles** — Create unlimited independent profiles with custom names and avatars or personal photos. Each profile maintains its own isolated search engine, browsing history, bookmarks, cookies & website sessions, tabs, workspaces, site permissions, and theme settings.
- **📲 Web App Installer** — Pin websites directly to the Android home screen as app-like shortcuts with custom names and saved icons, launch them in a clean standalone window, and rename, re-pin, or remove shortcuts from the Web Apps manager.
- **🌐 Built-in Page Translator** — Translate entire webpages across 20 languages while preserving the original page layout, switch back and forth between original and translated text in one tap, or enable automatic translation per profile.
- **🎨 Theme Studio, Custom Themes & Photo Wallpapers** — Choose from 8 built-in Mono themes, design your own theme (custom colors, panel transparency, corner radius, blur intensity, JSON export/import), set personal homepage wallpapers from device photos with live preview, Cover/Contain scaling, X/Y positioning, blur, and dim controls, customize toolbar & icon styles, and switch search engines in one tap directly from the homepage or menu.

See [CHANGELOG.md](CHANGELOG.md) for the complete version history.

---

## 📖 About The App

**Mono Browser** is a lightweight, minimalist, privacy-focused Android web browser from the **Mono Ecosystem**, inspired by the workspace productivity of **Zen Browser** and the distraction-free simplicity of **Helium Browser**.

Designed around a crisp monochrome foundation (`#101010` obsidian dark, `#181818` surface, `#222222` cards, and full custom theming per profile), Mono Browser strips away news feeds, shopping widgets, sponsored tiles, and telemetry so you can focus strictly on the web.

- **100% Free & Open Source** — No subscriptions, no paywalls, and no paid customization locks.
- **Privacy by Default** — Built-in EasyList & EasyPrivacy network filtering, URL tracking parameter stripping, third-party cookie blocking, and zero browsing telemetry.
- **No Mandatory Accounts** — Your profiles, workspaces, bookmarks, history, permissions, and downloads remain strictly local on your device.

---

## 📸 Screenshots

<div align="center">
<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/01-mono-home.png" alt="Mono Browser — No Bloat Home Screen" width="260" /><br />
      <sub><b>Minimalist Mono Home</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02-no-ads-no-trackers.png" alt="Mono Browser — No Ads, No Trackers" width="260" /><br />
      <sub><b>No Ads, No Trackers</b></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/03-plugins-extensions.png" alt="Mono Browser — Built-in Plugins & Extensions" width="260" /><br />
      <sub><b>20 Built-in Plugins & Extensions</b></sub>
    </td>
  </tr>
</table>
</div>

---

## ✨ Core Features

### 👤 Multi-Profile Isolation *(New in 1.1)*
- **Unlimited Profiles** — Separate *Personal*, *Work*, or family/project profiles cleanly inside one browser.
- **Independent Storage & Sessions** — Separate Room-scoped bookmarks, history, tabs, workspaces, site permissions, DataStore settings, and Chromium `WebView` cookie/session profiles.
- **1-Tap Search Engine Switcher** — Pick Google, DuckDuckGo, Bing, Brave Search, Startpage, or Qwant independently per profile right from the homepage search bar or browser menu.

### 📲 Web App Installer & 🌐 Page Translator *(New in 1.1)*
- **Home Screen Web Apps** — Pin any site via `ShortcutManagerCompat` with a custom label and cached icon, open it in standalone mode, and manage all installed shortcuts in one place.
- **20-Language Page Translator** — Layout-preserving DOM text translation supporting English, Spanish, French, German, Italian, Portuguese, Dutch, Russian, Japanese, Korean, Chinese (Simplified & Traditional), Arabic, Hindi, Turkish, Polish, Vietnamese, Indonesian, Thai, and Swedish, with instant original/translated toggle and optional auto-translate.

### 🎨 Theme Studio & Custom Image Backgrounds *(New in 1.1)*
- **8 Built-in Presets** — *Mono Black*, *Mono Graphite*, *Mono Light*, *Mono Midnight*, *Mono Emerald*, *Mono Violet*, *Mono Crimson*, and *Mono Sandstone*.
- **Custom Theme Creator** — Customize background, toolbar, card, accent, and text colors, toggle dark/light polarity, tune transparency, corner radius, and blur intensity, and export/import themes as JSON.
- **Homepage Wallpapers** — Select any photo via Android's zero-permission Photo Picker, preview live, adjust Cover/Contain fit, X/Y offset, blur, dim overlay, and opacity, or reset to default anytime.

### 🛡️ Built-in Ad & Tracker Blocker
- **Network-Level Request Interception** (`shouldInterceptRequest`) blocking third-party ad networks, tracking scripts, analytics domains, tracking pixels, and known malvertising domains.
- **EasyList & EasyPrivacy Rule Engine** supporting domain anchors (`||domain^`), exception rules (`@@||allow^`), `$third-party`, `$script`, `$image`, and cosmetic CSS DOM element hiding (`##.selector`).
- **Custom Subscriptions & Allowlists** — Add custom filter list URLs, create user block rules, toggle blocking per site from the Privacy Shield sheet, and view local-only blocked request counts.

### 🔒 Privacy, Isolation & Security Guards
- **URL Tracking Parameter Stripper** — Automatically strips `utm_*`, `fbclid`, `gclid`, `igshid`, `mc_*`, and referral tokens on navigation and when copying/sharing clean links.
- **Per-Site Isolation** — Independent site toggles for Ad Blocking, Third-Party Cookies, JavaScript execution, Camera, Microphone, and Location.
- **Pop-up & External App Redirect Guards** — Blocks unrequested script pop-ups and prompts for confirmation before websites hand off `intent://`, `market://`, or `tel://` links.
- **HTTPS-First & Anti-Fingerprinting** — Automatically upgrades HTTP navigations to HTTPS with graceful fallback, sends `DNT: 1` & `Sec-GPC: 1` headers, and applies practical anti-fingerprinting mitigations.
- **One-Tap Burn Session & Auto-Wipe on Exit** — Instantly nuke active tabs, cookies, cache, and history, or configure automatic wipe upon exiting Mono.
- **Private DNS Shortcut** — Direct access to Android's system Private DNS (DoT / DoH) settings.

### 🗂️ Zen-Inspired Workspaces, Split-Screen & Navigation
- **Workspaces & Auto-Rules** — Separate browsing contexts (*Personal*, *Work*, *School*, *Research*, or custom workspaces) plus domain-based auto-routing rules (e.g., automatically open `github.com` in *Work*).
- **Split-Screen Dual-Tab View** — Browse two tabs side-by-side on tablets/foldables or stacked top/bottom on phones, with tap-to-focus pane switching.
- **Adaptive Tab Layouts** — Choose between a Horizontal Tab Strip, Vertical Tab Drawer/Rail, or full Tab Overview with tab groups, pinned tabs, private tabs, tab search, and recently closed tab restoration.
- **Gesture Shortcuts & `>` Command Palette** — Swipe horizontally on the address bar to switch tabs, swipe upward on the bottom toolbar to open Tab Overview, or type `>` in the omnibox (`>split`, `>burn`, `>reader`, `>qr`, `>save`, `>plugins`, `>workspace ...`).

### 🧩 20 Built-in Optional Plugins & Sandboxed Extensions
All 20 modules are optional, local-only, and scoped with explicit permission tags (external untrusted `.crx` / `.xpi` binaries remain blocked):

| 10 Built-in Mono Plugins (Engine & Protocol) | 10 Built-in Sandboxed Extensions (Page & Reading) |
| :--- | :--- |
| Cookie Banner Auto-Dismiss | Mono OLED Dark Reader |
| AMP & Redirect De-Clutterer | Reading Time & Word Counter |
| Referrer Stripper | Bionic Focus Reading Aid |
| WebRTC IP Leak Guard | Copy-Lock & Context Unlocker |
| Auto-Reader Detector | Sticky Banner & Modal Killer |
| Strict External App Blocker | Page Table of Contents (`H1–H3`) |
| Media Autoplay Blocker | Custom User-CSS Styler |
| Page Load & Request Meter | Image Alt & Size Overlay |
| Floating Scroll-to-Top Pill | Outbound Link Indicator |
| Strict Mixed-Content Blocker | High-Legibility Spacing |

### 📄 Reading, Offline & Utilities
- **Reader Mode** with adjustable font size (`14sp`–`28sp`) and Obsidian, Dark, Light, and Sepia reading themes.
- **Offline Page Archiving (`.mhtml`)** & **Resumable Download Manager** with Pause, Resume, Cancel, Open, Share, and `MediaStore` export.
- **Netscape HTML Bookmark Import/Export** via Android Storage Access Framework (zero broad storage permissions required).
- **Offline QR Code Generator** for sharing any clean URL between devices without network calls.

---

## 📥 Quick Download & Installation

### 1. Download Mono Browser 1.11 APK
1. Open the **[Releases](../../releases/latest)** page on this GitHub repository.
2. Under **Assets**, tap the latest APK file (`MonoBrowser-v1.11.apk`) to download it to your Android device.

### 2. Enable "Install Unknown Apps" on Android
Because Mono Browser is distributed directly as an open-source APK outside Google Play:
1. Open your Android **Settings** → **Apps** (or **Security & privacy**).
2. Tap **Special app access** → **Install unknown apps**.
3. Select the browser or file manager you used to download the APK (e.g., *Files* or *Chrome*) and toggle **Allow from this source** **On**.
4. Open the downloaded `.apk` file from your notification shade or Downloads folder and tap **Install**.

*(You can revoke the "Install unknown apps" permission right after installation finishes.)*

---

## 🛠️ Tech Stack & Requirements

| Component | Details |
| :--- | :--- |
| **Current Version** | **Mono Browser 1.11** (`versionCode 3`, `versionName "1.11"`) |
| **Minimum Android** | Android 7.0 Nougat (API 24) |
| **Target / Compile SDK** | Android 16 (API 36) |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material Design 3 |
| **Browser Engine** | Modular `EngineSession` abstraction backed by Android Chromium System WebView (`androidx.webkit` Multi-Profile) |
| **Persistence** | Room Database (`profiles`, `web_apps`, `bookmarks`, `history`, `downloads`, `workspaces`, `workspace_rules`, `saved_tabs`, `site_permissions`, `adblock`) + Per-Profile Jetpack DataStore |
| **Networking & Utilities** | OkHttp (Downloads, Filter Subscriptions & Page Translation), ZXing Core (offline QR generation), Kotlin Coroutines & Flow |
| **Build Toolchain** | Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, Temurin JDK `17` |

### Architecture & Engine Notes
Mono Browser keeps its UI, multi-profile manager, ad-blocking filter engine, workspaces, translator, theme studio, downloads, and add-on registry cleanly decoupled behind `EngineSession`. In this reproducible Gradle build, `ChromiumWebViewPool` uses Android's Chromium-backed System WebView (`android.webkit.WebView` + `androidx.webkit`) for real Blink/V8 rendering, per-profile cookie isolation, and `shouldInterceptRequest` filtering while remaining ready for future native Cromite integration. First-party server-delivered ads may not be blockable without breaking site functionality, and Mono Browser never implements DRM circumvention or paywall bypassing.

---

## 📄 License

Mono Browser's original Kotlin and Jetpack Compose source code is open source under the **Apache License 2.0** — see [LICENSE](LICENSE) for full terms.
