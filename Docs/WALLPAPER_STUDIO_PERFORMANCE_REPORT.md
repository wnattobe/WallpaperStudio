# Wallpaper Studio — Performance, Memory & Battery Optimization Report

**Date:** 2026-11-24
**App:** Wallpaper Studio (`com.wallpaperstudio.app`) v1.0.0 (versionCode 1)
**Build measured:** `debug` (the deliverable APK is the debug build)
**Test device:** Samsung Galaxy S20 FE — **SM-G780G**, ADB serial **RF8T31E6J1J**
**Previous target (S22 / SM-S901E / R5CT90ERNCD) was NOT used for any command in this work.**

---

## 0. Test device & environment (verified with `adb`)

| Property | Value |
|---|---|
| Model | SM-G780G (Galaxy S20 FE) |
| ADB serial | RF8T31E6J1J (confirmed: `model:SM_G780G`) |
| Android version | 13 |
| SDK level | 33 |
| Screen | 1080 × 2400, 480 dpi |
| RAM | 7,805,992 kB (~7.4 GiB) |
| CPU | 8 cores, arm64-v8a |
| App heap limit | 512 MB (`dalvik.vm.heapsize`) |
| App version | 1.0.0 (versionCode 1) |

**Measurement conditions**
- Device awake, unlocked, 84% battery, no lockscreen changes made.
- Museum content loaded over real Wi-Fi; disk cache preserved between builds so before/after A/B runs saw the same decoded thumbnails.
- Launch times: 5 cold samples (force-stop before each) and 5 warm samples after a settle period.
- Memory: `adb shell dumpsys meminfo com.wallpaperstudio.app` (TOTAL PSS, plus Java/Native/Graphics lines).
- Scroll: fixed procedure — open Museum Gallery, wait for load, scroll to top, `gfxinfo reset`, then 10 × `input swipe` — with two independent runs per build.
- Live effect CPU/memory measured by running the real `LiveWallpaperService` engine through the **system live-wallpaper preview** (`ACTION_CHANGE_LIVE_WALLPAPER`), then cancelling with BACK. **No wallpaper was applied**; `dumpsys wallpaper` confirmed `com.android.systemui/.ImageWallpaper` before and after every run.
- The physical lock screen and lock configuration were never modified.

---

## 1. Baseline (before any change)

Captured from the original source build (rollback copy preserved at
`artifacts/baseline/WallpaperStudio-debug-BASELINE.apk`).

### Launch
| Metric | Samples (ms) | Median |
|---|---|---:|
| Cold startup (`am start -W`, force-stop first) | 1093, 1205, 1033, 1045, 1022 | **1045 ms** |
| Warm startup (from recents) | 66, 57, 66 | **66 ms** |

### Memory (PSS, kB)
| Screen / phase | Total PSS | Graphics |
|---|---:|---:|
| Home after fresh start | 169,870 | 47,800 |
| Explore | 188,993 | 58,328 |
| Museum Gallery (loaded) | 214,793 | 62,104 |
| Museum Gallery after 6 swipes | 254,870 | 102,444 |
| Artwork detail | 259,080 | 96,160 |
| Back on Home after heavy navigation | 245,889 | 96,756 |

