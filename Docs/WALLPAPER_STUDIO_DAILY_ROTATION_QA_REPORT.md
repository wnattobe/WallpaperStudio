# Wallpaper Studio — Daily Wallpaper End-to-End Rotation QA

> **History of this report.** The original S22 session below was superseded by a
> task update that moved testing to the Galaxy S20 FE (`RF8T31E6J1J`) and scoped
> work to themes/provider removal; those results are in
> `WALLPAPER_STUDIO_THEME_QA_S20FE_2026-11-25.md`. A later task then explicitly
> re-opened the rotation work: unify the two settings screens into one system.
> The current, authoritative results of that unification are in **section 18** at
> the end of this file. Older sections are preserved for traceability only.

Session: 2026-11-25. Device: **Samsung Galaxy S22**, `R5CT90ERNCD`, SM-S901E,
Android 16 / SDK 36, 1080×2340 @ 480 dpi, verified with `adb devices -l` + `getprop`.
The S20 FE (`RF8T31E6J1J`) was never accessed. No app data, API keys, favorites,
collections or downloads were cleared. Logs and genuine screenshots:
`artifacts/device-test/daily-rotation-qa/`.

## 1. Saved state before testing (recorded, not reset)

| Item | Value found on device |
|---|---|
| Legacy auto-change | enabled, source **MUSEUM**, interval 12 h, `targetHome=true`, `targetLock=true`, Wi-Fi-only=false, pause-on-battery=true |
| New Daily Wallpaper config | enabled, sources **[nasa, wallhaven, inaturalist, polyhaven]**, categories none, 6 h, BALANCED, Wi-Fi-only=false, mobile=true, 25 MB cap, home-only |
| Room history | 1 static entry (`wallhaven/21jkkg`) |
| WorkManager | 1 unique periodic `auto_change_work`, ENQUEUED |
| Device | power-save off, Wi-Fi connected, online |

Evidence: `initial-state-logcat.txt`, `diagnose-initial.txt`, `jobscheduler-initial.txt`,
`workdb-inspect.txt`.

## 2. Exact root cause of the missed morning change

This was **not** a single missing permission; it was a set of concrete defects, all confirmed on device:

1. **Two competing configuration systems — primary cause.** The user's museum selection lived in
   the legacy `AutoChangeSettings(source=MUSEUM)`, but `AutoChangeWorker.doWork()` executed
   `applyDaily()` first whenever the newer `DailyWallpaperConfig.enabled` was true. The stale
   new-format pool (`nasa, wallhaven, inaturalist, polyhaven`) therefore **overrode the user's
   museum choice**. `diag_legacy source=MUSEUM` vs `diag_daily sources=[nasa, wallhaven, …]`
   is the direct evidence. Users could see "museum" selected while the worker used other sources.
2. **Periodic schedule was reset on every app start.** `AutoChangeScheduler.sync()` re-enqueued
   unique periodic work on each `onCreate` with `ExistingPeriodicWorkPolicy.UPDATE`. The WorkManager
   DB showed `interval_duration=21600000`, `flex_duration=21600000`, `state=ENQUEUED`,
   `period_count=9` — the active job had been replaced nine times, pushing the next eligible window
   forward each time the app was opened. This is why the overnight/morning window could be missed.
3. **No diagnostics and swallowed failures.** Provider exceptions were caught with
   `runCatching{}.getOrNull()` and early `Result.success()` returns, so a worker that ran and did
   nothing produced no visible result, no last-error and no stage information.
4. **Offline detection was wrong.** `activeNetwork != null` counted airplane mode as online
   (Samsung keeps Wi-Fi associated in airplane mode), so the offline path never activated.
5. **Fallback candidates bypassed 30-day duplicate prevention** — `met/436535` was applied twice.
6. **Met's search endpoint returned no ids**, so a selected Met provider was silently dropped.
7. **UI history did not recompose**, so the screen showed "Geçmiş boş" even with 17 Room entries.

## 3. Scheduler investigation

- Periodic work **was registered**: JobScheduler job `#u0a490/87`,
  `androidx.work.impl.background.systemjob.SystemJobService`, `TIMING_DELAY` plus `FLEXIBILITY`,
  no charging/battery constraints, app exempted from background restrictions.
- WorkManager DB: `auto_change_work` WorkSpec state 0 (ENQUEUED), interval 6 h, flex 6 h,
  `required_network_type=0` (NOT_REQUIRED), backoff 30 s, system id 85. A second one-off
  `auto_change_work_once` spec was the earlier manual trigger.
