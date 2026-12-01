package com.wallpaperstudio.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Favorite wallpaper (Room-persisted across restarts). */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val wallpaperId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

/** A user-created collection. */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Maps wallpapers (by wallpaper id) into a collection. */
@Entity(
    tableName = "collection_wallpapers",
    primaryKeys = ["collectionId", "wallpaperId"]
)
data class CollectionWallpaperEntity(
    val collectionId: Long,
    val wallpaperId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

/**
 * A favorited museum artwork. The full display metadata is copied into the row
 * so the favorites screen renders offline, without a museum API round trip.
 */
@Entity(tableName = "museum_favorites")
data class MuseumFavoriteEntity(
    @PrimaryKey val key: String,
    val source: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val date: String,
    val medium: String,
    val dimensions: String,
    val department: String,
    val thumbUrl: String?,
    val imageUrl: String?,
    val sourceUrl: String,
    val license: String,
    val attribution: String,
    val rights: String,
    val year: Int?,
    val addedAt: Long = System.currentTimeMillis()
)

/**
 * Cached wallpaper metadata for downloaded/user-imported items so they render
 * offline. The actual bytes live in app storage; this row tracks the file.
 */
/**
 * Rotation history. Tracks what was selected and when it was actually applied,
 * plus a content hash so 30-day duplicate prevention works across providers.
 */
@Entity(tableName = "rotation_history")
data class RotationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contentType: String,
    val providerId: String,
    val remoteItemId: String,
    val contentHash: String,
    /** Category of the selected item, used by category-based rotation. */
    val category: String = "",
    val selectedAt: Long = System.currentTimeMillis(),
    val appliedAt: Long? = null
)

@Entity(tableName = "wallpapers")
data class WallpaperEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val type: String,
    val uri: String,
    val thumbnailUri: String,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String,
    val category: String,
    val isDownloaded: Boolean = false
)