package com.samarth.dropdl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.samarth.dropdl.util.AudioFormat
import kotlin.math.roundToInt

@Composable
fun StudioTab(
    selection: StudioSelection?,
    activeStudioJob: ActiveStudioJob?,
    engineReady: Boolean,
    onPickFile: () -> Unit,
    onCategoryChange: (StudioCategory) -> Unit,
    onRunStudio: (StudioSelection, StudioRequest) -> Unit,
    onCancelStudio: () -> Unit
) {
    val activeCategory = selection?.category ?: StudioCategory.VIDEO
    val availableTools = StudioTool.forCategory(activeCategory)
    var selectedTool by rememberSaveable { mutableStateOf(StudioTool.COMPRESS_VIDEO) }

    LaunchedEffect(activeCategory) {
        if (selectedTool.category != activeCategory) {
            selectedTool = availableTools.first()
        }
    }

    var compressPreset by rememberSaveable { mutableStateOf(VideoCompressPreset.MEDIUM) }
    var gifFps by rememberSaveable { mutableIntStateOf(12) }
    var gifWidth by rememberSaveable { mutableIntStateOf(480) }
    var startTime by rememberSaveable { mutableStateOf("") }
    var endTime by rememberSaveable { mutableStateOf("") }
    var speedFactor by rememberSaveable { mutableFloatStateOf(1.5f) }
    var rotateOption by rememberSaveable { mutableStateOf(RotateOption.CW_90) }
    var videoFormat by rememberSaveable { mutableStateOf(VideoOutputFormat.MP4) }
    var audioFormat by rememberSaveable { mutableStateOf(AudioFormat.MP3) }
    var frameAsPng by rememberSaveable { mutableStateOf(true) }
    var imageFormat by rememberSaveable { mutableStateOf(ImageOutputFormat.JPG) }
    var imageResize by rememberSaveable { mutableStateOf(ImageResizePreset.W1280) }
    var imageCompress by rememberSaveable { mutableStateOf(ImageCompressPreset.MEDIUM) }
    var imageFilter by rememberSaveable { mutableStateOf(ImageFilterPreset.GRAYSCALE) }
    var volumePreset by rememberSaveable { mutableStateOf(VolumePreset.NORMALIZE) }

    fun buildRequest(): StudioRequest {
        return StudioRequest(
            tool = selectedTool,
            compressPreset = compressPreset,
            gifFps = gifFps,
            gifWidth = gifWidth,
            startTime = startTime,
            endTime = endTime,
            speedFactor = speedFactor,
            rotateOption = rotateOption,
            videoFormat = videoFormat,
            audioFormat = audioFormat,
            frameAsPng = frameAsPng,
            imageFormat = imageFormat,
            imageResize = imageResize,
            imageCompress = imageCompress,
            imageFilter = imageFilter,
            volumePreset = volumePreset
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                onClick = onPickFile,
                shape = RoundedCornerShape(16.dp),
                color = DropDLInkElevated,
                border = BorderStroke(1.dp, if (selection == null) Color(0xFF34446B) else DropDLInkLine)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(DropDLInk),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (selection?.category) {
                                    StudioCategory.VIDEO -> Icons.Rounded.Movie
                                    StudioCategory.IMAGE -> Icons.Rounded.Image
                                    StudioCategory.AUDIO -> Icons.Rounded.GraphicEq
                                    null -> Icons.Rounded.FolderOpen
                                },
                                contentDescription = null,
                                tint = DropDLCoral
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selection?.displayName ?: "Pick a video, photo, or audio file",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selection == null) {
                                    "Tap to browse · powered locally by FFmpeg"
                                } else {
                                    "Tap to switch file"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = DropDLMutedLight
                            )
                        }
                    }

                    if (selection != null) {
                        SegmentedRow(
                            options = StudioCategory.entries,
                            selected = activeCategory,
                            labelOf = { it.label },
                            onSelect = onCategoryChange,
                            darkSurface = true
                        )
                    }
                }
            }
        }

        activeStudioJob?.let { job ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DropDLInkElevated,
                    border = BorderStroke(1.dp, DropDLCoral)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = job.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = job.statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DropDLMutedLight
                                )
                            }
                            Text(
                                text = "${job.progress.roundToInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = DropDLCoral
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (job.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = DropDLCoral,
                            trackColor = DropDLInkLine
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onCancelStudio) {
                                Text("Cancel", color = DropDLMutedLight)
                            }
                        }
                    }
                }
            }
        }

        if (selection != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DropDLPaper
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionLabel("${activeCategory.label} tools")

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableTools.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { tool ->
                                        StudioToolTile(
                                            tool = tool,
                                            selected = selectedTool == tool,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedTool = tool }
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
                            color = DropDLMuted
                        )

                        when (selectedTool) {
                            StudioTool.COMPRESS_VIDEO -> {
                                PillSelectorRow(
                                    options = VideoCompressPreset.entries,
                                    selected = compressPreset,
                                    labelOf = { it.label },
                                    onSelect = { compressPreset = it }
                                )
                            }

                            StudioTool.VIDEO_TO_GIF -> {
                                SectionLabel("GIF size & frame rate")
                                PillSelectorRow(
                                    options = listOf(360, 480, 640),
                                    selected = gifWidth,
                                    labelOf = { "${it}px" },
                                    onSelect = { gifWidth = it }
                                )
                                PillSelectorRow(
                                    options = listOf(10, 12, 15),
                                    selected = gifFps,
                                    labelOf = { "$it fps" },
                                    onSelect = { gifFps = it }
                                )
                                TimeRangeFields(
                                    startTime = startTime,
                                    endTime = endTime,
                                    startLabel = "Start (optional)",
                                    endLabel = "End (optional)",
                                    onStartChange = { startTime = it },
                                    onEndChange = { endTime = it }
                                )
                            }

                            StudioTool.EXTRACT_AUDIO, StudioTool.CONVERT_AUDIO -> {
                                PillSelectorRow(
                                    options = AudioFormat.entries,
                                    selected = audioFormat,
                                    labelOf = { it.label },
                                    onSelect = { audioFormat = it }
                                )
                            }

                            StudioTool.TRIM_VIDEO, StudioTool.TRIM_AUDIO -> {
                                TimeRangeFields(
                                    startTime = startTime,
                                    endTime = endTime,
                                    startLabel = "Start (00:05)",
                                    endLabel = "End (00:30)",
                                    onStartChange = { startTime = it },
                                    onEndChange = { endTime = it }
                                )
                            }

                            StudioTool.CHANGE_VIDEO_SPEED -> {
                                PillSelectorRow(
                                    options = listOf(0.5f, 1.25f, 1.5f, 2.0f),
                                    selected = speedFactor,
                                    labelOf = { "${it}x" },
                                    onSelect = { speedFactor = it }
                                )
                            }

                            StudioTool.CHANGE_AUDIO_SPEED -> {
                                PillSelectorRow(
                                    options = listOf(0.75f, 1.25f, 1.5f, 2.0f),
                                    selected = speedFactor,
                                    labelOf = { "${it}x" },
                                    onSelect = { speedFactor = it }
                                )
                            }

                            StudioTool.ROTATE_VIDEO, StudioTool.ROTATE_IMAGE -> {
                                PillSelectorRow(
                                    options = RotateOption.entries,
                                    selected = rotateOption,
                                    labelOf = { it.label },
                                    onSelect = { rotateOption = it }
                                )
                            }

                            StudioTool.CONVERT_VIDEO -> {
                                PillSelectorRow(
                                    options = VideoOutputFormat.entries,
                                    selected = videoFormat,
                                    labelOf = { it.label },
                                    onSelect = { videoFormat = it }
                                )
                            }

                            StudioTool.EXTRACT_FRAME -> {
                                OutlinedTextField(
                                    value = startTime,
                                    onValueChange = { startTime = it },
                                    label = { Text("Timestamp (e.g. 00:05 or 5)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = DropDLBlue,
                                        unfocusedBorderColor = DropDLLine
                                    )
                                )
                                SegmentedRow(
                                    options = listOf(true, false),
                                    selected = frameAsPng,
                                    labelOf = { if (it) "PNG (Lossless)" else "JPG" },
                                    onSelect = { frameAsPng = it }
                                )
                            }

                            StudioTool.CONVERT_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageOutputFormat.entries,
                                    selected = imageFormat,
                                    labelOf = { it.label },
                                    onSelect = { imageFormat = it }
                                )
                            }

                            StudioTool.RESIZE_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageResizePreset.entries,
                                    selected = imageResize,
                                    labelOf = { it.label },
                                    onSelect = { imageResize = it }
                                )
                            }

                            StudioTool.COMPRESS_IMAGE -> {
                                PillSelectorRow(
                                    options = ImageCompressPreset.entries,
                                    selected = imageCompress,
                                    labelOf = { it.label },
                                    onSelect = { imageCompress = it }
                                )
                            }

                            StudioTool.IMAGE_FILTER -> {
                                PillSelectorRow(
                                    options = ImageFilterPreset.entries,
                                    selected = imageFilter,
                                    labelOf = { it.label },
                                    onSelect = { imageFilter = it }
                                )
                            }

                            StudioTool.ADJUST_VOLUME -> {
                                PillSelectorRow(
                                    options = VolumePreset.entries,
                                    selected = volumePreset,
                                    labelOf = { it.label },
                                    onSelect = { volumePreset = it }
                                )
                            }

                            StudioTool.MUTE_VIDEO, StudioTool.REVERSE_VIDEO -> Unit
                        }

                        if (activeStudioJob == null) {
                            Button(
                                onClick = { onRunStudio(selection, buildRequest()) },
                                enabled = engineReady,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DropDLCoral,
                                    contentColor = Color.White
                                )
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
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) DropDLInk else DropDLCloud,
        border = BorderStroke(1.dp, if (selected) DropDLInk else DropDLLine)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = toolIcon(tool),
                contentDescription = null,
                tint = if (selected) DropDLCoral else DropDLInk,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else DropDLInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun toolIcon(tool: StudioTool): ImageVector {
    return when (tool) {
        StudioTool.COMPRESS_VIDEO, StudioTool.COMPRESS_IMAGE -> Icons.Rounded.Compress
        StudioTool.VIDEO_TO_GIF -> Icons.Rounded.Gif
        StudioTool.EXTRACT_AUDIO, StudioTool.CONVERT_AUDIO -> Icons.Rounded.AudioFile
        StudioTool.TRIM_VIDEO, StudioTool.TRIM_AUDIO -> Icons.Rounded.ContentCut
        StudioTool.MUTE_VIDEO -> Icons.Rounded.VolumeOff
        StudioTool.CHANGE_VIDEO_SPEED, StudioTool.CHANGE_AUDIO_SPEED, StudioTool.REVERSE_VIDEO -> Icons.Rounded.FastForward
        StudioTool.ROTATE_VIDEO, StudioTool.ROTATE_IMAGE -> Icons.Rounded.RotateRight
        StudioTool.CONVERT_VIDEO, StudioTool.CONVERT_IMAGE -> Icons.Rounded.SwapHoriz
        StudioTool.EXTRACT_FRAME -> Icons.Rounded.PhotoCamera
        StudioTool.RESIZE_IMAGE -> Icons.Rounded.PhotoSizeSelectLarge
        StudioTool.IMAGE_FILTER -> Icons.Rounded.AutoFixHigh
        StudioTool.ADJUST_VOLUME -> Icons.Rounded.VolumeUp
    }
}

@Composable
private fun TimeRangeFields(
    startTime: String,
    endTime: String,
    startLabel: String,
    endLabel: String,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = startTime,
            onValueChange = onStartChange,
            label = { Text(startLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DropDLBlue,
                unfocusedBorderColor = DropDLLine
            )
        )
        OutlinedTextField(
            value = endTime,
            onValueChange = onEndChange,
            label = { Text(endLabel) },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DropDLBlue,
                unfocusedBorderColor = DropDLLine
            )
        )
    }
}
