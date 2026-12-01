package com.wallpaperstudio.app.museum

import android.content.Context
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import java.io.File

/**
 * Small, local-only metadata sidecars written when an artwork is downloaded.
 *
 * This is what makes offline rotation possible: without it the app would have to
 * ask a provider for candidates even though the image already exists on disk.
 * Values are tab-separated and sanitised; no credential is ever written here.
 */
class ArtworkMetadataCache(context: Context) {
    private val dir = File(context.filesDir, "museum").apply { mkdirs() }

    fun save(art: MuseumArtwork) {
        val line = listOf(
            art.key, art.sourceId, art.source.key, art.title, art.artist,
            art.date, art.medium, art.dimensions, art.department,
            art.imageLargeOrThumb().orEmpty(), art.sourceUrl, art.license,
            art.attribution, art.rights.name, (art.year ?: "").toString(),
            art.culture.orEmpty(), art.classification.orEmpty()
        ).joinToString("\t") { it.sanitize() }
        File(dir, fileName(art.key) + ".meta").writeText(line)
    }

    fun all(): List<MuseumArtwork> = dir.listFiles()
        .orEmpty()
        .filter { it.name.endsWith(".meta") && it.isFile }
        .mapNotNull { file ->
            runCatching {
                val parts = file.readText().split('\t')
                if (parts.size < 14) return@mapNotNull null
                val source = MuseumSourceId.fromKey(parts[2]) ?: return@mapNotNull null
                MuseumArtwork(
                    key = parts[0], sourceId = parts[1], source = source,
                    title = parts[3], artist = parts[4], date = parts[5],
                    medium = parts[6], dimensions = parts[7], department = parts[8],
                    thumbUrl = parts[9].ifBlank { null }, imageUrl = parts[9].ifBlank { null },
                    sourceUrl = parts[10], license = parts[11], attribution = parts[12],
                    rights = runCatching { RightsStatus.valueOf(parts[13]) }
                        .getOrDefault(RightsStatus.UNKNOWN),
                    year = parts[14].toIntOrNull(),
                    culture = parts[15].ifBlank { null },
                    classification = parts[16].ifBlank { null }
                )
            }.getOrNull()
        }

    private fun fileName(key: String): String =
        key.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private fun String.sanitize(): String =
        replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
}
