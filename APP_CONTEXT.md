# APP_CONTEXT.md — FlickWave Architecture & Phase Tracker

> Living technical source of truth for **FlickWave** (`com.flick.flickwave`), a 100% free, ad-free, offline-first open-source Android music player (`Vansh-Patel31/FlickWave`).

---

## 1. Identity, License & Design Rules

- **Package Name / Application ID:** `com.flick.flickwave`
- **License:** GNU GPL v3.0 (required for UI/design-pattern copyleft compliance with upstream BitChord)
- **UI Direction (Updated in Phase 3):** **Original FlickWave Pure Liquid Glass UI** — designed from scratch for everyday offline listeners. Does **NOT** clone BitChord's or Apple Music's layouts/navigation structure. Uses `dev.chrisbanes.haze:haze:1.6.10` frosted/liquid glass surfaces (floating 4-tab bottom nav pill, floating mini-player, glass search bar, modal sheets, specular rim highlights) with Android 8–11 translucent fallback.
- **Original Inspiration Note:** Phase 1 initially reviewed [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord) (GPL-3.0) for Haze blur mechanics; FlickWave stays GNU GPL v3.0 with **zero** YouTube Music scraping, **zero** InnerTube streaming, **zero** third-party logins, **zero** telemetry, **zero** paid APIs, and **zero** proprietary Apple fonts.
- **Color Constraint:** Strictly **NO purple, violet, or neon-magenta** anywhere in the default theme, fallback gradients, splash screen, or app icon.
  - Deep Obsidian Background: `#0A0A0C` (Icon matte: `#0B0B0D`)
  - Elevated Surface: `#121216`
  - Card Surface: `#1A1A20`
  - Crisp Primary Text: `#F5F5F7`
  - Muted Secondary Text: `#9A9AA2`
  - Default Crimson Accent: `#E50914`
- **Branding Note:** The FlickWave geometric soundwave `'F'` monogram assets (`docs/assets/logo.png`, `mipmap-*`, adaptive icon XML vectors, and Android 12+ splash vector) were programmatically generated with supersampled anti-aliasing matching the target Nano Banana prompt specification (Nano Banana tool was unavailable in this build session). Assets can be swapped in directly without code changes if a Nano Banana render is added later.

---

## 2. Multi-Module Architecture

