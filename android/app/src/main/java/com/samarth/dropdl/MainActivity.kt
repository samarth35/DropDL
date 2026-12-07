package com.samarth.dropdl

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.samarth.dropdl.data.DeleteFileResult
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.data.DropDLAppearancePrefs
import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.ffmpeg.StudioCategory
import com.samarth.dropdl.ui.DropDLAppRoot
import com.samarth.dropdl.ui.DropDLTab
import com.samarth.dropdl.ui.DropDLTheme
import com.samarth.dropdl.ui.isLightAppearance
import com.samarth.dropdl.util.DownloadConfig
import com.samarth.dropdl.util.UrlExtractor

class MainActivity : ComponentActivity() {
    private var urlTextState by mutableStateOf("")
    private var selectedTabState by mutableStateOf(DropDLTab.DOWNLOAD)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions are optional on Android 10+; downloads proceed regardless. */ }

    private val pickStudioFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            (application as DropDLApplication).repository.setStudioSelection(this, uri)
            selectedTabState = DropDLTab.STUDIO
        }
    }

    private val pickCustomBgLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val mime = contentResolver.getType(uri).orEmpty()
            val kind = if (mime.startsWith("video/")) "video" else "image"
            (application as DropDLApplication).appearanceStore.update {
                it.copy(
                    bgTheme = "custom",
                    customBgUri = uri.toString(),
                    customBgKind = kind
                )
            }
        }
    }

    private val deletePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val repo = (application as DropDLApplication).repository
        if (result.resultCode == RESULT_OK) {
            repo.onPendingDeleteApproved(this)
        } else {
            repo.clearPendingDelete()
            repo.setBanner("Deletion cancelled by system dialog.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        requestHelpfulPermissions()
        handleIncomingIntent(intent)

        val app = application as DropDLApplication
        val repository = app.repository
        val appearanceStore = app.appearanceStore

        setContent {
            val prefs by appearanceStore.prefs.collectAsState()
            val isLight = isLightAppearance(prefs)

            LaunchedEffect(isLight) {
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLight) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    }
                )
            }

            DropDLTheme(prefs = prefs) {
                val uiState by repository.uiState.collectAsState()
                DropDLAppRoot(
                    uiState = uiState,
                    prefs = prefs,
                    onUpdatePrefs = { transform -> appearanceStore.update(transform) },
                    onResetPrefs = { appearanceStore.resetToDefaults() },
                    onPickCustomBg = {
                        pickCustomBgLauncher.launch(arrayOf("image/*", "video/*"))
                    },
                    selectedTab = selectedTabState,
                    onSelectTab = { selectedTabState = it },
                    urlText = urlTextState,
                    onUrlChange = { urlTextState = it },
                    onPasteClick = { pasteFromClipboard() },
                    onPreviewClick = { repository.fetchDetails(it) },
                    onSaveThumbnailClick = { repository.savePreviewThumbnail(this) },
                    onStartDownload = { config ->
                        repository.startDownload(this, config)
                    },
                    onCancelDownload = {
                        repository.cancelActiveDownload(this)
                    },
                    onRemoveQueued = { id ->
                        repository.removeFromQueue(id)
                    },
                    onUpdateEngine = { channel ->
                        repository.updateEngine(channel = channel, silent = false)
                    },
                    onCheckAppUpdate = {
                        repository.checkForAppUpdate(silent = false)
                    },
                    onInstallAppUpdate = {
                        repository.downloadAndInstallAppUpdate(this) { installIntent ->
                            launchApkInstaller(installIntent)
                        }
                    },
                    onDismissAppUpdate = {
                        repository.dismissAppUpdate()
                    },
                    onDismissBanner = {
                        repository.clearBanner()
                    },
                    onPickStudioFile = {
                        pickStudioFileLauncher.launch(arrayOf("video/*", "audio/*", "image/*"))
                    },
                    onStudioCategoryChange = { category ->
                        repository.setStudioCategory(category)
                    },
                    onRunStudio = { selection, request ->
                        repository.runStudioJob(this, selection, request)
                    },
                    onCancelStudio = {
                        repository.cancelStudioJob()
                    },
                    onOpenRecord = { openExportedFile(it) },
                    onShareRecord = { shareExportedFile(it) },
                    onSendToStudio = { record ->
                        val uriStr = record.contentUri
                        if (!uriStr.isNullOrBlank()) {
                            val forcedCategory = when (record.category) {
                                MediaCategory.AUDIO -> StudioCategory.AUDIO
                                MediaCategory.IMAGE -> StudioCategory.IMAGE
                                MediaCategory.VIDEO, MediaCategory.GIF -> StudioCategory.VIDEO
                            }
                            repository.setStudioSelection(this, Uri.parse(uriStr), forcedCategory)
                            selectedTabState = DropDLTab.STUDIO
                        }
                    },
                    onRetryRecord = { record ->
                        urlTextState = record.url
                        selectedTabState = DropDLTab.DOWNLOAD
                        repository.startDownload(this, DownloadConfig(url = record.url, mode = record.mode))
                    },
                    onClearFailed = {
                        repository.clearFailedHistory()
                    },
                    onDeleteRecord = { record, deleteFromPhone ->
                        val res = repository.deleteRecord(this, record, deleteFromPhone)
                        if (res is DeleteFileResult.NeedsPermission) {
                            deletePermissionLauncher.launch(
                                IntentSenderRequest.Builder(res.intentSender).build()
                            )
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun launchApkInstaller(installIntent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                this,
                "Allow DropDL to install updates, then tap Install again.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(settingsIntent) }
            return
        }
        runCatching {
            startActivity(installIntent)
        }.onFailure {
            Toast.makeText(this, "Could not launch app installer.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val repo = (application as DropDLApplication).repository

        @Suppress("DEPRECATION")
        val sharedStream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        if (sharedStream != null) {
            repo.setStudioSelection(this, sharedStream)
            selectedTabState = DropDLTab.STUDIO
            return
        }

        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val extracted = UrlExtractor.extractFirstUrl(sharedText) ?: return
        urlTextState = extracted
        selectedTabState = DropDLTab.DOWNLOAD
        repo.fetchDetails(extracted)
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val clip = clipboard?.primaryClip
        val raw = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(this)?.toString()
        } else {
            null
        }
        val extracted = UrlExtractor.extractFirstUrl(raw)
        if (extracted != null) {
            urlTextState = extracted
            (application as DropDLApplication).repository.fetchDetails(extracted)
        } else if (!raw.isNullOrBlank()) {
            urlTextState = raw.trim()
        } else {
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExportedFile(record: DownloadRecord) {
        val uriString = record.contentUri ?: return
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, record.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(intent, "Open with"))
        }.onFailure {
            Toast.makeText(this, "No app found to open this file.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareExportedFile(record: DownloadRecord) {
        val uriString = record.contentUri ?: return
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = record.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            startActivity(Intent.createChooser(intent, "Share via"))
        }.onFailure {
            Toast.makeText(this, "Could not share this file.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestHelpfulPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed += Manifest.permission.POST_NOTIFICATIONS
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed += Manifest.permission.WRITE_EXTERNAL_STORAGE
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}
