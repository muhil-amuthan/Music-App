package com.muhil.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val GoldPrimary    = Color(0xFFE7AD4A)
val GoldLight      = Color(0xFFF7D786)
val GoldDark       = Color(0xFFC78A2F)
val GoldShimmer    = Color(0xFFFFD700)
val SilverLight    = Color(0xFFE8E8E8)
val SilverMid      = Color(0xFFC0C0C0)
val SilverDark     = Color(0xFF8A8A8A)
val BgBlack        = Color(0xFF0A0A0F)
val BgDeepNavy     = Color(0xFF0C1423)
val BgSurface      = Color(0xFF161B22)
val BgCard         = Color(0xFF1C2128)
val BgElevated     = Color(0xFF21262D)
val TextPrimary    = Color(0xFFFFFFFF)
val TextSecondary  = Color(0xFFC0C0C0)
val TextTertiary   = Color(0xFFADB4C1)
val ErrorRed       = Color(0xFFCF6679)

// Lightweight frosted-glass styling, without expensive per-row blur.
val IsaiGlassFill = Color(0xCC202B3C)
val IsaiGlassEdge = Color(0x429BB3D5)
val IsaiGlassHighlight = Color(0x50F7D786)
fun isaiBackdrop() = Brush.verticalGradient(listOf(Color(0xFF1B2940), BgDeepNavy, BgBlack))
fun Modifier.isaiGlassPanel(radius: Dp = 20.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape)
        .background(Brush.verticalGradient(listOf(Color(0xB8384A62), Color(0xD0152031))), shape)
        .border(1.dp, Brush.verticalGradient(listOf(IsaiGlassHighlight, IsaiGlassEdge)), shape)
}

private val MuhilDarkColorScheme = darkColorScheme(
    primary          = GoldPrimary,
    onPrimary        = BgBlack,
    primaryContainer = GoldDark,
    secondary        = SilverMid,
    onSecondary      = BgBlack,
    tertiary         = GoldLight,
    background       = BgBlack,
    onBackground     = TextPrimary,
    surface          = BgSurface,
    onSurface        = TextPrimary,
    surfaceVariant   = BgCard,
    onSurfaceVariant = TextSecondary,
    error            = ErrorRed,
    outline          = TextTertiary
)

@Composable
fun MuhilMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MuhilDarkColorScheme,
        content = content
    )
}
