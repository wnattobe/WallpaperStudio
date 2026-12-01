# Wallpaper Studio — Provider Expansion & Daily Rotation Integration Report

Session date: 2026-11-25. Device: **Samsung Galaxy S22 (SM-S901E)**, serial `R5CT90ERNCD`,
Android 16 / SDK 36, 1080×2340 @ 480 dpi, verified with `adb devices -l` and `getprop` before any work.
The second connected device (SM-G780G, S20 FE) was **not touched**.

## 1. What changed in the architecture

- `ApiProviderId` gained seven entries (NPS, USGS, NOAA, iNaturalist, Flickr, Wallhaven, Poly Haven),
  a `ProviderGroup` for discovery, and a `blockedReason` for providers with no usable official media endpoint.
- `MuseumSourceId` and `ArtCategory` were extended for the new content types (nature, ocean,
  wildlife, birds, flowers, planets, cities, automotive, AMOLED, macro, 3D…).
- New pure mappers: `museum/NewProviderMappers.kt`.
- New adapters: `museum/sources/NewImageSources.kt` — all use the existing shared `HttpFetcher`
  / `CachingFetcher` / OkHttp dispatcher, so no second HTTP stack was introduced.
- New motion architecture: `motion/MotionMedia.kt` (`MotionMedia`, `MotionSource`,
  `MotionRegistry`, `NasaVideoSource`, `WikimediaVideoSource`), reusing the existing Media3/
  `LiveWallpaperService` engine — no second wallpaper engine.
- `ApiProviderRegistry`, `ApiCredentialRepository`, `ApiProviderConnectionTester` and
  `MuseumRotation` were extended. Keyed providers are only registered when a key exists;
  blocked providers are never registered. One provider failing still leaves the gallery usable.
- **Credential storage was not replaced**: keys still live in `KeystoreApiKeyStore`
  (AES-GCM, runtime entry in Profil → Hizmetler → API Sağlayıcıları). Existing mappings for
  Smithsonian (`api_key`), Europeana (`wskey`) and Harvard (`apikey`) are unchanged. No key was
  printed in logs, screenshots or this report.

## 2. Real provider connection results (from the S22)

Executed through the debug-only `QaTestReceiver` (`QA_PROVIDER_FETCH`, `QA_MOTION_FETCH`,
`QA_DECODE_CHECK`, `QA_PROVIDER_DUMP`). Raw log: `artifacts/device-test/provider-expansion/device-provider-tests.txt`.

| Provider | Key | Records retrieved | Time | Decode | Status |
|---|---|---:|---:|---:|---|
| iNaturalist | no | 20 | 122 ms warm / 2.4 s cold | 3/3 (768×1024) | **PASS** |
| Wallhaven (SFW only) | no | 24 | 36 ms warm | 3/3 (3840×1634, 3840×2160, 4378×2919) | **PASS** |
| Poly Haven HDRI | no | 20 | 694 ms | 3/3 tonemapped JPG, 8192×4096 | **PASS** |
| NASA Images | no | 20 | 1.0 s | 2/3 (one upstream link broken) | **PASS with caveat** |
| Wikimedia Commons | no | 20 | 1.9 s | 3/3 (up to 7812×5208) | **PASS** |
| Openverse (existing) | no | 20 | 24.3 s | n/a | **PASS (slow)** |
| NASA Videos | no | 12 mp4 items | 2.7 s | HEAD 200 `video/mp4`, 20.7 MB sample | **PASS** |
| Wikimedia Motion | no | 12 mp4/webm items | 834 ms | HEAD 200 `video/webm`; sample 1.27 GB | **PASS, size cap applies** |
| NPS | yes (`api_key`) | — | — | — | **KEY_REQUIRED / BLOCKED on this device** (no key stored) |
| Flickr CC | yes (`api_key`) | — | — | — | **KEY_REQUIRED / BLOCKED on this device** (no key stored) |
| USGS | no | — | — | — | **BLOCKED** — no official JSON media endpoint verified: `sciencebase.gov` 403, USGS multimedia JSON 404/timeout. HTML scraping was deliberately not used. |
| NOAA | no | — | — | — | **BLOCKED** — `noaa.gov` and `photolib.noaa.gov` returned 403 from this environment; no universal official multimedia API found. |
| Coverr | — | — | — | — | **NOT INTEGRATED** — docs require a clickable Coverr logo and describe a free API for embedding; redistribution as a standalone downloadable wallpaper is not clearly permitted. Not worth the licensing risk. |
| Pexels / Pixabay | — | — | — | — | **NOT ADDED** per instruction (standalone wallpaper restrictions). |

The three existing keys are not present on this fresh S22, so the Provider Manager honestly reports
`KEY_REQUIRED` for Smithsonian, Europeana and Harvard. Their code paths, mappings and encrypted
storage were preserved; they were not re-tested with a key here because no key was available.

### Defects found and fixed during real testing

1. **iNaturalist photos failed with HTTP 403** (`decode_summary inaturalist decoded=0`).
   Root cause: the API now serves photos from `inaturalist-open-data.s3.amazonaws.com`, while the
   mapper hardcoded `static.inaturalist.org`. Fixed by deriving the `large.jpg` rendition from the
   URL the API returned, plus source-level reachability filtering of deleted/unavailable photos.
   Re-tested on device: **3/3 decoded**.
