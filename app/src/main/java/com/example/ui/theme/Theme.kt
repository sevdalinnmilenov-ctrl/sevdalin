package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = MidnightTeal,
    onPrimary = Color(0xFFFAF6EE),
    primaryContainer = MidnightTealContainer,
    onPrimaryContainer = Color(0xFFFAF6EE),
    secondary = AntiqueGold,
    onSecondary = MidnightTealDark,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = Color(0xFF3A2906),
    tertiary = Terracotta,
    onTertiary = Color(0xFFFAF6EE),
    tertiaryContainer = SoftTerracottaContainer,
    onTertiaryContainer = Color(0xFF471B10),
    background = ParchmentBackground,
    onBackground = InkOnLight,
    surface = WarmSurface,
    onSurface = InkOnLight,
    surfaceVariant = ParchmentVariant,
    onSurfaceVariant = MutedInkOnLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = WarmSurface,
    surfaceContainer = ParchmentVariant,
    surfaceContainerHigh = ParchmentContainerHigh,
    surfaceContainerHighest = Color(0xFFDDD3BF),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = QuizWrong,
    onError = Color(0xFFFFFBFA),
    errorContainer = QuizWrongContainer,
    onErrorContainer = Color(0xFF4D1410),
)

private val DarkColorScheme = darkColorScheme(
    primary = BrightGold,
    onPrimary = MidnightTealDark,
    primaryContainer = MidnightTealContainer,
    onPrimaryContainer = IvoryOnDark,
    secondary = BrightGold,
    onSecondary = MidnightTealDark,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFF6E7BD),
    tertiary = Color(0xFFE58268),
    onTertiary = MidnightTealDark,
    tertiaryContainer = DarkTerracottaContainer,
    onTertiaryContainer = Color(0xFFF7DCD3),
    background = ObsidianBackground,
    onBackground = IvoryOnDark,
    surface = ObsidianSurface,
    onSurface = IvoryOnDark,
    surfaceVariant = ObsidianVariant,
    onSurfaceVariant = MutedIvoryOnDark,
    surfaceContainerLowest = Color(0xFF0A1216),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianVariant,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = Color(0xFF2B434F),
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = Color(0xFFEF7A72),
    onError = Color(0xFF440B08),
    errorContainer = QuizWrongDarkContainer,
    onErrorContainer = Color(0xFFF7DBD8),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BilgiAtlasiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use our intentional editorial Atlas palette instead of dynamic wallpaper colors
    // to maintain crisp brand harmony with bundled illustrations.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
