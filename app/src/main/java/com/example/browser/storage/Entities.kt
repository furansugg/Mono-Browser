package com.example.browser.storage

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["url"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val folder: String = "Bookmarks",
    val isShortcut: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "history",
    indices = [Index(value = ["url"], unique = true), Index(value = ["visitedAt"])]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
    val visitCount: Int = 1,
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val localPath: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = DownloadStatus.QUEUED.name,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val supportsRange: Boolean = false,
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconName: String = "layers",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
)

@Entity(
    tableName = "saved_tabs",
    indices = [Index(value = ["workspaceId"])]
)
data class SavedTabEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val url: String,
    val title: String,
    val isPinned: Boolean = false,
    val groupId: String? = null,
    val groupName: String? = null,
    val desktopMode: Boolean = false,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
)

enum class PermissionState {
    ASK,
    ALLOW,
    BLOCK,
}

@Entity(tableName = "site_permissions")
data class SitePermissionEntity(
    @PrimaryKey val host: String,
    val adBlockEnabled: Boolean = true,
    val thirdPartyCookiesAllowed: Boolean = false,
    val allowJavaScript: Boolean = true,
    val camera: String = PermissionState.ASK.name,
    val microphone: String = PermissionState.ASK.name,
    val location: String = PermissionState.ASK.name,
    val notifications: String = PermissionState.ASK.name,
    val downloads: String = PermissionState.ALLOW.name,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "workspace_rules")
data class WorkspaceRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domainPattern: String,
    val workspaceId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "filter_subscriptions")
data class FilterSubscriptionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val category: String,
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val ruleCount: Int = 0,
    val lastUpdatedAt: Long = 0L,
)

@Entity(tableName = "custom_filter_rules")
data class CustomFilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleText: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "adblock_stats")
data class AdBlockStatsEntity(
    @PrimaryKey val id: Int = 1,
    val adsBlocked: Long = 0L,
    val trackersBlocked: Long = 0L,
    val lastFilterUpdateAt: Long = 0L,
)
