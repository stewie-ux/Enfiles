package com.enfiles.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.enfiles.data.settings.ChipShapeStyle
import com.enfiles.data.settings.ColorTheme

private val PixelBlueLightScheme = lightColorScheme(
    primary = PixelBlueLightPrimary,
    onPrimary = PixelBlueLightOnPrimary,
    primaryContainer = PixelBlueLightPrimaryContainer,
    onPrimaryContainer = PixelBlueLightOnPrimaryContainer,
    secondary = PixelBlueLightSecondary,
    onSecondary = PixelBlueLightOnSecondary,
    secondaryContainer = PixelBlueLightSecondaryContainer,
    onSecondaryContainer = PixelBlueLightOnSecondaryContainer,
    tertiary = PixelBlueLightTertiary,
    onTertiary = PixelBlueLightOnTertiary,
    tertiaryContainer = PixelBlueLightTertiaryContainer,
    onTertiaryContainer = PixelBlueLightOnTertiaryContainer,
    background = PixelBlueLightBackground,
    onBackground = PixelBlueLightOnBackground,
    surface = PixelBlueLightSurface,
    onSurface = PixelBlueLightOnSurface,
    surfaceVariant = PixelBlueLightSurfaceVariant,
    onSurfaceVariant = PixelBlueLightOnSurfaceVariant,
    outline = PixelBlueLightOutline,
    outlineVariant = PixelBlueLightOutlineVariant,
    surfaceContainerLowest = PixelBlueLightSurfaceContainerLowest,
    surfaceContainerLow = PixelBlueLightSurfaceContainerLow,
    surfaceContainer = PixelBlueLightSurfaceContainer,
    surfaceContainerHigh = PixelBlueLightSurfaceContainerHigh,
    surfaceContainerHighest = PixelBlueLightSurfaceContainerHighest
)

private val PixelBlueDarkScheme = darkColorScheme(
    primary = PixelBlueDarkPrimary,
    onPrimary = PixelBlueDarkOnPrimary,
    primaryContainer = PixelBlueDarkPrimaryContainer,
    onPrimaryContainer = PixelBlueDarkOnPrimaryContainer,
    secondary = PixelBlueDarkSecondary,
    onSecondary = PixelBlueDarkOnSecondary,
    secondaryContainer = PixelBlueDarkSecondaryContainer,
    onSecondaryContainer = PixelBlueDarkOnSecondaryContainer,
    tertiary = PixelBlueDarkTertiary,
    onTertiary = PixelBlueDarkOnTertiary,
    tertiaryContainer = PixelBlueDarkTertiaryContainer,
    onTertiaryContainer = PixelBlueDarkOnTertiaryContainer,
    background = PixelBlueDarkBackground,
    onBackground = PixelBlueDarkOnBackground,
    surface = PixelBlueDarkSurface,
    onSurface = PixelBlueDarkOnSurface,
    surfaceVariant = PixelBlueDarkSurfaceVariant,
    onSurfaceVariant = PixelBlueDarkOnSurfaceVariant,
    outline = PixelBlueDarkOutline,
    outlineVariant = PixelBlueDarkOutlineVariant,
    surfaceContainerLowest = PixelBlueDarkSurfaceContainerLowest,
    surfaceContainerLow = PixelBlueDarkSurfaceContainerLow,
    surfaceContainer = PixelBlueDarkSurfaceContainer,
    surfaceContainerHigh = PixelBlueDarkSurfaceContainerHigh,
    surfaceContainerHighest = PixelBlueDarkSurfaceContainerHighest
)

