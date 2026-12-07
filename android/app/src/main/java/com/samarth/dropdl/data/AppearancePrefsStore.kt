package com.samarth.dropdl.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DropDLAppearancePrefs(
    val bgTheme: String = "dark_black",
    val accentColor: String = "#FF6258",
    val fontFamily: String = "inter",
    val fontScale: Float = 1.0f,
    val cornerStyle: String = "rounded",
    val uiDensity: String = "comfortable",
    val hazeEnabled: Boolean = true,
    val hazeBlurDp: Float = 18f,
    val glassTintBalance: Float = 0f,
    val glassOpacity: Float = 0.65f,
    val glassRimAlpha: Float = 0.30f,
    val lowLagMode: Boolean = false,
    val customBgUri: String? = null,
    val customBgKind: String = "image",
    val customBgDim: Float = 0.42f,
    val customBgBlur: Float = 6f,
    val customBgFit: String = "cover",
    val bgMotion: Boolean = true,
    val customBgPlaybackRate: Float = 1.0f,
    val lightInkMode: Boolean = false,
)

class AppearancePrefsStore(context: Context) {
    private val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _prefs = MutableStateFlow(load())
    val prefs: StateFlow<DropDLAppearancePrefs> = _prefs.asStateFlow()

    fun update(transform: (DropDLAppearancePrefs) -> DropDLAppearancePrefs) {
        _prefs.update { current ->
            val next = transform(current)
            save(next)
            next
        }
    }

    fun resetToDefaults() {
        val defaults = DropDLAppearancePrefs()
        save(defaults)
        _prefs.value = defaults
    }

    private fun load(): DropDLAppearancePrefs {
        return DropDLAppearancePrefs(
            bgTheme = sp.getString("bgTheme", "dark_black") ?: "dark_black",
            accentColor = sp.getString("accentColor", "#FF6258") ?: "#FF6258",
            fontFamily = sp.getString("fontFamily", "inter") ?: "inter",
            fontScale = sp.getFloat("fontScale", 1.0f).coerceIn(0.85f, 1.20f),
            cornerStyle = sp.getString("cornerStyle", "rounded") ?: "rounded",
            uiDensity = sp.getString("uiDensity", "comfortable") ?: "comfortable",
            hazeEnabled = sp.getBoolean("hazeEnabled", true),
            hazeBlurDp = sp.getFloat("hazeBlurDp", 18f).coerceIn(4f, 32f),
            glassTintBalance = sp.getFloat("glassTintBalance", 0f).coerceIn(-1f, 1f),
            glassOpacity = sp.getFloat("glassOpacity", 0.65f).coerceIn(0.20f, 0.95f),
            glassRimAlpha = sp.getFloat("glassRimAlpha", 0.30f).coerceIn(0.05f, 0.70f),
            lowLagMode = sp.getBoolean("lowLagMode", false),
            customBgUri = sp.getString("customBgUri", null),
            customBgKind = sp.getString("customBgKind", "image") ?: "image",
            customBgDim = sp.getFloat("customBgDim", 0.42f).coerceIn(0f, 0.85f),
            customBgBlur = sp.getFloat("customBgBlur", 6f).coerceIn(0f, 24f),
            customBgFit = sp.getString("customBgFit", "cover") ?: "cover",
            bgMotion = sp.getBoolean("bgMotion", true),
            customBgPlaybackRate = sp.getFloat("customBgPlaybackRate", 1.0f).coerceIn(0.25f, 2.0f),
            lightInkMode = sp.getBoolean("lightInkMode", false),
        )
    }

    private fun save(p: DropDLAppearancePrefs) {
        sp.edit()
            .putString("bgTheme", p.bgTheme)
            .putString("accentColor", p.accentColor)
            .putString("fontFamily", p.fontFamily)
            .putFloat("fontScale", p.fontScale)
            .putString("cornerStyle", p.cornerStyle)
            .putString("uiDensity", p.uiDensity)
            .putBoolean("hazeEnabled", p.hazeEnabled)
            .putFloat("hazeBlurDp", p.hazeBlurDp)
            .putFloat("glassTintBalance", p.glassTintBalance)
            .putFloat("glassOpacity", p.glassOpacity)
            .putFloat("glassRimAlpha", p.glassRimAlpha)
            .putBoolean("lowLagMode", p.lowLagMode)
            .putString("customBgUri", p.customBgUri)
            .putString("customBgKind", p.customBgKind)
            .putFloat("customBgDim", p.customBgDim)
            .putFloat("customBgBlur", p.customBgBlur)
            .putString("customBgFit", p.customBgFit)
            .putBoolean("bgMotion", p.bgMotion)
            .putFloat("customBgPlaybackRate", p.customBgPlaybackRate)
            .putBoolean("lightInkMode", p.lightInkMode)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "dropdl_appearance_prefs"
    }
}
