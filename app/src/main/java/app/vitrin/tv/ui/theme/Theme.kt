package app.vitrin.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object ProColors {
    val BackgroundBase = Color(0xFF090C11)
    val BackgroundBottom = Color(0xFF0E131B)
    val SurfaceCard = Color(0xFF151B25)
    val SurfaceCardFocused = Color(0xFF1D2634)
    val SurfaceDrawer = Color(0xFF10151F)
    val SurfacePill = Color(0xFF192130)
    val SurfacePillHighlight = Color(0xFF2B3444)
    val SurfaceSelectedAccent = Color(0xFF1F384A)
    val BorderSubtle = Color(0xFF2B3444)
    val BorderFocused = Color(0xFFF3F6FA)
    val TextPrimary = Color(0xFFF3F6FA)
    val TextPrimarySoft = Color(0xFFE0E6F0)
    val TextSecondary = Color(0xFFA6B2C2)
    val TextMuted = Color(0xFF707D90)
    val Accent = Color(0xFF60C5F8)
    val Danger = Color(0xFFEF6B6B)
}

/**
 * Pre-blends [foreground] over opaque [background] at [alpha] to produce a 100% opaque Color,
 * avoiding per-frame GPU alpha blending over wallpaper bitmaps.
 */
fun blendOpaque(foreground: Color, background: Color, alpha: Float): Color {
    val a = alpha.coerceIn(0f, 1f)
    val inv = 1f - a
    return Color(
        red = foreground.red * a + background.red * inv,
        green = foreground.green * a + background.green * inv,
        blue = foreground.blue * a + background.blue * inv,
        alpha = 1f
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val VitrinDarkColorScheme = darkColorScheme(
    primary = ProColors.Accent,
    onPrimary = Color(0xFF05131E),
    surface = ProColors.SurfaceCard,
    onSurface = ProColors.TextPrimary,
    background = ProColors.BackgroundBase,
    onBackground = ProColors.TextPrimary,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0A0E14)
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun VitrinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VitrinDarkColorScheme,
        content = content
    )
}
