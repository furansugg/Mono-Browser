package com.example.browser.profiles

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.storage.BrowserProfileEntity
import com.example.browser.storage.SearchEnginePreset
import com.example.ui.theme.MonoTheme
import java.io.File

private val AVATAR_SYMBOLS = listOf("M", "B", "S", "W", "★", "⚡", "◈", "☀", "☕", "✦")

@Composable
fun ProfilesScreen(
    profiles: List<BrowserProfileEntity>,
    activeProfileId: String,
    activeSearchEngineName: String,
    activeThemeName: String,
    onBack: () -> Unit,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, avatarSymbol: String, initialSearchEngineId: String) -> Unit,
    onUpdateProfile: (profileId: String, name: String, avatarSymbol: String, clearAvatarImage: Boolean) -> Unit,
    onDeleteProfile: (BrowserProfileEntity) -> Unit,
    onPickAvatarImage: (profileId: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    val corner = MonoTheme.uiConfig.effectiveCornerDp
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<BrowserProfileEntity?>(null) }
    var deletingProfile by remember { mutableStateOf<BrowserProfileEntity?>(null) }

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
                            Text("Browser Profiles", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                            Text(
                                text = "Isolated cookies, history, bookmarks, search & themes",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        shape = RoundedCornerShape(corner),
                        modifier = Modifier.testTag("create_profile_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" New")
                    }
                }
            }

            items(profiles, key = { it.id }) { profile ->
                val isActive = profile.id == activeProfileId
                val avatarBmp = remember(profile.avatarImagePath) {
                    profile.avatarImagePath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(corner))
                        .background(if (isActive) palette.bgElevated else palette.bgCard)
                        .border(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) palette.accent else palette.border,
                            shape = RoundedCornerShape(corner),
                        )
                        .clickable { onSwitchProfile(profile.id) }
                        .padding(14.dp)
                        .testTag("profile_card_${profile.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (isActive) palette.accent else palette.bgSecondary)
                            .border(1.dp, palette.border, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp.asImageBitmap(),
                                contentDescription = profile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = profile.avatarSymbol.ifBlank { profile.name.firstOrNull()?.uppercase() ?: "M" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isActive) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isActive) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onAccent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.accent)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isActive) {
                                "Search: $activeSearchEngineName · Theme: $activeThemeName"
                            } else {
                                "Tap to switch to isolated environment"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(onClick = { editingProfile = profile }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = palette.textSecondary)
                    }
                    if (!profile.isDefault) {
                        IconButton(onClick = { deletingProfile = profile }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete profile", tint = palette.textSecondary)
                        }
                    } else if (isActive) {
                        Icon(Icons.Default.Check, contentDescription = "Active", tint = palette.accent)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var symbol by remember { mutableStateOf("B") }
        var selectedEngine by remember { mutableStateOf(SearchEnginePreset.DUCKDUCKGO) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Create Browser Profile", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            val first = it.trim().firstOrNull()?.uppercaseChar()?.toString()
                            if (first != null && symbol in listOf("M", "B", "S", "W")) {
                                symbol = first
                            }
                        },
                        label = { Text("Profile Name (e.g. Billy Profile)") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_profile_name_input"),
                    )
                    Text("Avatar Symbol", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AVATAR_SYMBOLS.forEach { s ->
                            val picked = symbol == s
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) palette.accent else palette.bgCard)
                                    .border(1.dp, palette.border, CircleShape)
                                    .clickable { symbol = s },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(s, color = if (picked) palette.onAccent else palette.textPrimary)
                            }
                        }
                    }

                    Text("Default Search Engine", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SearchEnginePreset.entries.filter { it != SearchEnginePreset.CUSTOM }.forEach { preset ->
                            val picked = selectedEngine == preset
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) palette.accent else palette.bgCard)
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .clickable { selectedEngine = preset }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (picked) palette.onAccent else palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateProfile(name.trim(), symbol, selectedEngine.id)
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.testTag("confirm_create_profile_button"),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    editingProfile?.let { target ->
        var name by remember(target) { mutableStateOf(target.name) }
        var symbol by remember(target) { mutableStateOf(target.avatarSymbol) }
        var clearImage by remember(target) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = palette.bgElevated,
            title = { Text("Edit Profile", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                    )
                    Text("Avatar Symbol", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AVATAR_SYMBOLS.forEach { s ->
                            val picked = symbol == s
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) palette.accent else palette.bgCard)
                                    .border(1.dp, palette.border, CircleShape)
                                    .clickable { symbol = s },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(s, color = if (picked) palette.onAccent else palette.textPrimary)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onPickAvatarImage(target.id)
                            editingProfile = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                        Text(" Choose Custom Picture", color = palette.textPrimary)
                    }
                    if (!target.avatarImagePath.isNullOrBlank() && !clearImage) {
                        TextButton(
                            onClick = { clearImage = true },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Remove Custom Picture", color = palette.textSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateProfile(target.id, name.trim(), symbol, clearImage)
                            editingProfile = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }

    deletingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            containerColor = palette.bgElevated,
            title = { Text("Delete Profile?", color = palette.textPrimary) },
            text = {
                Text(
                    text = "Delete \"${target.name}\" and permanently erase its isolated bookmarks, history, cookies, tabs, and theme settings?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target)
                        deletingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Delete Profile") }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}
