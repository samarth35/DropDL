package com.samarth.dropdl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samarth.dropdl.BuildConfig
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.ffmpeg.StudioCategory
import com.samarth.dropdl.ffmpeg.StudioRequest
import com.samarth.dropdl.service.ActiveDownload
import com.samarth.dropdl.service.DownloadUiState
import com.samarth.dropdl.service.MediaPreview
import com.samarth.dropdl.service.QueuedDownload
import com.samarth.dropdl.service.StudioSelection
import com.samarth.dropdl.service.UpdateChannelOption
import com.samarth.dropdl.util.AppUpdateInfo
import com.samarth.dropdl.util.AudioBitrate
import com.samarth.dropdl.util.AudioFormat
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadMode
import com.samarth.dropdl.util.SubtitleLanguage
import com.samarth.dropdl.util.UrlExtractor
import com.samarth.dropdl.util.VideoContainer
import com.samarth.dropdl.util.VideoQuality
import kotlin.math.roundToInt

enum class DropDLTab(val label: String) {
    DOWNLOAD("Download"),
    STUDIO("Studio"),
    SAVED("Saved")
}

private enum class QuickPreset(val label: String) {
    BEST_HD("Best HD"),
    WHATSAPP("WhatsApp 720p"),
    MUSIC_MP3("Music MP3"),
    CLIP_GIF("Clip GIF")
}

