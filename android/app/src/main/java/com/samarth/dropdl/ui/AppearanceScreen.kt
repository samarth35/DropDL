package com.samarth.dropdl.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.samarth.dropdl.BuildConfig
import com.samarth.dropdl.data.DropDLAppearancePrefs
import com.samarth.dropdl.service.DownloadUiState
import com.samarth.dropdl.service.UpdateChannelOption
import com.samarth.dropdl.ui.components.ColorWheelPicker
import com.samarth.dropdl.ui.components.LiquidGlassCard
import com.samarth.dropdl.ui.components.RimChip
import com.samarth.dropdl.ui.components.computeBalancedGlassTint
import com.samarth.dropdl.ui.components.computeGlassBorderColor
import com.samarth.dropdl.ui.components.liquidGlassRim
import java.util.Locale
import kotlin.math.roundToInt

private data class AccentSwatch(val name: String, val hex: String)

private val AccentSwatches = listOf(
    AccentSwatch("DropDL Coral", "#FF6258"),
    AccentSwatch("Crimson", "#E10600"),
    AccentSwatch("Cyan", "#22D3EE"),
    AccentSwatch("Papaya", "#FF8000"),
    AccentSwatch("Amber Gold", "#F59E0B"),
    AccentSwatch("Ultraviolet", "#A855F7"),
    AccentSwatch("Emerald", "#10B981"),
)

private val FontOptions = listOf(
    "inter" to "Inter",
    "jakarta" to "Jakarta",
    "space" to "Space",
    "mono" to "Mono",
    "system" to "System",
)

private val BgThemes = listOf(
    "dark_black" to "Dark Black",
    "white" to "White",
    "custom" to "Custom BG",
)

private val CornerStyles = listOf(
    "sharp" to "Sharp",
    "rounded" to "Rounded",
    "pill" to "Pill",
)

