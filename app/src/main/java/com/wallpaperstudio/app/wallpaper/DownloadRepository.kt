package com.wallpaperstudio.app.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.wallpaperstudio.app.data.local.WallpaperEntity
import com.wallpaperstudio.app.domain.model.WallpaperItem
import java.io.File
import java.io.FileOutputStream

/**
 * Handles turning a [WallpaperItem] into storage-backed artifacts:
 *  - resolves built-in res:// references to drawables,
 *  - writes a chosen bitmap to filesDir so offline apply/render works,
 *  - reports/cleans cache size for the settings screen.
 *
 * Live/effect items (no static bytes) are handled by the live engine directly.
 */
class DownloadRepository(private val context: Context) {

    private val storageDir get() = File(context.filesDir, "downloaded").apply { mkdirs() }

    /** Decode the res://<drawable> reference into a drawable, or null. */
    fun drawableFor(resUri: String): Drawable? {
        val name = resUri.removePrefix("res://")
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id == 0) return null
        return ResourcesCompat.getDrawable(context.resources, id, null)
    }

    /** Renders a drawable to a bitmap at the wallpaper's natural ratio. */
    fun bitmapForDrop(item: WallpaperItem): Bitmap? {
        val drawable = drawableFor(item.uri) ?: return null
        val w = 1080
        val h = (w * (item.height.toFloat() / item.width)).toInt().coerceAtLeast(1080)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(android.graphics.Canvas(bitmap))
        return bitmap
    }

    /** Caches a bitmap to filesDir and records an offline row. */
    fun persistOffline(item: WallpaperItem, bitmap: Bitmap): File {
        val file = File(storageDir, "wallpaper_${item.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file
    }

    fun fileFor(id: Long): File? = File(storageDir, "wallpaper_$id.png").takeIf { it.exists() }

    fun asEntity(item: WallpaperItem, isDownloaded: Boolean = true): WallpaperEntity =
        WallpaperEntity(
            id = item.id,
            title = item.title,
            type = item.type.name,
            uri = fileFor(item.id)?.absolutePath ?: item.uri,
            thumbnailUri = item.thumbnailUri,
            width = item.width,
            height = item.height,
            fileSizeBytes = item.fileSizeBytes,
            mimeType = item.mimeType,
            category = item.category.name,
            isDownloaded = isDownloaded
        )

    /** Approximate cache size in bytes (for the Profile screen). */
    fun cacheSizeBytes(): Long =
        storageDir.listFiles()?.sumOf { it.length() } ?: 0L

    fun clearCache(): Long {
        val removed = storageDir.listFiles()?.sumOf { it.length().also { _ -> it.delete() } } ?: 0L
        return removed
    }
}