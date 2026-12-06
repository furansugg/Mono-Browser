package com.example

import android.app.Application
import com.example.browser.adblock.AdBlockEngine
import com.example.browser.downloads.MonoDownloadManager
import com.example.browser.filger.FilgerApiClient
import com.example.browser.filger.FilgerSettingsStore
import com.example.browser.storage.MonoDatabase
import com.example.browser.storage.MonoPreferences

class MonoBrowserApp : Application() {
    val database: MonoDatabase by lazy { MonoDatabase.getInstance(this) }
    val preferences: MonoPreferences by lazy { MonoPreferences(this) }
    val adBlockEngine: AdBlockEngine by lazy { AdBlockEngine(this, database.adBlockDao()) }
    val downloadManager: MonoDownloadManager by lazy { MonoDownloadManager(this, database.downloadDao()) }
    val filgerSettingsStore: FilgerSettingsStore by lazy { FilgerSettingsStore(this) }
    val filgerApiClient: FilgerApiClient by lazy { FilgerApiClient() }
}