private val DensityOptions = listOf(
    "comfortable" to "Comfortable",
    "compact" to "Compact",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceTab(
    prefs: DropDLAppearancePrefs,
    uiState: DownloadUiState,
    hasMiniPill: Boolean,
    scrollConnection: NestedScrollConnection,
    onUpdatePrefs: ((DropDLAppearancePrefs) -> DropDLAppearancePrefs) -> Unit,
    onResetPrefs: () -> Unit,
    onPickCustomBg: () -> Unit,
    onUpdateEngine: (UpdateChannelOption) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isLight = isLightAppearance(prefs)
    val contentPad = rememberFloatingScaffoldPadding(hasMiniPill)
    var showColorWheel by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollConnection),
        contentPadding = contentPad,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Appearance & Engine",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                Text(
                    text = "Liquid Glass surfaces, typography, wallpaper, and yt-dlp controls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        // Crash-safe Live Liquid Glass Preview (never calls .liquidGlass on LocalAppBackdrop)
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        SectionLabel("Live Glass Preview")
                    }

                    val previewRadius = cardCornerRadius(prefs.cornerStyle)
                    val previewShape = RoundedCornerShape(previewRadius)
                    val tint = computeBalancedGlassTint(prefs, isLight)
                    val borderCol = computeGlassBorderColor(prefs, isLight)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(previewShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        cs.primary.copy(alpha = 0.55f),
                                        cs.secondary.copy(alpha = 0.45f),
                                        if (isLight) Color(0xFFE5EAF5) else Color(0xFF0D111C),
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)))
                                .then(
                                    if (!prefs.lowLagMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        Modifier.blur((prefs.hazeBlurDp * 0.4f).dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .background(tint)
                                .liquidGlassRim(RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)))
                                .border(0.9.dp, borderCol, RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "DropDL Liquid Glass",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = "${prefs.fontFamily.uppercase(Locale.US)} · ${(prefs.glassOpacity * 100).roundToInt()}% frost",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Background Mode & Custom Media Controls
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        SectionLabel("Background Mode")
                    }

                    SegmentedRow(
                        options = BgThemes.map { it.first },
                        selected = prefs.bgTheme,
                        labelOf = { key -> BgThemes.firstOrNull { it.first == key }?.second ?: key },
                        onSelect = { selected ->
                            onUpdatePrefs { it.copy(bgTheme = selected) }
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onPickCustomBg,
                            shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (prefs.customBgUri == null) "Pick Photo / GIF / Video" else "Change Custom BG")
                        }
                        if (!prefs.customBgUri.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    onUpdatePrefs {
                                        it.copy(
                                            bgTheme = "dark_black",
                                            customBgUri = null,
                                            lightInkMode = false,
                                        )
                                    }
                                }
                            ) {
                                Text("Clear", color = cs.primary)
                            }
                        }
                    }

                    AnimatedVisibility(visible = prefs.bgTheme == "custom" && !prefs.customBgUri.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HairlineDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Backdrop dim", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                Text("${(prefs.customBgDim * 100).roundToInt()}%", color = cs.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = prefs.customBgDim,
                                onValueChange = { v -> onUpdatePrefs { it.copy(customBgDim = v) } },
                                valueRange = 0f..0.85f,
                                colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Backdrop blur", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                Text("${prefs.customBgBlur.roundToInt()} dp", color = cs.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = prefs.customBgBlur,
                                onValueChange = { v -> onUpdatePrefs { it.copy(customBgBlur = v) } },
                                valueRange = 0f..24f,
                                colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                            )

                            SegmentedRow(
                                options = listOf("cover", "contain"),
                                selected = prefs.customBgFit,
                                labelOf = { if (it == "cover") "Fill Screen" else "Fit Entire" },
                                onSelect = { fit -> onUpdatePrefs { it.copy(customBgFit = fit) } },
                            )

                            CleanToggleRow(
                                title = "Light Ink Mode",
                                subtitle = "Use dark text over bright custom wallpapers",
                                checked = prefs.lightInkMode,
                                onCheckedChange = { v -> onUpdatePrefs { it.copy(lightInkMode = v) } },
                            )

                            if (prefs.customBgKind == "video") {
                                CleanToggleRow(
                                    title = "Play background video",
                                    subtitle = "Muted seamless loop behind glass cards",
                                    checked = prefs.bgMotion,
                                    onCheckedChange = { v -> onUpdatePrefs { it.copy(bgMotion = v) } },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Accent Color Swatches & Interactive Wheel
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            SectionLabel("Accent Color")
                        }
                        RimChip(
                            selected = showColorWheel,
                            onClick = { showColorWheel = !showColorWheel },
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (showColorWheel) cs.primary else cs.onSurface)
                            Spacer(Modifier.width(5.dp))
                            Text(if (showColorWheel) "Hide Wheel" else "Color Wheel", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccentSwatches.forEach { swatch ->
                            val selected = prefs.accentColor.equals(swatch.hex, ignoreCase = true)
                            val color = parseHexColor(swatch.hex)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) cs.onSurface else cs.onSurface.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        onUpdatePrefs { it.copy(accentColor = swatch.hex) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = swatch.name, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showColorWheel) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HairlineDivider()
                            ColorWheelPicker(
                                currentHex = prefs.accentColor,
                                onColorSelected = { hex ->
                                    onUpdatePrefs { it.copy(accentColor = hex) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Typography, Corner Style & Density
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("Typography & Shape")

                    PillSelectorRow(
                        options = FontOptions.map { it.first },
                        selected = prefs.fontFamily,
                        labelOf = { key -> FontOptions.firstOrNull { it.first == key }?.second ?: key },
                        onSelect = { family -> onUpdatePrefs { it.copy(fontFamily = family) } },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Font scale", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text("${(prefs.fontScale * 100).roundToInt()}%", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.fontScale,
                        onValueChange = { v -> onUpdatePrefs { it.copy(fontScale = (v * 20f).roundToInt() / 20f) } },
                        valueRange = 0.85f..1.20f,
                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                    )

                    SectionLabel("Corner geometry")
                    SegmentedRow(
                        options = CornerStyles.map { it.first },
                        selected = prefs.cornerStyle,
                        labelOf = { key -> CornerStyles.firstOrNull { it.first == key }?.second ?: key },
                        onSelect = { style -> onUpdatePrefs { it.copy(cornerStyle = style) } },
                    )

                    SectionLabel("Layout density")
                    SegmentedRow(
                        options = DensityOptions.map { it.first },
                        selected = prefs.uiDensity,
                        labelOf = { key -> DensityOptions.firstOrNull { it.first == key }?.second ?: key },
                        onSelect = { density -> onUpdatePrefs { it.copy(uiDensity = density) } },
                    )
                }
            }
        }

        // Liquid Glass & Haze Controls
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("Liquid Glass & Haze")
                        TextButton(
                            onClick = onResetPrefs,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                    }

                    CleanToggleRow(
                        title = "Haze & Refraction",
                        subtitle = "Top fade blur and optical Liquid Glass dock",
                        checked = prefs.hazeEnabled,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(hazeEnabled = v) } },
                    )

                    CleanToggleRow(
                        title = "Low-Lag Mode",
                        subtitle = "Disable real-time blur & shader passes for older devices",
                        checked = prefs.lowLagMode,
                        onCheckedChange = { v -> onUpdatePrefs { it.copy(lowLagMode = v) } },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Blur radius", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text("${prefs.hazeBlurDp.roundToInt()} dp", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.hazeBlurDp,
                        onValueChange = { v -> onUpdatePrefs { it.copy(hazeBlurDp = v) } },
                        valueRange = 4f..32f,
                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Tint (Darken ↔ Whiten)", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text(String.format(Locale.US, "%+.2f", prefs.glassTintBalance), color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.glassTintBalance,
                        onValueChange = { v -> onUpdatePrefs { it.copy(glassTintBalance = v) } },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Glass frost density", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text("${(prefs.glassOpacity * 100).roundToInt()}%", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.glassOpacity,
                        onValueChange = { v -> onUpdatePrefs { it.copy(glassOpacity = v) } },
                        valueRange = 0.25f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Specular rim highlight", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text("${(prefs.glassRimAlpha * 100).roundToInt()}%", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.glassRimAlpha,
                        onValueChange = { v -> onUpdatePrefs { it.copy(glassRimAlpha = v) } },
                        valueRange = 0.05f..0.60f,
                        colors = SliderDefaults.colors(thumbColor = cs.primary, activeTrackColor = cs.primary),
                    )
                }
            }
        }

        // App Updates & yt-dlp Engine Controls (brought cleanly into Settings)
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentTint = if (uiState.availableAppUpdate != null) cs.primary else null,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        SectionLabel("App & yt-dlp Engine")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DropDL Android v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = uiState.availableAppUpdate?.let { "Update ${it.versionTag} ready" }
                                    ?: "Direct GitHub Releases self-updater",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        if (uiState.availableAppUpdate != null) {
                            Button(
                                onClick = onInstallAppUpdate,
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                                shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                            ) {
                                Text("Install")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onCheckAppUpdate,
                                enabled = !uiState.isCheckingAppUpdate,
                                shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                            ) {
                                Text(if (uiState.isCheckingAppUpdate) "Checking..." else "Check Update")
                            }
                        }
                    }

                    HairlineDivider()

                    Text(
                        text = "yt-dlp Engine · ${uiState.engineVersion ?: "Bundled"}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Auto-checks every 12 hours on device. Choose channel:",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )

                    SegmentedRow(
                        options = UpdateChannelOption.entries,
                        selected = uiState.updateChannel,
                        labelOf = { if (it == UpdateChannelOption.STABLE) "Stable" else "Nightly" },
                        onSelect = { ch -> onUpdateEngine(ch) },
                    )

                    OutlinedButton(
                        onClick = { onUpdateEngine(uiState.updateChannel) },
                        enabled = uiState.engineReady && !uiState.isUpdatingEngine,
                        shape = RoundedCornerShape(chipCornerRadius(prefs.cornerStyle)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.isUpdatingEngine) "Updating yt-dlp..." else "Update yt-dlp Now")
                    }
                }
            }
        }
    }
}
