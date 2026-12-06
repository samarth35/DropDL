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
        assertTrue(args.contains("-map"))
        assertTrue(args.contains("-an"))
    }

    @Test
    fun buildsCustomResizeByPixelsAndPercent() {
        val pxReq = StudioRequest(
            tool = StudioTool.RESIZE_VIDEO,
            imageResize = ImageResizePreset.CUSTOM,
            customResizeByPercent = false,
            customWidthPx = "1081",
            customHeightPx = ""
        )
        val pxArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.mp4", "/tmp/out.mp4", pxReq)
        // Video dimensions must stay even (1081 -> 1080, auto height -> -2)
        assertTrue(pxArgs.contains("scale=1080:-2"))

        val pctReq = StudioRequest(
            tool = StudioTool.RESIZE_IMAGE,
            imageResize = ImageResizePreset.CUSTOM,
            customResizeByPercent = true,
            customScalePercent = 60
        )
        val pctArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.jpg", "/tmp/out.jpg", pctReq)
        assertTrue(pctArgs.any { it.contains("iw*0.60") })
    }

    @Test
    fun buildsCustomCropWhatsappRingtoneAndBassBoostArgs() {
        val cropReq = StudioRequest(
            tool = StudioTool.CROP_VIDEO,
            aspectRatioPreset = AspectRatioPreset.CUSTOM,
            customCropW = "9",
            customCropH = "16"
        )
        val cropArgs = FfmpegCommandBuilder.buildArgs("/tmp/in.mp4", "/tmp/out.mp4", cropReq)
        assertTrue(cropArgs.any { it.startsWith("crop=trunc(min(") })

        val waArgs = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp4",
            "/tmp/out.mp4",
            StudioRequest(tool = StudioTool.WHATSAPP_VIDEO)
        )
        assertTrue(waArgs.contains("scale=min(1280\\,iw):-2"))
        assertTrue(waArgs.contains("96k"))

        val ringArgs = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp3",
            "/tmp/out.mp3",
            StudioRequest(tool = StudioTool.RINGTONE_MAKER, startTime = "10", endTime = "35")
        )
        assertTrue(ringArgs.contains("25.00"))
        assertTrue(ringArgs.any { it.contains("afade=t=in") })

        val bassArgs = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp3",
            "/tmp/out.mp3",
            StudioRequest(tool = StudioTool.BASS_BOOST)
        )
        assertTrue(bassArgs.any { it.contains("bass=g=8") })
    }

    @Test
    fun buildsCustomCompressAndVolumeArgs() {
        val compress = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp4",
            "/tmp/out.mp4",
            StudioRequest(
                tool = StudioTool.COMPRESS_VIDEO,
                compressPreset = VideoCompressPreset.CUSTOM,
                customCrf = 24,
                customCompressMaxWidth = "1080"
            )
        )
        assertTrue(compress.contains("24"))
        assertTrue(compress.contains("scale=min(1080\\,iw):-2"))

        val volume = FfmpegCommandBuilder.buildArgs(
            "/tmp/in.mp3",
            "/tmp/out.mp3",
            StudioRequest(
                tool = StudioTool.ADJUST_VOLUME,
                volumePreset = VolumePreset.CUSTOM,
                customVolumePct = 175
            )
        )
        assertTrue(volume.contains("volume=1.75"))
    }

    @Test
    fun buildsImageAndAudioCategoriesAndValidatesCustomInputs() {
        val resizeReq = StudioRequest(tool = StudioTool.RESIZE_IMAGE, imageResize = ImageResizePreset.W800)
        assertEquals(MediaCategory.IMAGE, FfmpegCommandBuilder.outputCategory(resizeReq))

        val extractReq = StudioRequest(tool = StudioTool.EXTRACT_AUDIO, audioFormat = AudioFormat.FLAC)
        assertEquals("flac", FfmpegCommandBuilder.outputExtension(extractReq, "mp4"))
        assertEquals(MediaCategory.AUDIO, FfmpegCommandBuilder.outputCategory(extractReq))

        val invalidCustomResize = StudioRequest(
            tool = StudioTool.RESIZE_IMAGE,
            imageResize = ImageResizePreset.CUSTOM,
            customResizeByPercent = false,
            customWidthPx = "",
            customHeightPx = ""
        )
        assertNotNull(FfmpegCommandBuilder.validate(invalidCustomResize))

        val validCustomCrop = StudioRequest(
            tool = StudioTool.CROP_IMAGE,
            aspectRatioPreset = AspectRatioPreset.CUSTOM,
            customCropW = "4",
            customCropH = "5"
        )
        assertNull(FfmpegCommandBuilder.validate(validCustomCrop))

        assertEquals(65.5, FfmpegCommandBuilder.parseDurationSeconds("  Duration: 00:01:05.50, start: 0.000000")!!, 0.01)
        assertEquals(12.34, FfmpegCommandBuilder.parseProgressSeconds("frame= 300 fps=24 time=00:00:12.34 bitrate= 400kbits/s")!!, 0.01)
    }
}
