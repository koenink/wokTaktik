package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TaktikDarkColorScheme = darkColorScheme(
    primary = TurfEmerald,
    onPrimary = OnTurfEmerald,
    primaryContainer = TurfEmeraldDark,
    onPrimaryContainer = TurfEmeraldSoft,
    secondary = TrophyGold,
    onSecondary = OnTrophyGold,
    secondaryContainer = TrophyGoldContainer,
    onSecondaryContainer = TrophyGold,
    tertiary = BroadcastCyan,
    onTertiary = OnBroadcastCyan,
    tertiaryContainer = BroadcastCyanContainer,
    onTertiaryContainer = BroadcastCyan,
    background = StadiumNight,
    onBackground = TextPrimary,
    surface = StadiumNight,
    onSurface = TextPrimary,
    surfaceVariant = PitchSlateHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StadiumNightDeep,
    surfaceContainerLow = StadiumNight,
    surfaceContainer = PitchSlate,
    surfaceContainerHigh = PitchSlateHigh,
    surfaceContainerHighest = PitchSlateHighest,
    outline = TurfOutline,
    outlineVariant = TurfOutlineVariant,
    error = CardRed,
    onError = OnCardRed,
    errorContainer = CardRedContainer,
    onErrorContainer = OnCardRed
)

private val TaktikShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TaktikFCTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TaktikDarkColorScheme,
        typography = TaktikTypography,
        shapes = TaktikShapes,
        content = content
    )
}
