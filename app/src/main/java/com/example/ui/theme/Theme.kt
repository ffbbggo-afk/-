package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ChefPrimaryDark,
    secondary = ChefSecondaryDark,
    tertiary = ChefTertiaryDark,
    background = ChefBackgroundDark,
    surface = ChefSurfaceDark,
    onBackground = ChefOnSurfaceDark,
    onSurface = ChefOnSurfaceDark
)

private val LightColorScheme = lightColorScheme(
    primary = ChefPrimaryLight,
    secondary = ChefSecondaryLight,
    tertiary = ChefTertiaryLight,
    background = ChefBackgroundLight,
    surface = ChefSurfaceLight,
    onBackground = ChefOnSurfaceLight,
    onSurface = ChefOnSurfaceLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We set dynamicColor to false by default to ensure our highly polished, custom-branded 
    // kitchen color theme is always perfectly displayed across all devices.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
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