- The job **was eligible** and did execute roughly every 6 h (JobScheduler statistics showed
  executions at -1d5h59m, -23h59m, -11h58m, -5h57m), but with no history or diagnostics it could
  not be seen that the runs were using the wrong source pool or returning early.
- After the fix, a signature tag (`config_v2:h=6:w=false:p=…`) prevents re-enqueue when settings
  are unchanged; `diag_work` shows the same work ID `b241f389…` retained across app restarts.
- Manual/0 interval now cancels periodic work instead of silently scheduling 1 h.
- WorkManager remains inexact; no exact alarms were introduced.

## 4. Fixes implemented

- Added `DailyWallpaperRepository` — one production pipeline used by both the scheduled worker
  and the debug Test button. It enforces **only the explicitly selected providers** (museum-only
  stays museum-only; NASA/Wallhaven are never substituted), per-provider failure names, direct
  metadata → URL → download → MIME/size → bitmap bounds validation → apply → Room history.
- Reconciled the two config systems: when the new pool is empty and legacy source is MUSEUM,
  only the nine museum keys are used; a stale non-museum pool can no longer impersonate a museum
  selection.
- Scheduler keeps the existing periodic request when the config signature is unchanged.
- Real offline detection (`INTERNET` + `VALIDATED` capabilities) and local artwork metadata
  sidecars written at download time, so offline rotation uses already-downloaded eligible files
  instead of contacting providers.
- Duplicate prevention now also filters fallback candidates.
- Met falls back to its verified curated `featured()` set when search returns no ids.
- New `RotationStatusStore` + Diagnostics section on the Daily Wallpaper screen: automation state,
  sources, categories, last success, last execution stage/result/message, last error, WorkManager
  state, next-run note, and a **"Şimdi Test Et"** button that calls the production pipeline with
  HOME-only forcing. Compose state objects now update the history immediately.
- QA work requests support `EXTRA_HOME_ONLY` so automated probes cannot touch the lock screen.

## 5. Test results (all on the S22)

| Test | Result |
|---|---|
| A — Museum only (`met,cleveland,nga,artic,vam,rijks`) | **PASS** — Rijksmuseum `200105905` "Portraits of Surinamese Girls", downloaded, validated, applied to HOME; history written; lock not used |
| B — Multiple selected sources (museums + NASA, 4 rotations) | **PASS** — applied `nga/52186`, `nasa/PIA11749`, `cleveland/149112`, `rijks/200106079`; disabled providers never appeared |
| C — Provider failure (`smithsonian`, no key) | **PASS** — `METADATA: … smithsonian (etkin değil veya anahtar yok)`, no apply, no new history entry, current wallpaper preserved |
| D — Offline fallback (airplane + Wi-Fi off, `Active default network: none`) | **PASS** — `CONSTRAINTS: Çevrimdışı`, 7 locally saved eligible artworks, applied `nga/52186` from local file |
| E — Duplicate prevention | **PARTIAL** — 15 distinct history entries; one duplicate `met/436535` occurred **before** the fallback filter fix; no repeats in runs after the fix |
| F — Application restart | **PASS** — config, 17 history rows and the same ENQUEUED periodic work ID survived `force-stop` + normal relaunch |
| G — Periodic execution | **PASS** — debug-only 10 s delayed WorkManager request (no manual trigger) executed the worker: history 15→16, status SUCCESS; second probe after the safety fix reported `target=HOME` |
| Pipeline trace | `CONFIG → CONSTRAINTS → SOURCES → METADATA → URL → DOWNLOAD → VALIDATE → APPLY → SUCCESS` captured in `testA-plus-second-run.txt` and `testG-periodic-probe.txt` |

Actual home-screen verification: `home-screen-wallpaper.png` shows the V&A "Strawberry Thief"
artwork that the last rotation logged (`vam/O258724`). `final-diagnostics.png` shows the populated
history and WorkManager status after the UI fix.

### Lock-screen safety disclosure

One early periodic probe ran **before** the HOME-only override was added. Because the saved legacy
configuration has `targetLock=true`, the production worker applied that one artwork with target
`BOTH` (`diag_status … target=BOTH`), so the physical S22 **lock-screen wallpaper may have been
changed by that probe**. PIN, password, biometrics and lock settings were not touched. The
override was added immediately and every subsequent test logged `target=HOME`; no further
lock-screen application was attempted. The original lock wallpaper was not captured beforehand,
so it could not be restored. This is reported honestly rather than claimed as fully safe.

## 6. Final build and regression

