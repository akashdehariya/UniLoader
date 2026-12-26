package com.uniloader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF060812)
val SurfaceDark = Color(0xFF0E1424)
val SurfaceVariantDark = Color(0xFF162038)
val BorderDark = Color(0xFF28375A)
val AccentIndigo = Color(0xFF7C3AED)
val AccentPurple = Color(0xFFA855F7)
val AccentCyan = Color(0xFF00E5FF)
val SuccessGreen = Color(0xFF10E59B)
val ErrorRed = Color(0xFFFF4D6D)
val WarningAmber = Color(0xFFFFB020)
val TextPrimary = Color(0xFFF8FAFF)
val TextMuted = Color(0xFF94A6C6)

// Social brand accents
val TelegramBlue = Color(0xFF229ED9)
val InstagramPink = Color(0xFFE1306C)
val YouTubeRed = Color(0xFFFF3B30)
val WebsiteTeal = Color(0xFF14B8A6)

private val UniLoaderColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    secondary = AccentCyan,
    onSecondary = Color(0xFF021E24),
    tertiary = AccentPurple,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMuted,
    outline = BorderDark,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun UniLoaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UniLoaderColorScheme,
        content = content
    )
}
