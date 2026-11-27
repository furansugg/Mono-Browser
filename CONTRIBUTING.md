# Contributing to Mono Browser

Thank you for helping keep the web fast, clean, and private.

## Guidelines
1. Keep Mono lightweight: do not introduce advertising SDKs, analytics, telemetry, or unnecessary background services.
2. Keep the engine interface (`com.example.browser.engine.EngineSession`) decoupled from UI and filter logic.
3. Follow Material 3 + Mono Ecosystem monochrome design tokens in `ui/theme/`.
4. Test rule parsing and browser logic via `./app/src/test` unit & Robolectric tests (`gradle :app:testDebugUnitTest`).
5. Document any new dependencies and verify license compatibility before opening a pull request.
