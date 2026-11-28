package com.example.browser.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BrowserProfileEntity::class,
        WebAppEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        WorkspaceEntity::class,
        SavedTabEntity::class,
        SitePermissionEntity::class,
        WorkspaceRuleEntity::class,
        FilterSubscriptionEntity::class,
        CustomFilterRuleEntity::class,
        AdBlockStatsEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class MonoDatabase : RoomDatabase() {
    abstract fun browserProfileDao(): BrowserProfileDao
    abstract fun webAppDao(): WebAppDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun savedTabDao(): SavedTabDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun workspaceRuleDao(): WorkspaceRuleDao
    abstract fun adBlockDao(): AdBlockDao

    companion object {
        @Volatile
        private var INSTANCE: MonoDatabase? = null

        fun getInstance(context: Context): MonoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonoDatabase::class.java,
                    "mono_browser.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
