package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val NoorLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = MihrabGold,
    onSecondary = OnMihrabGold,
    secondaryContainer = MihrabGoldContainer,
    onSecondaryContainer = OnMihrabGoldContainer,
    tertiary = SandstoneTertiary,
    onTertiary = OnSandstoneTertiary,
    tertiaryContainer = SandstoneTertiaryContainer,
    onTertiaryContainer = OnSandstoneTertiaryContainer,
    background = ParchmentBackground,
    onBackground = OnParchmentBackground,
    surface = ParchmentSurface,
    onSurface = OnParchmentBackground,
    surfaceVariant = ParchmentSurfaceContainer,
    onSurfaceVariant = OnParchmentSurfaceVariant,
    surfaceContainerLowest = ParchmentBackground,
    surfaceContainerLow = ParchmentSurfaceLow,
    surfaceContainer = ParchmentSurfaceContainer,
    surfaceContainerHigh = ParchmentSurfaceHigh,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val NoorDarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = OnEmeraldDarkPrimary,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = OnEmeraldDarkContainer,
    secondary = MihrabGoldDark,
    onSecondary = OnMihrabGoldDark,
    secondaryContainer = MihrabGoldDarkContainer,
    onSecondaryContainer = OnMihrabGoldDarkContainer,
    tertiary = SandstoneDarkTertiary,
    onTertiary = OnSandstoneDarkTertiary,
    tertiaryContainer = SandstoneDarkContainer,
    onTertiaryContainer = OnSandstoneDarkContainer,
    background = MidnightBackground,
    onBackground = OnMidnightBackground,
    surface = MidnightSurface,
    onSurface = OnMidnightBackground,
    surfaceVariant = MidnightSurfaceContainer,
    onSurfaceVariant = OnMidnightSurfaceVariant,
    surfaceContainerLowest = MidnightBackground,
    surfaceContainerLow = MidnightSurfaceLow,
    surfaceContainer = MidnightSurfaceContainer,
    surfaceContainerHigh = MidnightSurfaceHigh,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val NoorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoorCircleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NoorDarkColorScheme
        else -> NoorLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NoorTypography,
        shapes = NoorShapes,
        content = content
    )
}
