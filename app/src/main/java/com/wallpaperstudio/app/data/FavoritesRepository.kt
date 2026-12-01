package com.wallpaperstudio.app.data

import android.content.Context
import com.wallpaperstudio.app.data.local.AppDatabase
import com.wallpaperstudio.app.data.local.CollectionEntity
import com.wallpaperstudio.app.data.local.CollectionWallpaperEntity
import com.wallpaperstudio.app.data.local.FavoriteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Favorites and collections persistence. All operations are suspend and backed
 * by Room so they survive app restarts.
 */
class FavoritesRepository(context: Context) {

    private val db = AppDatabase.get(context)
    private val favoriteDao = db.favoriteDao()
    private val collectionDao = db.collectionDao()
    private val collectionWallpaperDao = db.collectionWallpaperDao()

    /** Emits the ordered list of favorited wallpaper ids. */
    fun observeFavoriteIds(): Flow<List<Long>> = favoriteDao.observeAll().map { list -> list.map { it.wallpaperId } }

    fun isFavorite(wallpaperId: Long): Flow<Boolean> = favoriteDao.observeIsFavorite(wallpaperId)

    suspend fun isFavoriteNow(wallpaperId: Long): Boolean =
        favoriteDao.observeIsFavorite(wallpaperId).first()

    suspend fun addFavorite(wallpaperId: Long) = favoriteDao.insert(FavoriteEntity(wallpaperId))

    suspend fun removeFavorite(wallpaperId: Long) = favoriteDao.delete(wallpaperId)

    /** Toggles and returns the new state (true = now favorited). */
    suspend fun toggleFavorite(wallpaperId: Long): Boolean {
        val nowFavorite = isFavoriteNow(wallpaperId)
        return if (nowFavorite) {
            favoriteDao.delete(wallpaperId)
            false
        } else {
            favoriteDao.insert(FavoriteEntity(wallpaperId))
            true
        }
    }

    // --- Collections ---
    fun observeCollections(): Flow<List<CollectionEntity>> = collectionDao.observeAll()

    suspend fun createCollection(name: String): Long =
        collectionDao.insert(CollectionEntity(name = name))

    suspend fun renameCollection(id: Long, name: String) = collectionDao.rename(id, name)

    suspend fun deleteCollection(id: Long) {
        collectionWallpaperDao.deleteForCollection(id)
        collectionDao.delete(id)
    }

    fun observeCollectionWallpapers(collectionId: Long): Flow<List<Long>> =
        collectionWallpaperDao.observeWallpaperIds(collectionId)

    suspend fun addToCollection(collectionId: Long, wallpaperId: Long) =
        collectionWallpaperDao.insert(CollectionWallpaperEntity(collectionId, wallpaperId))

    suspend fun removeFromCollection(collectionId: Long, wallpaperId: Long) =
        collectionWallpaperDao.delete(collectionId, wallpaperId)

    suspend fun isInCollection(collectionId: Long, wallpaperId: Long): Boolean =
        collectionWallpaperDao.contains(collectionId, wallpaperId)
}