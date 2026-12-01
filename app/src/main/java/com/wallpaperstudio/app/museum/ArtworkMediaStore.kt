package com.wallpaperstudio.app.museum

import android.content.Context
import android.graphics.BitmapFactory
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * On-demand image storage for museum artworks.
 *
 * Nothing is bundled except the six Daily Art samples: browsing uses thumbnails
 * (cached by Coil), and a full-resolution file is written to app storage only
 * when the user explicitly downloads or applies a work.
 *
 * Two things make the download reliable:
 *  - every request carries the full browser header set in
 *    [MuseumImageHeaders] (the Art Institute's IIIF host otherwise answers with
 *    a Cloudflare challenge page);
 *  - if the museum's own URL still fails, the work is re-resolved through
 *    [ArtworkImageResolver] (Wikimedia Commons → Openverse) and fetched from
 *    there. Both candidates are validated by decoding before being accepted.
 *
 * Files are validated before they replace a good local copy, and the store
 * keeps itself under a size budget by evicting least-recently-used downloads.
 */
class ArtworkMediaStore(private val context: Context) {

    private val dir: File = File(context.filesDir, "museum").apply { mkdirs() }
    private val metadata = ArtworkMetadataCache(context)

    fun fileNameFor(artwork: MuseumArtwork): String =
        artwork.key.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".jpg"

    /** A previously downloaded, still valid local copy, if any. */
    fun savedFile(artwork: MuseumArtwork): File? =
        File(dir, fileNameFor(artwork)).takeIf { it.isFile && it.length() > 0 }

    fun downloadFile(artwork: MuseumArtwork): File = File(dir, fileNameFor(artwork))

    /**
     * Downloads the artwork's full-resolution image to app storage.
     *
     * @throws IOException when no candidate URL works, the payload is empty, or
     *   it is not a decodable image — a failed download never replaces a good
     *   local copy.
     */
    suspend fun download(
        artwork: MuseumArtwork,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val primary = artwork.imageLargeOrThumb()
            ?: throw IOException("Bu kayıt için görsel adresi yok")
        val target = downloadFile(artwork)
        val temp = File(dir, target.name + ".part")

        val errors = ArrayList<String>()
        var candidate: String? = primary
        var usedFallback = false
        while (candidate != null) {
            try {
                fetch(candidate, temp, onProgress)
                if (target.exists()) target.delete()
                if (!temp.renameTo(target)) throw IOException("Dosya kaydedilemedi")
                runCatching { metadata.save(artwork) }
                onProgress(1f)
                evictIfNeeded()
                return@withContext target
            } catch (e: CancellationException) {
                temp.delete()
                throw e
            } catch (e: Exception) {
                errors += "${e.message ?: e.javaClass.simpleName}"
                temp.delete()
            }
            candidate = if (usedFallback) {
                null
            } else {
                usedFallback = true
                runCatching {
                    ArtworkImageResolver.resolve(artwork.title, artwork.artist, wantLarge = true)
                }.getOrNull()?.takeIf { it != primary }
            }
        }
        throw IOException(
            "Görsel indirilemedi (${artwork.source.shortLabel}). " +
                errors.distinct().joinToString(" · ").take(180)
        )
    }

    /**
     * Full-size download over the same OkHttp client as every other request:
     * shared connection pool/TLS, provider headers, bounded memory and
     * cancellation tied to the caller's coroutine (no raw HttpURLConnection).
     */
    private suspend fun fetch(url: String, temp: File, onProgress: (Float) -> Unit) {
        MuseumGraph.http.downloadToFile(
            url,
            temp,
            MuseumImageHeaders.browserHeaders(url),
            onProgress
        )
        if (temp.length() < 1024) {
            throw IOException("İndirilen dosya çok küçük (${temp.length()} bayt)")
        }
        if (!isDecodableImage(temp)) throw IOException("İndirilen dosya bir görsel değil")
    }

    fun cacheBytes(): Long = dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun clear(): Long {
        val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
        val bytes = files.sumOf { it.length() }
        files.forEach { it.delete() }
        return bytes
    }

    /** Keeps the download folder under [limitBytes], oldest files first. */
    fun evictIfNeeded(limitBytes: Long = DEFAULT_LIMIT_BYTES) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        var total = files.sumOf { it.length() }
        if (total <= limitBytes) return
        files.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= limitBytes) return
            val length = file.length()
            if (file.delete()) total -= length
        }
    }

    private fun isDecodableImage(file: File): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    companion object {
        /** 400 MB of downloaded originals; thumbnails live in Coil's own cache. */
        const val DEFAULT_LIMIT_BYTES: Long = 400L * 1024 * 1024
    }
}
