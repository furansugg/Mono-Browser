# Changelog

## Mono Browser 1.2
### ✨ New Features — 30 Offline Browser Overlays (Zero AI, Pure Tools)
- Summon floating, draggable, and minimizable browser tool overlays over any webpage from the bottom toolbar, menu, or `>overlays` command:
  - **📝 Notes & Reading (1–10)**: Quick Sticky Note, Highlights Panel, Bookmark Floater, Link Bin, Page Outline, Font Resizer, Dark Mode Toggle, Reading Ruler, Word Counter, Pin Snippet.
  - **⏱️ Time & Focus (11–20)**: Pomodoro Timer (25m/5m), Stopwatch, Countdown, Time Tracker, Date & Day Calendar, Session Counter, Distraction Reminder, Tab Counter, Quick Alarm, Progress Tracker.
  - **🛠️ Quick Utilities (21–30)**: Floating Calculator, Unit Converter (Length, Weight, Temp, Currency), Color Picker, QR Generator, Clipboard Pad, Scroll To Top/Bottom, Page Zoom Slider, Clear Cache Button, External Link Warning, Custom Keyboard Shortcuts.

### ⚡ Improvements — Maximized Content Space & Cleaner Chrome
- **Unified Slim Top Bar & On-Tap URL/Shield**: Folded the stacked header and permanent URL + tracker counter bar into a single compact 40dp top tab/site bar; tapping the active tab expands full URL editing and Privacy Shield controls on demand.
- **Auto-Hide Bars on Scroll**: Smoothly hides top and bottom bars when scrolling down webpages and reveals them on scroll up or via a compact floating restore pill (toggleable in Appearance Settings).
- **Removed Duplicate Tab Controls**: Removed redundant New Tab and Tabs buttons from the bottom toolbar whenever the top tab strip or tablet rail is active.

---

## Mono Browser 1.11
### 🐛 Bug Fixes
- Fixed Google Sign-In and third-party OAuth login compatibility ("This browser or app may not be secure") by removing WebView markers from the User-Agent and Client Hints, suppressing the `X-Requested-With` package header, preserving OAuth sign-in cookies/parameters, and properly opening `window.open` login popups.

---

## Mono Browser 1.1
### ✨ New Features & Customization Update
- **Multiple Browser Profiles**:
  - Create, edit, switch, and delete unlimited independent browser profiles with custom names and avatars (preset symbols or personal photos via Android Photo Picker).
  - Complete per-profile isolation for search engine preferences, browsing history, bookmarks, cookies & website sessions (`androidx.webkit` multi-profile storage), workspaces, open tabs, site permissions, and visual themes.
- **Web App Installer**:
  - Install supported websites to the Android home screen as app-like shortcuts with custom shortcut names and locally cached website icons.
  - Manage installed Web Apps (launch in standalone app-like shell, rename, re-pin to home screen, or remove).
- **Built-in Page Translator**:
  - Translate entire webpages across 20 target languages while preserving original page layout via non-destructive DOM text-node patching.
  - Toggle instantly between the original and translated page or enable optional per-profile automatic translation.
- **Theme Studio, Custom Themes & Personal Image Wallpapers**:
  - Added 8 built-in Mono themes (*Mono Black*, *Mono Graphite*, *Mono Light*, *Mono Midnight*, *Mono Emerald*, *Mono Violet*, *Mono Crimson*, *Mono Sandstone*).
  - Added a full **Custom Theme Creator** (custom background, toolbar, card, accent, and text colors, dark/light polarity, panel transparency, corner radius, blur intensity, plus JSON export/import).
  - Added 8 homepage background styles including **Personal Image Wallpapers** via device photo picker with live preview, Cover/Contain scaling, X/Y offset positioning, background blur, dim overlay, opacity slider, and one-tap reset.
  - Added per-profile **Interface Customization** (toolbar appearance, monochrome vs. colored icon mode, UI font scale, button shapes, and spacing density) plus a **1-Tap Search Engine Switcher** on the homepage and browser menu.

---

## Mono Browser 1.0
- Initial open-source release of Mono Browser.
- Monochrome black-and-grey UI (`#101010` / `#181818` / `#222222` / `#292929`) with Dark, Light, and System themes.
- Built-in EasyList & EasyPrivacy compatible network filter engine + cosmetic CSS injection + local stats + custom subscriptions & allowlists.
- **10 Built-in Optional Mono Plugins** (Cookie Banner Auto-Dismiss, AMP & Redirect De-Clutterer, Referrer Stripper, WebRTC IP Leak Guard, Auto-Reader Detector, Strict External App Blocker, Media Autoplay Blocker, Page Load & Request Meter, Floating Scroll-to-Top Pill, Strict Mixed-Content Blocker).
- **10 Built-in Optional Sandboxed Extensions** (Mono OLED Dark Reader, Reading Time & Word Counter, Bionic Focus Reading Aid, Copy-Lock & Context Unlocker, Sticky Banner & Modal Killer, Page Table of Contents, Custom User-CSS Styler, Image Alt & Size Overlay, Outbound Link Indicator, High-Legibility Spacing).
- Zen-inspired Workspaces, Workspace Auto-Rules, Split-Screen Dual-Tab View, Horizontal Tab Strip, Vertical Tab Drawer/Rail, Tab Groups, Pinned Tabs, Private Tabs, Recently Closed Tab restore, and `>` Command Palette.
- URL Tracking Parameter Stripper, Pop-up & External Redirect Guards, Per-Site JavaScript & Cookie Isolation, Auto-Wipe on Exit, One-Tap Burn Session, HTTPS-First, and Private DNS shortcut.
- Resumable HTTP Download Manager, Reader Mode, `.mhtml` Offline Page Archiving, Netscape HTML Bookmark Import/Export, and Offline QR Code Generator.
