package com.samarth.dropdl.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.samarth.dropdl.data.DeleteFileResult
import com.samarth.dropdl.data.DownloadHistoryStore
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.data.MediaExporter
import com.samarth.dropdl.data.RecordStatus
import com.samarth.dropdl.ffmpeg.FfmpegCommandBuilder
import com.samarth.dropdl.ffmpeg.FfmpegRunner
import com.samarth.dropdl.ffmpeg.StudioCategory
import com.samarth.dropdl.ffmpeg.StudioRequest
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.DownloadMode
import com.samarth.dropdl.util.DownloadOptions
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class UpdateChannelOption(val label: String, val channel: YoutubeDL.UpdateChannel) {
    STABLE("Stable (Recommended)", YoutubeDL.UpdateChannel.STABLE),
    NIGHTLY("Nightly (Latest fixes)", YoutubeDL.UpdateChannel.NIGHTLY)
}

data class MediaPreview(
    val url: String,
    val title: String,
    val uploader: String?,
    val durationText: String,
    val thumbnailUrl: String?,
    val isPlaylist: Boolean = false
)

data class ActiveDownload(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val progress: Float,
    val statusText: String,
    val etaSeconds: Long
)

data class ActiveStudioJob(
    val id: String,
    val title: String,
    val progress: Float,
    val statusText: String
)

data class StudioSelection(
    val uri: String,
    val displayName: String,
    val category: StudioCategory
)

data class DownloadUiState(
    val engineReady: Boolean = false,
    val engineVersion: String? = null,
    val engineInitError: String? = null,
    val updateChannel: UpdateChannelOption = UpdateChannelOption.STABLE,
    val isUpdatingEngine: Boolean = false,
    val isFetchingPreview: Boolean = false,
    val isSavingThumbnail: Boolean = false,
    val preview: MediaPreview? = null,
    val previewError: String? = null,
    val activeDownload: ActiveDownload? = null,
    val activeStudioJob: ActiveStudioJob? = null,
    val studioSelection: StudioSelection? = null,
    val history: List<DownloadRecord> = emptyList(),
    val statusBanner: String? = null
)

/**
 * Shared repository coordinating yt-dlp previews, auto-updates, foreground downloads,
 * FFmpeg Studio jobs, and real file deletion from Android storage.
 */
