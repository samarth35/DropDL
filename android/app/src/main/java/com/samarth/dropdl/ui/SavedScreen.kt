package com.samarth.dropdl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.data.RecordStatus
import com.samarth.dropdl.ui.components.LiquidGlassCard
import java.util.Locale

enum class SavedFilter(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    IMAGES("GIFs & Photos"),
}

@Composable
fun SavedTab(
    history: List<DownloadRecord>,
    hasMiniPill: Boolean,
    scrollConnection: NestedScrollConnection,
    onOpenRecord: (DownloadRecord) -> Unit,
    onShareRecord: (DownloadRecord) -> Unit,
    onSendToStudio: (DownloadRecord) -> Unit,
    onRetryRecord: (DownloadRecord) -> Unit,
    onClearFailed: () -> Unit,
    onDeleteRecord: (DownloadRecord, Boolean) -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val cs = MaterialTheme.colorScheme
    val contentPad = rememberFloatingScaffoldPadding(hasMiniPill)

    var filter by rememberSaveable { mutableStateOf(SavedFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<DownloadRecord?>(null) }

    val completedCount = remember(history) { history.count { it.status == RecordStatus.COMPLETE } }
    val totalBytes = remember(history) {
        history.filter { it.status == RecordStatus.COMPLETE }.sumOf { it.fileSizeBytes }
    }
    val hasFailed = remember(history) { history.any { it.status != RecordStatus.COMPLETE } }

    val filtered = remember(history, filter, searchQuery) {
        history.filter { record ->
            val matchesFilter = when (filter) {
                SavedFilter.ALL -> true
                SavedFilter.VIDEOS -> record.category == MediaCategory.VIDEO
                SavedFilter.AUDIO -> record.category == MediaCategory.AUDIO
                SavedFilter.IMAGES -> record.category == MediaCategory.GIF || record.category == MediaCategory.IMAGE
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                record.title.contains(q, ignoreCase = true) ||
                (record.fileName?.contains(q, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }

    pendingDelete?.let { target ->
        val hasFile = target.status == RecordStatus.COMPLETE && !target.contentUri.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = cs.surface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("Delete \"${target.title.take(36)}\"?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (hasFile) {
                        "Delete the actual file from your phone storage, or only clear it from this list?"
                    } else {
                        "Remove this entry from history?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val item = target
                        pendingDelete = null
                        onDeleteRecord(item, hasFile)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DropDLError, contentColor = Color.White),
                    shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                ) {
                    Text(if (hasFile) "Delete from phone" else "Remove")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasFile) {
                        TextButton(
                            onClick = {
                                val item = target
                                pendingDelete = null
                                onDeleteRecord(item, false)
                            }
                        ) {
                            Text("List only", color = cs.onSurface)
                        }
                    }
                    TextButton(onClick = { pendingDelete = null }) {
                        Text("Cancel", color = cs.onSurfaceVariant)
                    }
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollConnection),
        contentPadding = contentPad,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Saved Vault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    if (hasFailed) {
                        TextButton(
                            onClick = onClearFailed,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Clear failed", color = cs.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    text = if (history.isEmpty()) {
                        "Downloaded clips, music, GIFs, and Studio edits live here."
                    } else {
                        "$completedCount saved · ${formatBytes(totalBytes)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search saved media", color = cs.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                colors = glassTextFieldColors(),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = cs.onSurfaceVariant) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = cs.onSurfaceVariant)
                        }
                    }
                },
            )
        }

        item {
            PillSelectorRow(
                options = SavedFilter.entries,
                selected = filter,
                labelOf = { it.label },
                onSelect = { filter = it },
            )
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = cs.primary)
                        }
                        Text(
                            text = if (history.isEmpty()) {
                                "Nothing saved yet. Downloaded videos, songs, GIFs, and Studio edits live here."
                            } else {
                                "No items match this filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { record ->
                SavedRecordCard(
                    record = record,
                    onOpen = { onOpenRecord(record) },
                    onShare = { onShareRecord(record) },
                    onStudio = { onSendToStudio(record) },
                    onRetry = { onRetryRecord(record) },
                    onDeleteClick = { pendingDelete = record },
                )
            }
        }
    }
}

@Composable
private fun SavedRecordCard(
    record: DownloadRecord,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onStudio: () -> Unit,
    onRetry: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentTint = if (record.status == RecordStatus.ERROR) DropDLError else null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!record.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = record.thumbnailUrl,
                        contentDescription = record.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 78.dp, height = 52.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 78.dp, height = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when (record.category) {
                                MediaCategory.AUDIO -> Icons.Rounded.AudioFile
                                MediaCategory.GIF -> Icons.Rounded.Gif
                                MediaCategory.IMAGE -> Icons.Rounded.Image
                                MediaCategory.VIDEO -> Icons.Rounded.Movie
                            },
                            contentDescription = null,
                            tint = cs.primary,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = when (record.status) {
                        RecordStatus.COMPLETE -> buildString {
                            append(record.category.label)
                            if (record.fileSizeBytes > 0L) {
                                append(" · ")
                                append(formatBytes(record.fileSizeBytes))
                            }
                            append(" · ")
                            append(record.category.folderLabel)
                        }
                        RecordStatus.CANCELLED -> "Cancelled"
                        RecordStatus.ERROR -> record.error ?: "Failed"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (record.status == RecordStatus.ERROR) DropDLError else cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (record.status == RecordStatus.COMPLETE && !record.contentUri.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Open", color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onShare, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Share", color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onStudio, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Studio", color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else if (record.url.startsWith("http", ignoreCase = true)) {
                    TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Retry", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = DropDLError,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
