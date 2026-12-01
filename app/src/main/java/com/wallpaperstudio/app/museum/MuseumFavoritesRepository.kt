package com.wallpaperstudio.app.museum

import android.content.Context
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.local.MuseumFavoriteEntity
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Museum favorites, stored in Room so they survive restarts and render offline:
 * the row keeps everything the card needs (title, artist, museum, image URL), so
 * the favorites list does not depend on a live API call.
 */
class MuseumFavoritesRepository(context: Context) {

    private val dao = AppDatabase.get(context).museumFavoriteDao()

    fun observeKeys(): Flow<Set<String>> = dao.observeKeys().map { it.toSet() }

    fun observeAll(): Flow<List<MuseumArtwork>> =
        dao.observeAll().map { rows -> rows.map { it.toArtwork() } }

    fun observeCount(): Flow<Int> = dao.observeAll().map { it.size }

    fun isFavorite(key: String): Flow<Boolean> = dao.observeIsFavorite(key)

    suspend fun add(artwork: MuseumArtwork) = dao.insert(artwork.toEntity())

    suspend fun remove(key: String) = dao.delete(key)

    /** @return the new state: true when the artwork is now favorited. */
    suspend fun toggle(artwork: MuseumArtwork): Boolean {
        val existing = dao.observeIsFavorite(artwork.key).first()
        return if (existing) {
            dao.delete(artwork.key)
            false
        } else {
            dao.insert(artwork.toEntity())
            true
        }
    }
}

fun MuseumArtwork.toEntity(): MuseumFavoriteEntity = MuseumFavoriteEntity(
    key = key,
    source = source.key,
    sourceId = sourceId,
    title = title,
    artist = artist,
    date = date,
    medium = medium,
    dimensions = dimensions,
    department = department,
    thumbUrl = thumbUrl,
    imageUrl = imageUrl,
    sourceUrl = sourceUrl,
    license = license,
    attribution = attribution,
    rights = rights.name,
    year = year
)

fun MuseumFavoriteEntity.toArtwork(): MuseumArtwork {
    val source = MuseumSourceId.fromKey(source) ?: MuseumSourceId.MET
    return MuseumArtwork(
        key = key,
        sourceId = sourceId,
        source = source,
        title = title,
        artist = artist,
        date = date,
        medium = medium,
        dimensions = dimensions,
        department = department,
        thumbUrl = thumbUrl,
        imageUrl = imageUrl,
        sourceUrl = sourceUrl,
        rights = runCatching { RightsStatus.valueOf(rights) }.getOrDefault(RightsStatus.UNKNOWN),
        license = license,
        attribution = attribution,
        year = year
    )
}
