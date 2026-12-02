package com.samarth.dropdl.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.samarth.dropdl.data.DownloadHistoryStore
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.util.DownloadConfig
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
import java.util.UUID

data class MediaPreview(
    val url: String,
    val title: String,
    val uploader: String?,
    val durationText: String,
    val thumbnailUrl: String?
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

data class DownloadUiState(
    val engineReady: Boolean = false,
    val engineVersion: String? = null,
    val engineInitError: String? = null,
    val isUpdatingEngine: Boolean = false,
    val isFetchingPreview: Boolean = false,
    val preview: MediaPreview? = null,
    val previewError: String? = null,
    val activeDownload: ActiveDownload? = null,
    val history: List<DownloadRecord> = emptyList(),
    val statusBanner: String? = null
)

/**
 * Shared application repository coordinating yt-dlp previews, updates, foreground downloads, and history.
 */
class DownloadRepository(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val historyStore = DownloadHistoryStore(appContext)
    private val _uiState = MutableStateFlow(
        DownloadUiState(history = historyStore.load())
    )
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    @Volatile
    private var cancelledJobId: String? = null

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

    fun clearPreviewError() {
        _uiState.update { it.copy(previewError = null) }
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
                        title = info.title?.takeIf { t -> t.isNotBlank() } ?: "Video ready",
                        uploader = info.uploader?.takeIf { u -> u.isNotBlank() },
                        durationText = DownloadOptions.formatDuration(info.duration),
                        thumbnailUrl = info.thumbnail?.takeIf { th -> th.isNotBlank() }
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

    fun updateEngine() {
        if (_uiState.value.isUpdatingEngine) return
        scope.launch {
            _uiState.update { it.copy(isUpdatingEngine = true, statusBanner = "Checking for yt-dlp updates...") }
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    YoutubeDL.getInstance().updateYoutubeDL(appContext, YoutubeDL.UpdateChannel.STABLE)
                }
            }
            outcome.onSuccess { status ->
                val version = runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull()
                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "Engine updated${if (!version.isNullOrBlank()) " ($version)" else ""}."
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Engine is already up to date."
                    null -> "Update check finished."
                }
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        engineVersion = version ?: it.engineVersion,
                        statusBanner = msg
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        statusBanner = "Update failed: ${friendlyError(err)}"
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
            it.copy(
                activeDownload = active.copy(statusText = "Cancelling...")
            )
        }
        scope.launch(Dispatchers.IO) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(active.id) }
        }
        val intent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_CANCEL
            putExtra(DownloadService.EXTRA_JOB_ID, active.id)
        }
        context.startService(intent)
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

    internal fun finishJob(record: DownloadRecord, bannerMessage: String?) {
        _uiState.update { state ->
            val updatedHistory = (listOf(record) + state.history.filterNot { it.id == record.id }).take(100)
            historyStore.save(updatedHistory)
            state.copy(
                activeDownload = null,
                history = updatedHistory,
                statusBanner = bannerMessage
            )
        }
    }

    fun removeHistoryItem(id: String) {
        _uiState.update { state ->
            val updated = state.history.filterNot { it.id == id }
            historyStore.save(updated)
            state.copy(history = updated)
        }
    }

    companion object {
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
                raw.length > 180 -> raw.take(180).trimEnd() + "..."
                else -> raw
            }
        }
    }
}
