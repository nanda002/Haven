package com.app.haven.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Dark mode is switched off by default. This is a simple blue-toned fallback in case it is ever turned on.
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB9D3F4),
    onPrimary = Color(0xFF101F46),
    primaryContainer = Color(0xFF243D60),
    onPrimaryContainer = Color(0xFFDCE7F5),

    secondary = Color(0xFFBACCE4),
    onSecondary = Color(0xFF152747),
    secondaryContainer = Color(0xFF30445F),
    onSecondaryContainer = Color(0xFFE6EDF8),

    background = Color(0xFF101827),
    onBackground = Color(0xFFF1F4FA),

    surface = Color(0xFF152237),
    onSurface = Color(0xFFF1F4FA),
    surfaceVariant = Color(0xFF26384F),
    onSurfaceVariant = Color(0xFFBAC7D9),

    surfaceContainerLowest = Color(0xFF1B2C45),
    surfaceContainerLow = Color(0xFF1E304A),
    surfaceContainer = Color(0xFF22354F),
    surfaceContainerHigh = Color(0xFF293D58),
    surfaceContainerHighest = Color(0xFF304761),

    outline = Color(0xFF7790B4),
    outlineVariant = Color(0xFF405673),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF502B30),
    onErrorContainer = Color(0xFFFFDAD6)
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

    CompositionLocalProvider(LocalHavenDark provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}