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
import com.example.data.model.AppThemeMode

@Immutable
data class HaajiriExtendedColors(
    val present: Color,
    val presentContainer: Color,
    val onPresentContainer: Color,
    val absent: Color,
    val absentContainer: Color,
    val onAbsentContainer: Color,
    val late: Color,
    val lateContainer: Color,
    val onLateContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color
)

private val LightExtendedColors = HaajiriExtendedColors(
    present = EmeraldPresent,
    presentContainer = EmeraldContainerLight,
    onPresentContainer = EmeraldOnContainerLight,
    absent = RoseAbsent,
    absentContainer = RoseContainerLight,
    onAbsentContainer = RoseOnContainerLight,
    late = AmberLate,
    lateContainer = AmberContainerLight,
    onLateContainer = AmberOnContainerLight,
    heroStart = Color(0xFF4F46E5),
    heroEnd = Color(0xFF3730A3),
    cardBorder = LightOutlineVariant
)

private val DarkExtendedColors = HaajiriExtendedColors(
    present = EmeraldPresentDark,
    presentContainer = EmeraldContainerDark,
    onPresentContainer = EmeraldContainerLight,
    absent = RoseAbsentDark,
    absentContainer = RoseContainerDark,
    onAbsentContainer = RoseContainerLight,
    late = AmberLateDark,
    lateContainer = AmberContainerDark,
    onLateContainer = AmberContainerLight,
    heroStart = Color(0xFF4338CA),
    heroEnd = Color(0xFF1E1B4B),
    cardBorder = DarkOutlineVariant
)

val LocalHaajiriColors = staticCompositionLocalOf { LightExtendedColors }

private val HaajiriLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = IndigoPrimaryDeep,
    secondary = EmeraldPresent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = EmeraldOnContainerLight,
    tertiary = AmberLate,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    error = RoseAbsent,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = RoseOnContainerLight,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFDFF),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE2E6F3),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val HaajiriDarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = EmeraldPresentDark,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldContainerLight,
    tertiary = AmberLateDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberContainerLight,
    error = RoseAbsentDark,
    onError = Color(0xFF450A0A),
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseContainerLight,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF090E1A),
    surfaceContainerLow = Color(0xFF11192C),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF283548),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val HaajiriShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object HaajiriTheme {
    val extendedColors: HaajiriExtendedColors
        @Composable
        get() = LocalHaajiriColors.current
}

@Composable
fun HaajiriAppTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) HaajiriDarkColorScheme else HaajiriLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalHaajiriColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HaajiriShapes,
            content = content
        )
    }
}
