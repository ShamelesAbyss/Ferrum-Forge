package com.shamelessabyss.ferrumforge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Obsidian = Color(0xFF10141C)
private val Graphite = Color(0xFF191E28)
private val Molten = Color(0xFFF78145)
private val Lavender = Color(0xFFB6A6FC)
private val Amethyst = Color(0xFF9D4EDD)
private val Mint = Color(0xFF60E5C0)
private val Crimson = Color(0xFFFF637D)
private val Warning = Color(0xFFF6C177)

private val DarkColors = darkColorScheme(
    primary = Molten,
    onPrimary = Obsidian,
    secondary = Lavender,
    onSecondary = Obsidian,
    tertiary = Mint,
    onTertiary = Obsidian,
    background = Obsidian,
    onBackground = Color(0xFFF0F1F5),
    surface = Graphite,
    onSurface = Color(0xFFF0F1F5),
    surfaceVariant = Color(0xFF252B38),
    onSurfaceVariant = Color(0xFFB3BAC8),
    error = Crimson,
    onError = Obsidian,
    outline = Color(0xFF555D6B),
    outlineVariant = Color(0xFF343B49)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF9A431B),
    onPrimary = Color.White,
    secondary = Color(0xFF6244A4),
    onSecondary = Color.White,
    tertiary = Color(0xFF08735A),
    onTertiary = Color.White,
    background = Color(0xFFF7F4F0),
    onBackground = Color(0xFF191E28),
    surface = Color.White,
    onSurface = Color(0xFF191E28),
    surfaceVariant = Color(0xFFECE8E3),
    onSurfaceVariant = Color(0xFF535763),
    error = Color(0xFFB4233D),
    onError = Color.White,
    outline = Color(0xFF777B85),
    outlineVariant = Color(0xFFD1CDD3)
)

private val ForgeTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 33.sp, letterSpacing = (-0.35).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 29.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, fontFamily = FontFamily.SansSerif)
)

@Composable
fun ForgeTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ForgeTypography,
        content = content
    )
}
