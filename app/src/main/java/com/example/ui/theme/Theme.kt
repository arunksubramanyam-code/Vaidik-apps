package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = KumkumPrimary,
    onPrimary = OnKumkumPrimary,
    primaryContainer = KumkumContainer,
    onPrimaryContainer = OnKumkumContainer,
    secondary = AntiqueBrassSecondary,
    onSecondary = OnAntiqueBrassSecondary,
    secondaryContainer = BrassContainer,
    onSecondaryContainer = OnBrassContainer,
    tertiary = TulsiTertiary,
    onTertiary = OnTulsiTertiary,
    tertiaryContainer = TulsiContainer,
    onTertiaryContainer = OnTulsiContainer,
    background = ParchmentBackground,
    onBackground = InkOnParchment,
    surface = ParchmentSurface,
    onSurface = InkOnParchment,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkOnSurfaceVariant,
    surfaceContainerLowest = ParchmentSurfaceContainerLowest,
    surfaceContainerLow = ParchmentSurfaceContainerLow,
    surfaceContainer = ParchmentSurfaceContainer,
    surfaceContainerHigh = ParchmentSurfaceContainerHigh,
    surfaceContainerHighest = ParchmentSurfaceContainerHighest,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = DoshaRed,
    errorContainer = DoshaRedBg
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkKumkumPrimary,
    onPrimary = OnDarkKumkumPrimary,
    primaryContainer = DarkKumkumContainer,
    onPrimaryContainer = OnDarkKumkumContainer,
    secondary = DarkBrassSecondary,
    onSecondary = OnDarkBrassSecondary,
    secondaryContainer = DarkBrassContainer,
    onSecondaryContainer = OnDarkBrassContainer,
    tertiary = DarkTulsiTertiary,
    onTertiary = OnDarkTulsiTertiary,
    tertiaryContainer = DarkTulsiContainer,
    onTertiaryContainer = OnDarkTulsiContainer,
    background = ObsidianBackground,
    onBackground = IvoryOnObsidian,
    surface = ObsidianSurface,
    onSurface = IvoryOnObsidian,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedOnObsidian,
    surfaceContainerLowest = ObsidianSurfaceContainerLowest,
    surfaceContainerLow = ObsidianSurfaceContainerLow,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    surfaceContainerHighest = ObsidianSurfaceContainerHighest,
    outline = DarkWarmOutline,
    outlineVariant = DarkWarmOutlineVariant,
    error = DarkDoshaRed,
    errorContainer = DarkDoshaRedBg
)

@Immutable
data class SemanticStatusColors(
    val auspicious: Color,
    val auspiciousBg: Color,
    val caution: Color,
    val cautionBg: Color,
    val dosha: Color,
    val doshaBg: Color
)

val LocalStatusColors = staticCompositionLocalOf {
    SemanticStatusColors(
        auspicious = AuspiciousGreen,
        auspiciousBg = AuspiciousGreenBg,
        caution = CautionAmber,
        cautionBg = CautionAmberBg,
        dosha = DoshaRed,
        doshaBg = DoshaRedBg
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VivahaMuhurthaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) {
        SemanticStatusColors(
            auspicious = DarkAuspiciousGreen,
            auspiciousBg = DarkAuspiciousGreenBg,
            caution = DarkCautionAmber,
            cautionBg = DarkCautionAmberBg,
            dosha = DarkDoshaRed,
            doshaBg = DarkDoshaRedBg
        )
    } else {
        SemanticStatusColors(
            auspicious = AuspiciousGreen,
            auspiciousBg = AuspiciousGreenBg,
            caution = CautionAmber,
            cautionBg = CautionAmberBg,
            dosha = DoshaRed,
            doshaBg = DoshaRedBg
        )
    }

    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
