package com.omkar.sankalpfocus.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ObsidianRoyalGoldScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBackground,
    primaryContainer = Color(0xFF2B230E),
    onPrimaryContainer = RoyalGold,
    secondary = ElectricEmerald,
    onSecondary = ObsidianBackground,
    secondaryContainer = Color(0xFF0A2E23),
    onSecondaryContainer = LightEmerald,
    tertiary = AntiqueGold,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = GlassCardSurfaceSolid,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val SupremeLeaderNeonScheme = darkColorScheme(
    primary = NeonGold,
    onPrimary = ObsidianBackground,
    primaryContainer = Color(0xFF3A2E09),
    onPrimaryContainer = NeonGold,
    secondary = ElectricEmerald,
    onSecondary = ObsidianBackground,
    secondaryContainer = Color(0xFF0A2E23),
    onSecondaryContainer = LightEmerald,
    tertiary = RoyalGold,
    onTertiary = ObsidianBackground,
    background = Color(0xFF06080F),
    onBackground = TextPrimary,
    surface = Color(0xFF10172A),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1B243D),
    onSurfaceVariant = TextSecondary,
    outline = RoyalGold,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5)
)

val SankalpShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SankalpFocusTheme(
    supremeLeaderAccent: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (supremeLeaderAccent) SupremeLeaderNeonScheme else ObsidianRoyalGoldScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = SankalpTypography,
        shapes = SankalpShapes,
        content = content
    )
}