private val OceanTealLightScheme = lightColorScheme(
    primary = OceanTealLightPrimary,
    onPrimary = OceanTealLightOnPrimary,
    primaryContainer = OceanTealLightPrimaryContainer,
    onPrimaryContainer = OceanTealLightOnPrimaryContainer,
    secondary = OceanTealLightSecondary,
    onSecondary = OceanTealLightOnSecondary,
    secondaryContainer = OceanTealLightSecondaryContainer,
    onSecondaryContainer = OceanTealLightOnSecondaryContainer,
    tertiary = OceanTealLightTertiary,
    onTertiary = OceanTealLightOnTertiary,
    tertiaryContainer = OceanTealLightTertiaryContainer,
    onTertiaryContainer = OceanTealLightOnTertiaryContainer,
    background = OceanTealLightBackground,
    onBackground = OceanTealLightOnBackground,
    surface = OceanTealLightSurface,
    onSurface = OceanTealLightOnSurface,
    surfaceVariant = OceanTealLightSurfaceVariant,
    onSurfaceVariant = OceanTealLightOnSurfaceVariant,
    outline = OceanTealLightOutline,
    outlineVariant = OceanTealLightOutlineVariant,
    surfaceContainerLowest = OceanTealLightSurfaceContainerLowest,
    surfaceContainerLow = OceanTealLightSurfaceContainerLow,
    surfaceContainer = OceanTealLightSurfaceContainer,
    surfaceContainerHigh = OceanTealLightSurfaceContainerHigh,
    surfaceContainerHighest = OceanTealLightSurfaceContainerHighest
)

private val OceanTealDarkScheme = darkColorScheme(
    primary = OceanTealDarkPrimary,
    onPrimary = OceanTealDarkOnPrimary,
    primaryContainer = OceanTealDarkPrimaryContainer,
    onPrimaryContainer = OceanTealDarkOnPrimaryContainer,
    secondary = OceanTealDarkSecondary,
    onSecondary = OceanTealDarkOnSecondary,
    secondaryContainer = OceanTealDarkSecondaryContainer,
    onSecondaryContainer = OceanTealDarkOnSecondaryContainer,
    tertiary = OceanTealDarkTertiary,
    onTertiary = OceanTealDarkOnTertiary,
    tertiaryContainer = OceanTealDarkTertiaryContainer,
    onTertiaryContainer = OceanTealDarkOnTertiaryContainer,
    background = OceanTealDarkBackground,
    onBackground = OceanTealDarkOnBackground,
    surface = OceanTealDarkSurface,
    onSurface = OceanTealDarkOnSurface,
    surfaceVariant = OceanTealDarkSurfaceVariant,
    onSurfaceVariant = OceanTealDarkOnSurfaceVariant,
    outline = OceanTealDarkOutline,
    outlineVariant = OceanTealDarkOutlineVariant,
    surfaceContainerLowest = OceanTealDarkSurfaceContainerLowest,
    surfaceContainerLow = OceanTealDarkSurfaceContainerLow,
    surfaceContainer = OceanTealDarkSurfaceContainer,
    surfaceContainerHigh = OceanTealDarkSurfaceContainerHigh,
    surfaceContainerHighest = OceanTealDarkSurfaceContainerHighest
)

private val SageLightScheme = lightColorScheme(
    primary = SageLightPrimary,
    onPrimary = SageLightOnPrimary,
    primaryContainer = SageLightPrimaryContainer,
    onPrimaryContainer = SageLightOnPrimaryContainer,
    secondary = SageLightSecondary,
    onSecondary = SageLightOnSecondary,
    secondaryContainer = SageLightSecondaryContainer,
    onSecondaryContainer = SageLightOnSecondaryContainer,
    tertiary = SageLightTertiary,
    onTertiary = SageLightOnTertiary,
    tertiaryContainer = SageLightTertiaryContainer,
    onTertiaryContainer = SageLightOnTertiaryContainer,
    background = SageLightBackground,
    onBackground = SageLightOnBackground,
    surface = SageLightSurface,
    onSurface = SageLightOnSurface,
    surfaceVariant = SageLightSurfaceVariant,
    onSurfaceVariant = SageLightOnSurfaceVariant,
    outline = SageLightOutline,
    outlineVariant = SageLightOutlineVariant,
    surfaceContainerLowest = SageLightSurfaceContainerLowest,
    surfaceContainerLow = SageLightSurfaceContainerLow,
    surfaceContainer = SageLightSurfaceContainer,
    surfaceContainerHigh = SageLightSurfaceContainerHigh,
    surfaceContainerHighest = SageLightSurfaceContainerHighest
)

