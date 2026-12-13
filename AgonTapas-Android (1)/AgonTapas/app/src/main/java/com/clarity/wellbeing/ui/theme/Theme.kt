package com.clarity.wellbeing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val AmoledBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF0B0B0D)
val SoftCard = SurfaceDark
val SurfaceElevated = Color(0xFF141417)
val HairlineBorder = Color(0xFF232328)
val TextPrimary = Color(0xFFF4F4F5)
val TextSecondary = Color(0xFF9CA3AF)
val TextMuted = Color(0xFF71717A)
val AccentCalm = Color(0xFFE4E4E7)
val AccentBlue = Color(0xFF60A5FA)
val EmeraldAccent = Color(0xFF10B981)
val AccentDanger = Color(0xFFF87171)

private val ClarityColorScheme = darkColorScheme(
    primary = AccentCalm,
    onPrimary = AmoledBlack,
    secondary = AccentBlue,
    onSecondary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    error = AccentDanger
)

private val ClarityTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.5).sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.2.sp,
        color = TextSecondary
    )
)

@Composable
fun ClarityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClarityColorScheme,
        typography = ClarityTypography,
        content = content
    )
}
