package com.samarth.dropdl.ffmpeg

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

data class FfmpegResult(
    val exitCode: Int,
    val errorTail: String
)

/**
 * Executes the bundled FFmpeg native binary from youtubedl-android with progress
 * callbacks and cancellation support.
 */
object FfmpegRunner {
    private val runningProcesses = ConcurrentHashMap<String, Process>()

    fun ffmpegExecutable(context: Context): File {
        return File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
    }

    fun run(
        context: Context,
        jobId: String,
        args: List<String>,
        onProgress: (percent: Float, statusText: String) -> Unit = { _, _ -> }
    ): FfmpegResult {
        val ffmpegBin = ffmpegExecutable(context)
        if (!ffmpegBin.isFile) {
            return FfmpegResult(
                exitCode = -1,
                errorTail = "Bundled FFmpeg binary was not found on this device."
            )
        }

        val packagesRoot = File(context.noBackupFilesDir, "youtubedl-android/packages")
        val ffmpegLibDir = File(packagesRoot, "ffmpeg/usr/lib")
        val pythonLibDir = File(packagesRoot, "python/usr/lib")
        val existingLd = System.getenv("LD_LIBRARY_PATH").orEmpty()
        val ldPath = listOf(ffmpegLibDir.absolutePath, pythonLibDir.absolutePath, existingLd)
            .filter { it.isNotBlank() }
            .joinToString(":")

        val existingPath = System.getenv("PATH").orEmpty()
        val fullPath = listOf(existingPath, context.applicationInfo.nativeLibraryDir)
            .filter { it.isNotBlank() }
            .joinToString(":")

        val command = listOf(ffmpegBin.absolutePath) + args
        val builder = ProcessBuilder(command).apply {
            redirectErrorStream(true)
            environment()["LD_LIBRARY_PATH"] = ldPath
            environment()["TMPDIR"] = context.cacheDir.absolutePath
            environment()["PATH"] = fullPath
        }

        val process = builder.start()
        runningProcesses[jobId] = process
        val tailLines = ArrayDeque<String>(24)
        var totalDuration = 0.0

        try {
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (tailLines.size >= 24) tailLines.removeFirst()
                    tailLines.addLast(currentLine)

                    if (totalDuration <= 0.0) {
                        FfmpegCommandBuilder.parseDurationSeconds(currentLine)?.let {
                            totalDuration = it
                        }
                    }

                    FfmpegCommandBuilder.parseProgressSeconds(currentLine)?.let { currentSec ->
                        val pct = if (totalDuration > 0.0) {
                            ((currentSec / totalDuration) * 100.0).toFloat().coerceIn(0f, 99f)
                        } else {
                            -1f
                        }
                        val status = if (pct >= 0f) {
                            "Processing with FFmpeg (${pct.toInt()}%)"
                        } else {
                            "Processing with FFmpeg..."
                        }
                        onProgress(pct, status)
                    }
                }
            }
            val exitCode = process.waitFor()
            return FfmpegResult(
                exitCode = exitCode,
                errorTail = tailLines.takeLast(8).joinToString("\n")
            )
        } finally {
            runningProcesses.remove(jobId)
        }
    }

    fun cancel(jobId: String) {
        runningProcesses.remove(jobId)?.destroyForcibly()
    }
}