private val SageDarkScheme = darkColorScheme(
    primary = SageDarkPrimary,
    onPrimary = SageDarkOnPrimary,
    primaryContainer = SageDarkPrimaryContainer,
    onPrimaryContainer = SageDarkOnPrimaryContainer,
    secondary = SageDarkSecondary,
    onSecondary = SageDarkOnSecondary,
    secondaryContainer = SageDarkSecondaryContainer,
    onSecondaryContainer = SageDarkOnSecondaryContainer,
    tertiary = SageDarkTertiary,
    onTertiary = SageDarkOnTertiary,
    tertiaryContainer = SageDarkTertiaryContainer,
    onTertiaryContainer = SageDarkOnTertiaryContainer,
    background = SageDarkBackground,
    onBackground = SageDarkOnBackground,
    surface = SageDarkSurface,
    onSurface = SageDarkOnSurface,
    surfaceVariant = SageDarkSurfaceVariant,
    onSurfaceVariant = SageDarkOnSurfaceVariant,
    outline = SageDarkOutline,
    outlineVariant = SageDarkOutlineVariant,
    surfaceContainerLowest = SageDarkSurfaceContainerLowest,
    surfaceContainerLow = SageDarkSurfaceContainerLow,
    surfaceContainer = SageDarkSurfaceContainer,
    surfaceContainerHigh = SageDarkSurfaceContainerHigh,
    surfaceContainerHighest = SageDarkSurfaceContainerHighest
)

private val CoralLightScheme = lightColorScheme(
    primary = CoralLightPrimary,
    onPrimary = CoralLightOnPrimary,
    primaryContainer = CoralLightPrimaryContainer,
    onPrimaryContainer = CoralLightOnPrimaryContainer,
    secondary = CoralLightSecondary,
    onSecondary = CoralLightOnSecondary,
    secondaryContainer = CoralLightSecondaryContainer,
    onSecondaryContainer = CoralLightOnSecondaryContainer,
    tertiary = CoralLightTertiary,
    onTertiary = CoralLightOnTertiary,
    tertiaryContainer = CoralLightTertiaryContainer,
    onTertiaryContainer = CoralLightOnTertiaryContainer,
    background = CoralLightBackground,
    onBackground = CoralLightOnBackground,
    surface = CoralLightSurface,
    onSurface = CoralLightOnSurface,
    surfaceVariant = CoralLightSurfaceVariant,
    onSurfaceVariant = CoralLightOnSurfaceVariant,
    outline = CoralLightOutline,
    outlineVariant = CoralLightOutlineVariant,
    surfaceContainerLowest = CoralLightSurfaceContainerLowest,
    surfaceContainerLow = CoralLightSurfaceContainerLow,
    surfaceContainer = CoralLightSurfaceContainer,
    surfaceContainerHigh = CoralLightSurfaceContainerHigh,
    surfaceContainerHighest = CoralLightSurfaceContainerHighest
)

private val CoralDarkScheme = darkColorScheme(
    primary = CoralDarkPrimary,
    onPrimary = CoralDarkOnPrimary,
    primaryContainer = CoralDarkPrimaryContainer,
    onPrimaryContainer = CoralDarkOnPrimaryContainer,
    secondary = CoralDarkSecondary,
    onSecondary = CoralDarkOnSecondary,
    secondaryContainer = CoralDarkSecondaryContainer,
    onSecondaryContainer = CoralDarkOnSecondaryContainer,
    tertiary = CoralDarkTertiary,
    onTertiary = CoralDarkOnTertiary,
    tertiaryContainer = CoralDarkTertiaryContainer,
    onTertiaryContainer = CoralDarkOnTertiaryContainer,
    background = CoralDarkBackground,
    onBackground = CoralDarkOnBackground,
    surface = CoralDarkSurface,
    onSurface = CoralDarkOnSurface,
    surfaceVariant = CoralDarkSurfaceVariant,
    onSurfaceVariant = CoralDarkOnSurfaceVariant,
    outline = CoralDarkOutline,
    outlineVariant = CoralDarkOutlineVariant,
    surfaceContainerLowest = CoralDarkSurfaceContainerLowest,
    surfaceContainerLow = CoralDarkSurfaceContainerLow,
    surfaceContainer = CoralDarkSurfaceContainer,
    surfaceContainerHigh = CoralDarkSurfaceContainerHigh,
    surfaceContainerHighest = CoralDarkSurfaceContainerHighest
)

