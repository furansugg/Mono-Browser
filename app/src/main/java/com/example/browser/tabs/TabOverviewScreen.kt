package com.example.browser.tabs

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.browser.storage.WorkspaceEntity
import com.example.ui.theme.MonoTheme

@Composable
fun TabOverviewScreen(
    workspaces: List<WorkspaceEntity>,
    activeWorkspaceId: String,
    tabs: List<BrowserTab>,
    activeTabId: String?,
    closedTabs: List<ClosedTabRecord>,
    onBack: () -> Unit,
    onSelectWorkspace: (String) -> Unit,
    onCreateWorkspace: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: (workspaceId: String, privateOnly: Boolean) -> Unit,
    onRestoreClosedTab: () -> Unit,
    onTogglePinTab: (String) -> Unit,
    onAssignGroup: (String, String?) -> Unit,
    onNewTab: (isPrivate: Boolean) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = MonoTheme.palette
    var showPrivateOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewWorkspaceDialog by remember { mutableStateOf(false) }
    var groupEditTab by remember { mutableStateOf<BrowserTab?>(null) }

    val filteredTabs = remember(tabs, activeWorkspaceId, showPrivateOnly, searchQuery) {
        tabs.filter { tab ->
            tab.workspaceId == activeWorkspaceId &&
                tab.isPrivate == showPrivateOnly &&
                (searchQuery.isBlank() ||
                    tab.title.contains(searchQuery, ignoreCase = true) ||
                    tab.url.contains(searchQuery, ignoreCase = true) ||
                    (tab.groupName?.contains(searchQuery, ignoreCase = true) == true))
        }.sortedWith(compareByDescending<BrowserTab> { it.isPinned }.thenBy { it.sortOrder })
    }

    Scaffold(
        containerColor = palette.bgPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNewTab(showPrivateOnly) },
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                modifier = Modifier.testTag("tab_overview_new_tab_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Tab")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to browser",
                            tint = palette.textPrimary,
                        )
                    }
                    Text(
                        text = "Tabs",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (closedTabs.isNotEmpty() && !showPrivateOnly) {
                        IconButton(
                            onClick = onRestoreClosedTab,
                            modifier = Modifier.testTag("restore_closed_tab_button"),
                        ) {
                            Icon(
                                Icons.Default.Restore,
                                contentDescription = "Restore recently closed tab",
                                tint = palette.textPrimary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { onCloseAllTabs(activeWorkspaceId, showPrivateOnly) },
                        modifier = Modifier.testTag("close_all_tabs_button"),
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Close all tabs",
                            tint = palette.textSecondary,
                        )
                    }
                }
            }

            // Workspaces Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                workspaces.forEach { ws ->
                    val selected = ws.id == activeWorkspaceId
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.accent else palette.bgCard)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .clickable { onSelectWorkspace(ws.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = if (selected) palette.onAccent else palette.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = ws.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) palette.onAccent else palette.textPrimary,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgSecondary)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable { showNewWorkspaceDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "+ Workspace",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Normal vs Private Toggle + Tab Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgCard)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .padding(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (!showPrivateOnly) palette.bgElevated else palette.bgCard)
                            .clickable { showPrivateOnly = false }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Normal",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!showPrivateOnly) palette.textPrimary else palette.textSecondary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (showPrivateOnly) palette.privateSurface else palette.bgCard)
                            .clickable { showPrivateOnly = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = if (showPrivateOnly) palette.textPrimary else palette.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Private",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showPrivateOnly) palette.textPrimary else palette.textSecondary,
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tabs", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = palette.border)

            if (filteredTabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (showPrivateOnly) Icons.Default.VisibilityOff else Icons.Default.Folder,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (showPrivateOnly) "No Private Tabs Open" else "No Matching Tabs",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap + to open a new ${if (showPrivateOnly) "private " else ""}tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredTabs, key = { it.id }) { tab ->
                        TabGridCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePinTab(tab.id) },
                            onEditGroup = { groupEditTab = tab },
                        )
                    }
                }
            }
        }
    }

    if (showNewWorkspaceDialog) {
        var wsName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewWorkspaceDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("New Workspace", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = wsName,
                    onValueChange = { wsName = it },
                    label = { Text("Workspace name (e.g. Finance)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (wsName.isNotBlank()) {
                            onCreateWorkspace(wsName)
                            showNewWorkspaceDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewWorkspaceDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }

    groupEditTab?.let { target ->
        var groupInput by remember(target.id) { mutableStateOf(target.groupName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { groupEditTab = null },
            containerColor = palette.bgElevated,
            title = { Text("Assign Tab Group", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = groupInput,
                    onValueChange = { groupInput = it },
                    label = { Text("Group name (leave blank to ungroup)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAssignGroup(target.id, groupInput)
                        groupEditTab = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { groupEditTab = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun TabGridCard(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onEditGroup: () -> Unit,
) {
    val palette = MonoTheme.palette
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (tab.isPrivate) palette.privateSurface else palette.bgCard)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) palette.accent else palette.border,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (tab.favicon != null) {
                    Image(
                        bitmap = tab.favicon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.bgElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.title.firstOrNull()?.uppercase() ?: "M",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                        )
                    }
                }
                if (tab.isPinned) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Tab options",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { menuExpanded = true },
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = palette.bgElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (tab.isPinned) "Unpin Tab" else "Pin Tab", color = palette.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Assign Group", color = palette.textPrimary) },
                            onClick = {
                                menuExpanded = false
                                onEditGroup()
                            },
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close ${tab.title}",
                    tint = palette.textSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onClose),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (tab.groupName != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.bgElevated)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = tab.groupName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = tab.title.ifBlank { "Mono Home" },
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (tab.url.isBlank()) "mono://home" else BrowserUrlUtils.formatDisplayUrl(tab.url),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