```mermaid
graph TD
    APP[":app"] --> CL[":feature:library"]
    APP --> FP[":feature:player"]
    APP --> FLY[":feature:lyrics"]
    APP --> FS[":feature:stats"]
    APP --> FST[":feature:settings"]
    APP --> CD[":core:data"]
    APP --> CM[":core:media"]
    APP --> CDS[":core:designsystem"]
    APP --> CMO[":core:model"]

    CL --> CDS
    CL --> CD
    CL --> CM
    CL --> CMO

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

| Module | Responsibility | Phase |
|--------|---------------|-------|
| `:app` | `FlickWaveApp`, `MainActivity`, Splash Screen, Adaptive Icons, Permission Gate, Root Navigation | Phase 1+ |
| `:core:model` | Pure Kotlin domain models (`Song`, `Album`, `Artist`, `Folder`, `Playlist`, `LyricLine`, `PlaybackState`, `ListeningStat`) | Phase 1 |
| `:core:designsystem` | Obsidian Dark Theme, typography, shapes, brand mark, Haze Liquid Glass modifiers, Palette helper | Phase 1 / Phase 3 |
| `:core:data` | `MediaStoreAudioScanner`, Room DB (`FlickWaveDatabase`), DataStore preferences, `LibraryRepository`, LRCLIB Ktor client | Phase 1 / Phase 4 |
| `:core:media` | `FlickPlaybackService` (`MediaSessionService`), ExoPlayer, `MusicController`, AudioFX (`Equalizer`/`BassBoost`), Sleep Timer | Phase 2 |
| `:feature:library` | Songs, Albums grid, Artists, Folders, Playlists CRUD, instant search, sorting | Phase 3 |
| `:feature:player` | Floating Haze Mini-Player, Full-Screen Liquid Glass Now Playing, draggable Queue, EQ & Sleep Timer sheets | Phase 3 |
| `:feature:lyrics` | Synced karaoke lyrics (blurred inactive lines, active glow, auto-scroll, tap-to-seek) | Phase 4 |
| `:feature:stats` | Offline "FlickWave Wrapped" (total minutes, top songs, top artists, PNG share card) | Phase 4 |
| `:feature:settings` | Player mode (Glassy/Simple), blur intensity, gapless toggle, folder filter, About & GPL-3.0 credits | Phase 5 |

---

## 3. Build Stack & Version Matrix

- **Gradle:** `9.6.0` (Wrapper committed)
- **AGP:** `9.4.0` (built-in Kotlin enabled; `org.jetbrains.kotlin.android` is intentionally NOT applied in Android modules)
- **Java / JVM Target:** `21`
- **Kotlin:** `2.3.10` (`jvm`, `plugin.compose`, `plugin.serialization`)
- **KSP:** `2.3.6`
- **Hilt:** `2.60.1`
- **Room:** `2.8.5`
- **DataStore Preferences:** `1.2.1`
- **Compose BOM:** `2026.06.01` (unifies `ui`, `foundation`, `runtime`, `animation` at `1.11.4` and `material3` at `1.4.0` — fixes binary mismatch with `activity-compose:1.13.0` / `lifecycle:2.9.4`)
- **Core SplashScreen:** `1.2.0`
- **Coil 3:** `3.0.4`
- **Palette KTX:** `1.0.0` (upgradeable to `1.1.0`)
- **Haze:** `1.6.10` (Compose Haze frosted/liquid glass kit — avoids Compose 1.12/1.13 upgrades)
- **Media3:** `1.10.2` (Phase 2 — avoids upstream Media3 `1.11.x` `#3563` empty-package media-button crash)
- **Ktor:** `3.5.2` (Phase 4)
- **Glance:** `1.2.0` (Phase 5)
- **SDK Levels:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 35`

---

## 4. Room Database Schema (`flickwave.db`, v1)

| Table | Primary Key | Columns & Purpose |
|-------|-------------|-------------------|
| `playlists` | `id: Long` (auto) | `name`, `description`, `createdAt`, `updatedAt`, `coverArtUri` |
| `playlist_songs` | `(playlistId, songId)` | `position: Int`, `addedAt: Long` — FK cascade delete on `playlists.id`, ordered playback queue per playlist |
| `favorites` | `songId: Long` | `addedAt: Long` — indexed on `addedAt` |
| `play_history` | `id: Long` (auto) | `songId`, `title`, `artist`, `album`, `durationMs`, `playedMs`, `albumArtUri`, `playedAt` — indexed on `songId`, `artist`, `playedAt` for Wrapped aggregation |
| `cached_lyrics` | `songId: Long` | `trackKey` (indexed), `plainLyrics`, `syncedLyrics`, `source`, `fetchedAt` — offline cache for LRCLIB |

---

## 5. MediaStore Smart Audio Scanner Contract (OnePlus-Style Clean Library)

- **Source URI:** `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI` (`VOLUME_EXTERNAL` on API 29+)
- **Strict MediaStore Flags:** Requires `IS_MUSIC != 0` and explicitly rejects `IS_RINGTONE != 0`, `IS_ALARM != 0`, `IS_NOTIFICATION != 0`, and `IS_PODCAST != 0`.
- **Configurable Duration Filter:** Default **`30_000L` (30s)**; persisted via `minTrackDurationSec` (`0` / `15` / `30` / `60`) in `UserPreferencesRepository`.
- **Supported Formats:** `MP3`, `FLAC`, `WAV`, `AAC`, `M4A`, `OGG`, `OPUS` (checked via MIME type AND file extension fallback).
- **Default Smart Folder Blacklist** (case-insensitive on `RELATIVE_PATH` + `DATA`, toggled via `filterCallRecordings = true`):
  - Call/Voice Recordings: `call recordings`, `call_rec`, `callrecording`, `callrecord`, `call rec`, `sound_recorder`, `voice recorder`, `voicerecord`, `standard recordings`, `phone_record`, `recordings/call`, `recordings/voice`, `record/call`, `audio/call`
  - Messaging/Voice Notes: `whatsapp voice notes`, `whatsapp audio`, `whatsapp/media`, `telegram audio`, `voice notes`
  - System/Non-Music: `ringtones`, `notifications`, `alarms`, `system/media`, `android/data`, `android/media`
- **Filename & Size Heuristics:** Rejects `< 100 KB` files (when `size > 0`) and obvious patterns (`^call[_@\-\s].*`, `^rec[_\-]\d{6,}.*`, `^ptt-\d{8}-.*`, `^aud-\d{8}-.*`).
- **User Excluded Folders:** Persisted in `excludedFolders`; visible in `Library > Folders` & `Settings` for instant hide/unhide.
- **Safety Guards:** Defensive `getColumnIndex`/`isNull` helpers, duplicate ID filtering, `File.parent` guard, `runCatching` `ContentObserver` registration/unregistration.

---

## 6. Phase 2 Playback & AudioFX Architecture (`:core:media`)

- **`FlickPlaybackService`** (`MediaSessionService`, `@AndroidEntryPoint`):
  - `ExoPlayer` with `AudioAttributes(USAGE_MEDIA, AUDIO_CONTENT_TYPE_MUSIC)`, `handleAudioFocus = true`, `handleAudioBecomingNoisy = true`, `WAKE_MODE_LOCAL`, gapless playlist playback.
  - Registered in `:app/src/main/AndroidManifest.xml` with `foregroundServiceType="mediaPlayback"` and `androidx.media3.session.MediaSessionService` intent filter.
  - Tracks active play segments and logs listens `>= 30s` to `PlayHistoryDao` (once per play) for Phase 4 FlickWave Wrapped.
  - Runs Coroutine-based **Sleep Timer** (`15m`, `30m`, `45m`, `60m`, `End of Track`) directly in the service with a smooth **5-second volume fade-out** (`1.0f → 0.0f`) and automatic volume restore to `1.0f` on resume or cancel.
- **`MusicController`** (`@Singleton`):
  - Connects via `MediaController.Builder` + `SessionToken`, exposing reactive `StateFlow<PlaybackState>`.
  - Position ticker (`250ms`) runs **only while `isPlaying == true`** to avoid background battery drain.
  - Atomic `last_queue.json` persistence (`QueueSnapshotStore`) restores the last queue/index/position on cold launch.
  - Syncs favorite toggles, shuffle, repeat modes, queue reordering/add-next, and sleep timer commands over custom `SessionCommand`s.
- **`AudioFxController`** (`@Singleton`):
  - Dynamically binds Android `Equalizer` (device bands + hardware/fallback presets) and `BassBoost` to ExoPlayer's `audioSessionId` (`onAudioSessionIdChanged`).
  - Every `AudioEffect` call is safely guarded with `runCatching`.
  - Persists `eqEnabled`, `eqPresetName`, `eqBandLevelsMb`, and `bassBoostStrength` via `UserPreferencesRepository`.

---

## 7. Phase Status Tracker

- [x] **Phase 1: Foundation, Logo & Local Music Engine** — *Completed (`.\gradlew.bat assembleDebug` passed with 0 errors)*
- [x] **Phase 2: Jetpack Media3 Playback Engine & AudioFX DSP** — *Completed + Static Crash Audit fixes applied (`compose-bom:2026.06.01`, `media3:1.10.2`, defensive MediaStore/ContentObserver/DataStore, lazy MusicController connect, debug-only `CrashReporter`)*
- [x] **Phase 3: Original FlickWave Pure Glass UI + Smart Audio Filtering** — *Completed (`.\gradlew.bat assembleDebug` passed with 0 errors)*
- [x] **Phase 4: Live Synced Lyrics (LRCLIB) & Offline "FlickWave Wrapped"** — *Completed (`.\gradlew.bat assembleDebug` passed with 0 errors)*
- [x] **Phase 5: Pro Open-Source Polish, Glance Widget, Unit Tests & CI/CD (`v2.6`)** — *Completed + BitChord-inspired Liquid Glass sliding pill, translucent Haze chrome, sleek minimal mini-player, subtle rounded active track row, slim Shuffle All CTA, minimal circular Slider, clean About card, R8 ProGuard rules, signed release APK, and `stopOnSwipeAway` (default `true`) clean task-removal shutdown in `FlickPlaybackService.onTaskRemoved`*
- [x] **Phase 5.1: Real AGSL Liquid Glass Engine Port** — *Ported BitChord's `Kyant0/backdrop` (Apache-2.0) AGSL `RuntimeShader` lens refraction + chromatic aberration, `LiquidGlass.kt` (`0.33f` resolution scale, `RenderEffect` blur, vibrancy, directional `Highlight.Default`, soft `Shadow.Default`), and `FloatingBottomBar.kt` single-coroutine `pointerInput(Unit)` 1:1 drag gesture math with `rowSize`-matched capsule bounds into `:core:designsystem`, `GlassBottomNavBar.kt`, `MiniPlayer.kt`, and `FlickWaveShellScreen.kt` (Haze fallback for API < 31).*