private val VioletLightScheme = lightColorScheme(
    primary = VioletLightPrimary,
    onPrimary = VioletLightOnPrimary,
    primaryContainer = VioletLightPrimaryContainer,
    onPrimaryContainer = VioletLightOnPrimaryContainer,
    secondary = VioletLightSecondary,
    onSecondary = VioletLightOnSecondary,
    secondaryContainer = VioletLightSecondaryContainer,
    onSecondaryContainer = VioletLightOnSecondaryContainer,
    tertiary = VioletLightTertiary,
    onTertiary = VioletLightOnTertiary,
    tertiaryContainer = VioletLightTertiaryContainer,
    onTertiaryContainer = VioletLightOnTertiaryContainer,
    background = VioletLightBackground,
    onBackground = VioletLightOnBackground,
    surface = VioletLightSurface,
    onSurface = VioletLightOnSurface,
    surfaceVariant = VioletLightSurfaceVariant,
    onSurfaceVariant = VioletLightOnSurfaceVariant,
    outline = VioletLightOutline,
    outlineVariant = VioletLightOutlineVariant,
    surfaceContainerLowest = VioletLightSurfaceContainerLowest,
    surfaceContainerLow = VioletLightSurfaceContainerLow,
    surfaceContainer = VioletLightSurfaceContainer,
    surfaceContainerHigh = VioletLightSurfaceContainerHigh,
    surfaceContainerHighest = VioletLightSurfaceContainerHighest
)

private val VioletDarkScheme = darkColorScheme(
    primary = VioletDarkPrimary,
    onPrimary = VioletDarkOnPrimary,
    primaryContainer = VioletDarkPrimaryContainer,
    onPrimaryContainer = VioletDarkOnPrimaryContainer,
    secondary = VioletDarkSecondary,
    onSecondary = VioletDarkOnSecondary,
    secondaryContainer = VioletDarkSecondaryContainer,
    onSecondaryContainer = VioletDarkOnSecondaryContainer,
    tertiary = VioletDarkTertiary,
    onTertiary = VioletDarkOnTertiary,
    tertiaryContainer = VioletDarkTertiaryContainer,
    onTertiaryContainer = VioletDarkOnTertiaryContainer,
    background = VioletDarkBackground,
    onBackground = VioletDarkOnBackground,
    surface = VioletDarkSurface,
    onSurface = VioletDarkOnSurface,
    surfaceVariant = VioletDarkSurfaceVariant,
    onSurfaceVariant = VioletDarkOnSurfaceVariant,
    outline = VioletDarkOutline,
    outlineVariant = VioletDarkOutlineVariant,
    surfaceContainerLowest = VioletDarkSurfaceContainerLowest,
    surfaceContainerLow = VioletDarkSurfaceContainerLow,
    surfaceContainer = VioletDarkSurfaceContainer,
    surfaceContainerHigh = VioletDarkSurfaceContainerHigh,
    surfaceContainerHighest = VioletDarkSurfaceContainerHighest
)

fun getColorScheme(darkTheme: Boolean, colorTheme: ColorTheme): ColorScheme = when (colorTheme) {
    ColorTheme.PIXEL_BLUE -> if (darkTheme) PixelBlueDarkScheme else PixelBlueLightScheme
    ColorTheme.OCEAN_TEAL -> if (darkTheme) OceanTealDarkScheme else OceanTealLightScheme
    ColorTheme.EMERALD_SAGE -> if (darkTheme) SageDarkScheme else SageLightScheme
    ColorTheme.CORAL_SUNSET -> if (darkTheme) CoralDarkScheme else CoralLightScheme
    ColorTheme.LAVENDER_VIOLET -> if (darkTheme) VioletDarkScheme else VioletLightScheme
}

@Composable
fun EnfilesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    colorTheme: ColorTheme = ColorTheme.PIXEL_BLUE,
    chipShapeStyle: ChipShapeStyle = ChipShapeStyle.ROUNDED,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> getColorScheme(darkTheme, colorTheme)
    }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(chipShapeStyle.cornerDp.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
        typography = Typography,
        content = content
    )
}