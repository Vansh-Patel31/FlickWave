# APP_CONTEXT.md — FlickWave Architecture & Phase Tracker

> Living technical source of truth for **FlickWave** (`com.flick.flickwave`), a 100% free, ad-free, offline-first open-source Android music player (`Vansh-Patel31/FlickWave`).

---

## 1. Identity, License & Design Rules

- **Package Name / Application ID:** `com.flick.flickwave`
- **License:** GNU GPL v3.0 (required for UI/design-pattern copyleft compliance with upstream BitChord)
- **UI Direction (Updated — Verbatim BitChord Optical Glass Engine + Unique FlickWave UI):**
  - **Glass Engine:** Ported verbatim from [TeamBitChord/BitChord](https://github.com/TeamBitChord/BitChord) (GPL-3.0): vendored **`Kyant0/backdrop`** (Apache-2.0, 31 source files under `core/designsystem/.../backdrop/`) with AGSL `RuntimeShader` lens refraction, chromatic aberration/dispersion, directional highlights, and shadows; **`LiquidGlass.kt`** (`VIBRANCY = 1f`, `BLUR_RADIUS_DP = 8f`, `LENS_HEIGHT = 0.5f`, `LENS_AMOUNT = 0.5f`, `LENS_MAX_DP = 48f`, `SURFACE_OPACITY = 0.4f`, `GLASS_RESOLUTION_SCALE = 0.33f`); and **`FloatingTabBar.kt` + `GlassSelectionPill.kt`** (verbatim touch-drag tracking, haptic ticks, acceleration squash, held lift, and spring settle). On API < 31 (or when blur slider is turned down to `Off`), falls back cleanly to Haze / translucent dark scrim.
  - **Unique FlickWave Layout:** Pure `#000000` edge-to-edge canvas with `16.dp` horizontal margins, borderless wide artwork (`156.dp` / `14.dp` radius on Home, 2-col `14.dp` grid on Library), single slim `42.dp` row of glass action pills (`Shuffle All`, `Favorites`, `Wrapped`), borderless song rows (`50.dp` artwork, `10.dp` radius, `0.5.dp` `6%` white inset dividers), grouped `#121214` Settings containers, and clean minimal `FlickWave v2.6.3` About card (credits kept in `NOTICE` and `README.md`, NOT in Settings).
- **Color Constraint:** Strictly **NO purple, violet, or neon-magenta** anywhere in the default theme, fallback gradients, splash screen, or app icon.
  - Pure Black Background: `#000000` (Icon matte: `#0B0B0D`)
  - Elevated / Grouped Surface: `#121214`
  - Card Surface: `#161618`
  - Subtle Hairline Divider: `6%` white (`#0FFFFFFF`, `0.5.dp`)
  - Crisp Primary Text: `#F5F5F7`
  - Muted Secondary Text: `#9A9AA2`
  - Default Crimson Accent: `#E50914` / `#FA243C`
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
- [x] **Phase 5: Pro Open-Source Polish, Glance Widget, Unit Tests & CI/CD (`v2.6.3`)** — *Completed + Verbatim BitChord optical Liquid Glass engine port (`Kyant0/backdrop` AGSL shaders + `LiquidGlass.kt` + `FloatingTabBar` + `GlassSelectionPill`), matching optical glass mini-player, pure `#000000` wide borderless UI redesign across Home/Library/Search/Settings, R8 ProGuard keep rules for `backdrop`/`glass`/`floatingtabbar`, `NOTICE` & `README.md` attributions, verified signed release APK, and `stopOnSwipeAway` (default `true`) clean task-removal shutdown in `FlickPlaybackService.onTaskRemoved`*

---

## 8. Gestures, 120fps Micro-Animations & Haptics System

- **BitChord Navbar (Untouched):** Verbatim `backdrop/`, `floatingtabbar/`, `LiquidGlass.kt`, and `GlassBottomNavBar.kt` remain 100% unaltered.
- **Axis-Locked Mini-Player Gestures (`MiniPlayer.kt`):** Single `awaitEachGesture` pointer handler with `touchSlop` lock — horizontal swipe left/right skips Next/Previous (interactive follow-finger + spring snap-back + haptic tick + slide/crossfade track swap), vertical swipe-up lifts and expands Now Playing cleanly.
- **Now Playing Gestures (`NowPlayingSheet.kt`):**
  - Interactive vertical drag-down with `VelocityTracker` (follows finger, morphs top corner radius `0.dp → 32.dp`, subtle scale-down, dismisses by distance or fling velocity).
  - Axis-locked horizontal swipe on Album Artwork to skip Next/Previous with slide + crossfade transition.
  - Double-tap on Album Artwork to toggle Favorite with animated crimson heart pop-burst overlay + `CONFIRM` haptic feedback.
- **Non-Destructive Song Row Swipe-to-Queue (`SharedRows.kt`):** Swipe right (`SwipeToDismissBox`, `confirmValueChange` always returns `false` so rows never delete) reveals a crimson `"Play Next"` pill, triggers `Haptic.Queue`, queues via `MusicController`, and shows a compact glass confirmation pill toast above the Mini-Player.
- **Micro-Animations & Tactile Haptics (`MotionPrimitives.kt`, `GlassHaptics.kt`, `FlickWaveShellScreen.kt`):**
  - Non-consuming `Modifier.springPress` (`PointerEventPass.Initial`, `0.92f` default) for zero gesture conflicts.
  - Artwork spring scale (`0.88f` paused ↔ `1.0f` playing), bouncy Favorite heart overshoot, smooth `PlayingEqualizerBars` resting animation when paused, `animateItem()` list transitions, `180ms–200ms` crossfade + `12.dp` slide tab transitions, and `spring(dampingRatio = 0.85f, stiffness = 380f)` Now Playing open/close.

---

## 9. Custom Playlist Creation & Management (`Room DB`)

- **Data Layer (`Daos.kt`, `LibraryRepository.kt`, `MainViewModel.kt`):** Zero-migration additions on top of `playlists` and `playlist_songs` (`observeAllPlaylistSongs()`, transactional `addSongsToPlaylist()`, reactive `observePlaylistArtworkMap()` computing up to 4 unique album-art URIs per playlist, and `createPlaylistAndAddSong()`).
- **`Library → Playlists` (`LibraryTab.kt`, `PlaylistSheets.kt`):**
  - Prominent crimson **`+ New Playlist`** glass pill CTA at the top (and inside the empty state when no custom playlists exist).
  - Built-in **Favorites** + custom playlists with `PlaylistCollageThumb` (first song cover or sharp 2×2 collage) and live track counts.
  - Per-playlist `⋯` menu: **Play**, **Shuffle**, **Rename**, and **Delete** (with `DeletePlaylistDialog` confirmation).
- **Inside Custom Playlist (`CollectionDetailView`):** Header with collage artwork, title, live track count, **Play**, **Shuffle**, and **`+ Add Songs`** button opening the searchable multi-select `AddSongsToPlaylistSheet` (with checkboxes + "Already in playlist" badges), plus per-track removal via `⋯` menu (never deletes audio files from disk).
- **Unified Track Actions Everywhere (`TrackActionsSheet` + `AddToPlaylistSheet`):** Every song row (`Home`, `Library`, `Search`) and `NowPlayingScreen`'s top-right `⋯` button open the same sleek dark glass action sheet (**Add to Playlist**, **Play Next / Add to Queue**, **Add/Remove Favorite**, plus **Remove from Playlist** inside playlists). `AddToPlaylistSheet` lists all playlists with artwork/counts **plus** an inline **`+ New Playlist`** row to create & add in one step with toast confirmation.

---

## 10. Full Theme System (`System` / `Light` / `Dark`) & Redesigned Settings

- **`AppThemeMode` (`SYSTEM`, `LIGHT`, `DARK`, default `DARK`):** Persisted in DataStore (`app_theme_mode`) via `UserPreferencesRepository` and exposed through `MainViewModel.themeMode` into `FlickWaveTheme`.
- **Light (White) Mode Palette (Zero Purple/Violet):** Crisp `#F8F8FA` background, pure `#FFFFFF` grouped containers with delicate `0.5.dp` `#000000 @ 6%` hairline borders, `#0D0D10` deep ink primary text, `#63636A` cool slate secondary text, and FlickWave Crimson (`#E50914` / `#FA243C`).
- **BitChord Liquid Glass Navbar & Mini-Player Adaptation:** Kept shaders & drag physics 100% untouched. `LiquidGlass.kt` already switches surface tint (`#FAFAFA` vs `#121212`), content color (dark ink vs white), and indicator fill off `MaterialTheme.colorScheme.surface.luminance()`. `FlickWaveShellScreen` now feeds `MaterialTheme.colorScheme.background` into the opaque `paintBackdrop`, and API `< 31` fallbacks use `MaterialTheme.colorScheme.surface`.
- **Dynamic System Bars:** `FlickWaveTheme` updates `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` dynamically on theme switch.
- **Redesigned `SettingsTab.kt`:** Airy 4-section grouped layout (**Appearance** with 3-way Auto/Sun/Moon Theme Selector & refined Glass Blur slider + live `%` pill; **Music Library** with Smart Audio Filter, segmented Minimum Track Duration, and expandable Hidden Folders; **Playback & Storage** with Gapless, Stop on Swipe Away, and Clear Cached Lyrics; **Minimal Developer Card** with `FlickWave v2.6.3`, `By Vansh Patel (@Vansh-Patel31)`, GitHub/Instagram/X pills, and offline-first note).

---

## 11. Final Polish & Brand Redesign (`v2.6.3`)

- **Flagship Real Brand Logo (`v2.6.3`):** Uses the user's real crimson-gradient sculpted white wavy-note artwork (`docs/assets/logo.png`, `1024×1024`) across every surface via `drawable-nodpi/flickwave_logo.png` (`512×512`), `FlickWaveBrandMark.kt`, legacy squircle/round `mipmap-*` PNGs, and cleanly keyed adaptive `ic_launcher_foreground.png` + `ic_launcher_monochrome.png` over the exact sampled `#FC1C37 → #E00F25 → #C10212` diagonal gradient (`ic_launcher_background.xml`).
- **Ultra-Clean Cold-Launch Animation (`LaunchOverlay.kt`):** Seamless `~0.86s` transition matching both Dark (`#000000`) and Light (`#F8F8FA`) modes — springs in the real `88.dp` rounded-squircle `flickwave_logo` (`0.78f → 1.0f`) with subtle crimson ambient glow, glides up crisp high-contrast `FlickWave` wordmark (`#FFFFFF` / `#0D0D10`), and smoothly fades out (`1.0f → 1.04f`, tap to skip).
- **5-Tab Center Playlists Liquid Glass Navbar (`GlassBottomNavBar.kt`):** Upgraded verbatim BitChord `FloatingTabBar` to **5 tabs** (`Home`, `Library`, `Playlists` center tab, `Search`, `Settings`) with single-line tuned spacing (`24.dp` icon, `9.5.sp` label) while keeping BitChord's optical glass shaders & drag physics 100% untouched. Moved `Playlists` chip first inside `LibraryTab` and replaced the solid red `+ New Playlist` bar with a sleek compact glass pill.
- **Custom Liquid Glass Context Menus & Dialogs (`GlassPopups.kt`):** Replaced **all** stock Android `DropdownMenu` and `AlertDialog` popups with Dark/Light adaptive frosted `GlassContextMenu` / `GlassMenuItem` / `GlassMenuDivider` (`20.dp` radius, `0.5.dp` specular rim) and `GlassDialog` + `GlassTextField` (`28.dp` radius, crimson focus ring, side-by-side pill buttons).
- **Status:** **`v2.6.3` Launch-Ready** (pre-launch GPL-3.0 `LICENSE`, `NOTICE`, `.gitignore`, secret audit, and flagship `README.md` verified clean).
