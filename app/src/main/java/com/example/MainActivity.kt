package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.engine.SiteCapability
import com.example.browser.ui.BrowserViewModel
import com.example.browser.ui.MonoBrowserRoot
import com.example.ui.theme.MonoBrowserTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val pendingFilePicker by viewModel.pendingFilePickerMimeTypes.collectAsStateWithLifecycle()
            val context = LocalContext.current
            var pendingAvatarProfileId by remember { mutableStateOf<String?>(null) }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                viewModel.onFilePickerResult(if (uris.isEmpty()) null else uris.toTypedArray())
            }

            LaunchedEffect(pendingFilePicker) {
                val mimes = pendingFilePicker
                if (mimes != null) {
                    filePickerLauncher.launch(mimes)
                }
            }

            val runtimePermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { grants ->
                val allGranted = grants.values.all { it }
                viewModel.resolvePendingSitePermission(allow = allGranted, rememberChoice = true)
            }

            val exportBookmarksLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/html"),
            ) { uri ->
                if (uri != null) viewModel.exportBookmarksToUri(uri)
            }

            val importBookmarksLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) viewModel.importBookmarksFromUri(uri)
            }

            val wallpaperPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                if (uri != null) viewModel.saveWallpaperFromUri(uri)
            }

            val avatarPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                val targetId = pendingAvatarProfileId
                pendingAvatarProfileId = null
                if (uri != null && targetId != null) {
                    viewModel.saveProfileAvatarFromUri(targetId, uri)
                }
            }

            val exportThemesLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) viewModel.exportThemesToUri(uri)
            }

            val importThemesLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) viewModel.importThemesFromUri(uri)
            }

            MonoBrowserTheme(
                themeMode = prefs.themeMode,
                activeTheme = prefs.activeThemeDefinition,
                uiConfig = prefs.uiConfig,
            ) {
                MonoBrowserRoot(
                    viewModel = viewModel,
                    onRequestPermissionAndResolve = { req ->
                        val androidPerms = req.permissions.map { cap ->
                            when (cap) {
                                SiteCapability.CAMERA -> Manifest.permission.CAMERA
                                SiteCapability.MICROPHONE -> Manifest.permission.RECORD_AUDIO
                                SiteCapability.LOCATION -> Manifest.permission.ACCESS_FINE_LOCATION
                            }
                        }
                        val missing = androidPerms.filter { perm ->
                            ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
                        }
                        if (missing.isEmpty()) {
                            viewModel.resolvePendingSitePermission(allow = true, rememberChoice = true)
                        } else {
                            runtimePermLauncher.launch(missing.toTypedArray())
                        }
                    },
                    onImportBookmarksHtml = {
                        importBookmarksLauncher.launch(arrayOf("text/html", "text/plain"))
                    },
                    onExportBookmarksHtml = {
                        exportBookmarksLauncher.launch("mono_bookmarks.html")
                    },
                    onPickWallpaperImage = {
                        wallpaperPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickProfileAvatarImage = { profileId ->
                        pendingAvatarProfileId = profileId
                        avatarPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onExportThemesJson = {
                        exportThemesLauncher.launch("mono_themes.json")
                    },
                    onImportThemesJson = {
                        importThemesLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.handleAutoWipeOnExit()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }
}
