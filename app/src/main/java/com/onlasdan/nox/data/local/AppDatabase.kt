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

private const val MIGRATION_2_3_TARGET_VERSION = 3
private const val SEED_KOMPAS_CREATED_AT_OFFSET = 3

/**
 * The Room database for the app.
 */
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
    /**
     * Returns the bookmark dao.
     * @return the dao.
     */
    public abstract fun bookmarkDao(): BookmarkDao

    /**
     * Returns the history dao.
     * @return the dao.
     */
    public abstract fun historyDao(): HistoryDao

    /**
     * Returns the download dao.
     * @return the dao.
     */
    public abstract fun downloadDao(): DownloadDao

    /**
     * Returns the tab dao.
     * @return the dao.
     */
    public abstract fun tabDao(): TabDao

    /**
     * Returns the search history dao.
     * @return the history dao.
     */
    public abstract fun searchHistoryDao(): SearchHistoryDao

    /**
     * Returns the saved password dao.
     * @return the password dao.
     */
    public abstract fun savedPasswordDao(): SavedPasswordDao

    /**
     * Returns the user script dao.
     * @return the script dao.
     */
    public abstract fun userScriptDao(): UserScriptDao

    /**
     * Returns the saved page dao.
     * @return the page dao.
     */
    public abstract fun savedPageDao(): SavedPageDao

    /**
     * Returns the ad filter subscription dao.
     * @return the filter subscription dao.
     */
    public abstract fun adFilterSubscriptionDao(): AdFilterSubscriptionDao

    /**
     * The companion object.
     */
    public companion object {
        /**
         * The database name.
         */
        public const val DATABASE_NAME: String = "nox_browser.db"

        @Volatile
        private var instance: AppDatabase? = null

        /**
         * The migration 1 2.
         */
        public val MIGRATION_1_2: Migration =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    createSavedPasswordsTable(db)
                    createUserScriptsTable(db)
                    createSavedPagesTable(db)
                    createAdFilterSubscriptionsTable(db)
                }
            }

        /**
         * Creates the saved passwords table.
         * @param db the db.
         */
        internal fun createSavedPasswordsTable(db: SupportSQLiteDatabase) {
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
        }

        /**
         * Creates the user scripts table.
         * @param db the db.
         */
        internal fun createUserScriptsTable(db: SupportSQLiteDatabase) {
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
        }

        /**
         * Creates the saved pages table.
         * @param db the db.
         */
        internal fun createSavedPagesTable(db: SupportSQLiteDatabase) {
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
        }

        /**
         * Creates the ad filter subscriptions table.
         * @param db the db.
         */
        internal fun createAdFilterSubscriptionsTable(db: SupportSQLiteDatabase) {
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

        /**
         * Seeds the default bookmarks.
         * @param context the context.
         */
        internal suspend fun seedDefaultBookmarks(context: Context) {
            val dao = getInstance(context).bookmarkDao()
            val now = System.currentTimeMillis()
            dao.insertAll(defaultBookmarks(now))
        }

        /**
         * Returns the default bookmarks.
         * @param now the now.
         * @return the default bookmarks.
         */
        private fun defaultBookmarks(now: Long): List<BookmarkEntity> =
            listOf(
                seedBookmark(SeedBookmark("Wikipedia", "https://id.wikipedia.org", "id.wikipedia.org", now)),
                seedBookmark(SeedBookmark("GitHub", "https://github.com", "github.com", now + 1)),
                seedBookmark(SeedBookmark("MDN", "https://developer.mozilla.org", "developer.mozilla.org", now + 2)),
                seedBookmark(
                    SeedBookmark("Kompas", "https://www.kompas.com", "kompas.com", now + SEED_KOMPAS_CREATED_AT_OFFSET),
                ),
            )

        /** The inputs needed to build a favorite seed bookmark. */
        private data class SeedBookmark(
            val title: String,
            val url: String,
            val domain: String,
            val createdAt: Long,
        )

        /**
         * Returns a favorite seed bookmark.
         * @param seed the seed.
         * @return the seed bookmark.
         */
        private fun seedBookmark(seed: SeedBookmark): BookmarkEntity =
            BookmarkEntity(
                title = seed.title,
                url = seed.url,
                domain = seed.domain,
                isFavorite = true,
                createdAt = seed.createdAt,
            )

        /**
         * The migration 2 3.
         */
        public val MIGRATION_2_3: Migration =
            object : Migration(2, MIGRATION_2_3_TARGET_VERSION) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE `bookmarks` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''",
                    )
                }
            }

        /**
         * Returns the instance.
         * @param context the context.
         * @return the instance.
         */
        public fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room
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
                                    seedDefaultBookmarks(context)
                                }
                            }
                        },
                    ).build()
                    .also { instance = it }
            }
    }
}
