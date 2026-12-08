package com.onlasdan.nox.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        TabEntity::class,
        SearchHistoryEntity::class,
        SavedPasswordEntity::class,
        UserScriptEntity::class,
        SavedPageEntity::class,
        AdFilterSubscriptionEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
public abstract class AppDatabase : RoomDatabase() {
    public abstract fun bookmarkDao(): BookmarkDao

    public abstract fun historyDao(): HistoryDao

    public abstract fun downloadDao(): DownloadDao

    public abstract fun tabDao(): TabDao

    public abstract fun searchHistoryDao(): SearchHistoryDao

    public abstract fun savedPasswordDao(): SavedPasswordDao

    public abstract fun userScriptDao(): UserScriptDao

    public abstract fun savedPageDao(): SavedPageDao

    public abstract fun adFilterSubscriptionDao(): AdFilterSubscriptionDao

    public companion object {
        public const val DATABASE_NAME: String = "nox_browser.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        public val MIGRATION_1_2: Migration =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `saved_passwords` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `domain` TEXT NOT NULL,
                            `url` TEXT NOT NULL,
                            `username` TEXT NOT NULL,
                            `encryptedPassword` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `user_scripts` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `matchPattern` TEXT NOT NULL,
                            `code` TEXT NOT NULL,
                            `sourceUrl` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `saved_pages` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `url` TEXT NOT NULL,
                            `domain` TEXT NOT NULL,
                            `filePath` TEXT NOT NULL,
                            `sizeBytes` INTEGER NOT NULL,
                            `savedAt` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `ad_filter_subscriptions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `url` TEXT NOT NULL,
                            `enabled` INTEGER NOT NULL,
                            `ruleCount` INTEGER NOT NULL,
                            `rulesText` TEXT NOT NULL,
                            `lastUpdatedAt` INTEGER NOT NULL
                        )
                        """.trimIndent(),
                    )
                }
            }

        public val MIGRATION_2_3: Migration =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE `bookmarks` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''",
                    )
                }
            }

        public fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room
                    .databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        DATABASE_NAME,
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(
                        object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                CoroutineScope(Dispatchers.IO).launch {
                                    val dao = getInstance(context).bookmarkDao()
                                    val now = System.currentTimeMillis()
                                    dao.insertAll(
                                        listOf(
                                            BookmarkEntity(
                                                title = "Wikipedia",
                                                url = "https://id.wikipedia.org",
                                                domain = "id.wikipedia.org",
                                                isFavorite = true,
                                                createdAt = now,
                                            ),
                                            BookmarkEntity(
                                                title = "GitHub",
                                                url = "https://github.com",
                                                domain = "github.com",
                                                isFavorite = true,
                                                createdAt = now + 1,
                                            ),
                                            BookmarkEntity(
                                                title = "MDN",
                                                url = "https://developer.mozilla.org",
                                                domain = "developer.mozilla.org",
                                                isFavorite = true,
                                                createdAt = now + 2,
                                            ),
                                            BookmarkEntity(
                                                title = "Kompas",
                                                url = "https://www.kompas.com",
                                                domain = "kompas.com",
                                                isFavorite = true,
                                                createdAt = now + 3,
                                            ),
                                        ),
                                    )
                                }
                            }
                        },
                    ).build()
                    .also { INSTANCE = it }
            }
    }
}
