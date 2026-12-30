# Contributing to FlickWave

Thank you for your interest in improving **FlickWave**! Contributions of all sizes are welcome.

## Prerequisites
- Android Studio (latest stable) with **JDK 21**
- Android SDK **API 36** (`compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`)

## Getting Started
1. Fork and clone the repository:
   ```bash
   git clone https://github.com/Vansh-Patel31/FlickWave.git
   ```
2. Open the folder in Android Studio and let Gradle sync (`libs.versions.toml` manages all versions).
3. Run unit tests and verify a debug build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Multi-Module Guidelines
- `:app` — Application shell, `MainActivity`, `MainViewModel`, Glance widget, debug crash handler
- `:core:model` — Pure Kotlin domain models (no Android imports)
- `:core:designsystem` — Obsidian palette, Haze glass kit, Palette helper, reusable components
- `:core:data` — `MediaStoreAudioScanner`, `AudioFilterRules`, Room DB, DataStore, LRCLIB client, `LrcParser`, `StatsAggregator`
- `:core:media` — `FlickPlaybackService`, `MusicController`, `AudioFxController`, `WidgetBridge`
- `:feature:library` — Home, Library, Search, Settings UI tabs
- `:feature:player` — Floating mini-player, full-screen Now Playing, Queue/EQ/Sleep Timer sheets
- `:feature:lyrics` — Pure Glass karaoke lyrics overlay
- `:feature:stats` — Offline FlickWave Wrapped + `1080×1920` Canvas PNG ShareSheet exporter

## Commit & PR Style
- Follow conventional prefixes: `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `ci:`
- Keep pull requests focused, avoid unrelated formatting diffs, and ensure:
  - **No paid APIs, tracking, ads, or analytics**
  - **No purple, violet, or magenta** in the default theme or branding
  - `./gradlew testDebugUnitTest assembleDebug` passes cleanly
- By contributing, you agree that your contributions will be licensed under **GNU GPL v3.0**.
