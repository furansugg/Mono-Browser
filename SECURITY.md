# Security Policy

## Reporting Vulnerabilities
If you discover a security or privacy vulnerability in Mono Browser (such as filter bypasses, private-mode data leakage, or intent handling issues), please report it privately with reproduction steps rather than posting public exploit details prior to a fix.

## Security Architecture
- HTTPS-First upgrades plain HTTP main-frame navigations automatically with safe fallback.
- Third-party cookies are blocked by default.
- External `SafeBrowsing` telemetry and form-data saving are disabled.
- `allowFileAccess` is disabled inside the WebView engine to prevent local file exfiltration.
- Downloads use app-private storage with scoped `FileProvider` URIs for sharing/opening.
