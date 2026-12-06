package com.samarth.dropdl.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun comparesSemanticVersionTagsCorrectly() {
        assertTrue(AppUpdater.isNewerVersion("v1.5.0", "1.4.0"))
        assertTrue(AppUpdater.isNewerVersion("1.4.1", "1.4.0"))
        assertTrue(AppUpdater.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("v1.4.0", "1.4.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.3.0", "1.4.0"))
        assertFalse(AppUpdater.isNewerVersion("invalid", "1.4.0"))
    }

    @Test
    fun selectsBestAbiApkAsset() {
        val assets = listOf(
            ReleaseAsset("DropDL-Windows.zip", "https://example.com/win.zip", 100),
            ReleaseAsset("DropDL-Android-universal.apk", "https://example.com/uni.apk", 100),
            ReleaseAsset("DropDL-Android-armeabi-v7a.apk", "https://example.com/v7.apk", 60),
            ReleaseAsset("DropDL-Android-arm64.apk", "https://example.com/arm64.apk", 65)
        )

        assertEquals(
            "DropDL-Android-arm64.apk",
            AppUpdater.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))?.name
        )
        assertEquals(
            "DropDL-Android-armeabi-v7a.apk",
            AppUpdater.selectBestApkAsset(assets, listOf("armeabi-v7a"))?.name
        )
        assertEquals(
            "DropDL-Android-universal.apk",
            AppUpdater.selectBestApkAsset(assets, listOf("x86_64"))?.name
        )
    }
}