class DownloadRepository(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val historyStore = DownloadHistoryStore(appContext)

    private val initialChannel = runCatching {
        UpdateChannelOption.valueOf(prefs.getString(KEY_UPDATE_CHANNEL, UpdateChannelOption.STABLE.name)!!)
    }.getOrDefault(UpdateChannelOption.STABLE)

    private val _uiState = MutableStateFlow(
        DownloadUiState(
            updateChannel = initialChannel,
            history = historyStore.load()
        )
    )
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    @Volatile
    private var cancelledJobId: String? = null

    @Volatile
    private var cancelledStudioId: String? = null

    private var pendingDeleteRecordId: String? = null

    fun setEngineState(ready: Boolean, version: String?, error: String?) {
        _uiState.update {
            it.copy(
                engineReady = ready,
                engineVersion = version,
                engineInitError = error
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun setBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun clearPreviewError() {
        _uiState.update { it.copy(previewError = null) }
    }

    fun setStudioSelection(context: Context, uri: Uri, forcedCategory: StudioCategory? = null) {
        val displayName = resolveDisplayName(context, uri)
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val category = forcedCategory ?: when {
            mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "opus", "flac", "ogg", "aac") ->
                StudioCategory.AUDIO
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif") ->
                StudioCategory.IMAGE
            else -> StudioCategory.VIDEO
        }
        _uiState.update {
            it.copy(
                studioSelection = StudioSelection(
                    uri = uri.toString(),
                    displayName = displayName,
                    category = category
                )
            )
        }
    }

    fun setStudioCategory(category: StudioCategory) {
        _uiState.update { state ->
            val current = state.studioSelection ?: return@update state
            state.copy(studioSelection = current.copy(category = category))
        }
    }

    fun fetchDetails(url: String) {
        if (!_uiState.value.engineReady) {
            _uiState.update {
                it.copy(previewError = _uiState.value.engineInitError ?: "Download engine is still starting.")
            }
            return
        }
        scope.launch {
            _uiState.update { it.copy(isFetchingPreview = true, previewError = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val info = YoutubeDL.getInstance().getInfo(url)
                    MediaPreview(
                        url = url,
                        title = info.title?.takeIf { t -> t.isNotBlank() } ?: "Media ready",
                        uploader = info.uploader?.takeIf { u -> u.isNotBlank() },
                        durationText = DownloadOptions.formatDuration(info.duration),
                        thumbnailUrl = info.thumbnail?.takeIf { th -> th.isNotBlank() },
                        isPlaylist = url.contains("list=", ignoreCase = true)
                    )
                }
            }
            result.onSuccess { preview ->
                _uiState.update {
                    it.copy(
                        isFetchingPreview = false,
                        preview = preview,
                        previewError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFetchingPreview = false,
                        preview = null,
                        previewError = friendlyError(err)
                    )
                }
            }
        }
    }

    fun savePreviewThumbnail(context: Context) {
        val preview = _uiState.value.preview ?: return
        val thumbUrl = preview.thumbnailUrl ?: return
        if (_uiState.value.isSavingThumbnail) return
        scope.launch {
            _uiState.update { it.copy(isSavingThumbnail = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    MediaExporter.saveThumbnailFromUrl(context, thumbUrl, preview.title)
                }
            }
            result.onSuccess { exported ->
                val record = DownloadRecord(
                    id = UUID.randomUUID().toString().replace("-", ""),
                    url = preview.url,
                    title = "${preview.title} (Thumbnail)",
                    thumbnailUrl = thumbUrl,
                    mode = DownloadMode.VIDEO,
                    category = MediaCategory.IMAGE,
                    fileName = exported.fileName,
                    contentUri = exported.uri.toString(),
                    mimeType = exported.mimeType,
                    fileSizeBytes = exported.sizeBytes,
                    sourceLabel = "Thumbnail",
                    status = RecordStatus.COMPLETE
                )
                _uiState.update { state ->
                    val updated = (listOf(record) + state.history).take(150)
                    historyStore.save(updated)
                    state.copy(
                        isSavingThumbnail = false,
                        history = updated,
                        statusBanner = "Saved thumbnail to Pictures/DropDL"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSavingThumbnail = false,
                        statusBanner = "Could not save thumbnail: ${friendlyError(err)}"
                    )
                }
            }
        }
    }

    fun autoUpdateEngineIfDue() {
        val lastCheck = prefs.getLong(KEY_LAST_UPDATE_MS, 0L)
        val elapsed = System.currentTimeMillis() - lastCheck
        if (elapsed < AUTO_UPDATE_INTERVAL_MS) return
        updateEngine(channel = _uiState.value.updateChannel, silent = true)
    }

    fun updateEngine(channel: UpdateChannelOption = _uiState.value.updateChannel, silent: Boolean = false) {
        if (_uiState.value.isUpdatingEngine || !_uiState.value.engineReady) return
        prefs.edit().putString(KEY_UPDATE_CHANNEL, channel.name).apply()
        scope.launch {
            _uiState.update {
                it.copy(
                    updateChannel = channel,
                    isUpdatingEngine = true,
                    statusBanner = if (silent) it.statusBanner else "Checking for yt-dlp (${channel.name.lowercase()}) updates..."
                )
            }
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    YoutubeDL.getInstance().updateYoutubeDL(appContext, channel.channel)
                }
            }
            outcome.onSuccess { status ->
                prefs.edit().putLong(KEY_LAST_UPDATE_MS, System.currentTimeMillis()).apply()
                val version = runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull()
                val msg = when {
                    status == YoutubeDL.UpdateStatus.DONE ->
                        "yt-dlp updated${if (!version.isNullOrBlank()) " to $version" else ""}!"
                    silent -> null
                    status == YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE ->
                        "yt-dlp is already up to date${if (!version.isNullOrBlank()) " ($version)" else ""}."
                    else -> "Update check finished."
                }
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        engineVersion = version ?: it.engineVersion,
                        statusBanner = msg ?: it.statusBanner
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        statusBanner = if (silent) it.statusBanner else "Update failed: ${friendlyError(err)}"
                    )
                }
            }
        }
    }

    fun startDownload(context: Context, config: DownloadConfig) {
        if (_uiState.value.activeDownload != null) {
            _uiState.update { it.copy(statusBanner = "A download is already in progress.") }
            return
        }
        val trimError = DownloadOptions.validateTrimRange(config)
        if (trimError != null) {
            _uiState.update { it.copy(statusBanner = trimError) }
            return
        }

        val jobId = UUID.randomUUID().toString().replace("-", "")
        val currentPreview = _uiState.value.preview?.takeIf { it.url == config.url }
        cancelledJobId = null

        _uiState.update {
            it.copy(
                statusBanner = null,
                activeDownload = ActiveDownload(
                    id = jobId,
                    url = config.url,
                    title = currentPreview?.title ?: "Preparing download...",
                    thumbnailUrl = currentPreview?.thumbnailUrl,
                    progress = 0f,
                    statusText = "Starting...",
                    etaSeconds = -1L
                )
            )
        }

        val intent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_START
            putExtra(DownloadService.EXTRA_JOB_ID, jobId)
            putExtra(DownloadService.EXTRA_CONFIG, config)
            putExtra(DownloadService.EXTRA_TITLE, currentPreview?.title)
            putExtra(DownloadService.EXTRA_THUMBNAIL, currentPreview?.thumbnailUrl)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun cancelActiveDownload(context: Context) {
        val active = _uiState.value.activeDownload ?: return
        cancelledJobId = active.id
        _uiState.update {
            it.copy(activeDownload = active.copy(statusText = "Cancelling..."))
        }
        scope.launch(Dispatchers.IO) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(active.id) }
            runCatching { FfmpegRunner.cancel(active.id) }
        }
        val intent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_CANCEL
            putExtra(DownloadService.EXTRA_JOB_ID, active.id)
        }
        context.startService(intent)
    }

    fun runStudioJob(context: Context, selection: StudioSelection, request: StudioRequest) {
        if (_uiState.value.activeStudioJob != null) {
            _uiState.update { it.copy(statusBanner = "FFmpeg Studio is already processing a file.") }
            return
        }
        val validationError = FfmpegCommandBuilder.validate(request)
        if (validationError != null) {
            _uiState.update { it.copy(statusBanner = validationError) }
            return
        }

        val jobId = UUID.randomUUID().toString().replace("-", "")
        cancelledStudioId = null
        _uiState.update {
            it.copy(
                statusBanner = null,
                activeStudioJob = ActiveStudioJob(
                    id = jobId,
                    title = "${request.tool.label}: ${selection.displayName}",
                    progress = 0f,
                    statusText = "Preparing file..."
                )
            )
        }

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                executeStudioOnIo(context, jobId, selection, request)
            }
            result.onSuccess { record ->
                _uiState.update { state ->
                    val updated = (listOf(record) + state.history).take(150)
                    historyStore.save(updated)
                    state.copy(
                        activeStudioJob = null,
                        history = updated,
                        statusBanner = "Saved ${record.fileName ?: "output"} to ${record.category.folderLabel}"
                    )
                }
            }.onFailure { err ->
                val wasCancelled = cancelledStudioId == jobId
                _uiState.update {
                    it.copy(
                        activeStudioJob = null,
                        statusBanner = if (wasCancelled) "FFmpeg processing cancelled." else "FFmpeg error: ${friendlyError(err)}"
                    )
                }
            }
        }
    }

    fun cancelStudioJob() {
        val active = _uiState.value.activeStudioJob ?: return
        cancelledStudioId = active.id
        _uiState.update {
            it.copy(activeStudioJob = active.copy(statusText = "Cancelling..."))
        }
        scope.launch(Dispatchers.IO) {
            FfmpegRunner.cancel(active.id)
        }
    }

    private fun executeStudioOnIo(
        context: Context,
        jobId: String,
        selection: StudioSelection,
        request: StudioRequest
    ): Result<DownloadRecord> {
        val workDir = File(context.cacheDir, "studio/$jobId").apply { mkdirs() }
        return try {
            val uri = Uri.parse(selection.uri)
            val rawExt = selection.displayName.substringAfterLast('.', "").lowercase().ifBlank {
                when (selection.category) {
                    StudioCategory.AUDIO -> "mp3"
                    StudioCategory.IMAGE -> "jpg"
                    StudioCategory.VIDEO -> "mp4"
                }
            }
            val inputFile = File(workDir, "input.$rawExt")
            context.contentResolver.openInputStream(uri)?.use { input ->
                inputFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Could not read selected file.")

            if (cancelledStudioId == jobId) error("Cancelled")

            val outExt = FfmpegCommandBuilder.outputExtension(request, rawExt)
            val baseName = selection.displayName
                .substringBeforeLast('.')
                .replace(Regex("""[^\w\- ]+"""), "")
                .trim()
                .ifBlank { "dropdl_edit" }
                .take(50)
            val toolTag = request.tool.name.lowercase().replace('_', '-')
            val outputFile = File(workDir, "${baseName}_${toolTag}.$outExt")

            val onProgress: (Float, String) -> Unit = { pct, status ->
                _uiState.update { state ->
                    val current = state.activeStudioJob
                    if (current == null || current.id != jobId) state
                    else state.copy(
                        activeStudioJob = current.copy(
                            progress = if (pct >= 0f) pct else current.progress,
                            statusText = status
                        )
                    )
                }
            }

            var args = FfmpegCommandBuilder.buildArgs(inputFile.absolutePath, outputFile.absolutePath, request, hasAudio = true)
            var res = FfmpegRunner.run(context, jobId, args, onProgress)
            if (res.exitCode != 0 && cancelledStudioId != jobId && res.errorTail.contains("matches no streams", ignoreCase = true)) {
                args = FfmpegCommandBuilder.buildArgs(inputFile.absolutePath, outputFile.absolutePath, request, hasAudio = false)
                res = FfmpegRunner.run(context, jobId, args, onProgress)
            }

            if (cancelledStudioId == jobId) error("Cancelled")
            if (res.exitCode != 0 || !outputFile.isFile || outputFile.length() == 0L) {
                val msg = res.errorTail.lineSequence().lastOrNull { it.isNotBlank() } ?: "FFmpeg exited with code ${res.exitCode}"
                error(msg)
            }

            val category = FfmpegCommandBuilder.outputCategory(request)
            val exported = MediaExporter.exportMedia(context, outputFile, category)
            val mode = when (category) {
                MediaCategory.AUDIO -> DownloadMode.AUDIO
                MediaCategory.GIF -> DownloadMode.GIF
                else -> DownloadMode.VIDEO
            }
            Result.success(
                DownloadRecord(
                    id = jobId,
                    url = selection.uri,
                    title = "${request.tool.label} • ${selection.displayName}",
                    thumbnailUrl = if (category == MediaCategory.IMAGE || category == MediaCategory.GIF) exported.uri.toString() else null,
                    mode = mode,
                    category = category,
                    fileName = exported.fileName,
                    contentUri = exported.uri.toString(),
                    mimeType = exported.mimeType,
                    fileSizeBytes = exported.sizeBytes,
                    sourceLabel = "FFmpeg Studio",
                    status = RecordStatus.COMPLETE
                )
            )
        } catch (exc: Exception) {
            Result.failure(exc)
        } finally {
            runCatching { workDir.deleteRecursively() }
        }
    }

    internal fun isCancelled(jobId: String): Boolean = cancelledJobId == jobId

    internal fun updateProgress(
        jobId: String,
        title: String? = null,
        thumbnailUrl: String? = null,
        progress: Float? = null,
        statusText: String? = null,
        etaSeconds: Long? = null
    ) {
        _uiState.update { state ->
            val current = state.activeDownload
            if (current == null || current.id != jobId) return@update state
            state.copy(
                activeDownload = current.copy(
                    title = title ?: current.title,
                    thumbnailUrl = thumbnailUrl ?: current.thumbnailUrl,
                    progress = progress ?: current.progress,
                    statusText = statusText ?: current.statusText,
                    etaSeconds = etaSeconds ?: current.etaSeconds
                )
            )
        }
    }

    internal fun finishJob(records: List<DownloadRecord>, bannerMessage: String?) {
        _uiState.update { state ->
            val newIds = records.map { it.id }.toSet()
            val updatedHistory = (records + state.history.filterNot { it.id in newIds }).take(150)
            historyStore.save(updatedHistory)
            state.copy(
                activeDownload = null,
                history = updatedHistory,
                statusBanner = bannerMessage
            )
        }
    }

    /**
     * Deletes a record from history and optionally deletes the actual file on-device.
     */
    fun deleteRecord(context: Context, record: DownloadRecord, deleteFileFromDevice: Boolean): DeleteFileResult {
        if (!deleteFileFromDevice) {
            removeRecordFromHistory(record.id)
            return DeleteFileResult.Deleted
        }
        val result = MediaExporter.deleteExportedFile(context, record.contentUri)
        when (result) {
            is DeleteFileResult.Deleted, DeleteFileResult.NotFound -> {
                removeRecordFromHistory(record.id)
                _uiState.update {
                    it.copy(
                        statusBanner = if (result is DeleteFileResult.Deleted) {
                            "Deleted ${record.fileName ?: "file"} from phone."
                        } else {
                            "File was already removed; cleared from list."
                        }
                    )
                }
            }
            is DeleteFileResult.NeedsPermission -> {
                pendingDeleteRecordId = record.id
            }
            is DeleteFileResult.Failed -> {
                _uiState.update { it.copy(statusBanner = result.message) }
            }
        }
        return result
    }

    fun onPendingDeleteApproved(context: Context) {
        val id = pendingDeleteRecordId ?: return
        pendingDeleteRecordId = null
        val record = _uiState.value.history.firstOrNull { it.id == id }
        if (record != null) {
            MediaExporter.deleteExportedFile(context, record.contentUri)
        }
        removeRecordFromHistory(id)
        _uiState.update { it.copy(statusBanner = "Deleted file from phone.") }
    }

    fun clearPendingDelete() {
        pendingDeleteRecordId = null
    }

    private fun removeRecordFromHistory(id: String) {
        _uiState.update { state ->
            val updated = state.history.filterNot { it.id == id }
            historyStore.save(updated)
            state.copy(history = updated)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "media_file" } ?: "media_file"
    }

    companion object {
        private const val PREFS_NAME = "dropdl_prefs"
        private const val KEY_LAST_UPDATE_MS = "last_ytdlp_update_ms"
        private const val KEY_UPDATE_CHANNEL = "ytdlp_update_channel"
        private const val AUTO_UPDATE_INTERVAL_MS = 12L * 60L * 60L * 1000L

        fun friendlyError(throwable: Throwable): String {
            val raw = throwable.message?.trim().orEmpty()
            return when {
                raw.contains("HTTP Error 429", ignoreCase = true) ->
                    "Too many requests right now. Please try again in a minute."
                raw.contains("Private video", ignoreCase = true) ->
                    "This video is private and cannot be downloaded."
                raw.contains("Sign in", ignoreCase = true) || raw.contains("login", ignoreCase = true) ->
                    "This link requires signing in on the source site."
                raw.contains("Unable to resolve host", ignoreCase = true) ||
                    raw.contains("Failed to connect", ignoreCase = true) ->
                    "No internet connection. Check Wi-Fi or mobile data."
                raw.isBlank() -> "Something went wrong while processing this link."
                raw.length > 200 -> raw.take(200).trimEnd() + "..."
                else -> raw
            }
        }
    }
}
