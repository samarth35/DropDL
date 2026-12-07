package com.samarth.dropdl.ui

import androidx.compose.ui.graphics.Color
import com.samarth.dropdl.data.DropDLAppearancePrefs
import com.samarth.dropdl.ui.components.computeBalancedGlassTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePrefsTest {

    @Test
    fun parseAndFormatHexRoundTrip() {
        val parsed = parseHexColor("#ff6258")
        assertEquals("#FF6258", toHexColor(parsed))

        val noHash = parseHexColor("22D3EE")
        assertEquals("#22D3EE", toHexColor(noHash))

        val fallback = parseHexColor("invalid-hex", fallback = Color(0xFF10B981))
        assertEquals("#10B981", toHexColor(fallback))
    }

    @Test
    fun balancedGlassTintStaysWithinSafeVisibilityBounds() {
        val balances = listOf(-1f, -0.5f, 0f, 0.5f, 1f)
        val opacities = listOf(0.25f, 0.65f, 0.95f)

        for (balance in balances) {
            for (opacity in opacities) {
                val prefs = DropDLAppearancePrefs(
                    glassTintBalance = balance,
                    glassOpacity = opacity,
                )
                val darkTint = computeBalancedGlassTint(prefs, isLight = false)
                assertTrue("Dark alpha ${darkTint.alpha} out of range", darkTint.alpha in 0.25f..0.75f)

                val lightTint = computeBalancedGlassTint(prefs, isLight = true)
                assertTrue("Light alpha ${lightTint.alpha} out of range", lightTint.alpha in 0.44f..0.85f)
            }
        }
    }

    @Test
    fun lightThemeDetectionRespectsCustomInkToggle() {
        assertFalse(isLightAppearance(DropDLAppearancePrefs(bgTheme = "dark_black")))
        assertTrue(isLightAppearance(DropDLAppearancePrefs(bgTheme = "white")))
        assertFalse(isLightAppearance(DropDLAppearancePrefs(bgTheme = "custom", lightInkMode = false)))
        assertTrue(isLightAppearance(DropDLAppearancePrefs(bgTheme = "custom", lightInkMode = true)))
    }
}
