package com.samarth.dropdl.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palette matching DropDL desktop web interface (static/styles.css)
val DropDLInk = Color(0xFF0D1426)
val DropDLInkGlow = Color(0xFF1A2646)
val DropDLInkElevated = Color(0xFF151E35)
val DropDLInkLine = Color(0xFF25314E)

val DropDLPaper = Color(0xFFFFFFFF)
val DropDLCloud = Color(0xFFF1F3F7)
val DropDLLine = Color(0xFFDFE3EB)
val DropDLMuted = Color(0xFF687086)
val DropDLMutedLight = Color(0xFF9CA7BC)

val DropDLCoral = Color(0xFFFF6258)
val DropDLCoralDark = Color(0xFFE84C44)
val DropDLCoralSoft = Color(0xFFFFECEA)
val DropDLBlue = Color(0xFF4D72FF)
val DropDLGreen = Color(0xFF47D58A)

val DropDLSuccess = Color(0xFF1D9A63)
val DropDLSuccessSoft = Color(0xFFE4F7EE)
val DropDLError = Color(0xFFD93831)
val DropDLErrorSoft = Color(0xFFFFE6E4)

// Kept for backward compatibility if referenced
val DropDLNavy = DropDLInk
val DropDLBg = DropDLCloud
val DropDLSurface = DropDLPaper
val DropDLBorder = DropDLLine

private val DropDLColorScheme = lightColorScheme(
    primary = DropDLCoral,
    onPrimary = Color.White,
    primaryContainer = DropDLCoralSoft,
    onPrimaryContainer = DropDLInk,
    secondary = DropDLInk,
    onSecondary = Color.White,
    background = DropDLInk,
    onBackground = Color.White,
    surface = DropDLPaper,
    onSurface = DropDLInk,
    surfaceVariant = DropDLCloud,
    onSurfaceVariant = DropDLMuted,
    outline = DropDLLine,
    error = DropDLError,
    errorContainer = DropDLErrorSoft
)

private val DropDLTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.1).sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp
    )
)

@Composable
fun DropDLTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropDLColorScheme,
        typography = DropDLTypography,
        content = content
    )
}
