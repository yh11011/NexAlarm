package com.nexalarm.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.ui.components.FolderAutoScheduleDialog
import com.nexalarm.app.ui.components.NewFolderDialog
import com.nexalarm.app.ui.components.NexEmptyState
import com.nexalarm.app.ui.components.NexSectionHeader
import com.nexalarm.app.ui.components.NexToggle
import com.nexalarm.app.ui.components.NexTopBar
import com.nexalarm.app.ui.components.ScheduleGroupIcon
import com.nexalarm.app.ui.components.formatFolderAutoScheduleSummary
import com.nexalarm.app.ui.theme.*
import com.nexalarm.app.util.FeatureFlags
import com.nexalarm.app.util.ScheduleGroupPlanner

@Composable
fun FolderManageScreen(
    folders: List<FolderEntity>,
    alarmCountMap: Map<Long, Int>,
    isPremium: Boolean = false,
    onAddFolder: (String, String, String, Boolean, List<Int>) -> Unit,
    onToggleFolder: (Long) -> Unit,
    onDuplicateFolder: (FolderEntity) -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    showAddDialog: Boolean,
    onAddDialogDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onAddFolderClick: () -> Unit = {},
    onUpdateFolderAutoSchedule: (Long, Boolean, List<Int>, String, List<String>) -> Unit = { _, _, _, _, _ -> },
) {
    val openMenu = LocalMenuAction.current
    val folderPartition = remember(folders) { ScheduleGroupPlanner.partitionFoldersByEnabled(folders) }
    val userFolders = folderPartition.active + folderPartition.inactive
    var folderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var folderForAutoSchedule by remember { mutableStateOf<FolderEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        NexTopBar(title = S.folders, onMenuClick = openMenu)

        if (userFolders.isEmpty()) {
            NexEmptyState(
                title = S.noFoldersYet,
                subtitle = S.tapPlusToAdd,
                modifier = Modifier.weight(1f)
            )
        } else {
            if (!isPremium) {
                NexSectionHeader(
                    title = S.customFolders,
                    trailing = S.folderQuota(userFolders.size, FeatureFlags.FREE_FOLDER_LIMIT),
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (folderPartition.active.isNotEmpty()) {
                    item(key = "header_active") {
                        NexSectionHeader(
                            title = S.statusActive,
                            trailing = folderPartition.active.size.toString(),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    items(folderPartition.active, key = { it.id }) { folder ->
                        val count = alarmCountMap[folder.id] ?: 0
                        FolderListCard(
                            folder = folder,
                            alarmCount = count,
                            onToggle = { onToggleFolder(folder.id) },
                            onAutoSchedule = { folderForAutoSchedule = folder },
                            onDuplicate = { onDuplicateFolder(folder) },
                            onDeleteRequest = { folderToDelete = folder },
                            onClick = { onFolderClick(folder) }
                        )
                    }
                }
                if (folderPartition.inactive.isNotEmpty()) {
                    item(key = "header_inactive") {
                        NexSectionHeader(
                            title = S.statusInactive,
                            trailing = folderPartition.inactive.size.toString(),
                            modifier = Modifier.padding(
                                start = 4.dp,
                                end = 4.dp,
                                top = if (folderPartition.active.isNotEmpty()) 8.dp else 2.dp,
                                bottom = 2.dp,
                            ),
                        )
                    }
                    items(folderPartition.inactive, key = { it.id }) { folder ->
                        val count = alarmCountMap[folder.id] ?: 0
                        FolderListCard(
                            folder = folder,
                            alarmCount = count,
                            onToggle = { onToggleFolder(folder.id) },
                            onAutoSchedule = { folderForAutoSchedule = folder },
                            onDuplicate = { onDuplicateFolder(folder) },
                            onDeleteRequest = { folderToDelete = folder },
                            onClick = { onFolderClick(folder) }
                        )
                    }
                }
            }
        }
    }

    NewFolderDialog(
        visible = showAddDialog,
        onDismiss = onAddDialogDismiss,
        onConfirm = { name, emoji, autoEnabled, autoDays ->
            onAddFolder(name, "#1A73E8", emoji, autoEnabled, autoDays)
            onAddDialogDismiss()
        }
    )

    folderForAutoSchedule?.let { folder ->
        FolderAutoScheduleDialog(
            folder = folder,
            isPremium = isPremium,
            onSave = { enabled, days, mode, dates ->
                onUpdateFolderAutoSchedule(folder.id, enabled, days, mode, dates)
                folderForAutoSchedule = null
            },
            onDismiss = { folderForAutoSchedule = null },
        )
    }

    folderToDelete?.let { folder ->
        val alarmCount = alarmCountMap[folder.id] ?: 0
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    S.deleteFolder,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    S.deleteFolderMessage(folder.name, alarmCount),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(folder)
                        folderToDelete = null
                    }
                ) {
                    Text(S.deleteFolder, color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text(S.cancel, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun FolderListCard(
    folder: FolderEntity,
    alarmCount: Int,
    onToggle: () -> Unit,
    onAutoSchedule: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteRequest: () -> Unit,
    onClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val deleteIcon = LocalThemePack.current.icons.delete

    NexThemedCardBox(
        active = folder.isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            ),
        contentPaddingModifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (folder.isEnabled) AccentDim else DarkCard,
                        RoundedCornerShape(NexCornerRadius.compact)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ScheduleGroupIcon(
                    savedValue = folder.emoji,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (folder.isEnabled) PrimaryBlue else TextTertiary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (folder.isEnabled) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val hasAutoSchedule = folder.hasActiveAutoSchedule
                if (hasAutoSchedule) {
                    Text(
                        text = "${S.alarmCount(alarmCount)} · ${S.folderAutoScheduleBadge(formatFolderAutoScheduleSummary(folder))}",
                        fontSize = 12.sp,
                        color = if (folder.isEnabled) PrimaryBlue else TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = S.alarmCount(alarmCount),
                        fontSize = 13.sp,
                        color = TextTertiary
                    )
                }
            }

            NexToggle(
                checked = folder.isEnabled,
                onCheckedChange = { onToggle() }
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = S.moreActions,
                        tint = TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = DarkCard
                ) {
                    DropdownMenuItem(
                        text = { Text(S.folderAutoSchedule, color = TextPrimary, fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAutoSchedule()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(S.duplicateFolder, color = TextPrimary, fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(S.deleteFolder, color = DangerRed, fontSize = 14.sp) },
                        leadingIcon = {
                            ThemeAssetIcon(
                                asset = deleteIcon,
                                contentDescription = null,
                                tint = DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteRequest()
                        }
                    )
                }
            }
        }
    }
}
