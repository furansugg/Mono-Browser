package com.example.browser.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserProfileDao {
    @Query("SELECT * FROM browser_profiles ORDER BY isDefault DESC, createdAt ASC")
    fun observeAll(): Flow<List<BrowserProfileEntity>>

    @Query("SELECT * FROM browser_profiles ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAll(): List<BrowserProfileEntity>

    @Query("SELECT * FROM browser_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BrowserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: BrowserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(profile: BrowserProfileEntity)

    @Query("DELETE FROM browser_profiles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WebAppDao {
    @Query("SELECT * FROM web_apps WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeByProfile(profileId: String): Flow<List<WebAppEntity>>

    @Query("SELECT * FROM web_apps ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WebAppEntity>>

    @Query("SELECT * FROM web_apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WebAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(webApp: WebAppEntity)

    @Query("DELETE FROM web_apps WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM web_apps WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeAll(profileId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId AND isShortcut = 1 ORDER BY createdAt ASC")
    fun observeShortcuts(profileId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId AND url = :url LIMIT 1")
    suspend fun findByUrl(profileId: String, url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId AND url = :url")
    suspend fun deleteByUrl(profileId: String, url: String)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: String)

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') ORDER BY createdAt DESC LIMIT 8")
    suspend fun search(profileId: String, query: String): List<BookmarkEntity>
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY visitedAt DESC")
    fun observeAll(profileId: String): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT :limit")
    fun observeRecent(profileId: String, limit: Int = 6): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE profileId = :profileId AND url = :url LIMIT 1")
    suspend fun findByUrl(profileId: String, url: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun clearByProfile(profileId: String)

    @Query("DELETE FROM history")
    suspend fun clearAll()

    @Query("SELECT * FROM history WHERE profileId = :profileId AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') ORDER BY visitedAt DESC LIMIT 8")
    suspend fun search(profileId: String, query: String): List<HistoryEntity>
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinished()
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces WHERE profileId = :profileId ORDER BY sortOrder ASC")
    fun observeAll(profileId: String): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE profileId = :profileId ORDER BY sortOrder ASC")
    suspend fun getAll(profileId: String): List<WorkspaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(workspace: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(workspaces: List<WorkspaceEntity>)

    @Query("DELETE FROM workspaces WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM workspaces WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: String)
}

@Dao
interface SavedTabDao {
    @Query("SELECT * FROM saved_tabs WHERE profileId = :profileId ORDER BY isPinned DESC, sortOrder ASC, lastAccessedAt DESC")
    fun observeAll(profileId: String): Flow<List<SavedTabEntity>>

    @Query("SELECT * FROM saved_tabs WHERE profileId = :profileId ORDER BY isPinned DESC, sortOrder ASC, lastAccessedAt DESC")
    suspend fun getAll(profileId: String): List<SavedTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tab: SavedTabEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tabs: List<SavedTabEntity>)

    @Query("DELETE FROM saved_tabs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM saved_tabs WHERE workspaceId = :workspaceId")
    suspend fun deleteByWorkspace(workspaceId: String)

    @Query("DELETE FROM saved_tabs WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: String)

    @Query("DELETE FROM saved_tabs")
    suspend fun clearAll()
}

@Dao
interface SitePermissionDao {
    @Query("SELECT * FROM site_permissions WHERE profileId = :profileId ORDER BY host ASC")
    fun observeAll(profileId: String): Flow<List<SitePermissionEntity>>

    @Query("SELECT * FROM site_permissions WHERE profileId = :profileId")
    suspend fun getAll(profileId: String): List<SitePermissionEntity>

    @Query("SELECT * FROM site_permissions WHERE profileId = :profileId AND host = :host LIMIT 1")
    suspend fun getByHost(profileId: String, host: String): SitePermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(permission: SitePermissionEntity)

    @Query("DELETE FROM site_permissions WHERE profileId = :profileId AND host = :host")
    suspend fun deleteByHost(profileId: String, host: String)

    @Query("DELETE FROM site_permissions WHERE profileId = :profileId")
    suspend fun clearByProfile(profileId: String)

    @Query("DELETE FROM site_permissions")
    suspend fun clearAll()
}

@Dao
interface WorkspaceRuleDao {
    @Query("SELECT * FROM workspace_rules WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeAll(profileId: String): Flow<List<WorkspaceRuleEntity>>

    @Query("SELECT * FROM workspace_rules WHERE profileId = :profileId")
    suspend fun getAll(profileId: String): List<WorkspaceRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: WorkspaceRuleEntity)

    @Query("DELETE FROM workspace_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workspace_rules WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: String)
}

@Dao
interface AdBlockDao {
    @Query("SELECT * FROM filter_subscriptions ORDER BY isBuiltIn DESC, name ASC")
    fun observeSubscriptions(): Flow<List<FilterSubscriptionEntity>>

    @Query("SELECT * FROM filter_subscriptions")
    suspend fun getSubscriptions(): List<FilterSubscriptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(subscription: FilterSubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSubscriptionsIgnore(subscriptions: List<FilterSubscriptionEntity>)

    @Query("DELETE FROM filter_subscriptions WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomSubscription(id: String)

    @Query("DELETE FROM filter_subscriptions WHERE isBuiltIn = 0")
    suspend fun deleteAllCustomSubscriptions()

    @Query("SELECT * FROM custom_filter_rules ORDER BY createdAt DESC")
    fun observeCustomRules(): Flow<List<CustomFilterRuleEntity>>

    @Query("SELECT * FROM custom_filter_rules WHERE isEnabled = 1")
    suspend fun getEnabledCustomRules(): List<CustomFilterRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRule(rule: CustomFilterRuleEntity)

    @Update
    suspend fun updateCustomRule(rule: CustomFilterRuleEntity)

    @Query("DELETE FROM custom_filter_rules WHERE id = :id")
    suspend fun deleteCustomRule(id: Long)

    @Query("DELETE FROM custom_filter_rules")
    suspend fun clearCustomRules()

    @Query("SELECT * FROM adblock_stats WHERE id = 1")
    fun observeStats(): Flow<AdBlockStatsEntity?>

    @Query("SELECT * FROM adblock_stats WHERE id = 1")
    suspend fun getStats(): AdBlockStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(stats: AdBlockStatsEntity)
}
