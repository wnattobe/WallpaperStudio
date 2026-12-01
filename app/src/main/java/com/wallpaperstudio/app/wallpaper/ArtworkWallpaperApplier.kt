package com.wallpaperstudio.app.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Applies an artwork (bundled sample or a museum download) as the wallpaper.
 *
 * The caller chooses the target explicitly — [StaticWallpaperApplier.Target.HOME]
 * (`FLAG_SYSTEM`), [StaticWallpaperApplier.Target.LOCK] (`FLAG_LOCK`) or
 * [StaticWallpaperApplier.Target.BOTH]. The default is HOME so the artwork
 * screens keep their original, least-surprising behaviour.
 */
class ArtworkWallpaperApplier(private val context: Context) {

    private val applier = StaticWallpaperApplier(context)

    /** Applies a bundled `res://drawable/<name>` artwork. */
    fun applyBundled(
        resUri: String,
        target: StaticWallpaperApplier.Target = StaticWallpaperApplier.Target.HOME,
        maxEdge: Int = MAX_EDGE
    ): ApplyResult {
        val name = resUri.removePrefix("res://")
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id == 0) return ApplyResult.Fail("Görsel kaynağı bulunamadı")
        val bitmap = decode(maxEdge) { options -> BitmapFactory.decodeResource(context.resources, id, options) }
            ?: return ApplyResult.Fail("Görsel çözülemedi")
        return try {
            applier.apply(bitmap, target)
        } finally {
            // The applier leaves caller-owned bitmaps alone; this one is ours.
            bitmap.recycle()
        }
    }

    /** Applies a downloaded full-resolution artwork file. */
    fun applyFile(
        file: File,
        target: StaticWallpaperApplier.Target = StaticWallpaperApplier.Target.HOME,
        maxEdge: Int = MAX_EDGE
    ): ApplyResult {
        if (!file.isFile || file.length() == 0L) {
            return ApplyResult.Fail("İndirilen görsel dosyası bulunamadı")
        }
        val bitmap = decode(maxEdge) { options -> BitmapFactory.decodeFile(file.absolutePath, options) }
            ?: return ApplyResult.Fail("Görsel doğrulanamadı (çözülemedi)")
        return try {
            applier.apply(bitmap, target)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Decodes with bounds validation first, then downsamples anything wider or
     * taller than [MAX_EDGE] so a huge museum scan cannot exhaust the heap.
     */
    private inline fun decode(
        requestedEdge: Int,
        loader: (BitmapFactory.Options) -> Bitmap?
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        loader(bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // Never exceed the device-safe edge even if the user picks a larger limit.
        val edge = requestedEdge.coerceIn(720, MAX_EDGE)
        var sample = 1
        while (bounds.outWidth / sample > edge || bounds.outHeight / sample > edge) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return loader(options)
    }

    private companion object {
        const val MAX_EDGE = 2560
    }
}
