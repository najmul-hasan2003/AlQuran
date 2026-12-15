package com.example.alquran.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.alquran.data.database.dao.AyahDao
import com.example.alquran.data.database.dao.BookmarkDao
import com.example.alquran.data.database.dao.BookmarkCollectionDao
import com.example.alquran.data.database.dao.DailyGoalDao
import com.example.alquran.data.database.dao.LastReadDao
import com.example.alquran.data.database.dao.ReadingProgressDao
import com.example.alquran.data.database.entity.AyahEntity
import com.example.alquran.data.database.entity.BookmarkEntity
import com.example.alquran.data.database.entity.BookmarkCollectionEntity
import com.example.alquran.data.database.entity.BookmarkCollectionCrossRef
import com.example.alquran.data.database.entity.DailyGoalEntity
import com.example.alquran.data.database.entity.LastReadEntity
import com.example.alquran.data.database.entity.ReadingProgressEntity

@Database(
    entities = [
        AyahEntity::class,
        BookmarkEntity::class,
        LastReadEntity::class,
        ReadingProgressEntity::class,
        BookmarkCollectionEntity::class,
        BookmarkCollectionCrossRef::class,
        DailyGoalEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {

    abstract fun ayahDao(): AyahDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun bookmarkCollectionDao(): BookmarkCollectionDao
    abstract fun lastReadDao(): LastReadDao
    abstract fun readingProgressDao(): ReadingProgressDao
    abstract fun dailyGoalDao(): DailyGoalDao

    companion object {

        @Volatile
        private var INSTANCE: QuranDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bookmarks (
                        ayahId INTEGER NOT NULL,
                        savedAt INTEGER NOT NULL,
                        PRIMARY KEY(ayahId)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS last_read (
                        id INTEGER NOT NULL,
                        ayahId INTEGER NOT NULL,
                        surahNumber INTEGER NOT NULL,
                        ayahNumber INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reading_progress (
                        scopeType TEXT NOT NULL,
                        scopeNumber INTEGER NOT NULL,
                        lastAyahId INTEGER NOT NULL,
                        readAyahCount INTEGER NOT NULL,
                        totalAyahCount INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(scopeType, scopeNumber)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bookmark_collections (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bookmark_collection_cross_ref (
                        collectionId INTEGER NOT NULL,
                        ayahId INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(collectionId, ayahId),
                        FOREIGN KEY(collectionId)
                            REFERENCES bookmark_collections(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE,
                        FOREIGN KEY(ayahId)
                            REFERENCES ayahs(id)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_bookmark_collection_cross_ref_collectionId
                    ON bookmark_collection_cross_ref(collectionId)
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_bookmark_collection_cross_ref_ayahId
                    ON bookmark_collection_cross_ref(ayahId)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_goals (
                        date TEXT NOT NULL,
                        targetAyahCount INTEGER NOT NULL,
                        completedAyahCount INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(date)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}