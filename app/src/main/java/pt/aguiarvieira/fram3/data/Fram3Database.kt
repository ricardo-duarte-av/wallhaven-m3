package pt.aguiarvieira.fram3.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Holds what the user can't get back: a new version needs a migration, never a fresh start. */
@Database(
    entities = [
        Favorite::class,
        RecentSearch::class,
        SavedSearch::class,
        Viewed::class,
        StoredResults::class,
        StoredSubscription::class,
        NewWallpaper::class,
        BlockedUser::class,
        HiddenWallpaper::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class Fram3Database : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
    abstract fun searches(): SearchDao
    abstract fun history(): HistoryDao
    abstract fun lastResults(): LastResultsDao
    abstract fun subscriptions(): SubscriptionDao
    abstract fun blocks(): BlockDao

    companion object {
        private val addSearches = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recent_searches` " +
                        "(`words` TEXT NOT NULL COLLATE NOCASE, `usedAt` INTEGER NOT NULL, PRIMARY KEY(`words`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saved_searches` " +
                        "(`params` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`params`))",
                )
            }
        }

        private val addHistory = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `history` " +
                        "(`id` TEXT NOT NULL, `wallpaper` TEXT NOT NULL, `viewedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }

        private val addLastResults = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `last_results` (`feed` TEXT NOT NULL, `search` TEXT NOT NULL, " +
                        "`wallpapers` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`feed`))",
                )
            }
        }

        private val addSubscriptions = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `subscriptions` (`id` TEXT NOT NULL, `subscription` TEXT NOT NULL, " +
                        "`addedAt` INTEGER NOT NULL, `known` TEXT, `withKey` INTEGER NOT NULL, " +
                        "`gone` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `new_wallpapers` (`subscription` TEXT NOT NULL, `id` TEXT NOT NULL, " +
                        "`wallpaper` TEXT NOT NULL, `foundAt` INTEGER NOT NULL, `position` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`subscription`, `id`))",
                )
            }
        }

        private val addBlocks = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `blocked_users` (`username` TEXT NOT NULL COLLATE NOCASE, " +
                        "`avatarUrl` TEXT, `blockedAt` INTEGER NOT NULL, `checkedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`username`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hidden_wallpapers` (`id` TEXT NOT NULL, `uploader` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`, `uploader`))",
                )
            }
        }

        fun open(context: Context): Fram3Database =
            Room.databaseBuilder(context.applicationContext, Fram3Database::class.java, "fram3.db")
                .addMigrations(addSearches, addHistory, addLastResults, addSubscriptions, addBlocks)
                .build()
    }
}
