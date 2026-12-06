package com.samarth.dropdl.ffmpeg

import com.samarth.dropdl.data.MediaCategory
import com.samarth.dropdl.util.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmpegCommandBuilderTest {

    @Test
    fun buildsVideoToGifPaletteArgs() {
        val args = FfmpegCommandBuilder.buildVideoToGifArgs(
            inputPath = "/tmp/in.mp4",
            outputPath = "/tmp/out.gif",
            fps = 15,
            width = 640,
            startSeconds = 2.5,
            endSeconds = 8.0
        )
        assertEquals("-y", args[0])
        assertEquals("-nostdin", args[1])
        assertTrue(args.contains("-ss"))
        assertTrue(args.contains("2.50"))
        assertTrue(args.contains("-to"))
        assertTrue(args.contains("8.00"))
        val fcIndex = args.indexOf("-filter_complex")
        assertTrue(fcIndex >= 0)
        assertTrue(args[fcIndex + 1].contains("palettegen"))
        assertTrue(args[fcIndex + 1].contains("paletteuse"))
    }

    @Test
    fun buildsVideoCompressAndSpeedArgs() {
        val compress = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp4",
            "/tmp/out.mp4",
            StudioRequest(tool = StudioTool.COMPRESS_VIDEO, compressPreset = VideoCompressPreset.SMALL)
        )
        assertTrue(compress.contains("32"))
        assertTrue(compress.contains("scale='min(854,iw)':-2"))

        val speed = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp4",
            "/tmp/out.mp4",
            StudioRequest(tool = StudioTool.CHANGE_VIDEO_SPEED, speedFactor = 2.0f),
            hasAudio = true
        )
        assertTrue(speed.any { it.contains("setpts=0.5000*PTS") })
        assertTrue(speed.any { it.contains("atempo=2.000") })

        val speedMuted = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp4",
            "/tmp/out.mp4",
            StudioRequest(tool = StudioTool.CHANGE_VIDEO_SPEED, speedFactor = 2.0f),
            hasAudio = false
        )
        assertTrue(speedMuted.contains("-an"))
    }

    @Test
    fun buildsImageAndAudioArgsAndCategories() {
        val resizeReq = StudioRequest(tool = StudioTool.RESIZE_IMAGE, imageResize = ImageResizePreset.W800)
        val resizeArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.png", "/tmp/out.png", resizeReq)
        assertTrue(resizeArgs.contains("scale='min(800,iw)':-1"))
        assertEquals(MediaCategory.IMAGE, FfmpegCommandBuilder.outputCategory(resizeReq))

        val filterReq = StudioRequest(tool = StudioTool.IMAGE_FILTER, imageFilter = ImageFilterPreset.SEPIA)
        val filterArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.jpg", "/tmp/out.jpg", filterReq)
        assertTrue(filterArgs.any { it.contains("colorchannelmixer") })

        val extractReq = StudioRequest(tool = StudioTool.EXTRACT_AUDIO, audioFormat = AudioFormat.FLAC)
        val extractArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.mp4", "/tmp/out.flac", extractReq)
        assertTrue(extractArgs.contains("flac"))
        assertEquals("flac", FfmpegCommandBuilder.outputExtension(extractReq, "mp4"))
        assertEquals(MediaCategory.AUDIO, FfmpegCommandBuilder.outputCategory(extractReq))
    }

    @Test
    fun validatesTrimAndParsesFfmpegProgress() {
        val invalidTrim = StudioRequest(tool = StudioTool.TRIM_VIDEO, startTime = "01:00", endTime = "00:30")
        assertNotNull(FfmpegCommandBuilder.validate(invalidTrim))

        val validTrim = StudioRequest(tool = StudioTool.TRIM_AUDIO, startTime = "00:05", endTime = "00:25")
        assertNull(FfmpegCommandBuilder.validate(validTrim))

        assertEquals(65.5, FfmpegCommandBuilder.parseDurationSeconds("  Duration: 00:01:05.50, start: 0.000000")!!, 0.01)
        assertEquals(12.34, FfmpegCommandBuilder.parseProgressSeconds("frame= 300 fps=24 time=00:00:12.34 bitrate= 400kbits/s")!!, 0.01)
    }
}