@Composable
fun DropDLAppRoot(
    uiState: DownloadUiState,
    selectedTab: DropDLTab,
    onSelectTab: (DropDLTab) -> Unit,
    urlText: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onPreviewClick: (String) -> Unit,
    onSaveThumbnailClick: () -> Unit,
    onStartDownload: (DownloadConfig) -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveQueued: (String) -> Unit,
    onUpdateEngine: (UpdateChannelOption) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
    onDismissAppUpdate: () -> Unit,
    onDismissBanner: () -> Unit,
    onPickStudioFile: () -> Unit,
    onStudioCategoryChange: (StudioCategory) -> Unit,
    onRunStudio: (StudioSelection, StudioRequest) -> Unit,
    onCancelStudio: () -> Unit,
    onOpenRecord: (DownloadRecord) -> Unit,
    onShareRecord: (DownloadRecord) -> Unit,
    onSendToStudio: (DownloadRecord) -> Unit,
    onRetryRecord: (DownloadRecord) -> Unit,
    onClearFailed: () -> Unit,
    onDeleteRecord: (DownloadRecord, Boolean) -> Unit
) {
    var showUpdateDialog by remember { mutableStateOf(false) }
    var chosenChannel by remember(uiState.updateChannel) { mutableStateOf(uiState.updateChannel) }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = DropDLPaper,
            titleContentColor = DropDLInk,
            textContentColor = DropDLMuted,
            title = { Text("Updates & Engine", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DropDLCloud
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "DropDL App v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = DropDLInk
                            )
                            OutlinedButton(
                                onClick = {
                                    showUpdateDialog = false
                                    onCheckAppUpdate()
                                },
                                enabled = !uiState.isCheckingAppUpdate,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (uiState.isCheckingAppUpdate) "Checking..." else "Check for App Update")
                            }
                        }
                    }

                    HairlineDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "yt-dlp Engine (${uiState.engineVersion ?: "Bundled"})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = DropDLInk
                        )
                        Text(
                            text = "Auto-checks every 12 hours in background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DropDLMuted
                        )
                        UpdateChannelOption.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { chosenChannel = option }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = chosenChannel == option,
                                    onClick = { chosenChannel = option },
                                    colors = RadioButtonDefaults.colors(selectedColor = DropDLCoral)
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DropDLInk
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        onUpdateEngine(chosenChannel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DropDLCoral, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Update yt-dlp")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text("Close", color = DropDLMuted)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(DropDLInkGlow, DropDLInk),
                    center = Offset(900f, 120f),
                    radius = 900f
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                DropDLHeader(
                    engineReady = uiState.engineReady,
                    engineVersion = uiState.engineVersion,
                    isUpdating = uiState.isUpdatingEngine || uiState.isCheckingAppUpdate,
                    hasAppUpdate = uiState.availableAppUpdate != null,
                    onUpdateClick = { showUpdateDialog = true }
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .background(DropDLInkElevated)
                        .navigationBarsPadding()
                ) {
                    HairlineDivider(color = DropDLInkLine)
                    NavigationBar(
                        containerColor = DropDLInkElevated,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0)
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == DropDLTab.DOWNLOAD,
                            onClick = { onSelectTab(DropDLTab.DOWNLOAD) },
                            icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            label = { Text("Download", fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DropDLCoral,
                                selectedTextColor = Color.White,
                                indicatorColor = DropDLInk,
                                unselectedIconColor = DropDLMutedLight,
                                unselectedTextColor = DropDLMutedLight
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == DropDLTab.STUDIO,
                            onClick = { onSelectTab(DropDLTab.STUDIO) },
                            icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            label = { Text("Studio", fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DropDLCoral,
                                selectedTextColor = Color.White,
                                indicatorColor = DropDLInk,
                                unselectedIconColor = DropDLMutedLight,
                                unselectedTextColor = DropDLMutedLight
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == DropDLTab.SAVED,
                            onClick = { onSelectTab(DropDLTab.SAVED) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (uiState.history.isNotEmpty()) {
                                            Badge(
                                                containerColor = DropDLCoral,
                                                contentColor = Color.White
                                            ) {
                                                Text(uiState.history.size.coerceAtMost(99).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null)
                                }
                            },
                            label = { Text("Saved", fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DropDLCoral,
                                selectedTextColor = Color.White,
                                indicatorColor = DropDLInk,
                                unselectedIconColor = DropDLMutedLight,
                                unselectedTextColor = DropDLMutedLight
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                uiState.availableAppUpdate?.let { update ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        AppUpdateCard(
                            update = update,
                            progress = uiState.appUpdateDownloadProgress,
                            onInstall = onInstallAppUpdate,
                            onDismiss = onDismissAppUpdate
                        )
                    }
                }

                if (!uiState.engineInitError.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        NoticeBanner(text = uiState.engineInitError, isError = true, onDismiss = null)
                    }
                }
                if (!uiState.statusBanner.isNullOrBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        NoticeBanner(
                            text = uiState.statusBanner,
                            isError = uiState.statusBanner.contains("fail", ignoreCase = true) ||
                                uiState.statusBanner.contains("error", ignoreCase = true) ||
                                uiState.statusBanner.contains("valid", ignoreCase = true),
                            onDismiss = onDismissBanner
                        )
                    }
                }

                when (selectedTab) {
                    DropDLTab.DOWNLOAD -> DownloadTab(
                        uiState = uiState,
                        urlText = urlText,
                        onUrlChange = onUrlChange,
                        onPasteClick = onPasteClick,
                        onPreviewClick = onPreviewClick,
                        onSaveThumbnailClick = onSaveThumbnailClick,
                        onStartDownload = onStartDownload,
                        onCancelDownload = onCancelDownload,
                        onRemoveQueued = onRemoveQueued
                    )
                    DropDLTab.STUDIO -> StudioTab(
                        selection = uiState.studioSelection,
                        activeStudioJob = uiState.activeStudioJob,
                        engineReady = uiState.engineReady,
                        onPickFile = onPickStudioFile,
                        onCategoryChange = onStudioCategoryChange,
                        onRunStudio = onRunStudio,
                        onCancelStudio = onCancelStudio
                    )
                    DropDLTab.SAVED -> SavedTab(
                        history = uiState.history,
                        onOpenRecord = onOpenRecord,
                        onShareRecord = onShareRecord,
                        onSendToStudio = onSendToStudio,
                        onRetryRecord = onRetryRecord,
                        onClearFailed = onClearFailed,
                        onDeleteRecord = onDeleteRecord
                    )
                }
            }
        }
    }
}

@Composable
private fun DropDLHeader(
    engineReady: Boolean,
    engineVersion: String?,
    isUpdating: Boolean,
    hasAppUpdate: Boolean,
    onUpdateClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(9.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(0xFF53607C))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "DropDL",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp
                )
            }
        }

        Surface(
            onClick = onUpdateClick,
            enabled = engineReady && !isUpdating,
            shape = RoundedCornerShape(99.dp),
            color = DropDLInkElevated,
            border = BorderStroke(1.dp, if (hasAppUpdate) DropDLCoral else DropDLInkLine)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(10.dp),
                        strokeWidth = 1.8.dp,
                        color = DropDLGreen
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasAppUpdate -> DropDLCoral
                                    engineReady -> DropDLGreen
                                    else -> DropDLCoral
                                }
                            )
                    )
                }
                Text(
                    text = when {
                        isUpdating -> "Updating..."
                        hasAppUpdate -> "Update ready"
                        !engineReady -> "Engine offline"
                        !engineVersion.isNullOrBlank() -> "yt-dlp $engineVersion"
                        else -> "On-device ready"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFBAC2D2),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AppUpdateCard(
    update: AppUpdateInfo,
    progress: Float?,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DropDLInkElevated,
        border = BorderStroke(1.dp, DropDLCoral)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = DropDLCoral)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DropDL ${update.versionTag} available",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Update directly in-app (${update.asset.name})",
                        style = MaterialTheme.typography.bodySmall,
                        color = DropDLMutedLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (progress == null) {
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = DropDLCoral, contentColor = Color.White),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Install", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = DropDLMutedLight, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Text(
                        text = "${progress.roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = DropDLCoral
                    )
                }
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = DropDLCoral,
                    trackColor = DropDLInkLine
                )
            }
        }
    }
}

