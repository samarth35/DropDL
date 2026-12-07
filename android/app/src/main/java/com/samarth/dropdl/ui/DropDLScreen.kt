package com.samarth.dropdl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samarth.dropdl.BuildConfig
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.DropDLAppearancePrefs
import com.samarth.dropdl.ffmpeg.StudioCategory
import com.samarth.dropdl.ffmpeg.StudioRequest
import com.samarth.dropdl.service.ActiveDownload
import com.samarth.dropdl.service.DownloadUiState
import com.samarth.dropdl.service.MediaPreview
import com.samarth.dropdl.service.QueuedDownload
import com.samarth.dropdl.service.StudioSelection
import com.samarth.dropdl.service.UpdateChannelOption
import com.samarth.dropdl.ui.backdrop.backdrops.layerBackdrop
import com.samarth.dropdl.ui.backdrop.backdrops.rememberLayerBackdrop
import com.samarth.dropdl.ui.components.CustomBackdrop
import com.samarth.dropdl.ui.components.DockActiveJob
import com.samarth.dropdl.ui.components.DockTabItem
import com.samarth.dropdl.ui.components.FloatingDockScrollConnection
import com.samarth.dropdl.ui.components.FloatingGlassDock
import com.samarth.dropdl.ui.components.LiquidGlassCard
import com.samarth.dropdl.ui.components.LocalAppBackdrop
import com.samarth.dropdl.ui.components.RimChip
import com.samarth.dropdl.ui.components.TopFadeBlur
import com.samarth.dropdl.ui.components.liquidGlass
import com.samarth.dropdl.ui.components.liquidGlassRim
import com.samarth.dropdl.util.AppUpdateInfo
import com.samarth.dropdl.util.AudioBitrate
import com.samarth.dropdl.util.AudioFormat
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadMode
import com.samarth.dropdl.util.SubtitleLanguage
import com.samarth.dropdl.util.UrlExtractor
import com.samarth.dropdl.util.VideoContainer
import com.samarth.dropdl.util.VideoQuality
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.roundToInt

enum class DropDLTab(val label: String) {
    DOWNLOAD("Download"),
    STUDIO("Studio"),
    SAVED("Saved"),
}

private enum class QuickPreset(val label: String) {
    BEST_HD("Best HD"),
    WHATSAPP("WhatsApp 720p"),
    MUSIC_MP3("Music MP3"),
    CLIP_GIF("Clip GIF"),
}

