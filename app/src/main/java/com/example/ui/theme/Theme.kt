package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TohidDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = OnNeon,
    primaryContainer = VelvetIndigo,
    onPrimaryContainer = TextPrimary,
    secondary = NeonPink,
    onSecondary = OnNeon,
    secondaryContainer = MidnightPlum,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonCyan,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = DeepAmethyst,
    onSurface = TextPrimary,
    surfaceVariant = MidnightPlum,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderPurple,
    outlineVariant = GlassBorderSubtle,
    error = Color(0xFFFF5C8A),
    onError = OnNeon
)

val TohidShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Immutable
data class TohidExtendedColors(
    val glassDark: Color = GlassDark,
    val glassSurface: Color = GlassSurface,
    val glassElevated: Color = GlassElevated,
    val neonPurple: Color = NeonPurple,
    val neonPink: Color = NeonPink,
    val electricViolet: Color = ElectricViolet,
    val onlineGreen: Color = OnlineEmerald,
    val sleepIndigo: Color = SleepIndigo,
    val textMuted: Color = TextMuted,
    val neonBorderBrush: Brush = Brush.linearGradient(
        colors = listOf(NeonPurple.copy(alpha = 0.75f), NeonPink.copy(alpha = 0.75f))
    ),
    val subtleBorderBrush: Brush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.22f), NeonPurple.copy(alpha = 0.28f))
    ),
    val neonGlowBrush: Brush = Brush.linearGradient(
        colors = listOf(ElectricViolet, NeonPurple, NeonPink)
    )
)

val LocalTohidColors = staticCompositionLocalOf { TohidExtendedColors() }

@Composable
fun TohidAiTheme(
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalTohidColors provides TohidExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = TohidDarkColorScheme,
            typography = TohidTypography,
            shapes = TohidShapes,
            content = content
        )
    }
}