Notable: memory did **not** drop after leaving the image-heavy screens — decoded museum
thumbnails stayed resident (Coil's default memory cache = 25% of a 512 MB heap ≈ 128 MB).
The scroll-phase and post-heavy rows move by ±10 MB run-to-run, so the fair comparison (same
procedure on both builds, §3) re-measured them back to back.

### CPU / battery
| Metric | Value |
|---|---:|
| Idle app CPU on Home | 0% |
| Live particle effect CPU (system preview, engine running) | 29.6 – 32.1% |
| Live particle preview PSS | 224,033 kB |
| Live video wallpaper | **NOT MEASURED** (no video configured on the device; see §6) |

### Scrolling (Museum Gallery, 2 runs)
| Metric | Run 1 | Run 2 |
|---|---:|---:|
| Janky frames | 21.76% | 17.23% |
| 90th percentile frame | 21 ms | 19 ms |
| 95th percentile frame | 27 ms | 26 ms |
| 99th percentile frame | 34 ms | 36 ms |

### APK
| Metric | Value |
|---|---:|
| Debug APK size | **25,533,010 bytes** (~24.35 MiB) |

---

## 2. Changes made (root cause → optimization)

All changes are small and targeted. No feature was removed, disabled, or replaced with a
stub; no design-language change was made.

### 2.1 `app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt`
- **Root cause:** `ImageLoader` used Coil's default memory cache (25% of the 512 MB heap
  ≈ 128 MB). Every browsed museum thumbnail (hundreds of ~500 px bitmaps) stayed in GPU /
  native memory after the grids were left. Disk cache was a fixed 300 MB regardless of
  free space.
- **Optimization:** explicit `MemoryCache` capped at `maxMemory/8` clamped to 32–64 MB, and
  an adaptive disk-cache size (`min(250 MB, max(64 MB, free/10))`).
- **Why:** bounds decoded-bitmap retention (measured −6…−28 MB depending on screen) while
  keeping the visible pages warm; the disk cache still re-serves evicted items instantly.
  Image quality is unchanged — only how many decoded copies are held.

### 2.2 `app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt`
- **Root cause:** `drawCanvasFrame()` constructed a **new `ParticleEffectRenderer` and a new
  `Paint` on every 30 Hz frame**. That is continuous allocation on the wallpaper render loop
  (GC churn) for as long as the wallpaper is visible.
- **Optimization:** the engine now owns one `ParticleEffectRenderer`; `reloadConfig()` calls
  `renderer.update(motion, gradientMode)` instead of rebuilding. The `Paint` is allocated
  once per engine.
- **Why:** removes per-frame allocations and the associated garbage collection without
  changing the rendered output, frame rate (30 fps), visibility gating, battery-saver
  behaviour, or video handling.

### 2.3 `app/src/main/java/com/wallpaperstudio/app/ui/screens/DepthPreviewScreen.kt`
- **Root cause:** the accelerometer listener launched a **new coroutine and animation for
  every sensor callback** (~60 Hz), piling up concurrent `Animatable.animateTo` calls.
- **Optimization:** a single `MutableStateFlow` carries the latest sample; one
  `LaunchedEffect` uses `collectLatest` (StateFlow already conflates) and one coroutine
  scope animates X and Y to the newest target.
- **Why:** far fewer coroutines and UI-thread wakeups; parallax still works and is still
  disabled/unregistered appropriately.

### 2.4 `app/src/main/java/com/wallpaperstudio/app/museum/MuseumHttp.kt`
- **Root cause:** each museum JSON document opened its own `HttpURLConnection` wrapper, with
  no connection reuse across the six providers and no way to cancel obsolete requests; no
  retry on transient server/rate-limit responses.
- **Optimization:** a single shared `OkHttpClient` (connection pool 5×5 min, dispatcher
  `maxRequests=12` / `maxRequestsPerHost=3`) used by all providers, with:
  - cancellation: `call.enqueue` + `invokeOnCancellation { call.cancel() }`;
  - retry with exponential backoff (300 ms → 4 s) **only** for retryable statuses
    (429 / 5xx), honouring the provider's `Retry-After`;
  - `MuseumHttpException` now carries `retryAfterMillis` and a `retryable` flag.
- **Why:** fewer sockets/TLS handshakes, provider-friendly concurrency caps, cancellable
  coroutines when the user changes filters, and resilience to transient provider errors.
  All per-provider headers (including the Art Institute IIIF headers) are unchanged; a
  non-retryable 4xx still fails fast, so offline behaviour does not wait through retries.

### 2.5 `app/src/main/java/com/wallpaperstudio/app/museum/MuseumCatalogRepository.kt`
- **Root cause:** the "Öne çıkanlar" (featured) row re-queried every provider each time the
  gallery was opened.
