# Wallpaper Studio — Lock-screen rotation fix

Date: 2026-11-27. Device: **Samsung Galaxy S20 FE**, SM-G780G, serial `RF8T31E6J1J`,
Android 13 / SDK 33, 1080×2400 @ 480 dpi. No S22 was used.

## Symptom
In Daily Wallpaper mode the home wallpaper changed but the lock screen did not,
even though the "Kilit ekranı" target switch was on.

## Root causes (verified on device)

1. **Combined wallpaper flags do not work on this Samsung/One UI build.**
   `StaticWallpaperApplier.apply()` sent both flags in one call:
   `WallpaperManager.setBitmap(bitmap, null, true, FLAG_SYSTEM or FLAG_LOCK)`.
   Low-level device probe:
   - `target=LOCK` → `Success`, `homeId=91`, `lockId=92`
   - `target=BOTH` → `Success`, `homeId=93`, **`lockId=0`**
   The single combined call applied only the home screen and cleared the lock
   wallpaper. The saved config was correct (`targetHome=true`, `targetLock=true`);
   the applier was at fault.
2. **The "Şimdi Test Et" button forced `homeOnly=true`**, so even a manual test
   could never exercise the lock target; its diagnostics showed `target=HOME` while
   the switch said both were enabled.
3. **The test button performed network, download, decode and WallpaperManager work
   on the Main dispatcher**, which produced a real ANR dialog
   ("Wallpaper Studio yanıt vermiyor") on the S20 FE.
4. The diagnostics "Hedef" row printed only `Ana ekran` when both targets were on,
   hiding the actual configuration.

## Fixes

- `StaticWallpaperApplier.apply()` now issues **two separate setBitmap calls** for
  `BOTH`: first `FLAG_LOCK`, then `FLAG_SYSTEM`. Each result is verified with
  `getWallpaperId()`; a lock id ≤ 0 is retried once and then reported as a failure
  instead of a false success. This also removes the old combined-flags path.
- `DailyViewModel.testRotationNow()` calls the same production repository with the
  **saved target** (no `homeOnly` override) and dispatches the whole pipeline to
  `Dispatchers.IO`; WorkManager/Room/DataStore calls in the other ViewModel actions
  were also moved off Main. Compose state is still written on Main.
- The diagnostics row now shows `Ana + kilit ekranı`, `Kilit ekranı` or `Ana ekran`
  according to the saved configuration.
- Debug-only QA actions added: `QA_TARGET_PROBE`, `QA_WALLPAPER_IDS`; existing
  `QA_ROTATION_RUN` now uses the saved target, and `QA_ROTATION_SETUP` accepts
  target/local-source extras.

## Verification

| Check | Result |
|---|---|
| `target_probe LOCK` | Success, lockId=92 |
| `target_probe BOTH` (before fix) | Success but **lockId=0** (bug reproduced) |
| `target_probe BOTH` (after fix) | Success, `homeId=96`, `lockId=95` |
| UI "Şimdi Test Et" with both targets | `APPLY (BOTH)` → `SUCCESS: Moonlight, Wood Island Light · daily_art`, no ANR, app remained focused |
| Read-only wallpaper ids | `wallpaper_ids home=102 lock=101` |
| Lock-screen screenshot | `artifacts/device-test/daily-rotation-qa/s20fe-lock-screen.png` visibly shows the applied artwork |
| Periodic work | `state=ENQUEUED`, 6 h, tag `config_v3:h=6…pool=cleveland+nga` |
| Build | `testDebugUnitTest lintDebug assembleDebug`: 75 tests / 0 failures, lint 0 errors |

Logs: `artifacts/device-test/daily-rotation-qa/final-state-after-lock-fix.txt`
and logcat captures in the same folder.

## Final settings left on device
Automation enabled, sources `[nga, cleveland]` (the pre-test pool), 6-hour interval,
BALANCED, home **and** lock targets enabled, Wi-Fi-only off, mobile data allowed.
API keys, favorites, collections and downloaded images were not touched. WorkManager
remains inexact; it does not promise an exact clock time.

## Notes
The lock-screen wallpaper was intentionally changed during this test at the user's
request. No PIN, password, biometric or lock-screen security setting was modified.
