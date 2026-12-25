package com.uniloader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF070A12)
val SurfaceDark = Color(0xFF101726)
val SurfaceVariantDark = Color(0xFF172138)
val BorderDark = Color(0xFF263352)
val AccentIndigo = Color(0xFF6366F1)
val AccentPurple = Color(0xFF8B5CF6)
val AccentCyan = Color(0xFF22D3EE)
val SuccessGreen = Color(0xFF10B981)
val ErrorRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val TextPrimary = Color(0xFFF5F7FF)
val TextMuted = Color(0xFF94A3B8)

// Social brand accents
val TelegramBlue = Color(0xFF229ED9)
val InstagramPink = Color(0xFFE1306C)
val YouTubeRed = Color(0xFFFF3B30)
val WebsiteTeal = Color(0xFF14B8A6)

private val UniLoaderColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    secondary = AccentCyan,
    onSecondary = Color(0xFF042F2E),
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