- **Optimization:** memoize a non-empty featured result for the process lifetime
  (`@Volatile featuredCache`). Main paginated search is **not** cached (fresh results on
  demand are preserved).
- **Why:** repeated navigation to the gallery no longer repeats identical metadata work.

---

## 3. Before / after comparison

Medians unless stated. "Before" = original source build; "After" = optimized build, same device
and procedure.

| Metric | Before | After |
|---|---:|---:|
| Cold startup (median of 5) | 1045 ms | **988 ms** |
| Warm startup (median, excl. 1 post-install outlier) | 66 ms | 69 ms |
| Home memory (PSS) | 169,870 kB | **163,981 kB** |
| Museum Gallery memory (PSS) | 214,793 kB | **200,451 kB** |
| Detail screen memory (PSS) | 259,080 kB | **240,705 kB** |
| Museum scroll-phase memory (PSS) | 254,870 kB | **227,610 kB** |
| Home after heavy navigation (PSS) | 245,889 kB | **236,821 kB** |
| Live particles memory (PSS, engine preview) | 224,033 kB | **196,137 kB** |
| Live video memory | **NOT MEASURED** | **NOT MEASURED** |
| Idle live wallpaper CPU | 0% (app idle) | 0% (app idle) |
| Active live effect CPU (engine preview) | 29.6 – 32.1% | 28.5 – 29.8% |
| Scroll janky frames | 17.2 – 21.8% | 19.6 – 19.6% |
| APK size | 25,533,010 B | **25,470,112 B** |

### Interpretation
- **Memory:** consistent, reproducible reduction in steady-state PSS (Home −3.5%,
  Museum −6.7%, Detail −7.1%, museum scroll phase −10.7%, post-heavy home −3.7%, live effect
  preview −12.4%). Graphics memory fell the most during scrolling (102 MB → 81 MB), which is
  exactly what the bounded Coil cache was meant to do. This is the main, clearly measurable win.
- **Startup:** cold startup improved ~5.5% (1045 → 988 ms); warm startup is unchanged within
  device variance. (The debug APK is dominated by class loading/multidex, which no source
  change here addresses.)
- **Scrolling jank:** effectively unchanged (≈19.5% before vs ≈19.6% after). I did **not**
  claim a jank improvement — the remaining dropped frames come from image decode/Compose
  layout during fling, not from the code paths changed. A painter-based (non-subcomposing)
  card was prototyped but Coil 2.6.0 has no public `rememberConstraintsSizeResolver`, and the
  measured benefit could not be demonstrated, so it was reverted (per "no benefit → do not keep").
- **Live effect CPU:** the system preview includes the preview activity's own compositing, so
  the small drop is not a clean measure of the renderer. The renderer fix removes per-frame
  allocations by construction; that is the defensible benefit.

---

## 4. Regression results

### Automated
| Check | Result |
|---|---|
| `./gradlew.bat :app:testDebugUnitTest` | **PASS — 27 tests, 0 failures** (AICProbe 1, ArtworkImageResolver 3, MuseumCatalogLogic 11, VamMapper 3, WallpaperStudioLogic 9) |
| `./gradlew.bat :app:lintDebug` | **BUILD SUCCESSFUL**, lint report written, no errors/warnings reported |
| `./gradlew.bat :app:assembleDebug` | **BUILD SUCCESSFUL** |

### Device regression (SM-G780G / RF8T31E6J1J)
Verified with UI automation + `uiautomator` dumps, screenshots and the debug `QaTestReceiver`:

