<div align="center">

<img src="docs/assets/logo.png" alt="FlickWave Logo" width="120" />

# FlickWave

**A 100% free, ad-free, offline-first Android music player crafted with optical Liquid Glass.**

[![Version](https://img.shields.io/badge/Version-v2.6.3-E50914?style=flat-square)](https://github.com/Vansh-Patel31/FlickWave/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.10-E50914?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-BOM_2026.06.01-121216?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Media3](https://img.shields.io/badge/Media3-1.10.2-121216?style=flat-square)](https://developer.android.com/media/media3)
[![Android](https://img.shields.io/badge/Android-8.0%2B_(API_26%2B)-E50914?style=flat-square&logo=android&logoColor=white)](https://android.com)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-121216?style=flat-square)](LICENSE)
[![GitHub Actions](https://img.shields.io/github/actions/workflow/status/Vansh-Patel31/FlickWave/android-ci.yml?style=flat-square&label=CI)](https://github.com/Vansh-Patel31/FlickWave/actions)

</div>

---

## Download

Grab the latest signed release APK directly from GitHub:

**[Download FlickWave v2.6.3 → Releases](https://github.com/Vansh-Patel31/FlickWave/releases/latest)**

1. Download `app-release.apk` on your Android phone (Android 8.0 / API 26 or newer).
2. Open the file, allow *"Install unknown apps"* if prompted, and enjoy offline music with zero ads.

---

## Key Features (`v2.6.3`)

- **Optical Liquid Glass 5-Tab Navbar & Unified Glass UI** — Drag-scrubbable 5-tab floating navbar (`Home | Library | Playlists | Search | Settings`) powered by AGSL `RuntimeShader` refraction, dispersion, and a lifted spring-animated selection lens, paired with a matching optical glass mini-player and custom frosted `GlassContextMenu` / `GlassDialog` popups everywhere.
- **Full Dark (Obsidian) & Light (White) + System Modes** — Crisp pure-black Dark mode (`#000000`), airy White Light mode (`#F8F8FA` / `#FFFFFF`), and automatic System sync with Crimson (`#E50914` / `#FA243C`) accent and dynamic system bar contrast.
- **Smart Audio Filtering** — Automatically hides call recordings, WhatsApp/Telegram voice notes, system ringtones/alarms, and clips under `30s` / `100 KB` (configurable duration threshold & one-tap folder hide/unhide controls).
- **Offline-First Media3 Engine** — `MediaSessionService` + ExoPlayer with background & gapless playback, AudioFocus, BecomingNoisy handling, lock-screen/Bluetooth controls, 5-band hardware **Equalizer + BassBoost**, **Sleep Timer** with 5s smooth fade-out, and a **Stop Playback on Swipe Away** toggle.
- **Custom Playlists & Fluid Gestures** — Full offline Room DB Playlist CRUD (2×2 collage covers, `+ New Playlist` inline inside *Add to Playlist*, searchable multi-select `+ Add Songs`), swipe-right to queue (`Play Next`) on song rows, axis-locked Mini-Player gestures (swipe left/right to skip, swipe up to expand), horizontal artwork swipe-to-skip, double-tap heart burst, interactive drag-down Now Playing dismiss, and crisp tactile haptics.
- **Keyless Live Synced Lyrics** — Free `lrclib.net` integration + local `.lrc` sidecar support + permanent Room offline cache with glowing auto-scroll karaoke view and tap-to-seek.
- **Offline "FlickWave Wrapped"** — Private local listening stats (`This Month`, `Last 90 Days`, `All Time`), Top 5 Songs & Artists, 24-hour listening rhythm, and a `1080×1920` Canvas PNG share card.
- **Jetpack Glance Home-Screen Widget** — Reactive widget displaying artwork, title, artist, and Prev / Play-Pause / Next controls with zero polling drain.

---

## Multi-Module Architecture

```mermaid
graph TD
    APP[":app (Shell, Glance Widget, DI)"] --> FL[":feature:library"]
    APP --> FP[":feature:player"]
    APP --> FLY[":feature:lyrics"]
    APP --> FS[":feature:stats"]
    APP --> FST[":feature:settings"]
    APP --> CD[":core:data"]
    APP --> CM[":core:media"]
    APP --> CDS[":core:designsystem"]
    APP --> CMO[":core:model"]

    FL --> CDS
    FL --> CD
    FL --> CM
    FL --> CMO

    FP --> CDS
    FP --> CD
    FP --> CM
    FP --> CMO

    FLY --> CDS
    FLY --> CD
    FLY --> CM
    FLY --> CMO

    FS --> CDS
    FS --> CD
    FS --> CMO

    FST --> CDS
    FST --> CD
    FST --> CM
    FST --> CMO

    CD --> CMO
    CM --> CMO
    CM --> CD
    CDS --> CMO
```

### Tech Stack

| Layer | Technology |
|-------|------------|
| **Language & UI** | Kotlin `2.3.10`, Jetpack Compose (BOM `2026.06.01`), Material 3 |
| **Glass Engine** | Vendored `Kyant0/backdrop` AGSL `RuntimeShader` + Compose Haze `1.6.10` fallback |
| **Playback & AudioFX** | Jetpack Media3 `1.10.2` (`ExoPlayer` + `MediaSessionService`), `Equalizer`, `BassBoost` |
| **Data & Offline Cache** | `MediaStore`, Room `2.8.5`, DataStore Preferences `1.2.1` |
| **Networking (Lyrics Only)** | Ktor Client `3.5.2` (OkHttp) → keyless `lrclib.net` |
| **DI, Images & Widget** | Hilt `2.60.1`, Coil 3 (`3.0.4`), Palette KTX, Jetpack Glance `1.2.0` |

---

## Privacy & Permissions

FlickWave is **100% offline-first** — zero ads, zero accounts, zero analytics, zero telemetry.

| Permission | Purpose |
|------------|---------|
| `READ_MEDIA_AUDIO` *(API 33+)* / `READ_EXTERNAL_STORAGE` *(API 26–32)* | Index and play local audio files stored on your device. |
| `POST_NOTIFICATIONS` *(API 33+, optional)* | Display lock-screen and notification shade media controls. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep audio playing smoothly in the background. |
| `INTERNET` *(optional use)* | Used **solely** for fetching keyless synced lyrics from `lrclib.net`. All other features work 100% offline. |

---

## Build from Source

```bash
git clone https://github.com/Vansh-Patel31/FlickWave.git
cd FlickWave
./gradlew testDebugUnitTest assembleDebug
```

Requirements: **JDK 21**, **Android SDK 36**, **Gradle 9.6.0** (bundled via wrapper).

For signed release builds, create a gitignored `keystore.properties` in the project root:

```properties
storeFile=path/to/release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

If absent (e.g., on forks or CI), Gradle safely builds an unsigned release artifact without failing.

---

## Credits & License

FlickWave is free and open-source under the **[GNU General Public License v3.0](LICENSE)**.

- **Liquid Glass Navbar & Optical Refraction:** Adapted from **[BitChord](https://github.com/TeamBitChord/BitChord)** (`@kushagrasinghx`, GPL-3.0), including vendored **[Kyant0/backdrop](https://github.com/Kyant0/backdrop)** (Apache-2.0), **[Echo-Music](https://github.com/EchoMusicApp/Echo-Music)** (GPL-3.0), **[compose-floating-tab-bar](https://github.com/elyesmansour/compose-floating-tab-bar)** (Apache-2.0), and `liquid_glass_easy` pill physics (MIT).
- **Synced Lyrics:** Powered by the free, keyless **[LRCLIB](https://lrclib.net)** API.

See [NOTICE](NOTICE) and [CONTRIBUTING.md](CONTRIBUTING.md) for full details.

---

## Author

**Vansh Patel** — [GitHub](https://github.com/Vansh-Patel31) · [Instagram](https://instagram.com/Vansh._.patel31) · [X (Twitter)](https://x.com/FlickForReal69)
