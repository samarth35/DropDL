package com.samarth.dropdl

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.samarth.dropdl.data.DownloadRecord
import com.samarth.dropdl.ui.DropDLScreen
import com.samarth.dropdl.ui.DropDLTheme
import com.samarth.dropdl.util.UrlExtractor

class MainActivity : ComponentActivity() {
    private var urlTextState by mutableStateOf("")

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions are optional on Android 10+; downloads proceed regardless. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHelpfulPermissions()
        handleIncomingIntent(intent)

        val repository = (application as DropDLApplication).repository

        setContent {
            DropDLTheme {
                val uiState by repository.uiState.collectAsState()
                DropDLScreen(
                    uiState = uiState,
                    urlText = urlTextState,
                    onUrlChange = { urlTextState = it },
                    onPasteClick = { pasteFromClipboard() },
                    onPreviewClick = { repository.fetchDetails(it) },
                    onStartDownload = { config ->
                        repository.startDownload(this, config)
                    },
                    onCancelDownload = {
                        repository.cancelActiveDownload(this)
                    },
                    onUpdateEngine = {
                        repository.updateEngine()
                    },
                    onDismissBanner = {
                        repository.clearBanner()
                    },
                    onOpenRecord = { openExportedFile(it) },
                    onShareRecord = { shareExportedFile(it) },
                    onDeleteRecord = { repository.removeHistoryItem(it.id) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val extracted = UrlExtractor.extractFirstUrl(sharedText) ?: return
        urlTextState = extracted
        (application as DropDLApplication).repository.fetchDetails(extracted)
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
