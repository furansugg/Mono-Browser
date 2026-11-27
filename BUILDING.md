# Building Mono Browser

## Prerequisites
- JDK 17+ (configured via Gradle toolchain)
- Android SDK Platform 36 (`compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`)
- Gradle 9+

## Build Commands

```bash
# Assemble Debug APK
gradle :app:assembleDebug

# Run Unit & Robolectric Tests
gradle :app:testDebugUnitTest
```

## Notes
- Do not add API keys or proprietary SDKs.
- `ChromiumWebViewPool` binds to the device's Android System WebView (`androidx.webkit`), requiring no external Chromium source checkout to build reproducibly.
