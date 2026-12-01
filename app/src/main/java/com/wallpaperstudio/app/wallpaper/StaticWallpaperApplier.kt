package com.wallpaperstudio.app.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import android.os.Build
import java.io.File

/**
 * Applies a [Bitmap] to the home and/or lock screen via [WallpaperManager].
 *
 * Honors API-level flag availability:
 *  - FLAG_SYSTEM (home) and FLAG_LOCK (lock) are supported on API 24+.
 *  - On older/lockless devices a plain [WallpaperManager.setBitmap] fallback is
 *    used so the action still succeeds.
 *
 * Only returns success after the platform call returns without throwing.
 */
class StaticWallpaperApplier(private val context: Context) {

    enum class Target(val home: Boolean, val lock: Boolean) {
        HOME(true, false),
        LOCK(false, true),
        BOTH(true, true)
    }

    /**
     * Applies a bitmap to the HOME SCREEN only.
     *
     * This is the artwork path: it always passes exactly
     * [WallpaperManager.FLAG_SYSTEM], never FLAG_LOCK and never both, then reads
     * the platform's wallpaper id back for confirmation — success is reported
     * only when the system accepted the bitmap and reports a wallpaper for the
     * home screen.
     */
    fun applyToHomeScreen(bitmap: Bitmap): ApplyResult {
        val manager = WallpaperManager.getInstance(context)
        var resized: Bitmap? = null
        return try {
            val safeBitmap = constrainToSupportedSize(bitmap, manager).also {
                if (it !== bitmap) resized = it
            }
            manager.setBitmap(safeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
            val confirmed = manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
            if (confirmed >= 0) ApplyResult.Success
            else ApplyResult.Fail("Sistem duvar kâğıdını onaylamadı")
        } catch (e: SecurityException) {
            ApplyResult.Fail("Duvar kâğıdı izni yok: ${e.message ?: "SET_WALLPAPER"}")
        } catch (e: Exception) {
            ApplyResult.Fail(e.message ?: "Duvar kâğıdı uygulanamadı")
        } finally {
            // A resized copy was created here; the caller still owns `bitmap`.
            resized?.recycle()
        }
    }

    /**
     * @return true when the platform accepted the apply; false (with [errorMessage])
     * on any failure.
     */
    fun apply(urlLike: Any, target: Target): ApplyResult {
        val manager = WallpaperManager.getInstance(context)
        // A File is decoded here, so this method owns that bitmap and must
        // release it. A passed-in Bitmap stays the caller's responsibility.
        val ownsBitmap = urlLike !is Bitmap
        val bitmap = decodeForApply(urlLike)
            ?: return ApplyResult.Fail("Görsel okunamadı")
        var safeBitmap: Bitmap? = null
        var resizedSource: Bitmap? = null

        try {
            val constrained = constrainToSupportedSize(bitmap, manager)
            safeBitmap = constrained
            if (ownsBitmap && constrained !== bitmap) resizedSource = bitmap

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // IMPORTANT: do not send FLAG_SYSTEM|FLAG_LOCK in one call. On
                // Samsung/One UI that single call updates only the home screen
                // and clears the lock wallpaper (getWallpaperId(FLAG_LOCK) == 0).
                // Two separate calls are required for "both".
                if (target.lock) {
                    var lockId = appliedId(manager, constrained, WallpaperManager.FLAG_LOCK)
                    if (lockId <= 0) {
                        // Retry only when the first attempt was not accepted.
                        lockId = appliedId(manager, constrained, WallpaperManager.FLAG_LOCK)
                    }
                    if (lockId <= 0) {
                        return ApplyResult.Fail("Kilit ekranı duvar kâğıdı onaylanmadı")
                    }
                }
                if (target.home) {
                    manager.setBitmap(constrained, null, true, WallpaperManager.FLAG_SYSTEM)
                    if (manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) < 0) {
                        return ApplyResult.Fail("Ana ekran duvar kâğıdı onaylanmadı")
                    }
                }
                ApplyResult.Success
            } else {
                // Legacy fallback (single wallpaper, no per-screen target).
                manager.setBitmap(constrained)
                ApplyResult.Success
            }
        } catch (e: Exception) {
            return ApplyResult.Fail(e.message ?: "Duvar kâğıdı uygulanamadı")
        } finally {
            if (ownsBitmap) {
                resizedSource?.recycle()
                safeBitmap?.recycle()
            } else if (safeBitmap !== bitmap) {
                // Only the resized copy belongs to this applier; preserve the caller's bitmap.
                safeBitmap?.recycle()
            }
        }
    }

    /** Platform return id, falling back to the id read back from the system. */
    private fun appliedId(manager: WallpaperManager, bitmap: Bitmap, flag: Int): Int {
        val returned = manager.setBitmap(bitmap, null, true, flag)
        return if (returned > 0) returned else manager.getWallpaperId(flag)
    }

    private fun decodeForApply(urlLike: Any): Bitmap? {
        if (urlLike is Bitmap) return urlLike
        if (urlLike is File) return decodeSampled(urlLike)
        return null
    }

    /** Downsample very large bitmaps so we don't blow the bitmap heap. */
    private fun decodeSampled(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 4200) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    /**
     * Some manufacturers reject wallpapers larger than the display. Constraining
     * to the display size (with crop) avoids "Too large" failures on those devices.
     */
    private fun constrainToSupportedSize(src: Bitmap, manager: WallpaperManager): Bitmap {
        val desiredWidth = manager.desiredMinimumWidth.takeIf { it > 0 } ?: src.width
        val desiredHeight = manager.desiredMinimumHeight.takeIf { it > 0 } ?: src.height
        if (src.width <= desiredWidth && src.height <= desiredHeight) return src

        val scale = minOf(
            desiredWidth.toFloat() / src.width,
            desiredHeight.toFloat() / src.height
        )
        val w = (src.width * scale).toInt()
        val h = (src.height * scale).toInt()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
        return out
    }
}

sealed class ApplyResult {
    data object Success : ApplyResult()
    data class Fail(val message: String) : ApplyResult()
}