@Composable
fun DropDLAppRoot(
    uiState: DownloadUiState,
    prefs: DropDLAppearancePrefs,
    onUpdatePrefs: ((DropDLAppearancePrefs) -> DropDLAppearancePrefs) -> Unit,
    onResetPrefs: () -> Unit,
    onPickCustomBg: () -> Unit,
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
    onDeleteRecord: (DownloadRecord, Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val appBackdrop = rememberLayerBackdrop()
    val hazeState = remember { HazeState() }
    val scrollConnection = remember { FloatingDockScrollConnection() }
    var appearanceOpen by rememberSaveable { mutableStateOf(false) }

    val activeDockJob = remember(uiState.activeDownload, uiState.activeStudioJob) {
        when {
            uiState.activeDownload != null -> DockActiveJob(
                title = uiState.activeDownload.title,
                status = uiState.activeDownload.statusText,
                progress = uiState.activeDownload.progress,
                isStudio = false,
            )
            uiState.activeStudioJob != null -> DockActiveJob(
                title = uiState.activeStudioJob.title,
                status = uiState.activeStudioJob.statusText,
                progress = uiState.activeStudioJob.progress,
                isStudio = true,
            )
            else -> null
        }
    }
    val hasMiniPill = activeDockJob != null

    val dockTabs = remember(uiState.history.size) {
        listOf(
            DockTabItem("download", "Download", Icons.Rounded.Download),
            DockTabItem("studio", "Studio", Icons.Rounded.AutoFixHigh),
            DockTabItem("saved", "Saved", Icons.Rounded.Folder, badgeCount = uiState.history.size),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Backdrop + Active Screen content captured into appBackdrop and hazeSource.
        // CRITICAL: Never provide LocalAppBackdrop inside this box to avoid recursive GraphicsLayer crashes.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(appBackdrop)
                .hazeSource(hazeState),
        ) {
            CustomBackdrop(prefs = prefs)

            val screenKey = if (appearanceOpen) "appearance" else selectedTab.name
            Crossfade(targetState = screenKey, label = "screen_crossfade") { key ->
                when (key) {
                    "appearance" -> AppearanceTab(
                        prefs = prefs,
                        uiState = uiState,
                        hasMiniPill = hasMiniPill,
                        scrollConnection = scrollConnection,
                        onUpdatePrefs = onUpdatePrefs,
                        onResetPrefs = onResetPrefs,
                        onPickCustomBg = onPickCustomBg,
                        onUpdateEngine = onUpdateEngine,
                        onCheckAppUpdate = onCheckAppUpdate,
                        onInstallAppUpdate = onInstallAppUpdate,
                    )
                    DropDLTab.STUDIO.name -> StudioTab(
                        selection = uiState.studioSelection,
                        activeStudioJob = uiState.activeStudioJob,
                        engineReady = uiState.engineReady,
                        hasMiniPill = hasMiniPill,
                        scrollConnection = scrollConnection,
                        onPickFile = onPickStudioFile,
                        onCategoryChange = onStudioCategoryChange,
                        onRunStudio = onRunStudio,
                        onCancelStudio = onCancelStudio,
                    )
                    DropDLTab.SAVED.name -> SavedTab(
                        history = uiState.history,
                        hasMiniPill = hasMiniPill,
                        scrollConnection = scrollConnection,
                        onOpenRecord = onOpenRecord,
                        onShareRecord = onShareRecord,
                        onSendToStudio = { record ->
                            appearanceOpen = false
                            onSendToStudio(record)
                        },
                        onRetryRecord = { record ->
                            appearanceOpen = false
                            onRetryRecord(record)
                        },
                        onClearFailed = onClearFailed,
                        onDeleteRecord = onDeleteRecord,
                    )
                    else -> DownloadTab(
                        uiState = uiState,
                        hasMiniPill = hasMiniPill,
                        scrollConnection = scrollConnection,
                        urlText = urlText,
                        onUrlChange = onUrlChange,
                        onPasteClick = onPasteClick,
                        onPreviewClick = onPreviewClick,
                        onSaveThumbnailClick = onSaveThumbnailClick,
                        onStartDownload = onStartDownload,
                        onCancelDownload = onCancelDownload,
                        onRemoveQueued = onRemoveQueued,
                    )
                }
            }
        }

        // Layer 2: Floating Liquid Glass Overlays (TopFadeBlur, Floating Header Pill, Banners, FloatingGlassDock)
        CompositionLocalProvider(LocalAppBackdrop provides appBackdrop) {
            TopFadeBlur(
                hazeState = hazeState,
                pageColor = cs.background,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FloatingGlassHeader(
                    engineReady = uiState.engineReady,
                    engineVersion = uiState.engineVersion,
                    isUpdating = uiState.isUpdatingEngine || uiState.isCheckingAppUpdate,
                    hasAppUpdate = uiState.availableAppUpdate != null,
                    appearanceOpen = appearanceOpen,
                    onHeaderActionClick = {
                        appearanceOpen = !appearanceOpen
                        scrollConnection.expand()
                    },
                )

                AnimatedVisibility(
                    visible = uiState.availableAppUpdate != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    uiState.availableAppUpdate?.let { update ->
                        AppUpdateCard(
                            update = update,
                            progress = uiState.appUpdateDownloadProgress,
                            onInstall = onInstallAppUpdate,
                            onDismiss = onDismissAppUpdate,
                        )
                    }
                }

                if (!uiState.engineInitError.isNullOrBlank()) {
                    NoticeBanner(text = uiState.engineInitError, isError = true, onDismiss = null)
                }

                if (!uiState.statusBanner.isNullOrBlank()) {
                    NoticeBanner(
                        text = uiState.statusBanner,
                        isError = uiState.statusBanner.contains("fail", ignoreCase = true) ||
                            uiState.statusBanner.contains("error", ignoreCase = true) ||
                            uiState.statusBanner.contains("valid", ignoreCase = true),
                        onDismiss = onDismissBanner,
                    )
                }
            }

            FloatingGlassDock(
                tabs = dockTabs,
                selectedIndex = selectedTab.ordinal,
                appearanceActive = appearanceOpen,
                activeJob = activeDockJob,
                scrollConnection = scrollConnection,
                onSelectTab = { index ->
                    appearanceOpen = false
                    onSelectTab(DropDLTab.entries.getOrElse(index) { DropDLTab.DOWNLOAD })
                    scrollConnection.expand()
                },
                onToggleAppearance = {
                    appearanceOpen = !appearanceOpen
                    scrollConnection.expand()
                },
                onClickActiveJob = {
                    appearanceOpen = false
                    val job = activeDockJob ?: return@FloatingGlassDock
                    onSelectTab(if (job.isStudio) DropDLTab.STUDIO else DropDLTab.DOWNLOAD)
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun FloatingGlassHeader(
    engineReady: Boolean,
    engineVersion: String?,
    isUpdating: Boolean,
    hasAppUpdate: Boolean,
    appearanceOpen: Boolean,
    onHeaderActionClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .liquidGlass(shape = CircleShape)
                .padding(horizontal = 13.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = "DropDL",
                    color = cs.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        Box(
            modifier = Modifier
                .liquidGlass(
                    shape = CircleShape,
                    surfaceTint = if (appearanceOpen) cs.primary.copy(alpha = 0.24f) else null,
                )
                .clickable(onClick = onHeaderActionClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(10.dp),
                        strokeWidth = 1.8.dp,
                        color = DropDLGreen,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasAppUpdate -> cs.primary
                                    engineReady -> DropDLGreen
                                    else -> DropDLError
                                }
                            )
                    )
                }
                Text(
                    text = when {
                        isUpdating -> "Updating..."
                        hasAppUpdate -> "Update ready"
                        !engineReady -> "Offline"
                        !engineVersion.isNullOrBlank() -> engineVersion
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasAppUpdate || appearanceOpen) cs.primary else cs.onSurface,
                    maxLines = 1,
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
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val prefs = LocalUiPrefs.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        accentTint = cs.primary,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = cs.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DropDL ${update.versionTag} available",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Update directly in-app (${update.asset.name})",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (progress == null) {
                    Button(
                        onClick = onInstall,
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text("Install", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Text(
                        text = "${progress.roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary,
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
                    color = cs.primary,
                    trackColor = cs.onSurface.copy(alpha = 0.14f),
                )
            }
        }
    }
}

@Composable
private fun DownloadTab(
    uiState: DownloadUiState,
    hasMiniPill: Boolean,
    scrollConnection: NestedScrollConnection,
    urlText: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onPreviewClick: (String) -> Unit,
    onSaveThumbnailClick: () -> Unit,
    onStartDownload: (DownloadConfig) -> Unit,
    onCancelDownload: () -> Unit,
    onRemoveQueued: (String) -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val cs = MaterialTheme.colorScheme
    val isLight = isLightAppearance(prefs)
    val contentPad = rememberFloatingScaffoldPadding(hasMiniPill)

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
    val fieldColors = glassTextFieldColors()
    val fieldShape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))
    val subCardBg = if (isLight) Color(0xFFF0F2F7) else Color(0xFF141822).copy(alpha = 0.72f)
    val subCardShape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))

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
            localValidationError = "Paste a valid video or media link first."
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
                customArgs = customArgs,
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollConnection),
        contentPadding = contentPad,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (uiState.preview == null && uiState.activeDownload == null) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Drop a link.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "Video, audio, playlists, or GIFs — 100% on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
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
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = {
                                localValidationError = null
                                onUrlChange(it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Paste a video, audio, or X / GIF link", color = cs.onSurfaceVariant) },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { extractedUrl?.let(onPreviewClick) },
                            ),
                            trailingIcon = {
                                if (urlText.isNotEmpty()) {
                                    IconButton(onClick = { onUrlChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = cs.onSurfaceVariant)
                                    }
                                }
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    localValidationError = null
                                    onPasteClick()
                                },
                                shape = fieldShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Paste", fontWeight = FontWeight.Bold)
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
                                shape = fieldShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                if (uiState.isFetchingPreview) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = cs.primary)
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = if (uiState.isFetchingPreview) "Checking..." else "Fetch info",
                                    fontWeight = FontWeight.Bold,
                                )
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
                            onSaveThumbnail = onSaveThumbnailClick,
                        )
                    }

                    HairlineDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Quick presets")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickPreset.entries.forEach { preset ->
                                RimChip(
                                    onClick = { applyQuickPreset(preset) },
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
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
                            onSelect = { mode = it },
                        )
                    }

                    AnimatedVisibility(visible = mode == DownloadMode.VIDEO) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Quality")
                            PillSelectorRow(
                                options = VideoQuality.entries,
                                selected = quality,
                                labelOf = { it.label },
                                onSelect = { quality = it },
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
                                onSelect = { audioFormat = it },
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
                                },
                            )
                            if (!useCustomGifDims) {
                                PillSelectorRow(
                                    options = listOf(10, 12, 15, 24),
                                    selected = gifFps,
                                    labelOf = { "$it fps" },
                                    onSelect = { gifFps = it },
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = customGifWidthText,
                                        onValueChange = { customGifWidthText = it },
                                        label = { Text("Width (px)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = fieldShape,
                                        colors = fieldColors,
                                    )
                                    OutlinedTextField(
                                        value = customGifFpsText,
                                        onValueChange = { customGifFpsText = it },
                                        label = { Text("FPS (5–30)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = fieldShape,
                                        colors = fieldColors,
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Advanced options",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "Playlists, trim clip, subtitles, SponsorBlock, custom flags",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(subCardShape)
                                    .background(subCardBg)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (mode != DownloadMode.GIF) {
                                    CleanToggleRow(
                                        title = "Download playlist",
                                        subtitle = "Up to $playlistLimit items from the link",
                                        checked = downloadPlaylist,
                                        onCheckedChange = { downloadPlaylist = it },
                                    )
                                    AnimatedVisibility(visible = downloadPlaylist) {
                                        PillSelectorRow(
                                            options = listOf(5, 10, 25, 50),
                                            selected = playlistLimit,
                                            labelOf = { "Max $it" },
                                            onSelect = { playlistLimit = it },
                                        )
                                    }
                                }

                                if (mode == DownloadMode.VIDEO) {
                                    SectionLabel("Container")
                                    SegmentedRow(
                                        options = VideoContainer.entries,
                                        selected = videoContainer,
                                        labelOf = { it.label },
                                        onSelect = { videoContainer = it },
                                    )
                                    CleanToggleRow(
                                        title = "Mute audio",
                                        subtitle = "Save video stream without sound",
                                        checked = muteVideo,
                                        onCheckedChange = { muteVideo = it },
                                    )
                                    CleanToggleRow(
                                        title = "Subtitles",
                                        subtitle = "Download or embed caption tracks",
                                        checked = includeSubtitles,
                                        onCheckedChange = { includeSubtitles = it },
                                    )
                                    AnimatedVisibility(visible = includeSubtitles) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SegmentedRow(
                                                options = SubtitleLanguage.entries,
                                                selected = subtitleLang,
                                                labelOf = { it.label },
                                                onSelect = { subtitleLang = it },
                                            )
                                            CleanToggleRow(
                                                title = "Embed subtitles in file",
                                                subtitle = "Merge inside MP4 / MKV",
                                                checked = embedSubtitles,
                                                onCheckedChange = { embedSubtitles = it },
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
                                        onSelect = { audioBitrate = it },
                                    )
                                }

                                if (mode != DownloadMode.GIF) {
                                    CleanToggleRow(
                                        title = "SponsorBlock",
                                        subtitle = "Skip YouTube sponsors & intros",
                                        checked = sponsorBlock,
                                        onCheckedChange = { sponsorBlock = it },
                                    )
                                    CleanToggleRow(
                                        title = "Embed metadata & cover art",
                                        subtitle = "Write title, uploader, and thumbnail",
                                        checked = embedMetadata && embedThumbnail,
                                        onCheckedChange = {
                                            embedMetadata = it
                                            embedThumbnail = it
                                        },
                                    )
                                }

                                CleanToggleRow(
                                    title = "Trim clip",
                                    subtitle = "Save only a start–end time range",
                                    checked = trimEnabled,
                                    onCheckedChange = { trimEnabled = it },
                                )

                                AnimatedVisibility(visible = trimEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = startTime,
                                            onValueChange = { startTime = it },
                                            label = { Text("Start (00:00)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape,
                                            colors = fieldColors,
                                        )
                                        OutlinedTextField(
                                            value = endTime,
                                            onValueChange = { endTime = it },
                                            label = { Text("End (00:30)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape,
                                            colors = fieldColors,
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
                                    shape = fieldShape,
                                    colors = fieldColors,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = ::submitDownload,
                        enabled = uiState.engineReady && urlText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                            disabledContainerColor = cs.primary.copy(alpha = 0.42f),
                            disabledContentColor = cs.onPrimary,
                        ),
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
    onRemove: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("Up next (${queued.size})")
            queued.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${item.config.mode.label} · ${item.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onRemove(item.id) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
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
    onSaveThumbnail: () -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val cs = MaterialTheme.colorScheme
    val isLight = isLightAppearance(prefs)
    val shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))
    val bg = if (isLight) Color(0xFFF0F2F7) else Color(0xFF141822).copy(alpha = 0.72f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .liquidGlassRim(shape)
            .border(0.8.dp, cs.onSurface.copy(alpha = 0.12f), shape)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!preview.thumbnailUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 60.dp)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                AsyncImage(
                    model = preview.thumbnailUrl,
                    contentDescription = preview.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (preview.durationText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.80f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = preview.durationText,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = preview.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                preview.uploader,
                if (preview.isPlaylist) "Playlist" else null,
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!preview.thumbnailUrl.isNullOrBlank()) {
            IconButton(
                onClick = onSaveThumbnail,
                enabled = !isSavingThumbnail,
            ) {
                if (isSavingThumbnail) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.primary)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = "Save thumbnail",
                        tint = cs.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadSheet(
    active: ActiveDownload,
    onCancel: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentTint = cs.primary,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!active.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = active.thumbnailUrl,
                        contentDescription = active.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 72.dp, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = active.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${active.progress.roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.primary,
                )
            }

            LinearProgressIndicator(
                progress = { (active.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = cs.primary,
                trackColor = cs.onSurface.copy(alpha = 0.14f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun NoticeBanner(
    text: String,
    isError: Boolean,
    onDismiss: (() -> Unit)?,
) {
    val tint = if (isError) DropDLError else DropDLSuccess
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 11.dp,
        accentTint = tint,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
