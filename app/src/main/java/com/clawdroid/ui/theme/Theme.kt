package com.clawdroid.ui.theme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val DarkScheme = darkColorScheme(primary = NeonCyan, onPrimary = DeepSpace, primaryContainer = NeonCyan.copy(0.15f), onPrimaryContainer = NeonCyan, secondary = PlasmaPurple, onSecondary = DeepSpace, secondaryContainer = PlasmaPurple.copy(0.15f), onSecondaryContainer = PlasmaPurple, tertiary = StellarGreen, background = DeepSpace, onBackground = TextPrimary, surface = DarkNebula, onSurface = TextPrimary, surfaceVariant = MidnightSteel, onSurfaceVariant = TextSecondary, outline = CosmicIndigo, error = SolarFlare, onError = DeepSpace, inverseSurface = TextPrimary, inverseOnSurface = DeepSpace)

@Composable fun ClawDroidTheme(content: @Composable () -> Unit) { MaterialTheme(colorScheme = DarkScheme, typography = ClawDroidTypography, content = content) }