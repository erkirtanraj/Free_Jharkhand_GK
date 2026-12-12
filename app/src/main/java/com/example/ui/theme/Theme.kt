package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = SalEmeraldLight,
    onPrimary = OnSalEmeraldLight,
    primaryContainer = SalEmeraldContainerLight,
    onPrimaryContainer = OnSalEmeraldContainerLight,
    secondary = PalashTerracottaLight,
    onSecondary = OnPalashTerracottaLight,
    secondaryContainer = PalashContainerLight,
    onSecondaryContainer = OnPalashContainerLight,
    tertiary = PlateauGoldLight,
    onTertiary = OnPlateauGoldLight,
    tertiaryContainer = PlateauGoldContainerLight,
    onTertiaryContainer = OnPlateauGoldContainerLight,
    background = ParchmentBgLight,
    onBackground = ParchmentOnBgLight,
    surface = ParchmentSurfaceLight,
    onSurface = ParchmentOnBgLight,
    surfaceVariant = ParchmentSurfaceVariantLight,
    onSurfaceVariant = ParchmentOnSurfaceVariantLight,
    surfaceContainerLowest = ParchmentSurfaceContainerLowestLight,
    surfaceContainerLow = ParchmentSurfaceContainerLowLight,
    surfaceContainer = ParchmentSurfaceContainerLight,
    surfaceContainerHigh = ParchmentSurfaceContainerHighLight,
    outline = ParchmentOutlineLight,
    outlineVariant = ParchmentOutlineVariantLight,
    error = WrongRed
)

private val DarkColorScheme = darkColorScheme(
    primary = SalEmeraldDark,
    onPrimary = OnSalEmeraldDark,
    primaryContainer = SalEmeraldContainerDark,
    onPrimaryContainer = OnSalEmeraldContainerDark,
    secondary = PalashTerracottaDark,
    onSecondary = OnPalashTerracottaDark,
    secondaryContainer = PalashContainerDark,
    onSecondaryContainer = OnPalashContainerDark,
    tertiary = PlateauGoldDark,
    onTertiary = OnPlateauGoldDark,
    tertiaryContainer = PlateauGoldContainerDark,
    onTertiaryContainer = OnPlateauGoldContainerDark,
    background = ForestBgDark,
    onBackground = ForestOnBgDark,
    surface = ForestSurfaceDark,
    onSurface = ForestOnBgDark,
    surfaceVariant = ForestSurfaceVariantDark,
    onSurfaceVariant = ForestOnSurfaceVariantDark,
    surfaceContainerLowest = ForestSurfaceContainerLowestDark,
    surfaceContainerLow = ForestSurfaceContainerLowDark,
    surfaceContainer = ForestSurfaceContainerDark,
    surfaceContainerHigh = ForestSurfaceContainerHighDark,
    outline = ForestOutlineDark,
    outlineVariant = ForestOutlineVariantDark,
    error = WrongRed
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Subtle multi-stop atmospheric background brush aligned with the Sal-Mist (Light)
 * and Deep Sal-Canopy (Dark) theme palettes.
 */
fun appCanvasBrush(darkTheme: Boolean): Brush = Brush.verticalGradient(
    colors = if (darkTheme) {
        listOf(CanvasGradientTopDark, CanvasGradientMidDark, CanvasGradientBottomDark)
    } else {
        listOf(CanvasGradientTopLight, CanvasGradientMidLight, CanvasGradientBottomLight)
    }
)

@Composable
fun JharkhandGkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findThemeActivity()?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

private tailrec fun Context.findThemeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findThemeActivity()
    else -> null
}
