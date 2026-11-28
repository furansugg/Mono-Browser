package com.example.browser.tabs

import android.graphics.Bitmap
import com.example.browser.storage.SavedTabEntity
import com.example.browser.storage.WorkspaceEntity
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = "default",
    val workspaceId: String,
    val url: String = "",
    val title: String = "New Tab",
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val groupId: String? = null,
    val groupName: String? = null,
    val desktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecureHttps: Boolean = false,
    val favicon: Bitmap? = null,
    val findActiveMatchIndex: Int = 0,
    val findTotalMatches: Int = 0,
    val errorDescription: String? = null,
    val loadDurationMs: Long = 0L,
    val requestCount: Int = 0,
    val articleDetected: Boolean = false,
    val isTranslated: Boolean = false,
    val isTranslating: Boolean = false,
    val translatedLanguage: String? = null,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
) {
    val isHomepage: Boolean get() = url.isBlank()

    fun toSavedEntity(): SavedTabEntity = SavedTabEntity(
        id = id,
        profileId = profileId,
        workspaceId = workspaceId,
        url = url,
        title = title,
        isPinned = isPinned,
        groupId = groupId,
        groupName = groupName,
        desktopMode = desktopMode,
        lastAccessedAt = lastAccessedAt,
        sortOrder = sortOrder,
    )
}

data class ClosedTabRecord(
    val profileId: String = "default",
    val workspaceId: String,
    val url: String,
    val title: String,
    val groupId: String?,
    val groupName: String?,
    val closedAt: Long = System.currentTimeMillis(),
)

object DefaultWorkspaces {
    fun personalIdFor(profileId: String): String =
        if (profileId == "default") "personal" else "${profileId}_personal"

    fun list(profileId: String = "default"): List<WorkspaceEntity> {
        val prefix = if (profileId == "default") "" else "${profileId}_"
        return listOf(
            WorkspaceEntity(id = "${prefix}personal", profileId = profileId, name = "Personal", iconName = "home", sortOrder = 0, isDefault = true),
            WorkspaceEntity(id = "${prefix}work", profileId = profileId, name = "Work", iconName = "work", sortOrder = 1, isDefault = false),
            WorkspaceEntity(id = "${prefix}school", profileId = profileId, name = "School", iconName = "school", sortOrder = 2, isDefault = false),
            WorkspaceEntity(id = "${prefix}research", profileId = profileId, name = "Research", iconName = "science", sortOrder = 3, isDefault = false),
        )
    }
}
