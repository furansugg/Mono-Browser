package com.example.browser.webapps

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.engine.BrowserUrlUtils
import com.example.browser.storage.WebAppEntity
import com.example.ui.theme.MonoTheme
import java.io.File

@Composable
fun WebAppsScreen(
    webApps: List<WebAppEntity>,
    currentTabTitle: String?,
    currentTabUrl: String?,
    onBack: () -> Unit,
    onLaunchWebApp: (WebAppEntity) -> Unit,
    onRepinToHomeScreen: (WebAppEntity) -> Unit,
    onRenameWebApp: (WebAppEntity, String) -> Unit,
    onRemoveWebApp: (WebAppEntity) -> Unit,
    onInstallWebApp: (title: String, url: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var editingApp by remember { mutableStateOf<WebAppEntity?>(null) }
    var showCustomAdd by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                        }
                        Column {
                            Text("Web Apps", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                            Text(
                                text = "${webApps.size} installed in this profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showCustomAdd = true },
                        shape = RoundedCornerShape(corner),
                        modifier = Modifier.testTag("add_custom_webapp_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Text(" Install", color = palette.textPrimary)
                    }
                }
            }

            if (!currentTabUrl.isNullOrBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(corner))
                            .background(palette.bgCard)
                            .border(1.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(corner))
                            .clickable {
                                onInstallWebApp(
                                    currentTabTitle?.takeIf { it.isNotBlank() } ?: BrowserUrlUtils.formatDisplayUrl(currentTabUrl),
                                    currentTabUrl,
                                )
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.AddToHomeScreen, contentDescription = null, tint = MonoTheme.iconTint())
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Install Current Page", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                text = currentTabTitle ?: currentTabUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (webApps.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(corner))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(corner))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.WebAsset, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(32.dp))
                        Text("No Web Apps Installed", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "Install any website from the browser menu or tap Install above to add a home screen shortcut and launch it in app mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            } else {
                items(webApps, key = { it.id }) { app ->
                    val iconBitmap = remember(app.iconPath) {
                        app.iconPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(corner))
                            .background(palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(corner))
                            .clickable { onLaunchWebApp(app) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.bgElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap.asImageBitmap(),
                                    contentDescription = app.title,
                                    modifier = Modifier.size(44.dp),
                                )
                            } else {
                                Text(
                                    text = app.title.firstOrNull()?.uppercase() ?: "W",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = BrowserUrlUtils.formatDisplayUrl(app.url),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(onClick = { onLaunchWebApp(app) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Launch web app", tint = MonoTheme.iconTint())
                        }
                        IconButton(onClick = { onRepinToHomeScreen(app) }) {
                            Icon(Icons.Default.AddToHomeScreen, contentDescription = "Pin to home screen", tint = palette.textSecondary)
                        }
                        IconButton(onClick = { editingApp = app }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename web app", tint = palette.textSecondary)
                        }
                        IconButton(onClick = { onRemoveWebApp(app) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove web app", tint = palette.textSecondary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingApp?.let { target ->
        var titleInput by remember(target) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { editingApp = null },
            containerColor = palette.bgElevated,
            title = { Text("Rename Web App", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Shortcut Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            onRenameWebApp(target, titleInput.trim())
                            editingApp = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingApp = null }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    if (showCustomAdd) {
        InstallWebAppDialog(
            initialTitle = currentTabTitle.orEmpty(),
            initialUrl = currentTabUrl.orEmpty(),
            onDismiss = { showCustomAdd = false },
            onConfirm = { title, url ->
                onInstallWebApp(title, url)
                showCustomAdd = false
            },
        )
    }
}

@Composable
fun InstallWebAppDialog(
    initialTitle: String,
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String) -> Unit,
) {
    val palette = MonoTheme.palette
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
        title = { Text("Install Web App", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Adds a standalone web app shortcut to your home screen and Mono Web Apps library.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("App Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("install_webapp_name_input"),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    singleLine = true,
                    modifier = Modifier.testTag("install_webapp_url_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        onConfirm(title.trim().ifBlank { BrowserUrlUtils.formatDisplayUrl(url) }, url.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.testTag("confirm_install_webapp_button"),
            ) {
                Text("Install & Pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
        },
    )
}
