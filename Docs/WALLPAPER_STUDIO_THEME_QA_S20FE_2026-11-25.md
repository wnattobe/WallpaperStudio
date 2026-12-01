# Wallpaper Studio — 7 Theme + Provider Removal QA (S20 FE)

Date: 2026-11-25. **Device actually used: Samsung Galaxy S20 FE**, SM-G780G,
serial `RF8T31E6J1J`, manufacturer `samsung`, Android 13, SDK 33,
1080×2400 @ 480 dpi. Verified with `adb devices -l`, `getprop` and `wm size/density`.
The Galaxy S22 (`R5CT90ERNCD`) was connected but was **not accessed, installed to,
or modified** — the task update explicitly forbade it and made the S20 FE the only
test device.

Scope of this pass (per the IMPORTANT UPDATE): add themes 6 and 7, strengthen
AMOLED Pure Black, remove **only** iNaturalist, NASA Images, NASA Videos and
Poly Haven. Daily Wallpaper scheduling, Daily Live logic, WallpaperService,
Media3, downloads, favorites, collections and performance work were not changed.

## 1. Theme implementation

`ThemeMode` now contains exactly seven values; each maps to a complete
`ThemePalette` (Material 3 colour scheme + semantic `AppColors`) in
`ui/theme/Color.kt` / `Theme.kt`. Every screen and shared Compose component reads
those tokens, so applying a theme recomposes the whole app immediately.

| # | Theme | Background | Surface | Notes |
|---|-------|-----------|---------|-------|
| 1 | Midnight Violet | `#0B0F1A` | `#151A2B` | Original design-kit default preserved |
| 2 | AMOLED Pure Black | `#000000` | `#080808` | `#121212` secondary, `#222222` border, cyan/violet accents, no gradients |
| 3 | Ocean Blue | `#071A2B` | `#0E2A44` | Maritime navy / cyan |
| 4 | Emerald Forest | `#07170F` | `#0F2A1C` | Botanical green / gold |
| 5 | Sunset Amber | `#1F1208` | `#2E1B0E` | Warm dusk / amber |
| 6 | Light Gallery | `#F5F6FB` | `#FFFFFF` | Neutral gallery white |
| 7 | Neon Cyber | `#050508` | `#0C0C12` | Cyan/magenta/purple, restrained glow; listed last in the selector |

Legacy stored values are migrated on read in `SettingsRepository`:
`DARK`/`SYSTEM` → Midnight Violet, `LIGHT` → Light Gallery. No preference or user
data was deleted.

### Neon Cyber details
- 2dp cyan→magenta→purple signal line under shared top bars (not a background gradient).
- Selected chips get a cyan translucent container, cyan label/icon and a 1dp luminous border.
- Card outlines use the cyan accent at controlled 38% alpha; badges use magenta/purple tokens.
- Verified visually: `shots/07-neon-cyber_daily_wallpaper.png`,
  `shots/07-neon-cyber_home.png`, `final_sources.png`.

### Device-found issue and fix
Visual inspection of the first capture set showed dark themes' bottom bar was
cyan-tinted instead of theme-coloured. Root cause: M3 `NavigationBar` applies
tonal elevation, blending the accent into the surface. Fixed with
`tonalElevation = 0.dp`, explicit palette container colour, and palette-painted
status/navigation system bars (`enableEdgeToEdge()` removed because it made the
system bars transparent). Re-captured all screenshots after the fix. Final
screenshots confirm exact values: AMOLED navbar `#080808`, Neon navbar `#0C0C12`,
Neon system nav bar `#050508`.

## 2. Provider removal

Removed from every registry, source implementation, mapper, rotation pool and UI
string: **iNaturalist, NASA Images, NASA Videos, Poly Haven**.

- `ApiProviderId`: 15 providers remain (was 18); unit test asserts the new count.
- `MuseumSourceId`, `ApiProviderRegistry`, `MuseumRotation` pools updated.
- Deleted `NasaImageSource.kt`; removed `InaturalistSource`, `PolyHavenSource`,
  `nasaArtwork`, `inaturalistArtwork`, `polyHavenArtwork` and `NasaVideoSource`.
- Daily Live default source key changed from the now-removed `nasa` to `wikimedia`.
- Existing credentials, favourites, collections and downloaded images untouched.

## 3. Verification

Final APK SHA-256: `AAA8CE021388BE7F3701DC453555CE69D71DDEC546177DD7AC5AA79CBDD3A32B`.

### Commands
```
adb devices -l
adb -s RF8T31E6J1J shell getprop ro.product.model / ro.build.version.release / ro.build.version.sdk
adb -s RF8T31E6J1J shell wm size; adb -s RF8T31E6J1J shell wm density
gradlew.bat testDebugUnitTest lintDebug assembleDebug
adb -s RF8T31E6J1J install -r app\build\outputs\apk\debug\app-debug.apk
```

### Build / tests — PASS
`BUILD SUCCESSFUL`. **75 unit tests, 0 failures, 0 lint errors**.
`lintDebug` and `assembleDebug` passed after the final seven-theme code state.
The earlier ten-theme code state (Retro Terminal / Violet Hacker / Cyber
Industrial) was retired to match the final instruction; retired stored values
are mapped to Midnight Violet without deleting user data.
New test `removedProvidersAreAbsentFromEveryRegistry` guards the four removals.

### Real-device UI — PASS
For **each of the seven themes**: theme selector opened, theme applied, then
Home → Explore → Museum Gallery → Live → Daily Wallpaper → Favorites → Profile
navigated; the app was closed and reopened and the persisted theme re-captured.
63 genuine `screencap` images are in
`artifacts/device-test/theme-redesign/shots/` (named `NN-theme_<screen>.png`).
Pixel sampling of the seven profile captures confirms the exact palette values in
the table above (background and navigation-bar colour). No clipped text, no
unreadable labels, no blank cards were observed on the 1080×2400 viewport.

Screenshots: per-theme selector captures
`shots/NN-theme-slug_00_selector.png`; final provider surfaces
`final_sources.png`, `final_api_providers.png`; capture driver
`artifacts/device-test/theme-redesign/capture_themes_v4.ps1`
(UI-hierarchy based, so each theme label is found by scrolling the selector and
the applied subtitle is asserted after `Uygula` and after restart).

### Regression
Home, Explore, Museum Gallery, Daily Art, Favorites, Collections, API Provider
Manager, live particle/video, Daily Live, 3D/Depth, static application and
performance paths were not refactored. Daily Wallpaper scheduling and
WorkManager code were not touched. No lock-screen or security settings changed.

## 4. Limitations

- Only the 1080×2400 portrait viewport of the S20 FE was captured; no
  landscape/tablet or large-font pass was performed in this session.
- Museum/Live content depends on live network responses; some captures show a
  loading spinner because the upstream provider had not answered yet. This is
  content loading, not a theme defect.
- Live-wallpaper preview canvases deliberately keep their own particle/gradient
  colours: they preview the actual wallpaper engine, not app chrome.
- No overnight WorkManager execution was verified in this pass — the task update
  scoped it out, and an immediate theme test never proves a scheduled run.
- No S22 test was performed, by explicit instruction.