2. Wallhaven is forced to `purity=100` (SFW) and `categories=110` with `atleast=1920x1080`;
   community uploads are explicitly `RightsStatus.UNKNOWN`, never CC0.
3. Poly Haven only uses the API's `tonemapped` JPG (raw EXR is never shown as a wallpaper) and
   sends the required identifying User-Agent; attribution says "Powered by Poly Haven".
4. iNaturalist `cc-by-nc`/ND filtering: only licences usable for personal wallpaper are mapped;
   creator attribution and `photo_license` are preserved.

## 3. Daily Wallpaper

Implemented in `domain/model/DailyRotation.kt`, `data/prefs/SettingsRepository.kt`,
`worker/DailyRotationEngine.kt`, `worker/AutoChangeWorker.kt`, `worker/AutoChangeScheduler.kt`
and the new `ui/screens/DailyWallpaperScreen.kt`:

- Multiple provider selection (only available/configured providers are shown) and 19 categories.
- Frequencies: daily / 6 h / 12 h / weekly / manual. Strategies: random, balanced provider
  distribution, category-based (the chosen category is persisted in history).
- 30-day duplicate prevention backed by the new Room `rotation_history` table (v2→v3 creation,
  v3→v4 category column migration; both verified on the installed device with existing data —
  history survived the migration and no SQLite crash occurred). Existing
  favorites/collections/downloads were preserved. Verified on device:
  `history_dump static=1 … last=wallhaven`, then again **after force-stop/restart**:
  `static=1 enabled=true freq=6 pool=[nasa, wallhaven, inaturalist, polyhaven]`.
- Wi-Fi-only / mobile-data toggle, max download size (10/25/50 MB), max resolution preference,
  battery-saver pause, home-only target used during QA (lock screen never changed automatically).
- Offline: only previously saved eligible files are considered; if none exist the current wallpaper
  is preserved. Download/decode/apply must succeed before history is written.
- WorkManager scheduling is idempotent; the UI explicitly says exact execution time is not guaranteed.

## 4. Daily Live

`DailyLiveConfig` in DataStore, `DailyLiveWorker`, `DailyLiveScheduler`, and
`ui/screens/DailyLiveScreen.kt`. Selected motion providers (NASA Videos, Wikimedia Motion), user
videos, built-in particle effects, frequency, mute-by-default and battery-saver pause are all
persisted. The worker checks the active `WallpaperInfo.component` first: if Wallpaper Studio is not
the active live wallpaper it exits without changing the user's wallpaper; the screen offers the
normal `ACTION_CHANGE_LIVE_WALLPAPER` confirmation flow. When active, it downloads a verified
MP4 to app storage, updates `LiveConfigStore` in place (the running service swaps the player),
and releases the old player through the existing service lifecycle. Videos >60 MB are skipped.

## 5. Build, tests, performance

Command: `gradlew.bat testDebugUnitTest lintDebug assembleDebug`

- **62/62 unit tests pass**, **lint: 0 errors** (141 warnings, mostly pre-existing), debug APK built.
- APK: `artifacts/release/WallpaperStudio-debug.apk` (25,710,928 bytes). Previous stable APK kept as
  `artifacts/release/WallpaperStudio-debug-rollback.apk`.
- Installed with `adb -s R5CT90ERNCD install -r` → Success.
- Cold launch on S22: **658 ms** (`am start -W`, prior optimized build: 988 ms).
- Steady-state PSS after fresh launch: Home **209.7 MB** (prior report: 164.0 MB), new screens
  Sources **162.5 MB**, Daily Wallpaper **151.3 MB**, Daily Live **152.1 MB**. The Home increase
  coincides with 16 featured providers instead of 13 plus a different system live-wallpaper state
  on this device; no unbounded growth was observed and the 32–64 MB Coil bitmap cache limit and
  shared HTTP client were not changed. Raw data: `perf_launch_new.txt`, `perf_mem_new.txt`,
  `artifacts/device-test/provider-expansion/perf-screen-pss.txt`.
- No startup network dependency: bundled/cached content renders first.

## 6. Screenshots

All genuine S22 `screencap` captures in `artifacts/device-test/provider-expansion/`:
`01_home`, `02_sources`, `03_api_providers`, `04_daily_wallpaper`, `05_daily_live`,
`06_explore`, `07_live`, `08_profile`, `09_museum`, `10_daily_wallpaper_enabled`,
`11_sources_new_providers`.

## 7. Known limitations

- NPS/Flickr need a key entered by the user; they are correctly hidden from the active pool until then.
- USGS/NOAA are visible with a `BLOKE` badge and their exact reason until an official JSON endpoint
  can be verified; no HTML scraping is used.
- Some Wikimedia motion files exceed the 60 MB cap and are skipped by Daily Live.
- One NASA image link out of three in the decode sample was broken upstream; retries pick another candidate.
- Keyed providers could not be verified with real keys on this device because those credentials were
  not present here. No attempt was made to copy or fabricate them.
