package com.app.haven.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Dark mode is switched off by default. This is a simple blue-toned fallback in case it is ever turned on.
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CC9F0),
    onPrimary = HavenBlue,
    secondary = Color(0xFFB4C7DB),
    tertiary = Color(0xFF8FB8D9),
    background = Color(0xFF111A24),
    surface = Color(0xFF111A24),
    onBackground = Color(0xFFE6EDF4),
    onSurface = Color(0xFFE6EDF4)
)

private val LightColorScheme = lightColorScheme(
    primary = HavenBlue,
    onPrimary = Color.White,
    primaryContainer = PowderBlue,
    onPrimaryContainer = HavenBlue,
    inversePrimary = HavenBlueContainer,

    secondary = SlateBlue,
    onSecondary = Color.White,
    secondaryContainer = PowderBlue,
    onSecondaryContainer = HavenBlue,

    tertiary = Apricot,
    onTertiary = PlumInk,
    tertiaryContainer = ApricotSoft,
    onTertiaryContainer = PlumInk,

    background = OffWhite,
    onBackground = PlumInk,
    surface = OffWhite,
    onSurface = PlumInk,
    surfaceVariant = PowderBlue,
    onSurfaceVariant = SlateBlue,
    surfaceTint = HavenBlue,
    inverseSurface = HavenBlue,
    inverseOnSurface = OffWhite,

    surfaceContainerLowest = Color.White,
    surfaceContainerLow = OffWhite,
    surfaceContainer = Color(0xFFF0F3F7),
    surfaceContainerHigh = Color(0xFFE8EDF3),
    surfaceContainerHighest = PowderBlue,

    outline = SlateBlue,
    outlineVariant = Hairline
)

@Composable
fun HavenTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}