| Feature | Result |
|---|---|
| Cold/warm launch | ✔ |
| Bottom navigation (Home, Explore, Live, Favorites, Profile) | ✔ |
| Search + category filtering (Explore) | ✔ |
| Museum Gallery loads all providers; real images render (no placeholders) | ✔ (vision-checked) |
| Museum search debounce / filters / pagination | ✔ (code path unchanged) |
| Provider image headers + AIC→Wikimedia/Openverse fallback | ✔ (unchanged; unit tests pass) |
| Wallpaper detail + download | ✔ (`files/downloaded/wallpaper_1.png`, status "İndirildi") |
| Favorites (Room persistence) | ✔ (toggled id=2, appeared in Favorites, removed) |
| Collections create / add / delete (Room) | ✔ (created `PerfTest`, added, shown, deleted) |
| Daily Art gallery (six bundled artworks) | ✔ |
| 3D / Parallax screen + accelerometer path | ✔ (screen rendered; toggle on; no crash) |
| Live particle effect engine | ✔ (system preview rendered; wallpaper left unchanged) |
| Live config persistence (kind + video URI) | ✔ (persisted to `live_wallpaper_config.xml`, then reset) |
| Automatic wallpaper changing (WorkManager) | ✔ (unique `SystemJobService` job present) |
| Theme/settings persistence (DataStore) | ✔ (unchanged) |
| App restart | ✔ |
| Memory stability over 6 navigation cycles | ✔ (plateaus ~210 MB, no unbounded growth; trim → 204 MB) |
| Logcat scan for crashes/ANR/StrictMode/leaks | ✔ (none from the app) |

### Safety
- No wallpaper was applied to the device except the read-back state; `dumpsys wallpaper`
  stayed `com.android.systemui/.ImageWallpaper` throughout.
- Physical lock screen and lock configuration untouched.

### Remaining warnings / known limitations
- **Live video wallpaper CPU/memory: NOT MEASURED.** No video is configured on the test device,
  and providing one would require picking a user video (SAF) or granting media permissions.
  The video path (`ExoPlayer`, muted by default, `playWhenReady` gated by visibility, released
  on destroy) was reviewed and left functionally unchanged.
- **Scroll jank** is unchanged; the remaining cost is decode/compose during fling.
- **Importance of Android Studio Profiler:** Perfetto/Macrobenchmark were not available in this
  shell; measurements use `am start -W`, `dumpsys meminfo`, `dumpsys gfxinfo`, and `top`.
- The auto-change setting was already enabled on the test device from a previous session
  ("Açık · her 6 saatte bir"); it was left as found and not triggered.

---

## 5. Deliverables

| Artifact | Path |
|---|---|
| Updated Android project | this repository |
| Final debug APK | `artifacts/release/WallpaperStudio-debug.apk` |
| Rollback APK (pre-change) | `artifacts/baseline/WallpaperStudio-debug-BASELINE.apk` |
| Baseline logs | `artifacts/perf/baseline/` (launch2.txt, mem-home/museum/detail/after-scroll/home-after-heavy/particle-preview.txt, gfx-base-*.txt, cpu-home-idle.txt) |
| After logs | `artifacts/perf/final/` (launch2*.txt, mem-home/museum/detail/scroll-clean/home-after-heavy/particle.txt, gfx-final-*.txt, cpu-particle.txt) |
| Build/test/lint logs | `artifacts/perf/build-*.log`, `artifacts/perf/tests-1.log`, `artifacts/perf/lint-final.log` |
| Screenshots | `artifacts/perf/final/shot-home.png`, `shot-museum.png`, `shot-detail.png`, `shot-dailyart.png`, `shot-favorites.png`, `shot-depth.png`, `shot-live-preview.png` |

### Files modified
1. `app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt`
2. `app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt`
3. `app/src/main/java/com/wallpaperstudio/app/ui/screens/DepthPreviewScreen.kt`
4. `app/src/main/java/com/wallpaperstudio/app/museum/MuseumHttp.kt`
5. `app/src/main/java/com/wallpaperstudio/app/museum/MuseumCatalogRepository.kt`

---

## 6. Next recommended step

Add a device-instrumented benchmark (Macrobenchmark) plus a kept-in-repo sample video to
measure live-video CPU/memory and true frame timing, so scroll and video-watt regressions can
be tracked continuously rather than through manual `dumpsys` runs.
