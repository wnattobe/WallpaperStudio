package com.wallpaperstudio.app.wallpaper

import android.content.Context
import android.graphics.Bitmap
import com.wallpaperstudio.app.domain.model.WallpaperItem

/**
 * Resolves a [WallpaperItem] into an apply-able [Bitmap] and hands it to the
 * static wallpaper applier. Live/effect items (no static pixels) are rejected
 * here — they go through the LiveWallpaperService instead.
 */
class ApplyInteractor(context: Context) {

    private val downloader = DownloadRepository(context)
    private val applier = StaticWallpaperApplier(context)

    fun apply(item: WallpaperItem, target: StaticWallpaperApplier.Target): ApplyResult {
        if (!item.applyable) {
            return ApplyResult.Fail("Bu içerik uygulanabilir değil (lisans doğrulanmadı).")
        }
        if (item.isLive && item.uri.startsWith("effect://")) {
            // Live effects are installed through the system WallpaperService.
            return ApplyResult.Fail("Canlı efektler sistem duvar kâğıdı hizmetiyle ayarlanır.")
        }

        val bitmap = resolveBitmap(item) ?: return ApplyResult.Fail("Görsel okunamadı")
        return try {
            applier.apply(bitmap, target)
        } finally {
            // The applier does not own caller-supplied bitmaps.
            bitmap.recycle()
        }
    }

    private fun resolveBitmap(item: WallpaperItem): Bitmap? {
        if (item.uri.startsWith("res://")) {
            return downloader.bitmapForDrop(item)
        }
        val rawPath = when {
            item.uri.startsWith("file://") -> item.uri.removePrefix("file://")
            item.uri.startsWith("content://") -> null // content URIs handled by Coil/decoders separately
            else -> item.uri
        }
        val file = rawPath?.let { java.io.File(it) }?.takeIf { it.exists() }
        file?.let { return android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
        return downloader.bitmapForDrop(item)
    }
}