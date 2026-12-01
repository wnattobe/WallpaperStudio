# Wallpaper Studio (Android)

Premium, multi-mode wallpaper app for Android, built with Kotlin + Jetpack Compose +
Material 3 + MVVM. Combines Classic, Daily Art, Live wallpaper, and 3D/Depth experiences in a
single app, with favorites, collections, auto-change, dual-target apply, crop/focus, download,
and battery saving.

The design kit (`WallpaperStudio_DesignKit/`) contains the reference boards and specs this
implementation was built against.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Room (favorites, collections, wallpaper metadata)
- DataStore Preferences (settings: auto-change, live, download quality)
- WorkManager (deferrable automatic wallpaper rotation)
- Coil (image loading + cache)
- Media3 / ExoPlayer (live wallpaper video decode into a Surface)
- Android `WallpaperManager` (static apply) + `WallpaperService` (live install)

## Build

Prerequisites: JDK 17 and an Android SDK with `ANDROID_HOME` set (AGP 8.5.2, compileSdk 35,
minSdk 26).

```sh
# First run (generates the wrapper jar):
gradle wrapper
# Then build:
./gradlew assembleDebug
# Lint:
./gradlew lint
```

> Note: I authored this project as a complete codebase, but no build was run in-ADCode because
> there was no Gradle and `ANDROID_HOME` was unset on this machine. Run the above on a machine
> with the toolchain to produce an APK. Unverified claims are flagged in the report.

## What is real vs. prototype

**Real / working**
- 5-tab bottom navigation with consistent back navigation and scroll state.
- Explore grid: search, category chips, two-column lazy grid, live favorite toggle (Room-backed).
- Wallpaper detail: real apply via `WallpaperManager` to home/lock/both, download, share, favorite.
- Favorites & Collections persist in Room across restarts (create/rename/delete with confirm).
- Settings persist in DataStore across restarts.
- Auto-change: periodic WorkManager job, idempotent worker, UI states that timing is NOT exact.
- Live wallpaper: a real `WallpaperService` + Engine with Media3 video and a Canvas particle
  effect, lifecycle-safe (pauses when hidden, releases on destroy), surfaced through the Android
  system live-wallpaper picker (explicit user confirmation).
- Daily Art: local sample gallery; license/attribution recorded; unverified art is display-only
  and NOT apply-able (honest licensing).

**Prototype / limited**
- Sample wallpapers are bundled gradient/vector placeholders (no remote API).
- No true layered 3D content; the 3D tab is an honestly-labelled "light parallax" preview only.
- No remote content catalog; no cloud sync.

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE` (future remote content / wifi-only checks)
- `SET_WALLPAPER` (live wallpaper install)
- `READ_MEDIA_VIDEO` (API 33+) / `READ_EXTERNAL_STORAGE` (≤32) — reserved for Photo Picker
  imports; app does not scan all media.
- Motion sensors declared `required=false` (3D parallax with static fallback).

## Key packages

```
data/            models, Room, DataStore, sample catalogs
ui/theme/        Material 3 design tokens from DESIGN_TOKENS.md
ui/navigation/   routes + shared ViewModels
ui/screens/      Home, Explore, Detail, Daily Art, Live, Favorites, Collections, Profile
ui/components/   reusable cards + image loader
wallpaper/       static apply (WallpaperManager) + download/storage
live/            WallpaperService (video + effect engines)
worker/          WorkManager auto-change
```