package com.wallpaperstudio.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        CollectionEntity::class,
        CollectionWallpaperEntity::class,
        WallpaperEntity::class,
        MuseumFavoriteEntity::class,
        RotationHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun collectionDao(): CollectionDao
    abstract fun collectionWallpaperDao(): CollectionWallpaperDao
    abstract fun wallpaperDao(): WallpaperDao
    abstract fun museumFavoriteDao(): MuseumFavoriteDao
    abstract fun rotationHistoryDao(): RotationHistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * v2 adds the museum favorites table. Existing favorites, collections and
         * downloads are preserved; nothing is dropped or recreated.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `museum_favorites` (" +
                        "`key` TEXT NOT NULL, `source` TEXT NOT NULL, `sourceId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `artist` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`medium` TEXT NOT NULL, `dimensions` TEXT NOT NULL, " +
                        "`department` TEXT NOT NULL, `thumbUrl` TEXT, `imageUrl` TEXT, " +
                        "`sourceUrl` TEXT NOT NULL, `license` TEXT NOT NULL, " +
                        "`attribution` TEXT NOT NULL, `rights` TEXT NOT NULL, `year` INTEGER, " +
                        "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
                )
            }
        }

        /** v3 adds rotation history for 30-day duplicate prevention. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `rotation_history` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`contentType` TEXT NOT NULL, `providerId` TEXT NOT NULL, " +
                        "`remoteItemId` TEXT NOT NULL, `contentHash` TEXT NOT NULL, " +
                        "`selectedAt` INTEGER NOT NULL, `appliedAt` INTEGER)"
                )
            }
        }

        /** v4 records the selected category so category-based rotation can balance. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `rotation_history` ADD COLUMN `category` TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallpaper_studio.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
                    .also { instance = it }
            }
    }
}