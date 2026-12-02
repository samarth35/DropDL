package com.samarth.dropdl.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DropDLNavy = Color(0xFF0D1426)
val DropDLCoral = Color(0xFFFF6258)
val DropDLCoralSoft = Color(0xFFFFECEA)
val DropDLBg = Color(0xFFF6F7FB)
val DropDLSurface = Color(0xFFFFFFFF)
val DropDLBorder = Color(0xFFE3E7F0)
val DropDLMuted = Color(0xFF5D667B)
val DropDLSuccess = Color(0xFF15803D)
val DropDLSuccessSoft = Color(0xFFDCFCE7)
val DropDLError = Color(0xFFB91C1C)
val DropDLErrorSoft = Color(0xFFFEE2E2)

private val LightColors = lightColorScheme(
    primary = DropDLCoral,
    onPrimary = Color.White,
    primaryContainer = DropDLCoralSoft,
    onPrimaryContainer = DropDLNavy,
    secondary = DropDLNavy,
    onSecondary = Color.White,
    background = DropDLBg,
    onBackground = DropDLNavy,
    surface = DropDLSurface,
    onSurface = DropDLNavy,
    surfaceVariant = Color(0xFFEEF1F7),
    onSurfaceVariant = DropDLMuted,
    outline = DropDLBorder,
    error = DropDLError,
    errorContainer = DropDLErrorSoft
)

private val DropDLTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        color = DropDLNavy
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = DropDLNavy
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = DropDLNavy
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = DropDLMuted
    ),
    labelLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun DropDLTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = DropDLTypography,
        content = content
    )
}
