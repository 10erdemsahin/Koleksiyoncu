package com.koleksiyoncu.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * Tema: eski para ve pul koleksiyonculuğuna uygun "antika" renk paleti —
 * bronz/kahverengi ana renk, altın vurgu ve parşömen rengi arka plan.
 */

val Bronze = Color(0xFF7A4E22)
val BronzeDark = Color(0xFF5D3A1A)
val Gold = Color(0xFFC9952B)
val Parchment = Color(0xFFF8EFE0)
val ParchmentDark = Color(0xFFEFE2CB)
val Ink = Color(0xFF2E2116)
val SuccessGreen = Color(0xFF2E7D32)
val WarningAmber = Color(0xFFB26A00)

private val LightColors = lightColorScheme(
    primary = Bronze,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF1DCC0),
    onPrimaryContainer = BronzeDark,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFF6E6B8),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF3F5E4A),
    background = Parchment,
    onBackground = Ink,
    surface = Color(0xFFFFFBF4),
    onSurface = Ink,
    surfaceVariant = ParchmentDark,
    onSurfaceVariant = Color(0xFF5B4A3A),
    outline = Color(0xFFB59C80),
    error = Color(0xFFB3261E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF8EE),
    surfaceContainer = Color(0xFFF8EEDD),
    surfaceContainerHigh = Color(0xFFF4E8D4),
    surfaceContainerHighest = Color(0xFFF1E4CE),
    outlineVariant = Color(0xFFDCC9AE)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE2B97F),
    onPrimary = Color(0xFF3E2610),
    primaryContainer = BronzeDark,
    onPrimaryContainer = Color(0xFFF7DDB8),
    secondary = Gold,
    onSecondary = Ink,
    background = Color(0xFF1E1812),
    onBackground = Color(0xFFEDE0CF),
    surface = Color(0xFF2A221A),
    onSurface = Color(0xFFEDE0CF),
    surfaceVariant = Color(0xFF3A3026),
    onSurfaceVariant = Color(0xFFD5C3AD),
    secondaryContainer = Color(0xFF5A4312),
    onSecondaryContainer = Color(0xFFF6E6B8),
    surfaceContainerLowest = Color(0xFF17120D),
    surfaceContainerLow = Color(0xFF231C15),
    surfaceContainer = Color(0xFF2A221A),
    surfaceContainerHigh = Color(0xFF312820),
    surfaceContainerHighest = Color(0xFF3A3026),
    outlineVariant = Color(0xFF544636)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
)

@Composable
fun KoleksiyoncuTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