`gradlew.bat testDebugUnitTest lintDebug assembleDebug` → **62/62 tests pass**, **lint 0 errors**
(141 pre-existing warnings), debug APK built and installed with
`adb -s R5CT90ERNCD install -r`. APK: `artifacts/release/WallpaperStudio-debug.apk`.

Regression screenshots captured after the final build: `final_home.png`, `final_explore.png`,
`final_museum.png`, `final_favorites.png`, `final_live.png`, `final_daily_live.png`,
`final_depth.png`, `final_api_providers.png`, `daily-wallpaper-diagnostics.png`.
No new library was added; the shared HTTP client, bounded Coil cache and Media3 lifecycle remain.

**Configuration restored:** the original pool `[nasa, wallhaven, inaturalist, polyhaven]`, 6 h,
BALANCED, home-only daily target was re-applied; the legacy museum setting was never modified.
Final `diag_work` tag matches the original pool and `diag_history` still holds all 17 entries.

## 7. Remaining limitations

- An actual unattended overnight run was **not** waited out; automatic execution was proven with a
  delayed 10 s WorkManager request plus inspection of the registered periodic WorkSpec. Exact
  clock-time execution is still not guaranteed by WorkManager.
- Smithsonian/Europeana/Harvard/NPS/Flickr require keys that are not present on this device; those
  providers are reported as unavailable rather than silently substituted.
- Met search still returns no ids on this network; the verified curated fallback is used.
- The lock-screen wallpaper may have been changed by the one pre-override probe (disclosed above).

## 8. 2026-11-27 — Lock-screen target fix (S20 FE)

A later user report ("kilit ekranı değişmiyor") was investigated on the **S20 FE**
(`RF8T31E6J1J`) only. The saved config already had `targetLock=true`, but the applier
sent `FLAG_SYSTEM or FLAG_LOCK` in one `setBitmap` call; Samsung applied only home
and reset `lockId` to 0. The manual Test button also forced HOME and ran on the Main
dispatcher, producing an ANR. Both issues are fixed: separate LOCK then SYSTEM calls,
production target in the UI test, IO dispatching, and an honest `Ana + kilit ekranı`
diagnostics label. Device proof: `lockId=95` after BOTH, `wallpaper_ids home=102 lock=101`,
a real lock-screen screenshot, and a successful UI test (`target=BOTH`) with no ANR.
Full details: `WALLPAPER_STUDIO_LOCK_ROTATION_FIX_REPORT.md`.

---

## 18. Final unification — one screen, one model, one scheduler (S20 FE, 2026-11-25)

Device: **Samsung Galaxy S20 FE**, SM-G780G, `RF8T31E6J1J`, Android 13 / SDK 33,
1080×2400 @ 480 dpi. `adb devices -l` also listed the S22; it was **not** used.

### What was removed from runtime
- `AutoChangeSettingsScreen.kt` deleted; `Routes.AUTO_CHANGE` and its NavHost
  composable removed. `auto-change` is no longer in `Routes.allRoutes()` — launching
  it falls back to Home (verified: `artifacts/device-test/unify-qa/auto-change.png`).
- Home and Profile now expose a single "Günlük Duvar Kâğıdı" entry
  (`profile.png`). HomeViewModel/SettingsViewModel no longer read/write legacy
  auto-change settings.
- `AutoChangeWorker`, `AutoChangeScheduler` and `DailyWallpaperRepository` no
  longer read `AutoChangeSettings`. No minimum-interval, OR-ed Wi-Fi or
  source-precedence merging remains. The legacy data class and its DataStore keys
  are retained **only** for migration and are never read during rotation.

### Canonical configuration
`DailyWallpaperConfig` is the single model. It keeps all previous fields and adds
`localSourceKeys` (`local:favorites`, `local:downloads`, `local:daily_art`,
`local:collection:<id>`). Provider ids, categories, frequency, strategy, Wi-Fi /
mobile data, size and resolution limits, and home/lock/both targets are all read
from this one model by both UI and worker.

### Migration (one-time, idempotent)
Implemented in `domain/model/RotationMigration.kt` (pure) and
`SettingsRepository.migrateRotation()` (single DataStore transaction). Marker:
`rotation_migrated_v1`. Rules: an explicitly configured newer config is primary;
legacy values only fill fields the user never set in the newer model; genuine
conflicts are resolved in favour of the newer config and written to
`rotation_migration_notes`; legacy MUSEUM → museum providers + museum-art
categories, DAILY_ART → bundled Daily Art, FAVORITES / DOWNLOADS / COLLECTION →
the corresponding local source. History, credentials, favourites, collections
and downloads are never cleared.

