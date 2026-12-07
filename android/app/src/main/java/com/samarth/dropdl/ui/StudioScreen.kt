package com.samarth.dropdl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samarth.dropdl.ffmpeg.AspectRatioPreset
import com.samarth.dropdl.ffmpeg.ImageCompressPreset
import com.samarth.dropdl.ffmpeg.ImageFilterPreset
import com.samarth.dropdl.ffmpeg.ImageOutputFormat
import com.samarth.dropdl.ffmpeg.ImageResizePreset
import com.samarth.dropdl.ffmpeg.RotateOption
import com.samarth.dropdl.ffmpeg.StudioCategory
import com.samarth.dropdl.ffmpeg.StudioRequest
import com.samarth.dropdl.ffmpeg.StudioTool
import com.samarth.dropdl.ffmpeg.VideoCompressPreset
import com.samarth.dropdl.ffmpeg.VideoOutputFormat
import com.samarth.dropdl.ffmpeg.VolumePreset
import com.samarth.dropdl.service.ActiveStudioJob
import com.samarth.dropdl.service.StudioSelection
import com.samarth.dropdl.ui.components.LiquidGlassCard
import com.samarth.dropdl.ui.components.liquidGlassRim
import com.samarth.dropdl.util.AudioFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StudioTab(
    selection: StudioSelection?,
    activeStudioJob: ActiveStudioJob?,
    engineReady: Boolean,
    hasMiniPill: Boolean,
    scrollConnection: NestedScrollConnection,
    onPickFile: () -> Unit,
    onCategoryChange: (StudioCategory) -> Unit,
    onRunStudio: (StudioSelection, StudioRequest) -> Unit,
    onCancelStudio: () -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val cs = MaterialTheme.colorScheme
    val isLight = isLightAppearance(prefs)
    val contentPad = rememberFloatingScaffoldPadding(hasMiniPill)

    val activeCategory = selection?.category ?: StudioCategory.VIDEO
    val availableTools = StudioTool.forCategory(activeCategory)
    var selectedTool by rememberSaveable { mutableStateOf(StudioTool.COMPRESS_VIDEO) }

    LaunchedEffect(activeCategory) {
        if (selectedTool.category != activeCategory) {
            selectedTool = availableTools.first()
        }
    }

    var compressPreset by rememberSaveable { mutableStateOf(VideoCompressPreset.MEDIUM) }
    var customCrf by rememberSaveable { mutableIntStateOf(26) }
    var customCompressMaxWidth by rememberSaveable { mutableStateOf("") }

    var aspectRatioPreset by rememberSaveable { mutableStateOf(AspectRatioPreset.SQUARE_1_1) }
    var customCropW by rememberSaveable { mutableStateOf("4") }
    var customCropH by rememberSaveable { mutableStateOf("3") }

    var gifFps by rememberSaveable { mutableIntStateOf(12) }
    var gifWidth by rememberSaveable { mutableIntStateOf(480) }
    var useCustomGif by rememberSaveable { mutableStateOf(false) }
    var customGifWidthText by rememberSaveable { mutableStateOf("480") }
    var customGifFpsText by rememberSaveable { mutableStateOf("12") }

    var startTime by rememberSaveable { mutableStateOf("") }
    var endTime by rememberSaveable { mutableStateOf("") }
    var speedFactor by rememberSaveable { mutableFloatStateOf(1.5f) }
    var rotateOption by rememberSaveable { mutableStateOf(RotateOption.CW_90) }
    var videoFormat by rememberSaveable { mutableStateOf(VideoOutputFormat.MP4) }
    var audioFormat by rememberSaveable { mutableStateOf(AudioFormat.MP3) }
    var frameAsPng by rememberSaveable { mutableStateOf(true) }
    var imageFormat by rememberSaveable { mutableStateOf(ImageOutputFormat.JPG) }

    var imageResize by rememberSaveable { mutableStateOf(ImageResizePreset.W1280) }
    var customResizeByPercent by rememberSaveable { mutableStateOf(false) }
    var customWidthPx by rememberSaveable { mutableStateOf("1080") }
    var customHeightPx by rememberSaveable { mutableStateOf("") }
    var customScalePercent by rememberSaveable { mutableIntStateOf(75) }

    var imageCompress by rememberSaveable { mutableStateOf(ImageCompressPreset.MEDIUM) }
    var customImageQualityPct by rememberSaveable { mutableIntStateOf(75) }

    var imageFilter by rememberSaveable { mutableStateOf(ImageFilterPreset.ENHANCE) }
    var volumePreset by rememberSaveable { mutableStateOf(VolumePreset.NORMALIZE) }
    var customVolumePct by rememberSaveable { mutableIntStateOf(130) }

    fun buildRequest(): StudioRequest {
        val finalGifWidth = if (useCustomGif) customGifWidthText.toIntOrNull()?.coerceIn(160, 1080) ?: gifWidth else gifWidth
        val finalGifFps = if (useCustomGif) customGifFpsText.toIntOrNull()?.coerceIn(5, 30) ?: gifFps else gifFps
        return StudioRequest(
            tool = selectedTool,
            compressPreset = compressPreset,
            customCrf = customCrf,
            customCompressMaxWidth = customCompressMaxWidth,
            aspectRatioPreset = aspectRatioPreset,
            customCropW = customCropW,
            customCropH = customCropH,
            gifFps = finalGifFps,
            gifWidth = finalGifWidth,
            startTime = startTime,
            endTime = endTime,
            speedFactor = speedFactor,
            rotateOption = rotateOption,
            videoFormat = videoFormat,
            audioFormat = audioFormat,
            frameAsPng = frameAsPng,
            imageFormat = imageFormat,
            imageResize = imageResize,
            customResizeByPercent = customResizeByPercent,
            customWidthPx = customWidthPx,
            customHeightPx = customHeightPx,
            customScalePercent = customScalePercent,
            imageCompress = imageCompress,
            customImageQualityPct = customImageQualityPct,
            imageFilter = imageFilter,
            volumePreset = volumePreset,
            customVolumePct = customVolumePct,
        )
    }

    val fieldColors = glassTextFieldColors()
    val fieldShape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))
    val subCardBg = if (isLight) Color(0xFFF0F2F7) else Color(0xFF141822).copy(alpha = 0.72f)
    val subCardShape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollConnection),
        contentPadding = contentPad,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Media Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                Text(
                    text = "Compress, resize, crop, convert, trim & filter — powered locally by FFmpeg.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentTint = if (selection == null) cs.primary else null,
                onClick = onPickFile,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when (selection?.category) {
                                    StudioCategory.VIDEO -> Icons.Rounded.Movie
                                    StudioCategory.IMAGE -> Icons.Rounded.Image
                                    StudioCategory.AUDIO -> Icons.Rounded.GraphicEq
                                    null -> Icons.Rounded.FolderOpen
                                },
                                contentDescription = null,
                                tint = cs.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selection?.displayName ?: "Pick a video, photo, or audio file",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (selection == null) {
                                    "Tap to browse · 100% on-device FFmpeg"
                                } else {
                                    "Tap to switch file"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }

                    if (selection != null) {
                        SegmentedRow(
                            options = StudioCategory.entries,
                            selected = activeCategory,
                            labelOf = { it.label },
                            onSelect = onCategoryChange,
                        )
                    }
                }
            }
        }

        activeStudioJob?.let { job ->
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentTint = cs.primary,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = job.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = job.statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${job.progress.roundToInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (job.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = cs.primary,
                            trackColor = cs.onSurface.copy(alpha = 0.14f),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onCancelStudio) {
                                Text("Cancel", color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (selection != null) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SectionLabel("${activeCategory.label} tools")

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableTools.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { tool ->
                                        StudioToolTile(
                                            tool = tool,
                                            selected = selectedTool == tool,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedTool = tool },
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        HairlineDivider()

                        Text(
                            text = selectedTool.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )

                        when (selectedTool) {
                            StudioTool.COMPRESS_VIDEO -> {
                                PillSelectorRow(
                                    options = VideoCompressPreset.entries,
                                    selected = compressPreset,
                                    labelOf = { it.label },
                                    onSelect = { compressPreset = it },
                                )
                                if (compressPreset == VideoCompressPreset.CUSTOM) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(subCardShape)
                                            .background(subCardBg)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text("Compression CRF", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                            Text(
                                                "CRF $customCrf (${if (customCrf <= 22) "Sharp" else if (customCrf <= 28) "Balanced" else "Smaller"})",
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                        Slider(
                                            value = customCrf.toFloat(),
                                            onValueChange = { customCrf = it.roundToInt() },
                                            valueRange = 16f..40f,
                                            colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                                        )
                                        OutlinedTextField(
                                            value = customCompressMaxWidth,
                                            onValueChange = { customCompressMaxWidth = it },
                                            label = { Text("Max width px (optional, e.g. 1080)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = fieldShape,
                                            colors = fieldColors,
                                        )
                                    }
                                }
                            }

                            StudioTool.RESIZE_VIDEO, StudioTool.RESIZE_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageResizePreset.entries,
                                    selected = imageResize,
                                    labelOf = { it.label },
                                    onSelect = { imageResize = it },
                                )
                                if (imageResize == ImageResizePreset.CUSTOM) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(subCardShape)
                                            .background(subCardBg)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        SegmentedRow(
                                            options = listOf(false, true),
                                            selected = customResizeByPercent,
                                            labelOf = { if (it) "By Scale %" else "By Pixels (px)" },
                                            onSelect = { customResizeByPercent = it },
                                        )
                                        if (!customResizeByPercent) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = customWidthPx,
                                                    onValueChange = { customWidthPx = it },
                                                    label = { Text("Width px") },
                                                    placeholder = { Text("auto") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f),
                                                    shape = fieldShape,
                                                    colors = fieldColors,
                                                )
                                                OutlinedTextField(
                                                    value = customHeightPx,
                                                    onValueChange = { customHeightPx = it },
                                                    label = { Text("Height px") },
                                                    placeholder = { Text("auto") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f),
                                                    shape = fieldShape,
                                                    colors = fieldColors,
                                                )
                                            }
                                            Text(
                                                text = "Leave width or height blank to keep aspect ratio automatically.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("Scale percentage", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                                Text("$customScalePercent%", fontWeight = FontWeight.Bold, color = cs.primary)
                                            }
                                            Slider(
                                                value = customScalePercent.toFloat(),
                                                onValueChange = { customScalePercent = it.roundToInt() },
                                                valueRange = 10f..200f,
                                                colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                                            )
                                        }
                                    }
                                }
                            }

                            StudioTool.CROP_VIDEO, StudioTool.CROP_IMAGE -> {
                                PillSelectorRow(
                                    options = AspectRatioPreset.entries,
                                    selected = aspectRatioPreset,
                                    labelOf = { it.label },
                                    onSelect = { aspectRatioPreset = it },
                                )
                                if (aspectRatioPreset == AspectRatioPreset.CUSTOM) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = customCropW,
                                            onValueChange = { customCropW = it },
                                            label = { Text("Width ratio") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape,
                                            colors = fieldColors,
                                        )
                                        OutlinedTextField(
                                            value = customCropH,
                                            onValueChange = { customCropH = it },
                                            label = { Text("Height ratio") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f),
                                            shape = fieldShape,
                                            colors = fieldColors,
                                        )
                                    }
                                }
                            }

                            StudioTool.VIDEO_TO_GIF, StudioTool.VIDEO_TO_WEBP -> {
                                SectionLabel("Output size & frame rate")
                                PillSelectorRow(
                                    options = listOf(360, 480, 640, -1),
                                    selected = if (useCustomGif) -1 else gifWidth,
                                    labelOf = { if (it == -1) "Custom" else "${it}px" },
                                    onSelect = {
                                        if (it == -1) useCustomGif = true else {
                                            useCustomGif = false
                                            gifWidth = it
                                        }
                                    },
                                )
                                if (!useCustomGif) {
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
                                            label = { Text("Width px (160–1080)") },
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
                                TimeRangeFields(
                                    startTime = startTime,
                                    endTime = endTime,
                                    startLabel = "Start (optional)",
                                    endLabel = "End (optional)",
                                    onStartChange = { startTime = it },
                                    onEndChange = { endTime = it },
                                )
                            }

                            StudioTool.EXTRACT_AUDIO, StudioTool.CONVERT_AUDIO -> {
                                PillSelectorRow(
                                    options = AudioFormat.entries,
                                    selected = audioFormat,
                                    labelOf = { it.label },
                                    onSelect = { audioFormat = it },
                                )
                            }

                            StudioTool.TRIM_VIDEO, StudioTool.TRIM_AUDIO -> {
                                TimeRangeFields(
                                    startTime = startTime,
                                    endTime = endTime,
                                    startLabel = "Start (00:05)",
                                    endLabel = "End (00:30)",
                                    onStartChange = { startTime = it },
                                    onEndChange = { endTime = it },
                                )
                            }

                            StudioTool.RINGTONE_MAKER -> {
                                TimeRangeFields(
                                    startTime = startTime,
                                    endTime = endTime,
                                    startLabel = "Start (00:15)",
                                    endLabel = "End (optional, max 30s)",
                                    onStartChange = { startTime = it },
                                    onEndChange = { endTime = it },
                                )
                                SegmentedRow(
                                    options = listOf(AudioFormat.MP3, AudioFormat.M4A),
                                    selected = if (audioFormat == AudioFormat.M4A) AudioFormat.M4A else AudioFormat.MP3,
                                    labelOf = { it.label },
                                    onSelect = { audioFormat = it },
                                )
                            }

                            StudioTool.CHANGE_VIDEO_SPEED, StudioTool.CHANGE_AUDIO_SPEED -> {
                                val presets = if (selectedTool == StudioTool.CHANGE_VIDEO_SPEED) {
                                    listOf(0.5f, 1.25f, 1.5f, 2.0f)
                                } else {
                                    listOf(0.75f, 1.25f, 1.5f, 2.0f)
                                }
                                PillSelectorRow(
                                    options = presets,
                                    selected = speedFactor,
                                    labelOf = { "${it}x" },
                                    onSelect = { speedFactor = it },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Custom speed", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                    Text(
                                        text = String.format(Locale.US, "%.2fx", speedFactor),
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                    )
                                }
                                Slider(
                                    value = speedFactor,
                                    onValueChange = { speedFactor = (it * 20f).roundToInt() / 20f },
                                    valueRange = 0.25f..4.0f,
                                    colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                                )
                            }

                            StudioTool.ROTATE_VIDEO, StudioTool.ROTATE_IMAGE -> {
                                PillSelectorRow(
                                    options = RotateOption.entries,
                                    selected = rotateOption,
                                    labelOf = { it.label },
                                    onSelect = { rotateOption = it },
                                )
                            }

                            StudioTool.CONVERT_VIDEO -> {
                                PillSelectorRow(
                                    options = VideoOutputFormat.entries,
                                    selected = videoFormat,
                                    labelOf = { it.label },
                                    onSelect = { videoFormat = it },
                                )
                            }

                            StudioTool.EXTRACT_FRAME -> {
                                OutlinedTextField(
                                    value = startTime,
                                    onValueChange = { startTime = it },
                                    label = { Text("Timestamp (e.g. 00:05 or 5)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = fieldShape,
                                    colors = fieldColors,
                                )
                                SegmentedRow(
                                    options = listOf(true, false),
                                    selected = frameAsPng,
                                    labelOf = { if (it) "PNG (Lossless)" else "JPG" },
                                    onSelect = { frameAsPng = it },
                                )
                            }

                            StudioTool.CONVERT_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageOutputFormat.entries,
                                    selected = imageFormat,
                                    labelOf = { it.label },
                                    onSelect = { imageFormat = it },
                                )
                            }

                            StudioTool.COMPRESS_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageCompressPreset.entries,
                                    selected = imageCompress,
                                    labelOf = { it.label },
                                    onSelect = { imageCompress = it },
                                )
                                if (imageCompress == ImageCompressPreset.CUSTOM) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Custom image quality", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                        Text("$customImageQualityPct%", fontWeight = FontWeight.Bold, color = cs.primary)
                                    }
                                    Slider(
                                        value = customImageQualityPct.toFloat(),
                                        onValueChange = { customImageQualityPct = it.roundToInt() },
                                        valueRange = 10f..100f,
                                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                                    )
                                }
                            }

                            StudioTool.IMAGE_FILTER -> {
                                PillSelectorRow(
                                    options = ImageFilterPreset.entries,
                                    selected = imageFilter,
                                    labelOf = { it.label },
                                    onSelect = { imageFilter = it },
                                )
                            }

                            StudioTool.ADJUST_VOLUME -> {
                                PillSelectorRow(
                                    options = VolumePreset.entries,
                                    selected = volumePreset,
                                    labelOf = { it.label },
                                    onSelect = { volumePreset = it },
                                )
                                if (volumePreset == VolumePreset.CUSTOM) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Custom volume", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                        Text("$customVolumePct%", fontWeight = FontWeight.Bold, color = cs.primary)
                                    }
                                    Slider(
                                        value = customVolumePct.toFloat(),
                                        onValueChange = { customVolumePct = it.roundToInt() },
                                        valueRange = 10f..300f,
                                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                                    )
                                }
                            }

                            StudioTool.WHATSAPP_VIDEO,
                            StudioTool.MUTE_VIDEO,
                            StudioTool.REVERSE_VIDEO,
                            StudioTool.BASS_BOOST -> Unit
                        }

                        if (activeStudioJob == null) {
                            Button(
                                onClick = { onRunStudio(selection, buildRequest()) },
                                enabled = engineReady,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                            ) {
                                Text("Run ${selectedTool.label}", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToolTile(
    tool: StudioTool,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val cs = MaterialTheme.colorScheme
    val isLight = isLightAppearance(prefs)
    val shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))

    val bg = when {
        selected -> cs.primary.copy(alpha = if (isLight) 0.16f else 0.24f)
        isLight -> Color(0xFFF0F2F7)
        else -> Color(0xFF191E2A)
    }
    val border = when {
        selected -> cs.primary.copy(alpha = 0.85f)
        isLight -> Color(0x220A0D14)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .liquidGlassRim(shape)
            .border(0.85.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = toolIcon(tool),
            contentDescription = null,
            tint = if (selected) cs.primary else cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = tool.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) cs.primary else cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun toolIcon(tool: StudioTool): ImageVector {
    return when (tool) {
        StudioTool.COMPRESS_VIDEO, StudioTool.COMPRESS_IMAGE -> Icons.Rounded.Compress
        StudioTool.WHATSAPP_VIDEO -> Icons.Rounded.Chat
        StudioTool.RESIZE_VIDEO, StudioTool.RESIZE_IMAGE -> Icons.Rounded.PhotoSizeSelectLarge
        StudioTool.CROP_VIDEO, StudioTool.CROP_IMAGE -> Icons.Rounded.Crop
        StudioTool.VIDEO_TO_GIF, StudioTool.VIDEO_TO_WEBP -> Icons.Rounded.Gif
        StudioTool.EXTRACT_AUDIO, StudioTool.CONVERT_AUDIO -> Icons.Rounded.AudioFile
        StudioTool.TRIM_VIDEO, StudioTool.TRIM_AUDIO -> Icons.Rounded.ContentCut
        StudioTool.RINGTONE_MAKER -> Icons.Rounded.MusicNote
        StudioTool.MUTE_VIDEO -> Icons.Rounded.VolumeOff
        StudioTool.CHANGE_VIDEO_SPEED, StudioTool.CHANGE_AUDIO_SPEED, StudioTool.REVERSE_VIDEO -> Icons.Rounded.FastForward
        StudioTool.ROTATE_VIDEO, StudioTool.ROTATE_IMAGE -> Icons.Rounded.RotateRight
        StudioTool.CONVERT_VIDEO, StudioTool.CONVERT_IMAGE -> Icons.Rounded.SwapHoriz
        StudioTool.EXTRACT_FRAME -> Icons.Rounded.PhotoCamera
        StudioTool.IMAGE_FILTER -> Icons.Rounded.AutoFixHigh
        StudioTool.ADJUST_VOLUME -> Icons.Rounded.VolumeUp
        StudioTool.BASS_BOOST -> Icons.Rounded.GraphicEq
    }
}

@Composable
private fun TimeRangeFields(
    startTime: String,
    endTime: String,
    startLabel: String,
    endLabel: String,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
) {
    val prefs = LocalUiPrefs.current
    val shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle))
    val colors = glassTextFieldColors()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = startTime,
            onValueChange = onStartChange,
            label = { Text(startLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = shape,
            colors = colors,
        )
        OutlinedTextField(
            value = endTime,
            onValueChange = onEndChange,
            label = { Text(endLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = shape,
            colors = colors,
        )
    }
}
