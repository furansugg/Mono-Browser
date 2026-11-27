# Privacy Policy — Mono Browser

**Effective Date:** 2026-11-26

**The web belongs to the user.** Mono Browser is designed from the ground up to collect zero personal data.

## 1. Data We Do NOT Collect
Mono Browser does **not** collect, transmit, sell, or share:
- Browsing history or visited URLs
- Search queries or omnibox keystrokes
- Bookmarks, open tabs, or workspaces
- Ad-blocking statistics or blocked host logs
- Device identifiers, advertising IDs, or crash telemetry

## 2. Local-Only Storage
All browser data (bookmarks, history, downloads, workspaces, tabs, custom filter rules, site permissions, and ad-blocking counters) is stored exclusively on your device using Android Room (SQLite) and Jetpack DataStore.

## 3. Private Browsing Mode
In Private Tabs:
- Visited URLs are never written to history.
- Cache is disabled (`LOAD_NO_CACHE`) and WebView history/cache/form data are cleared when the private tab closes.

## 4. Network Connections Initiated by Mono
Mono Browser only initiates network connections when you explicitly:
- Navigate to a website or submit a search query to your chosen search engine.
- Download a file.
- Tap **Update Filter Lists** or add a custom filter subscription URL in Ad Blocking settings.

## 5. Permissions
Mono Browser follows least-privilege Android permissions:
- `INTERNET` / `ACCESS_NETWORK_STATE`: Load web pages and download files.
- `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`: Requested at runtime *only* when a website asks and you explicitly grant permission.
- File uploads use Android's zero-permission document picker.
