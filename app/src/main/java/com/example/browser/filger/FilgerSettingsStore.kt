package com.example.browser.filger

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.filgerDataStore: DataStore<Preferences> by preferencesDataStore(name = "filger_client_prefs")

class FilgerSettingsStore(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("filger_server_url")
        val API_TOKEN = stringPreferencesKey("filger_api_token")
        val DEFAULT_MOUNT_ID = stringPreferencesKey("filger_default_mount_id")
        val DEFAULT_TARGET_DIR = stringPreferencesKey("filger_default_target_dir")
        val AUTO_PAIR_SUBTITLES = booleanPreferencesKey("filger_auto_pair_subtitles")
        val INCLUDE_COOKIES = booleanPreferencesKey("filger_include_cookies")
        val FILTER_SEGMENTS = booleanPreferencesKey("filger_filter_segments")
        val SHOW_FLOATING_PILL = booleanPreferencesKey("filger_show_floating_pill")
        val INTERCEPT_DOWNLOADS = booleanPreferencesKey("filger_intercept_downloads")
        val CONNECTED_USERNAME = stringPreferencesKey("filger_connected_username")
        val CONNECTED_ROLE = stringPreferencesKey("filger_connected_role")
    }

    val settingsFlow: Flow<FilgerSettings> = context.filgerDataStore.data.map { p ->
        FilgerSettings(
            serverUrl = p[Keys.SERVER_URL].orEmpty(),
            apiToken = p[Keys.API_TOKEN].orEmpty(),
            defaultMountId = p[Keys.DEFAULT_MOUNT_ID].orEmpty(),
            defaultTargetDir = p[Keys.DEFAULT_TARGET_DIR]?.ifBlank { "/" } ?: "/",
            autoPairSubtitles = p[Keys.AUTO_PAIR_SUBTITLES] ?: true,
            includeCookies = p[Keys.INCLUDE_COOKIES] ?: false,
            filterSegments = p[Keys.FILTER_SEGMENTS] ?: true,
            showFloatingPill = p[Keys.SHOW_FLOATING_PILL] ?: true,
            interceptDownloadsToServer = p[Keys.INTERCEPT_DOWNLOADS] ?: true,
            connectedUsername = p[Keys.CONNECTED_USERNAME].orEmpty(),
            connectedRole = p[Keys.CONNECTED_ROLE].orEmpty(),
        )
    }

    suspend fun saveConnection(
        serverUrl: String,
        apiToken: String,
        defaultMountId: String? = null,
        defaultTargetDir: String? = null,
        username: String = "",
        role: String = "",
    ) {
        context.filgerDataStore.edit { p ->
            p[Keys.SERVER_URL] = FilgerUrlNormalizer.normalizeServerUrl(serverUrl)
            p[Keys.API_TOKEN] = apiToken.trim()
            if (defaultMountId != null) {
                p[Keys.DEFAULT_MOUNT_ID] = defaultMountId
            }
            if (defaultTargetDir != null) {
                p[Keys.DEFAULT_TARGET_DIR] = defaultTargetDir.trim().ifBlank { "/" }
            }
            p[Keys.CONNECTED_USERNAME] = username
            p[Keys.CONNECTED_ROLE] = role
        }
    }

    suspend fun setDefaultDestination(mountId: String, targetDir: String) {
        context.filgerDataStore.edit { p ->
            p[Keys.DEFAULT_MOUNT_ID] = mountId
            p[Keys.DEFAULT_TARGET_DIR] = targetDir.trim().ifBlank { "/" }
        }
    }

    suspend fun setAutoPairSubtitles(enabled: Boolean) {
        context.filgerDataStore.edit { it[Keys.AUTO_PAIR_SUBTITLES] = enabled }
    }

    suspend fun setIncludeCookies(enabled: Boolean) {
        context.filgerDataStore.edit { it[Keys.INCLUDE_COOKIES] = enabled }
    }

    suspend fun setFilterSegments(enabled: Boolean) {
        context.filgerDataStore.edit { it[Keys.FILTER_SEGMENTS] = enabled }
    }

    suspend fun setShowFloatingPill(enabled: Boolean) {
        context.filgerDataStore.edit { it[Keys.SHOW_FLOATING_PILL] = enabled }
    }

    suspend fun setInterceptDownloadsToServer(enabled: Boolean) {
        context.filgerDataStore.edit { it[Keys.INTERCEPT_DOWNLOADS] = enabled }
    }

    suspend fun disconnect() {
        context.filgerDataStore.edit { p ->
            p.remove(Keys.SERVER_URL)
            p.remove(Keys.API_TOKEN)
            p.remove(Keys.DEFAULT_MOUNT_ID)
            p[Keys.DEFAULT_TARGET_DIR] = "/"
            p.remove(Keys.CONNECTED_USERNAME)
            p.remove(Keys.CONNECTED_ROLE)
        }
    }
}
