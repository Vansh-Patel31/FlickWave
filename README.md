<div align="center">

<img src="docs/assets/logo.png" alt="FlickWave Logo" width="128" />

# FlickWave

**A 100% free, ad-free, offline-first open-source Android music player crafted with Obsidian Pure Liquid Glass.**

[![Version](https://img.shields.io/badge/Version-v2.6.3-E50914?style=flat-square)](https://github.com/Vansh-Patel31/FlickWave/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.10-E50914?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-BOM_2026.06.01-121216?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Media3](https://img.shields.io/badge/Media3-1.10.2-121216?style=flat-square)](https://developer.android.com/media/media3)
[![API](https://img.shields.io/badge/API-26%2B-E50914?style=flat-square)](https://android.com)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-121216?style=flat-square)](LICENSE)
[![CI](https://img.shields.io/github/actions/workflow/status/Vansh-Patel31/FlickWave/android-ci.yml?style=flat-square&label=CI)](https://github.com/Vansh-Patel31/FlickWave/actions)

</div>

---

## Why FlickWave?

FlickWave is built for everyday listeners who own their local music — MP3, FLAC, WAV, AAC, M4A, OGG, and OPUS — and want a crisp, distraction-free player without subscriptions, ads, logins, or clutter.

- **Optical Liquid Glass UI & Motion** — Pure Black (`#000000`) + Crimson (`#FA243C` / `#E50914`) with real AGSL `RuntimeShader` optical refraction, dispersion, directional highlights, and lifted refractive **GlassSelectionPill** floating bottom nav bar (drag-scrubbing, haptic ticks, acceleration squash & spring settle), matching optical glass mini-player, borderless wide album artwork, staggered `'F'` soundwave cold-launch animation, and dark high-contrast Palette tinting on Now Playing. *(Zero purple, violet, or magenta.)*
- **OnePlus-Style Smart Audio Filtering** — Strictly ignores ringtones, alarms, notifications, podcasts, clips under 30s (configurable: `Off` / `15s` / `30s` / `60s`), `<100 KB` snippets, call recordings, and WhatsApp/Telegram voice notes automatically.
- **Rock-Solid Offline Playback (Jetpack Media3)** — `MediaSessionService` + ExoPlayer with gapless playback, AudioFocus, BecomingNoisy handling, lock-screen artwork, Bluetooth controls, and atomic queue restore.
- **5-Band Hardware AudioFX EQ & BassBoost** — Dynamic `Equalizer` + `BassBoost` bound safely to ExoPlayer's `audioSessionId`, with presets and DataStore persistence.
- **Sleep Timer with Smooth Fade-Out** — `15m`, `30m`, `45m`, `60m`, and `End of Track` with a smooth 5-second volume fade-out and automatic volume restore on resume.
- **Keyless Synced Lyrics (LRCLIB + Offline Cache)** — Offline-first lookup: Room cache → local `.lrc` sidecar → free keyless [lrclib.net](https://lrclib.net) API. Karaoke auto-scroll, blurred inactive lines, and tap-to-seek.
- **Offline "FlickWave Wrapped"** — Real Room DB listening stats (`This Month`, `Last 90 Days`, `All Time`), Top 5 Songs & Artists, 24-hour listening rhythm, and a `1080×1920` dark-mode PNG ShareSheet card.
- **Jetpack Glance Home-Screen Widget** — Reactive Obsidian + Crimson playback widget with Prev / Play-Pause / Next controls and zero polling battery drain.

> **Privacy First:** `INTERNET` permission is used **solely** for optional keyless LRCLIB lyrics lookup. Zero telemetry, zero analytics, zero accounts, zero ads.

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

    CD --> CMO
    CM --> CMO
    CM --> CD
    CDS --> CMO
```

---

## Screenshots

Real device captures can be added to `docs/screenshots/` for:
- Home & Floating Glass Mini-Player (`Home`)
- Library Tabs, Albums Grid & Smart Folders (`Library`)
- Full-Screen Dynamic Now Playing (`Now Playing`)
- Live Synced Karaoke Lyrics (`Lyrics`)
- Offline FlickWave Wrapped & Shareable Card (`Wrapped`)
- Home-Screen Jetpack Glance Widget (`Widget`)

---

## Build & Run

```bash
git clone https://github.com/Vansh-Patel31/FlickWave.git
cd FlickWave
./gradlew testDebugUnitTest assembleDebug
```

Requirements: **JDK 21**, **Android SDK 36**, **Gradle 9.6.0** (bundled via wrapper).

- **Release Build (`v2.6.3`):** R8-shrunk + resource-shrunk signed APK with full keep rules in `app/proguard-rules.pro`.
- **Optional Release Signing:** Create a gitignored `keystore.properties` in the project root:
```properties
storeFile=path/to/release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```
If absent (e.g., on forks or CI), Gradle safely builds an unsigned release artifact without failing.

---

## License & Credits

FlickWave is open-source under the **[GNU General Public License v3.0](LICENSE)**.

- **Author:** Vansh Patel — [GitHub](https://github.com/Vansh-Patel31) · [Instagram](https://instagram.com/Vansh._.patel31) · [X (Twitter)](https://x.com/FlickForReal69)
- **Optical Liquid Glass Engine & Floating Tab Bar:** Ported from [BitChord](https://github.com/TeamBitChord/BitChord) (`@kushagrasinghx`, GPL-3.0), including vendored [Kyant0/backdrop](https://github.com/Kyant0/backdrop) (Apache-2.0) AGSL shaders, [Echo-Music](https://github.com/EchoMusicApp/Echo-Music) `Modifier.liquidGlass` glue (GPL-3.0), [compose-floating-tab-bar](https://github.com/elyesmansour/compose-floating-tab-bar) (Apache-2.0), and `liquid_glass_easy` pill physics (MIT). FlickWave keeps its own unique pure-black 4-tab layout, smart filtering engine, and Wrapped cards.
- **Synced Lyrics:** Powered by the free, keyless [LRCLIB](https://lrclib.net) API.

See [NOTICE](NOTICE) and [CONTRIBUTING.md](CONTRIBUTING.md) for full details.