@Composable
private fun DownloadTab(
    uiState: DownloadUiState,
    urlText: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onPreviewClick: (String) -> Unit,
    onSaveThumbnailClick: () -> Unit,
    onStartDownload: (DownloadConfig) -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveQueued: (String) -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(DownloadMode.VIDEO) }
    var quality by rememberSaveable { mutableStateOf(VideoQuality.BEST) }
    var videoContainer by rememberSaveable { mutableStateOf(VideoContainer.MP4) }
    var audioFormat by rememberSaveable { mutableStateOf(AudioFormat.MP3) }
    var audioBitrate by rememberSaveable { mutableStateOf(AudioBitrate.BEST) }
    var gifFps by rememberSaveable { mutableIntStateOf(12) }
    var gifWidth by rememberSaveable { mutableIntStateOf(480) }
    var customGifWidthText by rememberSaveable { mutableStateOf("480") }
    var customGifFpsText by rememberSaveable { mutableStateOf("12") }
    var useCustomGifDims by rememberSaveable { mutableStateOf(false) }
    var downloadPlaylist by rememberSaveable { mutableStateOf(false) }
    var playlistLimit by rememberSaveable { mutableIntStateOf(10) }
    var includeSubtitles by rememberSaveable { mutableStateOf(false) }
    var subtitleLang by rememberSaveable { mutableStateOf(SubtitleLanguage.ENGLISH) }
    var embedSubtitles by rememberSaveable { mutableStateOf(false) }
    var embedMetadata by rememberSaveable { mutableStateOf(true) }
    var embedThumbnail by rememberSaveable { mutableStateOf(true) }
    var sponsorBlock by rememberSaveable { mutableStateOf(false) }
    var muteVideo by rememberSaveable { mutableStateOf(false) }
    var trimEnabled by rememberSaveable { mutableStateOf(false) }
    var startTime by rememberSaveable { mutableStateOf("") }
    var endTime by rememberSaveable { mutableStateOf("") }
    var customArgs by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var localValidationError by rememberSaveable { mutableStateOf<String?>(null) }

    val extractedUrl = UrlExtractor.extractFirstUrl(urlText)

    fun applyQuickPreset(preset: QuickPreset) {
        when (preset) {
            QuickPreset.BEST_HD -> {
                mode = DownloadMode.VIDEO
                quality = VideoQuality.BEST
                videoContainer = VideoContainer.MP4
                muteVideo = false
            }
            QuickPreset.WHATSAPP -> {
                mode = DownloadMode.VIDEO
                quality = VideoQuality.P720
                videoContainer = VideoContainer.MP4
                muteVideo = false
            }
            QuickPreset.MUSIC_MP3 -> {
                mode = DownloadMode.AUDIO
                audioFormat = AudioFormat.MP3
                audioBitrate = AudioBitrate.BEST
            }
            QuickPreset.CLIP_GIF -> {
                mode = DownloadMode.GIF
                gifWidth = 480
                gifFps = 12
                useCustomGifDims = false
            }
        }
    }

    fun submitDownload() {
        val cleanUrl = UrlExtractor.extractFirstUrl(urlText)
        if (cleanUrl == null) {
            localValidationError = "Paste a valid video link first."
            return
        }
        val finalGifW = if (useCustomGifDims) customGifWidthText.toIntOrNull()?.coerceIn(160, 1080) ?: gifWidth else gifWidth
        val finalGifFps = if (useCustomGifDims) customGifFpsText.toIntOrNull()?.coerceIn(5, 30) ?: gifFps else gifFps
        localValidationError = null
        onStartDownload(
            DownloadConfig(
                url = cleanUrl,
                mode = mode,
                quality = quality,
                videoContainer = videoContainer,
                audioFormat = audioFormat,
                audioBitrate = audioBitrate,
                gifFps = finalGifFps,
                gifWidth = finalGifW,
                downloadPlaylist = downloadPlaylist,
                playlistLimit = playlistLimit,
                includeSubtitles = includeSubtitles,
                subtitleLanguage = subtitleLang,
                embedSubtitles = embedSubtitles,
                embedMetadata = embedMetadata,
                embedThumbnail = embedThumbnail,
                sponsorBlock = sponsorBlock,
                muteVideo = muteVideo,
                trimEnabled = trimEnabled,
                startTimeInput = startTime,
                endTimeInput = endTime,
                customArgs = customArgs
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.preview == null && uiState.activeDownload == null) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Drop a link.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Video, audio, playlists, or GIFs — 100% on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DropDLMutedLight
                    )
                }
            }
        }

        uiState.activeDownload?.let { active ->
            item {
                ActiveDownloadSheet(active = active, onCancel = onCancelDownload)
            }
        }

        if (uiState.queuedDownloads.isNotEmpty()) {
            item {
                QueueStrip(queued = uiState.queuedDownloads, onRemove = onRemoveQueued)
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DropDLPaper,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = {
                                localValidationError = null
                                onUrlChange(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Paste a video or playlist URL", color = DropDLMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DropDLInk,
                                unfocusedTextColor = DropDLInk,
                                focusedBorderColor = DropDLBlue,
                                unfocusedBorderColor = DropDLLine,
                                focusedContainerColor = DropDLPaper,
                                unfocusedContainerColor = DropDLPaper
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { extractedUrl?.let(onPreviewClick) }
                            ),
                            trailingIcon = {
                                if (urlText.isNotEmpty()) {
                                    IconButton(onClick = { onUrlChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = DropDLMuted)
                                    }
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    localValidationError = null
                                    onPasteClick()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = DropDLCloud
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = DropDLInk, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Paste", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = DropDLInk)
                                }
                            }

                            Surface(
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
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = DropDLCloud
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (uiState.isFetchingPreview) {
                                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = DropDLInk)
                                    } else {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = DropDLInk, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = if (uiState.isFetchingPreview) "Checking..." else "Fetch info",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = DropDLInk
                                    )
                                }
                            }
                        }

                        if (!localValidationError.isNullOrBlank()) {
                            Text(localValidationError!!, color = DropDLError, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!uiState.previewError.isNullOrBlank()) {
                            Text(uiState.previewError, color = DropDLError, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    uiState.preview?.let { preview ->
                        PreviewStrip(
                            preview = preview,
                            isSavingThumbnail = uiState.isSavingThumbnail,
                            onSaveThumbnail = onSaveThumbnailClick
                        )
                    }

                    HairlineDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Quick presets")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickPreset.entries.forEach { preset ->
                                Surface(
                                    onClick = { applyQuickPreset(preset) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = DropDLCloud
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DropDLInk,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Download mode")
                        SegmentedRow(
                            options = DownloadMode.entries,
                            selected = mode,
                            labelOf = { it.label },
                            onSelect = { mode = it }
                        )
                    }

                    AnimatedVisibility(visible = mode == DownloadMode.VIDEO) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Quality")
                            PillSelectorRow(
                                options = VideoQuality.entries,
                                selected = quality,
                                labelOf = { it.label },
                                onSelect = { quality = it }
                            )
                        }
                    }

                    AnimatedVisibility(visible = mode == DownloadMode.AUDIO) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Audio format")
                            PillSelectorRow(
                                options = AudioFormat.entries,
                                selected = audioFormat,
                                labelOf = { it.label },
                                onSelect = { audioFormat = it }
                            )
                        }
                    }

                    AnimatedVisibility(visible = mode == DownloadMode.GIF) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel("GIF size & frame rate")
                            PillSelectorRow(
                                options = listOf(360, 480, 640, -1),
                                selected = if (useCustomGifDims) -1 else gifWidth,
                                labelOf = { if (it == -1) "Custom" else "${it}px" },
                                onSelect = {
                                    if (it == -1) {
                                        useCustomGifDims = true
                                    } else {
                                        useCustomGifDims = false
                                        gifWidth = it
                                    }
                                }
                            )
                            if (!useCustomGifDims) {
                                PillSelectorRow(
                                    options = listOf(10, 12, 15, 24),
                                    selected = gifFps,
                                    labelOf = { "$it fps" },
                                    onSelect = { gifFps = it }
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customGifWidthText,
                                        onValueChange = { customGifWidthText = it },
                                        label = { Text("Width (px)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = customGifFpsText,
                                        onValueChange = { customGifFpsText = it },
                                        label = { Text("FPS (5–30)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    HairlineDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Advanced options",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DropDLInk
                                )
                                Text(
                                    text = "Playlists, trim clip, subtitles, SponsorBlock, custom flags",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DropDLMuted
                                )
                            }
                            Icon(
                                imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = DropDLMuted
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DropDLCloud
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (mode != DownloadMode.GIF) {
                                        CleanToggleRow(
                                            title = "Download playlist",
                                            subtitle = "Up to $playlistLimit items from the link",
                                            checked = downloadPlaylist,
                                            onCheckedChange = { downloadPlaylist = it }
                                        )
                                        AnimatedVisibility(visible = downloadPlaylist) {
                                            PillSelectorRow(
                                                options = listOf(5, 10, 25, 50),
                                                selected = playlistLimit,
                                                labelOf = { "Max $it" },
                                                onSelect = { playlistLimit = it }
                                            )
                                        }
                                    }

                                    if (mode == DownloadMode.VIDEO) {
                                        SectionLabel("Container")
                                        SegmentedRow(
                                            options = VideoContainer.entries,
                                            selected = videoContainer,
                                            labelOf = { it.label },
                                            onSelect = { videoContainer = it }
                                        )
                                        CleanToggleRow(
                                            title = "Mute audio",
                                            subtitle = "Save video stream without sound",
                                            checked = muteVideo,
                                            onCheckedChange = { muteVideo = it }
                                        )
                                        CleanToggleRow(
                                            title = "Subtitles",
                                            subtitle = "Download or embed caption tracks",
                                            checked = includeSubtitles,
                                            onCheckedChange = { includeSubtitles = it }
                                        )
                                        AnimatedVisibility(visible = includeSubtitles) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                SegmentedRow(
                                                    options = SubtitleLanguage.entries,
                                                    selected = subtitleLang,
                                                    labelOf = { it.label },
                                                    onSelect = { subtitleLang = it }
                                                )
                                                CleanToggleRow(
                                                    title = "Embed subtitles in file",
                                                    subtitle = "Merge inside MP4 / MKV",
                                                    checked = embedSubtitles,
                                                    onCheckedChange = { embedSubtitles = it }
                                                )
                                            }
                                        }
                                    }

                                    if (mode == DownloadMode.AUDIO) {
                                        SectionLabel("Audio bitrate")
                                        PillSelectorRow(
                                            options = AudioBitrate.entries,
                                            selected = audioBitrate,
                                            labelOf = { it.label },
                                            onSelect = { audioBitrate = it }
                                        )
                                    }

                                    if (mode != DownloadMode.GIF) {
                                        CleanToggleRow(
                                            title = "SponsorBlock",
                                            subtitle = "Skip YouTube sponsors & intros",
                                            checked = sponsorBlock,
                                            onCheckedChange = { sponsorBlock = it }
                                        )
                                        CleanToggleRow(
                                            title = "Embed metadata & cover art",
                                            subtitle = "Write title, uploader, and thumbnail",
                                            checked = embedMetadata && embedThumbnail,
                                            onCheckedChange = {
                                                embedMetadata = it
                                                embedThumbnail = it
                                            }
                                        )
                                    }

                                    CleanToggleRow(
                                        title = "Trim clip",
                                        subtitle = "Save only a start–end time range",
                                        checked = trimEnabled,
                                        onCheckedChange = { trimEnabled = it }
                                    )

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
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = DropDLPaper,
                                                    unfocusedContainerColor = DropDLPaper
                                                )
                                            )
                                            OutlinedTextField(
                                                value = endTime,
                                                onValueChange = { endTime = it },
                                                label = { Text("End (00:30)") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = DropDLPaper,
                                                    unfocusedContainerColor = DropDLPaper
                                                )
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = customArgs,
                                        onValueChange = { customArgs = it },
                                        label = { Text("Custom yt-dlp flags") },
                                        placeholder = { Text("--geo-bypass ...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = DropDLPaper,
                                            unfocusedContainerColor = DropDLPaper
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = ::submitDownload,
                        enabled = uiState.engineReady && urlText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DropDLCoral,
                            contentColor = Color.White,
                            disabledContainerColor = DropDLCoral.copy(alpha = 0.45f),
                            disabledContentColor = Color.White
                        )
                    ) {
                        val verb = if (uiState.activeDownload != null) "Add to Queue" else when (mode) {
                            DownloadMode.AUDIO -> if (downloadPlaylist) "Save Audio Playlist" else "Save Audio"
                            DownloadMode.GIF -> "Save Animated GIF"
                            DownloadMode.VIDEO -> if (downloadPlaylist) "Save Video Playlist" else "Save Video"
                        }
                        Text(text = verb, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueStrip(
    queued: List<QueuedDownload>,
    onRemove: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DropDLInkElevated,
        border = BorderStroke(1.dp, DropDLInkLine)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel("Up next (${queued.size})", color = DropDLMutedLight)
            queued.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.config.mode.label} · ${item.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemove(item.id) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = DropDLMutedLight, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewStrip(
    preview: MediaPreview,
    isSavingThumbnail: Boolean,
    onSaveThumbnail: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DropDLCloud,
        border = BorderStroke(1.dp, DropDLLine)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!preview.thumbnailUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 60.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = preview.thumbnailUrl,
                        contentDescription = preview.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (preview.durationText.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = DropDLInk.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = preview.durationText,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = DropDLInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    preview.uploader,
                    if (preview.isPlaylist) "Playlist" else null
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = DropDLMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!preview.thumbnailUrl.isNullOrBlank()) {
                IconButton(
                    onClick = onSaveThumbnail,
                    enabled = !isSavingThumbnail
                ) {
                    if (isSavingThumbnail) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DropDLInk)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Save thumbnail",
                            tint = DropDLInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadSheet(
    active: ActiveDownload,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DropDLInkElevated,
        border = BorderStroke(1.dp, DropDLInkLine)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .size(width = 72.dp, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = active.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = DropDLMutedLight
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
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = DropDLCoral,
                trackColor = DropDLInkLine
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = DropDLMutedLight, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun NoticeBanner(
    text: String,
    isError: Boolean,
    onDismiss: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isError) DropDLErrorSoft else DropDLSuccessSoft
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isError) DropDLError else DropDLSuccess,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isError) DropDLError else DropDLSuccess,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = if (isError) DropDLError else DropDLSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
