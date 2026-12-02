package com.samarth.dropdl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.RecordStatus
import com.samarth.dropdl.service.ActiveDownload
import com.samarth.dropdl.service.DownloadUiState
import com.samarth.dropdl.service.MediaPreview
import com.samarth.dropdl.util.AudioFormat
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadMode
import com.samarth.dropdl.util.UrlExtractor
import com.samarth.dropdl.util.VideoQuality
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DropDLScreen(
    uiState: DownloadUiState,
    urlText: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onPreviewClick: (String) -> Unit,
    onStartDownload: (DownloadConfig) -> Unit,
    onCancelDownload: () -> Unit,
    onUpdateEngine: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenRecord: (DownloadRecord) -> Unit,
    onShareRecord: (DownloadRecord) -> Unit,
    onDeleteRecord: (DownloadRecord) -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(DownloadMode.VIDEO) }
    var quality by rememberSaveable { mutableStateOf(VideoQuality.BEST) }
    var audioFormat by rememberSaveable { mutableStateOf(AudioFormat.MP3) }
    var includeSubtitles by rememberSaveable { mutableStateOf(false) }
    var trimEnabled by rememberSaveable { mutableStateOf(false) }
    var startTime by rememberSaveable { mutableStateOf("") }
    var endTime by rememberSaveable { mutableStateOf("") }
    var showMoreOptions by rememberSaveable { mutableStateOf(false) }
    var localValidationError by rememberSaveable { mutableStateOf<String?>(null) }

    val extractedUrl = UrlExtractor.extractFirstUrl(urlText)

    fun submitDownload() {
        val cleanUrl = UrlExtractor.extractFirstUrl(urlText)
        if (cleanUrl == null) {
            localValidationError = "Paste a valid video link first."
            return
        }
        localValidationError = null
        onStartDownload(
            DownloadConfig(
                url = cleanUrl,
                mode = mode,
                quality = quality,
                audioFormat = audioFormat,
                includeSubtitles = includeSubtitles,
                trimEnabled = trimEnabled,
                startTimeInput = startTime,
                endTimeInput = endTime
            )
        )
    }

    Scaffold(
        containerColor = DropDLBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DropDLBg,
                    titleContentColor = DropDLNavy
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DropDLCoral),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "DropDL",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (uiState.engineReady) {
                                    "On-device • Ready"
                                } else {
                                    "Engine error"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DropDLMuted
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onUpdateEngine,
                        enabled = uiState.engineReady && !uiState.isUpdatingEngine
                    ) {
                        if (uiState.isUpdatingEngine) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdateAlt,
                                contentDescription = "Update yt-dlp",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Update")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.engineInitError.isNullOrBlank()) {
                item {
                    NoticeBanner(
                        text = uiState.engineInitError,
                        isError = true,
                        onDismiss = null
                    )
                }
            }

            if (!uiState.statusBanner.isNullOrBlank()) {
                item {
                    NoticeBanner(
                        text = uiState.statusBanner,
                        isError = uiState.statusBanner.contains("fail", ignoreCase = true) ||
                            uiState.statusBanner.contains("error", ignoreCase = true) ||
                            uiState.statusBanner.contains("valid", ignoreCase = true),
                        onDismiss = onDismissBanner
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = DropDLSurface),
                    border = BorderStroke(1.dp, DropDLBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Paste a video link or Share directly to DropDL",
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = urlText,
                            onValueChange = {
                                localValidationError = null
                                onUrlChange(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("https://youtu.be/...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    extractedUrl?.let(onPreviewClick)
                                }
                            ),
                            trailingIcon = {
                                if (urlText.isNotEmpty()) {
                                    IconButton(onClick = { onUrlChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear link")
                                    }
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    localValidationError = null
                                    onPasteClick()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Paste Link")
                            }

                            OutlinedButton(
                                onClick = {
                                    val clean = UrlExtractor.extractFirstUrl(urlText)
                                    if (clean == null) {
                                        localValidationError = "Paste a valid video link first."
                                    } else {
                                        localValidationError = null
                                        onPreviewClick(clean)
                                    }
                                },
                                enabled = !uiState.isFetchingPreview && uiState.engineReady,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (uiState.isFetchingPreview) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(if (uiState.isFetchingPreview) "Loading..." else "Check Link")
                            }
                        }

                        if (!localValidationError.isNullOrBlank()) {
                            Text(
                                text = localValidationError!!,
                                color = DropDLError,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (!uiState.previewError.isNullOrBlank()) {
                            Text(
                                text = uiState.previewError,
                                color = DropDLError,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        uiState.preview?.let { preview ->
                            PreviewCard(preview)
                        }

                        Text(
                            text = "What do you want to save?",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModeButton(
                                title = "Video",
                                subtitle = "MP4 for Gallery",
                                selected = mode == DownloadMode.VIDEO,
                                icon = {
                                    Icon(Icons.Rounded.Movie, contentDescription = null)
                                },
                                modifier = Modifier.weight(1f),
                                onClick = { mode = DownloadMode.VIDEO }
                            )
                            ModeButton(
                                title = "Audio",
                                subtitle = "${audioFormat.label} for Music",
                                selected = mode == DownloadMode.AUDIO,
                                icon = {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                },
                                modifier = Modifier.weight(1f),
                                onClick = { mode = DownloadMode.AUDIO }
                            )
                        }

                        AnimatedVisibility(visible = mode == DownloadMode.VIDEO) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Video quality",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        VideoQuality.BEST,
                                        VideoQuality.P1080,
                                        VideoQuality.P720,
                                        VideoQuality.P480
                                    ).forEach { option ->
                                        FilterChip(
                                            selected = quality == option,
                                            onClick = { quality = option },
                                            label = { Text(option.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DropDLNavy,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { showMoreOptions = !showMoreOptions },
                            shape = RoundedCornerShape(12.dp),
                            color = DropDLBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "More options (trim clip, subtitles, audio format)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = if (showMoreOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = DropDLMuted
                                )
                            }
                        }

                        AnimatedVisibility(visible = showMoreOptions) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (mode == DownloadMode.AUDIO) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Audio format:", style = MaterialTheme.typography.bodyMedium)
                                        AudioFormat.entries.forEach { fmt ->
                                            FilterChip(
                                                selected = audioFormat == fmt,
                                                onClick = { audioFormat = fmt },
                                                label = { Text(fmt.label) }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("English subtitles", style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "Saved to Downloads/DropDL if available",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Switch(
                                        checked = includeSubtitles,
                                        onCheckedChange = { includeSubtitles = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Download a specific part", style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            "Example: 00:30 to 01:15",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    Switch(
                                        checked = trimEnabled,
                                        onCheckedChange = { trimEnabled = it }
                                    )
                                }

                                AnimatedVisibility(visible = trimEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = startTime,
                                            onValueChange = { startTime = it },
                                            label = { Text("Start (00:00)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        OutlinedTextField(
                                            value = endTime,
                                            onValueChange = { endTime = it },
                                            label = { Text("End (00:30)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.activeDownload == null) {
                            Button(
                                onClick = ::submitDownload,
                                enabled = uiState.engineReady && urlText.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DropDLCoral,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (mode == DownloadMode.AUDIO) "Save Audio" else "Save Video",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            uiState.activeDownload?.let { active ->
                item {
                    ActiveDownloadCard(
                        active = active,
                        onCancel = onCancelDownload
                    )
                }
            }

            item {
                Text(
                    text = "Saved on this phone",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (uiState.history.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DropDLSurface),
                        border = BorderStroke(1.dp, DropDLBorder)
                    ) {
                        Text(
                            text = "Your downloaded videos and songs will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(uiState.history, key = { it.id }) { record ->
                    HistoryRecordCard(
                        record = record,
                        onOpen = { onOpenRecord(record) },
                        onShare = { onShareRecord(record) },
                        onDelete = { onDeleteRecord(record) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBanner(
    text: String,
    isError: Boolean,
    onDismiss: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isError) DropDLErrorSoft else DropDLSuccessSoft,
        border = BorderStroke(1.dp, if (isError) DropDLError.copy(alpha = 0.25f) else DropDLSuccess.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isError) DropDLError else DropDLSuccess
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) DropDLError else DropDLSuccess,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = if (isError) DropDLError else DropDLSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewCard(preview: MediaPreview) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DropDLBg,
        border = BorderStroke(1.dp, DropDLBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!preview.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = preview.thumbnailUrl,
                    contentDescription = preview.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 92.dp, height = 60.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(preview.uploader, preview.durationText.takeIf { it.isNotBlank() })
                    .joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) DropDLCoralSoft else DropDLBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) DropDLCoral else DropDLBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) DropDLCoral else DropDLSurface),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides if (selected) Color.White else DropDLNavy
                ) {
                    icon()
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DropDLMuted
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    active: ActiveDownload,
    onCancel: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DropDLSurface),
        border = BorderStroke(1.5.dp, DropDLCoral)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!active.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = active.thumbnailUrl,
                        contentDescription = active.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 64.dp, height = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = active.statusText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    text = "${active.progress.roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = DropDLCoral
                )
            }

            LinearProgressIndicator(
                progress = { (active.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = DropDLCoral,
                trackColor = DropDLBg
            )

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.align(Alignment.End),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(
    record: DownloadRecord,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DropDLSurface),
        border = BorderStroke(1.dp, DropDLBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!record.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = record.thumbnailUrl,
                        contentDescription = record.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 72.dp, height = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 72.dp, height = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DropDLBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (record.mode == DownloadMode.AUDIO) Icons.Rounded.AudioFile else Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = DropDLNavy
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (record.status) {
                        RecordStatus.COMPLETE -> if (record.mode == DownloadMode.AUDIO) "Saved to Music/DropDL" else "Saved to Movies/DropDL"
                        RecordStatus.CANCELLED -> "Cancelled"
                        RecordStatus.ERROR -> record.error ?: "Download failed"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (record.status == RecordStatus.ERROR) DropDLError else DropDLMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove from list",
                        tint = DropDLMuted
                    )
                }
            }

            if (record.status == RecordStatus.COMPLETE && !record.contentUri.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpen,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DropDLNavy,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play / Open")
                    }

                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}
