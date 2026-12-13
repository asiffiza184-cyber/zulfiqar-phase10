package com.zulfiqaresports.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val ZfqDarkScheme = darkColorScheme(
    primary = ZfqColors.Red,
    onPrimary = ZfqColors.Text,
    primaryContainer = ZfqColors.RedDeep,
    onPrimaryContainer = ZfqColors.Text,
    secondary = ZfqColors.Gold,
    onSecondary = ZfqColors.Background,
    background = ZfqColors.Background,
    onBackground = ZfqColors.Text,
    surface = ZfqColors.Surface,
    onSurface = ZfqColors.Text,
    surfaceVariant = ZfqColors.SurfaceRaised,
    onSurfaceVariant = ZfqColors.Muted,
    outline = ZfqColors.Border,
    outlineVariant = ZfqColors.BorderStrong,
    error = ZfqColors.Error,
    onError = ZfqColors.Background
)

private val ZfqTypography = Typography(
    displayLarge = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp)
)

@Composable
fun ZulfiqarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZfqDarkScheme,
        typography = ZfqTypography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}
