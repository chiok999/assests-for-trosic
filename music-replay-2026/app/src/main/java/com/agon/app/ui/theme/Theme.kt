package com.agon.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    secondary = Mint,
    onSecondary = Ink,
    tertiary = Flare,
    background = Ink,
    onBackground = Paper,
    surface = Panel,
    onSurface = Paper,
    surfaceVariant = Slate,
    onSurfaceVariant = Bone,
)

private val LightColorScheme = lightColorScheme(
    primary = Gold,
    onPrimary = Ink,
    secondary = Mint,
    onSecondary = Ink,
    tertiary = Flare,
    background = Paper,
    onBackground = Ink,
    surface = Bone,
    onSurface = Ink,
)

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
