package com.aakash.fittrack.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Apple-inspired dark palette — muted, layered grays with a warm tint accent
val Orange = Color(0xFFFF9F0A)          // iOS system orange
val OrangeDim = Color(0xFF3D2E0A)
val Ink = Color(0xFF000000)             // Pure black like iOS dark mode
val Panel = Color(0xFF1C1C1E)           // iOS secondary system background
val PanelHi = Color(0xFF2C2C2E)         // iOS tertiary system background
val Stroke = Color(0xFF38383A)          // iOS separator
val TextHi = Color(0xFFFFFFFF)          // Primary text
val TextMid = Color(0xFF8E8E93)         // iOS secondary label
val Good = Color(0xFF30D158)            // iOS system green
val Warn = Color(0xFFFFD60A)            // iOS system yellow

// Additional Apple-style tokens
val Blue = Color(0xFF0A84FF)            // iOS system blue — for interactive elements
val CardBg = Color(0xFF1C1C1E)         // Grouped card background
val CardBgElevated = Color(0xFF2C2C2E) // Elevated card

private val Dark = darkColorScheme(
    primary = Orange,
    onPrimary = Color(0xFF1A0E05),
    primaryContainer = OrangeDim,
    onPrimaryContainer = Color(0xFFFFE3D2),
    secondary = Blue,
    background = Ink,
    onBackground = TextHi,
    surface = Panel,
    onSurface = TextHi,
    surfaceVariant = PanelHi,
    onSurfaceVariant = TextMid,
    outline = Stroke,
    error = Color(0xFFFF453A),          // iOS system red
)

@Suppress("unused")
private val Light = lightColorScheme(
    primary = Color(0xFFC2551A),
    background = Color(0xFFF2F2F7),     // iOS light grouped background
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF2F2F7),
)

// Apple-style typography: clean, weighted hierarchy
private val AppType = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.25.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun FitTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Dark,
        typography = AppType,
        content = content
    )
}