**Actual device state before migration:** legacy `enabled=true, MUSEUM, 24 h,
preferredHour=9, home+lock, wifi=false`; newer `enabled=false, sources=nga,cleveland,
24 h, BALANCED, 50 MB, 3840 px, home only`. After migration (verified by parsing
`settings.preferences_pb`): newer config preserved — `enabled=false`,
`nga,cleveland`, 24 h, home-only, 50 MB/3840 px — and the note records the
conflicts (legacy on/lock vs new off/home). `rotation_migrated_v1=true`.
The `preferredHour` setting was removed from the UI (it never affected WorkManager);
this is documented in the migrated notes.

**Idempotency:** DataStore bytes before and after an additional restart were
byte-identical (`sha256 a7582fb19361b919…`); marker and notes unchanged.

### Scheduler
One unique periodic job keeps `auto_change_work`. `AutoChangeScheduler.sync()`
reads only the canonical config, derives a `config_v3` signature from interval,
Wi-Fi and the full source pool, and calls `enqueueUniquePeriodicWork(..., UPDATE)`
only when that signature differs; an unchanged signature leaves the existing
request and its window untouched. An `AtomicBoolean` guard prevents simultaneous
manual + periodic runs. WorkManager remains inexact.

**Device proof:** with a temporarily enabled 24 h config, the WorkManager DB
(`no_backup/androidx.work.workdb`) held exactly one periodic WorkSpec
`94ee3f4b…`, `state=0 (ENQUEUED)`, `interval=86400000`, `last_enqueue_time=1795638798014`,
tag `config_v3:h=24:w=false:p=cleveland+met`. After two force-stop/restart cycles
the same id, state and `last_enqueue_time` were unchanged — no reset. After
restoring the original disabled config the job is `state=5 (CANCELLED)` with the
same enqueue time; no new job was registered.

### Pipeline / local sources
`DailyWallpaperRepository.rotate()` is the only rotation path. Online providers
and local sources feed one candidate pool with the existing 30-day duplicate
window and RANDOM/BALANCED/CATEGORY selection. Local sources are backed by
Favorites, downloaded rows, specific collections and bundled CC0 Daily Art, and
work offline. HTTP/MIME/decode validation, download size cap, resolution cap
(now passed to the decoder) and per-provider failure diagnostics remain.

QA logcat confirmed a real home-only apply through the production worker:
```
METADATA: 32 uygun aday bulundu.
DOWNLOAD: Görsel indiriliyor: Cleveland.
VALIDATE: 3400x2685, 2934 KB
APPLY: Duvar kâğıdı uygulanıyor (HOME)
SUCCESS: The Race Track (Death on a Pale Horse) · cleveland
AutoChangeWorker: stage=Başarılı ok=true target=HOME
WM-WorkerWrapper: Worker result SUCCESS tags={config_v3:h=24:w=false:p=cleveland+met,...}
```
This temporarily changed the **home-screen** wallpaper during QA; the physical
lock-screen wallpaper and security settings were not touched. The original user
configuration was then restored exactly.

### Verification summary
| Check | Result |
|---|---|
| `gradlew.bat testDebugUnitTest lintDebug assembleDebug` | **PASS** — 69 tests, 0 failures, lint clean |
| `adb -s RF8T31E6J1J install -r …app-debug.apk` | Success |
| Only one automation screen / route | PASS (screenshots in `artifacts/device-test/unify-qa/`) |
| Museum-only selection (nga, cleveland) preserved | PASS |
| Favorites / collections / downloads / bundled art selectable | PASS (`daily_scroll_1.png`) |
| Categories incl. "Müze sanatı" and all previous filters | PASS (`daily_scroll_2.png`) |
| Frequency / strategy / download limits / target controls | PASS (`daily_scroll_3.png`, `daily_scroll_5.png`) |
| One WorkManager job, unchanged across restarts | PASS (WorkSpec above) |
| Change Now / worker use the same pipeline | PASS (logcat above) |
| Migration idempotent, settings restored | PASS |
| Daily Live unchanged | PASS (`daily_live_unchanged.png`) |
| Rollback APK | `artifacts/device-test/rollback/app-debug-before-unify.apk` |

### Remaining limitations
- No unattended overnight execution was awaited; WorkManager is inexact by design.
- One QA rotation added a Cleveland history entry and changed the home wallpaper
  (HOME-only); the lock screen was never modified.
- "Müze sanatı" is treated as a source-derived category: any record from a museum
  provider matches it, because the underlying classifier has finer art categories.
- Enabling a periodic configuration can cause WorkManager's normal first-run
  execution soon after enqueue; this is platform behaviour, not an exact-time promise.
