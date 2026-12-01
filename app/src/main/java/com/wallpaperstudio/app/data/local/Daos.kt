package com.wallpaperstudio.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE wallpaperId = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE wallpaperId = :id)")
    fun observeIsFavorite(id: Long): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM favorites")
    suspend fun count(): Int
}

@Dao
interface MuseumFavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MuseumFavoriteEntity)

    @Query("DELETE FROM museum_favorites WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("SELECT * FROM museum_favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MuseumFavoriteEntity>>

    @Query("SELECT `key` FROM museum_favorites")
    fun observeKeys(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM museum_favorites WHERE `key` = :key)")
    fun observeIsFavorite(key: String): Flow<Boolean>
}

@Dao
interface RotationHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: RotationHistoryEntity)

    @Query(
        "SELECT * FROM rotation_history WHERE contentType = :contentType " +
            "AND selectedAt >= :since ORDER BY selectedAt DESC"
    )
    suspend fun recent(contentType: String, since: Long): List<RotationHistoryEntity>

    @Query(
        "SELECT COUNT(*) FROM rotation_history WHERE contentType = :contentType " +
            "AND selectedAt >= :since"
    )
    fun observeRecentCount(contentType: String, since: Long): Flow<Int>

    @Query("DELETE FROM rotation_history WHERE selectedAt < :before")
    suspend fun prune(before: Long)

    @Query("DELETE FROM rotation_history")
    suspend fun clear()
}

@Dao
interface CollectionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CollectionEntity): Long

    @Query("UPDATE collections SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CollectionEntity>>
}

@Dao
interface CollectionWallpaperDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CollectionWallpaperEntity)

    @Query("DELETE FROM collection_wallpapers WHERE collectionId = :collectionId AND wallpaperId = :wallpaperId")
    suspend fun delete(collectionId: Long, wallpaperId: Long)

    @Query("DELETE FROM collection_wallpapers WHERE collectionId = :collectionId")
    suspend fun deleteForCollection(collectionId: Long)

    @Query("SELECT wallpaperId FROM collection_wallpapers WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun observeWallpaperIds(collectionId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM collection_wallpapers WHERE collectionId = :collectionId AND wallpaperId = :wallpaperId)")
    suspend fun contains(collectionId: Long, wallpaperId: Long): Boolean

    @Query("SELECT collectionId FROM collection_wallpapers WHERE wallpaperId = :wallpaperId")
    suspend fun collectionsForWallpaper(wallpaperId: Long): List<Long>
}

@Dao
interface WallpaperDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WallpaperEntity)

    @Query("SELECT * FROM wallpapers WHERE id = :id")
    suspend fun getById(id: Long): WallpaperEntity?

    @Query("SELECT * FROM wallpapers WHERE isDownloaded = 1 ORDER BY id")
    fun observeDownloaded(): Flow<List<WallpaperEntity>>
}