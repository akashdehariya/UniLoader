package com.uniloader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF090D16)
val SurfaceDark = Color(0xFF111827)
val SurfaceVariantDark = Color(0xFF1A2337)
val BorderDark = Color(0xFF28344E)
val AccentIndigo = Color(0xFF6366F1)
val AccentCyan = Color(0xFF22D3EE)
val SuccessGreen = Color(0xFF10B981)
val ErrorRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val TextPrimary = Color(0xFFF3F6FC)
val TextMuted = Color(0xFF93A1BD)

private val UniLoaderColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    secondary = AccentCyan,
    onSecondary = Color(0xFF042F2E),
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
